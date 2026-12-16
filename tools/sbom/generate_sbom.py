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


def query_osv(components, opener=None):
    """Query OSV querybatch; return {purl: [vuln_id, ...]} for hits only."""
    queries = [
        {
            "package": {"ecosystem": "Maven", "name": f"{group}:{name}"},
            "version": version,
        }
        for group, name, version in components
    ]
    request = urllib.request.Request(
        OSV_QUERYBATCH_URL,
        data=json.dumps({"queries": queries}).encode(),
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    open_fn = opener or urllib.request.urlopen
    with open_fn(request, timeout=60) as response:
        payload = json.loads(response.read().decode())
    hits = {}
    for (group, name, version), result in zip(
        components, payload.get("results", [])
    ):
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
        hits = query_osv(components)
        for purl, ids in sorted(hits.items()):
            print(f"OSV {purl}: {', '.join(ids)}", file=sys.stderr)
        if not hits:
            print("OSV: no known vulnerabilities", file=sys.stderr)
        if hits and args.fail_on_vuln:
            return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
