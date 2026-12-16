#!/usr/bin/env python3
"""Unified dry-run entry point for both QA17 scenario validators (batch 8/8).

Runs the FGS validator (validate_fgs_scenarios.py, FGS-1..FGS-6) and the
Prompt 17 validator (validate_prompt17_scenarios.py, the 31 matrix items)
in one command and aggregates their verdicts into a single result, so a
caller no longer has to invoke both scripts and combine exit codes by
hand. Both checks always run -- a failure (or a missing file) in one
never hides the other's verdict.

This is a documentation dry-run only: it executes no scenario, touches no
device, server, or app, and can never turn a scenario or item PASS.
Live execution of FGS-1..FGS-6 and of all 31 Prompt 17 items remains
NOT_RUN until run on a device per docs/PROMPT_17_QA_MATRIX_AR.md.

Usage: python3 tools/qa17/validate_qa17.py [--fgs PATH] [--prompt17 PATH]
                                            [--matrix PATH]
Exit code 0 = both documents complete, 1 = problems in either (each
printed as FAIL: [fgs|prompt17] ...).
"""
import argparse
import importlib.util
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
DEFAULT_FGS = HERE / "FGS_SCENARIOS_AR.md"
DEFAULT_PROMPT17 = HERE / "PROMPT17_SCENARIOS_AR.md"
DEFAULT_MATRIX = HERE.parent.parent / "docs" / "PROMPT_17_QA_MATRIX_AR.md"


def _load_sibling(module_name):
    """Load a validator module sitting next to this file (no package)."""
    spec = importlib.util.spec_from_file_location(
        module_name, HERE / f"{module_name}.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


fgs_validator = _load_sibling("validate_fgs_scenarios")
prompt17_validator = _load_sibling("validate_prompt17_scenarios")


class CheckResult:
    """One validator's verdict: its problems (empty = complete) + notes."""

    def __init__(self, name, label, problems, notes=()):
        self.name = name          # "fgs" | "prompt17"
        self.label = label        # human-readable scope
        self.problems = list(problems)
        self.notes = list(notes)

    @property
    def ok(self):
        return not self.problems


def _check_fgs(path):
    label = "FGS scenarios FGS-1..FGS-6"
    if not Path(path).is_file():
        return CheckResult("fgs", label,
                           [f"scenarios file not found: {path}"])
    text = Path(path).read_text(encoding="utf-8")
    return CheckResult("fgs", label, fgs_validator.validate(text))


def _check_prompt17(path, matrix_path, matrix_explicit):
    label = "Prompt 17 items (31)"
    if not Path(path).is_file():
        return CheckResult("prompt17", label,
                           [f"scenarios file not found: {path}"])
    text = Path(path).read_text(encoding="utf-8")
    notes = []
    if Path(matrix_path).is_file():
        matrix_text = Path(matrix_path).read_text(encoding="utf-8")
    elif matrix_explicit:
        # An explicitly requested cross-check must not silently vanish.
        return CheckResult(
            "prompt17", label,
            [f"matrix file not found: {matrix_path} "
             "(definition cross-check requested via --matrix)"])
    else:
        # Same behaviour as validate_prompt17_scenarios.py standalone:
        # no matrix next to the tree -> note it, skip the cross-check.
        matrix_text = None
        notes.append(f"matrix not found at {matrix_path}; "
                     "definition cross-check skipped")
    problems = prompt17_validator.validate(text, matrix_text)
    return CheckResult("prompt17", label, problems, notes)


def run_checks(fgs_path=DEFAULT_FGS, prompt17_path=DEFAULT_PROMPT17,
               matrix_path=None):
    """Run both validators; return [fgs_result, prompt17_result].

    Never short-circuits: both results are always produced, even when
    the first check fails or its file is missing. ``matrix_path=None``
    means the default docs/PROMPT_17_QA_MATRIX_AR.md location, whose
    absence only skips the definition cross-check (with a note); an
    explicitly passed matrix path that is missing is a problem.
    """
    matrix_explicit = matrix_path is not None
    return [
        _check_fgs(fgs_path),
        _check_prompt17(prompt17_path,
                        matrix_path if matrix_explicit else DEFAULT_MATRIX,
                        matrix_explicit),
    ]


def aggregate(results):
    """Return (all_ok, total_problem_count) over the check results."""
    return (all(r.ok for r in results),
            sum(len(r.problems) for r in results))


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--fgs", default=str(DEFAULT_FGS),
                        help="path to FGS_SCENARIOS_AR.md")
    parser.add_argument("--prompt17", default=str(DEFAULT_PROMPT17),
                        help="path to PROMPT17_SCENARIOS_AR.md")
    parser.add_argument("--matrix",
                        help="path to docs/PROMPT_17_QA_MATRIX_AR.md "
                             "(default: that path relative to the repo; "
                             "if given, the file must exist)")
    args = parser.parse_args(argv)

    results = run_checks(args.fgs, args.prompt17, args.matrix)
    for result in results:
        verdict = "OK" if result.ok else "FAIL"
        print(f"[{result.name}] {result.label}: {verdict} "
              f"({len(result.problems)} problem(s)); live: NOT_RUN")
        for note in result.notes:
            print(f"NOTE: [{result.name}] {note}")
        for problem in result.problems:
            print(f"FAIL: [{result.name}] {problem}")

    all_ok, total = aggregate(results)
    if not all_ok:
        print(f"RESULT: FAIL ({total} problem(s) across "
              f"{sum(1 for r in results if not r.ok)} of "
              f"{len(results)} checks); live execution NOT_RUN")
        return 1
    print(
        "RESULT: OK - FGS-1..FGS-6 and all 31 Prompt 17 items "
        "structurally complete; live execution remains NOT_RUN "
        "(dry-run only, nothing was executed)"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
