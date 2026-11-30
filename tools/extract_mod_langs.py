#!/usr/bin/env python3
"""Inspect Minecraft mod JAR language files without launching Minecraft.

Scans ../libs/*.jar, lists assets/<namespace>/lang/*.json files, and writes
readable copies plus a missing-Korean-keys report under build/lang-scan/.
Does not modify or overwrite files under src/main/resources/assets.
"""
from __future__ import annotations

import csv
import json
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LIBS = ROOT / "libs"
OUT = ROOT / "build" / "lang-scan"

def load_json(raw: bytes, jar_name: str, member: str) -> dict:
    try:
        value = json.loads(raw.decode("utf-8-sig"))
    except (UnicodeDecodeError, json.JSONDecodeError) as exc:
        raise ValueError(f"{jar_name}!/{member}: invalid UTF-8 JSON: {exc}") from exc
    if not isinstance(value, dict):
        raise ValueError(f"{jar_name}!/{member}: expected a JSON object")
    return value

def main() -> int:
    OUT.mkdir(parents=True, exist_ok=True)
    jars = sorted(LIBS.glob("*.jar"))
    if not jars:
        print(f"No JAR files found in {LIBS}")
        return 1

    summary = []
    missing_rows = []
    for jar_path in jars:
        try:
            with zipfile.ZipFile(jar_path) as jar:
                names = set(jar.namelist())
                lang_files = sorted(
                    n for n in names
                    if n.startswith("assets/") and "/lang/" in n and n.endswith(".json")
                )
                if not lang_files:
                    summary.append({"jar": jar_path.name, "status": "no assets/*/lang/*.json found"})
                    print(f"[NO LANG] {jar_path.name}")
                    continue
                namespaces = sorted({n.split("/")[1] for n in lang_files})
                print(f"[OK] {jar_path.name}: namespaces={', '.join(namespaces)}; lang files={len(lang_files)}")
                by_namespace = {}
                for member in lang_files:
                    parts = member.split("/")
                    namespace = parts[1]
                    locale = parts[-1][:-5]
                    by_namespace.setdefault(namespace, {})[locale] = load_json(jar.read(member), jar_path.name, member)
                    dest = OUT / jar_path.stem / member
                    dest.parent.mkdir(parents=True, exist_ok=True)
                    dest.write_bytes(jar.read(member))
                for namespace, locales in by_namespace.items():
                    en = locales.get("en_us", {})
                    ko = locales.get("ko_kr", {})
                    missing = sorted(k for k in en if k not in ko)
                    summary.append({
                        "jar": jar_path.name,
                        "namespace": namespace,
                        "locales": sorted(locales),
                        "english_keys": len(en),
                        "korean_keys": len(ko),
                        "missing_korean_keys": len(missing),
                    })
                    for key in missing:
                        missing_rows.append({
                            "jar": jar_path.name,
                            "namespace": namespace,
                            "key": key,
                            "english": en[key],
                            "existing_korean": ko.get(key, ""),
                        })
        except (zipfile.BadZipFile, OSError, ValueError) as exc:
            summary.append({"jar": jar_path.name, "status": f"ERROR: {exc}"})
            print(f"[ERROR] {jar_path.name}: {exc}")

    (OUT / "summary.json").write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")
    with (OUT / "missing_ko_kr.csv").open("w", newline="", encoding="utf-8-sig") as handle:
        writer = csv.DictWriter(handle, fieldnames=["jar", "namespace", "key", "english", "existing_korean"])
        writer.writeheader()
        writer.writerows(missing_rows)
    print()
    print(f"Report: {OUT / 'summary.json'}")
    print(f"Missing Korean keys: {OUT / 'missing_ko_kr.csv'} ({len(missing_rows)} rows)")
    print("Extracted language JSON files are under build/lang-scan/<jar-name>/assets/<namespace>/lang/.")
    print("Use the report to prepare translations in src/main/resources/assets/<namespace>/lang/ko_kr.json.")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
