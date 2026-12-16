#!/usr/bin/env python3
"""Generate a deterministic QA17 seed bundle for SAMAVOD Prompt 17 tests.

The bundle is generated locally (outside the Android app). Identical inputs
always produce byte-identical files and an identical manifest.json: content
derives only from fixed constants below, the manifest carries no timestamps,
and file mtimes are pinned. Nothing here talks to a network or a device;
live/device execution of Prompt 17 remains NOT_RUN until run separately.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import shutil
import sys
from pathlib import Path

SCHEMA_VERSION = 1
SEED_LABEL = "samavod-qa17-v1"
FIXED_MTIME = 1_700_000_000  # pinned so directory listings are reproducible
LARGE_SIZE = 2 * 1024 * 1024  # 2 MiB: "relatively large" without bloating QA runs
MEDIUM_BINARY_SIZE = 64 * 1024
MAX_LIBRARY_COUNT = 20_000  # hard cap: preparation data must not fill a disk
EPISODE_DUMMY_SIZE = 512  # tiny ftyp-headed dummy; NOT playable media


def deterministic_bytes(label: str, size: int) -> bytes:
    """Expand SHAKE-256 of a fixed label into `size` reproducible bytes."""
    return hashlib.shake_256(f"{SEED_LABEL}:{label}".encode("utf-8")).digest(size)


def repeated_block(label: str, size: int) -> bytes:
    """Deterministic, compressible content (tests dedup/compression paths)."""
    block = deterministic_bytes(label, 4096)
    repeats, tail = divmod(size, len(block))
    return block * repeats + block[:tail]


def text_bytes(lines: list[str]) -> bytes:
    return ("\n".join(lines) + "\n").encode("utf-8")


# Each spec: (relative path, kind, purpose, content factory).
# Paths deliberately cover Arabic names, spaces, nesting, hidden files,
# missing/uppercase extensions, and duplicate content under different names.
def build_specs(library_count: int = 0) -> list[tuple[str, str, str, bytes]]:
    arabic_lines = [
        "هذا ملف نصي عربي لاختبارات QA17.",
        "يتحقق من الترميز UTF-8 واتجاه النص من اليمين إلى اليسار.",
        "أرقام عربية مشرقية: ٠١٢٣٤٥٦٧٨٩ وأرقام غربية: 0123456789.",
    ]
    english_lines = [
        "SAMAVOD QA17 seed file (English).",
        "Deterministic content; see manifest.json for SHA-256.",
    ]
    duplicate = deterministic_bytes("duplicate-content", 8192)
    specs: list[tuple[str, str, str, bytes]] = [
        ("empty.bin", "empty", "Zero-byte file: empty-file handling and hashing.", b""),
        ("english.txt", "text", "Small plain English text (UTF-8, LF).", text_bytes(english_lines)),
        ("arabic.txt", "text", "Small Arabic text: UTF-8/RTL handling.", text_bytes(arabic_lines)),
        (
            "ملف عربي مع مسافات.txt",
            "text",
            "Arabic filename containing spaces: path quoting/encoding.",
            text_bytes(arabic_lines + ["اسم هذا الملف عربي ويحتوي مسافات."]),
        ),
        (
            "mixed - مختلط (1).md",
            "text",
            "Mixed Arabic/English name with parentheses and hyphen.",
            text_bytes(["# QA17 mixed", "", "محتوى مختلط Mixed content."]),
        ),
        (
            "data.json",
            "structured",
            "Small JSON document: structured-text parsing.",
            text_bytes(['{"qa17": true, "items": [1, 2, 3], "label": "بذرة"}']),
        ),
        (
            "table.csv",
            "structured",
            "CSV with Arabic cell values.",
            text_bytes(["id,name,size", "1,أول,10", "2,ثاني,20"]),
        ),
        (
            "subtitle.ar.srt",
            "subtitle",
            "Arabic SRT subtitle: multi-dot extension and timestamps.",
            text_bytes(
                ["1", "00:00:01,000 --> 00:00:03,000", "مرحباً بالعالم", "",
                 "2", "00:00:04,000 --> 00:00:06,000", "سطر ثانٍ للاختبار", ""]
            ),
        ),
        (
            "binary-64k.bin",
            "binary",
            "64 KiB deterministic pseudo-random binary (incompressible).",
            deterministic_bytes("binary-64k", MEDIUM_BINARY_SIZE),
        ),
        (
            "large-2m.bin",
            "binary",
            "2 MiB deterministic compressible binary: larger-file paths.",
            repeated_block("large-2m", LARGE_SIZE),
        ),
        ("duplicate-a.bin", "binary", "Duplicate content pair (A): dedup detection.", duplicate),
        ("nested/duplicate-b.bin", "binary", "Duplicate content pair (B), nested copy.", duplicate),
        (
            "nested/level1/level2/deep.txt",
            "text",
            "Deeply nested path traversal.",
            text_bytes(["Deep nested QA17 file.", "ملف متداخل بعمق."]),
        ),
        (
            "nested/مجلد عربي/داخلي.txt",
            "text",
            "Arabic directory name with Arabic file inside.",
            text_bytes(["داخل مجلد عربي."]),
        ),
        (".hidden-file", "text", "Hidden dotfile with no extension.", text_bytes(["hidden"])),
        ("no-extension", "text", "File without any extension.", text_bytes(["no extension"])),
        ("UPPERCASE.TXT", "text", "Uppercase name and extension: case sensitivity.", text_bytes(["UPPER"])),
        (
            "long-name-" + "x" * 80 + ".txt",
            "text",
            "Long filename (near common length limits).",
            text_bytes(["long name"]),
        ),
        (
            "fake-video.mp4",
            "binary",
            "MP4 ftyp header + deterministic payload; NOT a playable video.",
            b"\x00\x00\x00\x18ftypmp42\x00\x00\x00\x00mp42isom"
            + deterministic_bytes("fake-video", 16384),
        ),
        (
            "fake-image.png",
            "binary",
            "PNG signature + deterministic payload; NOT a valid image.",
            b"\x89PNG\r\n\x1a\n" + deterministic_bytes("fake-image", 4096),
        ),
    ]
    # A run of small numbered files: list paging / count handling.
    for index in range(1, 21):
        specs.append(
            (
                f"many/file-{index:02d}.txt",
                "text",
                f"Numbered small file {index:02d}/20: listing and paging.",
                text_bytes([f"QA17 numbered file {index:02d} of 20."]),
            )
        )
    specs.extend(series_specs())
    specs.extend(library_specs(library_count))
    return specs


def series_specs() -> list[tuple[str, str, str, bytes]]:
    """Seasons/episodes tree (Prompt 17 item 81 preparation only).

    Dummy episodes are tiny ftyp-headed files, explicitly NOT playable
    media; each has an Arabic .srt sidecar. Includes a special (S00),
    Arabic and English titles, and a deliberate episode gap (S02E03
    absent) so grouping/sorting code sees a non-contiguous season.
    """
    specs: list[tuple[str, str, str, bytes]] = []
    seasons = [
        (0, "Specials", [1]),
        (1, "Season 01", [1, 2, 3, 4]),
        (2, "Season 02 - الموسم الثاني", [1, 2, 4]),  # E03 deliberately absent
    ]
    for season, folder, episodes in seasons:
        for episode in episodes:
            stem = f"مسلسل تجريبي S{season:02d}E{episode:02d}"
            specs.append(
                (
                    f"series/{folder}/{stem}.mp4",
                    "episode-dummy",
                    f"Dummy episode S{season:02d}E{episode:02d}: ftyp header + "
                    "deterministic payload; NOT playable media, preparation only.",
                    b"\x00\x00\x00\x18ftypmp42\x00\x00\x00\x00mp42isom"
                    + deterministic_bytes(f"episode-s{season:02d}e{episode:02d}",
                                          EPISODE_DUMMY_SIZE),
                )
            )
            specs.append(
                (
                    f"series/{folder}/{stem}.ar.srt",
                    "subtitle",
                    f"Arabic subtitle sidecar for S{season:02d}E{episode:02d}.",
                    text_bytes(
                        ["1", "00:00:01,000 --> 00:00:03,000",
                         f"حلقة تجريبية S{season:02d}E{episode:02d}", ""]
                    ),
                )
            )
    return specs


def library_specs(library_count: int) -> list[tuple[str, str, str, bytes]]:
    """Configurable large-library filler (items 41/69 preparation only).

    `library_count` tiny deterministic text files sharded 1,000 per
    directory, so a thousands-strong listing/index can be prepared
    locally without committing the files or claiming a live run.
    """
    if not 0 <= library_count <= MAX_LIBRARY_COUNT:
        raise ValueError(
            f"library_count must be between 0 and {MAX_LIBRARY_COUNT}, "
            f"got {library_count}"
        )
    return [
        (
            f"library/{(index - 1) // 1000:03d}/item-{index:05d}.txt",
            "library-dummy",
            f"Large-library dummy {index}/{library_count}: preparation only.",
            text_bytes([f"QA17 library dummy {index} of {library_count}."]),
        )
        for index in range(1, library_count + 1)
    ]


def sha256_hex(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def generate(output: Path, force: bool, library_count: int = 0) -> dict:
    if output.exists() and any(output.iterdir()):
        if not force:
            raise SystemExit(
                f"error: {output} exists and is not empty; pass --force to replace it"
            )
        resolved = output.resolve()
        if resolved.parent == resolved or resolved == Path.home().resolve():
            raise SystemExit(f"error: refusing to delete {resolved}")
        shutil.rmtree(output)
    output.mkdir(parents=True, exist_ok=True)

    entries = []
    for relative, kind, purpose, content in sorted(build_specs(library_count), key=lambda s: s[0]):
        target = output / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(content)
        os.utime(target, (FIXED_MTIME, FIXED_MTIME))
        entries.append(
            {
                "path": relative,
                "kind": kind,
                "purpose": purpose,
                "size": len(content),
                "sha256": sha256_hex(content),
            }
        )

    manifest = {
        "schema_version": SCHEMA_VERSION,
        "seed": SEED_LABEL,
        "generator": "tools/qa17/generate_seed.py",
        "live_execution": "NOT_RUN",
        "preparation_only": True,
        "library_count": library_count,
        "series_episode_count": sum(
            1 for e in entries if e["kind"] == "episode-dummy"
        ),
        "file_count": len(entries),
        "total_size": sum(e["size"] for e in entries),
        "files": entries,
    }
    manifest_path = output / "manifest.json"
    manifest_path.write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2, sort_keys=False) + "\n",
        encoding="utf-8",
    )
    os.utime(manifest_path, (FIXED_MTIME, FIXED_MTIME))
    for directory in sorted((p for p in output.rglob("*") if p.is_dir()), reverse=True):
        os.utime(directory, (FIXED_MTIME, FIXED_MTIME))
    return manifest


def verify(output: Path) -> list[str]:
    """Re-hash every manifest entry; return a list of problems (empty = OK)."""
    manifest_path = output / "manifest.json"
    if not manifest_path.is_file():
        return [f"missing manifest: {manifest_path}"]
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    problems: list[str] = []
    if manifest.get("live_execution") != "NOT_RUN":
        problems.append("live_execution must remain NOT_RUN (preparation only)")
    if manifest.get("file_count") != len(manifest.get("files", [])):
        problems.append("file_count does not match files list")
    library_entries = [
        e for e in manifest.get("files", []) if e.get("kind") == "library-dummy"
    ]
    if "library_count" in manifest and len(library_entries) != manifest["library_count"]:
        problems.append(
            f"library_count mismatch: manifest says {manifest['library_count']}, "
            f"files list has {len(library_entries)}"
        )
    episode_entries = [
        e for e in manifest.get("files", []) if e.get("kind") == "episode-dummy"
    ]
    if "series_episode_count" in manifest and (
        len(episode_entries) != manifest["series_episode_count"]
    ):
        problems.append(
            f"series_episode_count mismatch: manifest says "
            f"{manifest['series_episode_count']}, files list has {len(episode_entries)}"
        )
    listed = set()
    for entry in manifest.get("files", []):
        relative = entry["path"]
        listed.add(relative)
        target = output / relative
        if not target.is_file():
            problems.append(f"missing file: {relative}")
            continue
        data = target.read_bytes()
        if len(data) != entry["size"]:
            problems.append(f"size mismatch: {relative} ({len(data)} != {entry['size']})")
        digest = sha256_hex(data)
        if digest != entry["sha256"]:
            problems.append(f"sha256 mismatch: {relative} ({digest} != {entry['sha256']})")
    for path in sorted(output.rglob("*")):
        if path.is_file():
            relative = path.relative_to(output).as_posix()
            if relative != "manifest.json" and relative not in listed:
                problems.append(f"unlisted file: {relative}")
    return problems


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument(
        "--output",
        type=Path,
        default=Path("qa17-seed"),
        help="output directory (default: ./qa17-seed)",
    )
    parser.add_argument(
        "--force",
        action="store_true",
        help="replace the output directory if it exists and is not empty",
    )
    parser.add_argument(
        "--library-count",
        type=int,
        default=0,
        help=(
            "also generate this many tiny large-library dummy files "
            f"(0-{MAX_LIBRARY_COUNT}, default 0; items 41/69 preparation)"
        ),
    )
    parser.add_argument(
        "--verify-only",
        action="store_true",
        help="only verify an existing bundle against its manifest.json",
    )
    args = parser.parse_args(argv)

    if not args.verify_only:
        try:
            manifest = generate(args.output, args.force, args.library_count)
        except ValueError as error:
            parser.error(str(error))
        print(
            f"generated {manifest['file_count']} files "
            f"({manifest['total_size']} bytes) in {args.output}"
        )
    problems = verify(args.output)
    if problems:
        for problem in problems:
            print(f"VERIFY FAIL: {problem}", file=sys.stderr)
        return 1
    print(f"verify OK: all manifest hashes match in {args.output}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
