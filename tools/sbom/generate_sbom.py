#!/usr/bin/env python3
"""Generate a CycloneDX SBOM from Gradle's releaseRuntimeClasspath tree.

Scope is deliberately narrow (project lead decision, channel 77): only the
resolved ``releaseRuntimeClasspath`` configuration of the app module -- the
dependencies that actually ship in the release APK. Buildscript, lint, and
test classpaths are out of scope here.

No third-party packages and no network access by default. The OSV lookup is
opt-in (``--osv``) and is meant to be wired into CI by the project lead;
this script ships without any workflow file.

Usage:
    ./gradlew :app:dependencies --configuration releaseRuntimeClasspath \
        > /tmp/deps.txt
    python3 tools/sbom/generate_sbom.py --input /tmp/deps.txt \
        --output sbom.cdx.json
    python3 tools/sbom/generate_sbom.py --input /tmp/deps.txt --osv \
        --fail-on-vuln
"""

import argparse
import json
import re
import sys
import time
import urllib.error
import urllib.request

# Lines in `gradle dependencies` output look like:
#   +--- androidx.core:core-ktx:1.19.1
#   |    \--- androidx.annotation:annotation:1.9.1 (*)
#   +--- com.example:lib:1.0 -> 1.1 (c)
#   +--- project :app   (skipped: not an external package)
DEP_RE = re.compile(
    r"(?P<group>[\w.\-]+):(?P<name>[\w.\-]+):(?P<version>[\w.\-+]+)"
    r"(?:\s+->\s+(?P<resolved>[\w.\-+]+))?"
)

OSV_QUERYBATCH_URL = "https://api.osv.dev/v1/querybatch"

# Bounded retry for the (single, opt-in) OSV querybatch request. A first
# attempt that times out or hits a transient 429/5xx must not abort an
# otherwise successful SBOM run with a raw traceback, but retrying forever
# would hang CI; so: few attempts, short exponential backoff, clear error.
OSV_DEFAULT_TIMEOUT_SECONDS = 30.0
OSV_DEFAULT_MAX_ATTEMPTS = 3
OSV_BACKOFF_BASE_SECONDS = 1.0
OSV_RETRYABLE_HTTP_CODES = frozenset({429, 500, 502, 503, 504})


class OsvQueryError(RuntimeError):
    """OSV lookup failed after bounded retries (or non-retryably)."""


class OsvResultCountError(RuntimeError):
    """OSV querybatch returned a result count != the component count.

    querybatch answers positionally: result i belongs to component i.
    A short or long ``results`` list therefore cannot be mapped safely --
    zipping it would silently drop trailing components (a false "no
    known vulnerabilities" for them) or ignore extra results. This is
    a protocol violation, not a transient failure, so it is not retried
    and main() reports it with its own exit code (4), distinct from a
    failed lookup (3).
    """


def parse_dependencies(text):
    """Return sorted unique (group, name, resolved_version) tuples."""
    found = set()
    for line in text.splitlines():
        stripped = line.strip().lstrip("+-\\| ").strip()
        if not stripped or stripped.startswith("project "):
            continue
        match = DEP_RE.search(stripped)
        if not match:
            continue
        version = match.group("resolved") or match.group("version")
        found.add((match.group("group"), match.group("name"), version))
    return sorted(found)


def build_sbom(components, app_name="SAMAVOD", app_version=None):
    """Build a minimal CycloneDX 1.5 document (no timestamps: reproducible)."""
    metadata_component = {
        "type": "application",
        "name": app_name,
        "bom-ref": "pkg:generic/samavod",
    }
    if app_version:
        metadata_component["version"] = app_version
    return {
        "bomFormat": "CycloneDX",
        "specVersion": "1.5",
        "version": 1,
        "metadata": {
            "tools": [{"vendor": "SAMAVOD", "name": "generate_sbom.py"}],
            "component": metadata_component,
            "properties": [
                {
                    "name": "samavod:gradle-configuration",
                    "value": "releaseRuntimeClasspath",
                }
            ],
        },
        "components": [
            {
                "type": "library",
                "group": group,
                "name": name,
                "version": version,
                "purl": f"pkg:maven/{group}/{name}@{version}",
                "bom-ref": f"pkg:maven/{group}/{name}@{version}",
            }
            for group, name, version in components
        ],
    }


def _is_retryable_osv_error(exc):
    """True only for transient failures worth one more attempt.

    Timeouts / connection errors and HTTP 429/5xx are transient. Other
    HTTP codes (e.g. 400 for a malformed query) and malformed JSON will
    fail identically on retry, so they are not retried.
    """
    if isinstance(exc, urllib.error.HTTPError):
        return exc.code in OSV_RETRYABLE_HTTP_CODES
    # URLError covers DNS/connect failures; TimeoutError and the wider
    # OSError cover socket read timeouts mid-response.
    return isinstance(exc, (urllib.error.URLError, TimeoutError, OSError))


