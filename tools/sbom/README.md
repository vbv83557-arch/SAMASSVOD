# SBOM / OSV — releaseRuntimeClasspath only

`generate_sbom.py` turns Gradle's resolved dependency tree into a
CycloneDX 1.5 SBOM and can optionally check it against OSV.dev.

Scope decision (project lead, channel 77): **only**
`releaseRuntimeClasspath` — what actually ships in the release APK.
Buildscript, lint, and test classpaths are intentionally out of scope.

This directory ships **without any workflow file**. Wiring it into CI is
the project lead's step after review; the exact commands are below.

## Local use

```bash
./gradlew :app:dependencies --configuration releaseRuntimeClasspath > /tmp/deps.txt
python3 tools/sbom/generate_sbom.py --input /tmp/deps.txt --output sbom.cdx.json

# Optional vulnerability check (network: api.osv.dev)
python3 tools/sbom/generate_sbom.py --input /tmp/deps.txt \
    --output sbom.cdx.json --osv --fail-on-vuln
```

Exit codes: `0` ok, `1` nothing parsed (wrong input), `2` OSV hits with
`--fail-on-vuln`, `3` the OSV check itself failed (the SBOM is still
written; only the vulnerability lookup did not complete), `4` OSV
answered with a result count that does not match the component count
(querybatch answers positionally, so a short/long `results` list is
refused rather than silently zipped; the SBOM is still written). The SBOM
contains no timestamps, so identical trees produce byte-identical output.

The OSV request is bounded: `--osv-timeout` seconds per attempt
(default 30) and `--osv-attempts` total attempts (default 3), retrying
only transient failures (timeout, connection error, HTTP 429/5xx) with
1s/2s backoff. A non-retryable failure (e.g. HTTP 400, malformed JSON)
fails immediately with a one-line `error:` message, not a traceback.

## Tests

```bash
cd tools/sbom && python3 -m unittest test_generate_sbom -v
```

## Suggested CI wiring (project lead only)

After the existing unit-test step, on the same JDK/Gradle setup:

```bash
./gradlew :app:dependencies --configuration releaseRuntimeClasspath > deps.txt
python3 tools/sbom/generate_sbom.py --input deps.txt \
    --output sbom.cdx.json --osv --fail-on-vuln
```

and upload `sbom.cdx.json` as a build artifact. Whether OSV hits fail the
build (`--fail-on-vuln`) or only warn is a policy call for the lead.

## Limits

- The tree is only as complete as Gradle's resolution; if a future
  dependency is added via a flat file/AAR without Maven coordinates it
  will not appear (none exist today: the only direct runtime dependency
  is `androidx.core:core-ktx`).
- OSV covers published advisories for Maven coordinates; it is not a
  substitute for Dependabot alerts on the repository.
