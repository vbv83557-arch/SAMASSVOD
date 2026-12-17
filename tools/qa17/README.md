# QA17 seed bundle generator

`generate_seed.py` builds a **deterministic** seed bundle for Prompt 17
(QA17) tests. It lives outside the Android app (`tools/qa17/`) and uses only
the Python 3 standard library — no network, no device, no third-party
packages.

> **Live execution: NOT_RUN.** Generating or verifying this bundle locally is
> not a live/device run of Prompt 17. No claim is made here that the bundle
> has been exercised against the app, a server, or a physical device.

## Usage

```bash
# Generate into ./qa17-seed (refuses to overwrite a non-empty directory)
python3 tools/qa17/generate_seed.py --output qa17-seed

# Regenerate from scratch, replacing any previous bundle
python3 tools/qa17/generate_seed.py --output qa17-seed --force

# Verify an existing bundle against its manifest (re-hashes every file)
python3 tools/qa17/generate_seed.py --output qa17-seed --verify-only

# Also prepare a large library of N tiny dummy files (items 41/69;
# 0-20000, default 0) sharded 1,000 per directory under library/
python3 tools/qa17/generate_seed.py --output qa17-seed --library-count 5000
```

Generation always self-verifies: after writing, every file is re-read and
its size and SHA-256 are checked against `manifest.json`. The command exits
non-zero and prints `VERIFY FAIL: ...` lines on any mismatch, missing file,
or unlisted extra file.

## Determinism

- File contents derive only from fixed constants in the script
  (SHAKE-256 expansion of fixed labels); there is no randomness, clock, or
  environment input.
- `manifest.json` contains no timestamps, and file modification times are
  pinned to a fixed epoch.
- Two runs therefore produce byte-identical files and an identical
  `manifest.json`, so hashes can be asserted in tests.

## Bundle contents

`manifest.json` lists every generated file with its `path`, `kind`,
`purpose`, `size`, and `sha256`, plus `file_count` and `total_size`.
Coverage includes:

- empty (0-byte) file, small English and Arabic UTF-8 text;
- Arabic filenames with spaces, mixed Arabic/English names, an Arabic
  directory, and deeply nested paths;
- structured text (JSON, CSV with Arabic cells, Arabic SRT subtitle);
- deterministic binary files: 64 KiB incompressible, 2 MiB compressible,
  and a duplicate-content pair under different paths (dedup checks);
- edge-case names: hidden dotfile, no extension, uppercase extension,
  a long filename, and 20 numbered small files for listing/paging;
- `fake-video.mp4` / `fake-image.png`: real format signatures followed by
  deterministic payload — these are **not** playable/viewable media;
- a seasons/episodes tree (item 81 preparation): `series/` with S00
  specials, Season 01, and an Arabic-named Season 02 with a deliberate
  S02E03 gap; every dummy episode is a tiny ftyp-headed file (**not**
  playable) with an Arabic `.ar.srt` sidecar;
- optionally, `--library-count N` tiny `library/` dummy files (items
  41/69 preparation) so a thousands-strong listing can be generated on
  demand instead of committed. The manifest records `library_count`,
  `series_episode_count`, and `preparation_only: true`, and verification
  rejects count mismatches or any `live_execution` other than `NOT_RUN`.

## What to commit

Commit only `generate_seed.py` and this README. The generated bundle
(including the 2 MiB file) is reproducible on demand and should not be
committed to the repository.

## Generator tests

`test_generate_seed.py` proves determinism (byte-identical bundles and
manifest), tamper/missing/unlisted-file detection, and refusal to overwrite a
non-empty directory without `--force`:

```bash
python3 tools/qa17/test_generate_seed.py
```

These tests exercise only the local generator. Live/device execution of
Prompt 17 remains **NOT_RUN**.

## FGS live scenarios (documentation only)

`FGS_SCENARIOS_AR.md` contains executable step-by-step live scenarios for
the foreground-service cases FGS-1..FGS-6 defined in
`docs/PROMPT_17_QA_MATRIX_AR.md` (pause/resume/cancel, Android 15+ dataSync
timeout and quota warning, Android 13+ notification permission). Every
scenario remains **NOT_RUN** until executed on a real device with a test
OpenList server and documented with evidence; this file is documentation,
not a run.

## Full Prompt 17 checklist scenarios (documentation only)

`PROMPT17_SCENARIOS_AR.md` contains executable step-by-step live scenarios
for all 31 Prompt 17 items defined in `docs/PROMPT_17_QA_MATRIX_AR.md`
(items 16, 22, 23, 32, 33, 34, 40, 41, 48, 49, 50, 53, 54, 60, 61, 62,
68, 69, 73, 74, 76, 80, 81, 86, 87, 95, 96, 115, 116, 122, 139), each
with its matrix definition verbatim, preconditions, numbered steps, an
expected result, item-specific evidence, and pass/fail criteria. Every
item remains **NOT_RUN** until executed on a real device with a test
OpenList server and documented with evidence; this file is documentation,
not a run.

`validate_prompt17_scenarios.py` is a dry-run completeness validator for
that document: it statically checks that all 31 items are present in
matrix order, each explicitly `NOT_RUN` with steps and an expected
result, and cross-checks each definition against
`docs/PROMPT_17_QA_MATRIX_AR.md` so the two cannot silently drift. It
executes no scenario and can never turn an item PASS:

```bash
python3 tools/qa17/validate_prompt17_scenarios.py
python3 tools/qa17/test_validate_prompt17_scenarios.py
```

Likewise `validate_fgs_scenarios.py` dry-run-checks `FGS_SCENARIOS_AR.md`:

```bash
python3 tools/qa17/validate_fgs_scenarios.py
python3 tools/qa17/test_validate_fgs_scenarios.py
```

## Unified QA17 dry-run entry point

`validate_qa17.py` runs both dry-run validators above (FGS and Prompt 17)
in one command and aggregates their verdicts into a single exit code
(`0` = both documents complete, `1` = problems in either). Both checks
always run, so a failure in one never hides the other's verdict:

```bash
python3 tools/qa17/validate_qa17.py
python3 tools/qa17/test_validate_qa17.py
```

Optional `--fgs`, `--prompt17`, and `--matrix` paths override the default
document locations. This remains a dry-run only: live execution of
FGS-1..FGS-6 and of all 31 Prompt 17 items stays **NOT_RUN**.