def query_osv(components, opener=None, timeout=OSV_DEFAULT_TIMEOUT_SECONDS,
              max_attempts=OSV_DEFAULT_MAX_ATTEMPTS, sleep=time.sleep):
    """Query OSV querybatch; return {purl: [vuln_id, ...]} for hits only.

    Retries transient failures (timeout, connection error, HTTP 429/5xx)
    up to ``max_attempts`` total attempts with exponential backoff
    (1s, 2s, ... between attempts). ``sleep`` is injectable for tests.
    Raises OsvQueryError with the attempt count and cause instead of
    leaking a urllib traceback to the caller.
    """
    if timeout <= 0:
        raise ValueError("OSV timeout must be positive")
    if max_attempts < 1:
        raise ValueError("OSV max_attempts must be at least 1")
    queries = [
        {
            "package": {"ecosystem": "Maven", "name": f"{group}:{name}"},
            "version": version,
        }
        for group, name, version in components
    ]
    body = json.dumps({"queries": queries}).encode()
    open_fn = opener or urllib.request.urlopen
    last_exc = None
    for attempt in range(1, max_attempts + 1):
        # A fresh Request per attempt: request bodies are one-shot.
        request = urllib.request.Request(
            OSV_QUERYBATCH_URL,
            data=body,
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        try:
            with open_fn(request, timeout=timeout) as response:
                payload = json.loads(response.read().decode())
            break
        except Exception as exc:  # classified below; re-raised wrapped
            last_exc = exc
            if not _is_retryable_osv_error(exc) or attempt == max_attempts:
                raise OsvQueryError(
                    f"OSV query failed after {attempt} attempt(s) "
                    f"(timeout {timeout:g}s per attempt): {exc}"
                ) from exc
            sleep(OSV_BACKOFF_BASE_SECONDS * (2 ** (attempt - 1)))
    results = payload.get("results") if isinstance(payload, dict) else None
    if not isinstance(results, list) or len(results) != len(components):
        if isinstance(results, list):
            got = len(results)
            direction = "fewer" if got < len(components) else "more"
        else:
            got, direction = "no", "missing or not a list"
        raise OsvResultCountError(
            f"OSV querybatch result count mismatch: expected "
            f"{len(components)} result(s) for {len(components)} "
            f"component(s), got {got} ({direction}); refusing to map "
            f"results positionally, as that would silently misattribute "
            f"or drop vulnerability data"
        )
    hits = {}
    for (group, name, version), result in zip(components, results):
        if not isinstance(result, dict):
            raise OsvResultCountError(
                "OSV querybatch result entry is not an object: "
                f"{result!r}; refusing to map results positionally"
            )
        vulns = result.get("vulns") or []
        if vulns:
            hits[f"pkg:maven/{group}/{name}@{version}"] = [
                v.get("id", "?") for v in vulns
            ]
    return hits


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--input", required=True,
                        help="file with `gradle dependencies` output, or -")
    parser.add_argument("--output", help="SBOM output path (default stdout)")
    parser.add_argument("--app-version", help="versionName for metadata")
    parser.add_argument("--osv", action="store_true",
                        help="also query OSV.dev for known vulnerabilities")
    parser.add_argument("--fail-on-vuln", action="store_true",
                        help="exit 2 if OSV reports any vulnerability")
    parser.add_argument("--osv-timeout", type=float,
                        default=OSV_DEFAULT_TIMEOUT_SECONDS,
                        help="per-attempt OSV timeout in seconds "
                             f"(default {OSV_DEFAULT_TIMEOUT_SECONDS:g})")
    parser.add_argument("--osv-attempts", type=int,
                        default=OSV_DEFAULT_MAX_ATTEMPTS,
                        help="max OSV attempts incl. retries on transient "
                             f"failure (default {OSV_DEFAULT_MAX_ATTEMPTS})")
    args = parser.parse_args(argv)

    text = sys.stdin.read() if args.input == "-" else open(
        args.input, encoding="utf-8", errors="replace").read()
    components = parse_dependencies(text)
    if not components:
        print("error: no dependencies parsed; check the input is "
              "`--configuration releaseRuntimeClasspath` output",
              file=sys.stderr)
        return 1

    sbom = build_sbom(components, app_version=args.app_version)
    rendered = json.dumps(sbom, indent=2, ensure_ascii=False) + "\n"
    if args.output:
        with open(args.output, "w", encoding="utf-8") as fh:
            fh.write(rendered)
    else:
        sys.stdout.write(rendered)
    print(f"components: {len(components)}", file=sys.stderr)

    if args.osv:
        try:
            hits = query_osv(components, timeout=args.osv_timeout,
                             max_attempts=args.osv_attempts)
        except OsvResultCountError as exc:
            # Distinct exit 4: OSV answered, but its answer cannot be
            # trusted positionally. The SBOM above is already written.
            print(f"error: {exc}", file=sys.stderr)
            return 4
        except (OsvQueryError, ValueError) as exc:
            # The SBOM above is already written; only the vulnerability
            # check failed. Exit 3 keeps that distinct from "no input
            # parsed" (1) and "vulnerabilities found" (2) for CI.
            print(f"error: {exc}", file=sys.stderr)
            return 3
        for purl, ids in sorted(hits.items()):
            print(f"OSV {purl}: {', '.join(ids)}", file=sys.stderr)
        if not hits:
            print("OSV: no known vulnerabilities", file=sys.stderr)
        if hits and args.fail_on_vuln:
            return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
