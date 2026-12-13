"""Bangun font yang dibundel di :designsystem.

Pemakaian (dari root repo):  python tools/fonts/build_fonts.py
Masukan  : tools/fonts/source/Inter-VF.ttf (google/fonts ofl/inter, sumbu opsz+wght), MaterialSymbolsRounded-VF.ttf
           (unduhan, tidak di-commit). Tanpa MaterialSymbolsRounded-VF.ttf hanya Inter yang dibangun.
Keluaran :
  android/designsystem/src/main/res/font/inter_{regular,semibold,bold,extrabold}.ttf
  android/designsystem/src/main/res/font/material_symbols_rounded.ttf  (subset ligatur yang dipakai)
  android/designsystem/src/main/kotlin/id/sigapri/designsystem/icon/generated/SigapIconSubset.kt
  android/designsystem/src/main/assets/licenses/  (OFL & Apache 2.0)

Inter diinstansiasi ke 4 berat statis (400/600/700/800 sesuai tokens/typography.css) karena font statis dirender
konsisten di Robolectric. Ukuran optik dipatok: 14 (teks) untuk 400, 20 untuk 600/700/800 (judul 15–24 sp). Material Symbols Rounded tetap variabel (FILL, wght, opsz)
dengan GRAD dipatok 0, lalu di-subset ke ligatur yang dipakai design + tools/fonts/extra-icons.txt.
"""
from __future__ import annotations

import pathlib
import re
import shutil

from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

ROOT = pathlib.Path(__file__).resolve().parents[2]
SRC = ROOT / "tools" / "fonts" / "source"
DS = ROOT / "android" / "designsystem" / "src" / "main"
RES_FONT = DS / "res" / "font"
LICENSES = DS / "assets" / "licenses"
KT_OUT = DS / "kotlin" / "id" / "sigapri" / "designsystem" / "icon" / "generated" / "SigapIconSubset.kt"

WEIGHTS = {400: "regular", 600: "semibold", 700: "bold", 800: "extrabold"}


OPSZ = {400: 14, 600: 20, 700: 20, 800: 20}


def build_inter() -> None:
    for wght, name in WEIGHTS.items():
        font = TTFont(SRC / "Inter-VF.ttf")
        static = instancer.instantiateVariableFont(font, {"wght": wght, "opsz": OPSZ[wght]}, updateFontNames=False)
        # Latin + Latin Extended-A + tanda baca umum, panah, ±, ×, −, €: cukup untuk copy Bahasa Indonesia.
        opts = subset.Options()
        opts.layout_features = ["*"]
        opts.name_IDs = ["*"]
        sub = subset.Subsetter(opts)
        sub.populate(unicodes=[*range(0x20, 0x17F + 1), *range(0x2000, 0x206F + 1), 0x20AC, *range(0x2190, 0x2193 + 1), 0x2212, 0x2248, 0x2264, 0x2265])
        sub.subset(static)
        out = RES_FONT / f"inter_{name}.ttf"
        static.save(out)
        print(f"  {out.name}: {out.stat().st_size // 1024} KB")


def ligature_map(font: TTFont) -> dict[str, str]:
    """Nama ligatur (mis. 'flood') → nama glyph hasil, dari tabel GSUB."""
    rev = {g: chr(u) for u, g in font.getBestCmap().items()}
    out: dict[str, str] = {}
    for lookup in font["GSUB"].table.LookupList.Lookup:
        for st in lookup.SubTable:
            if lookup.LookupType == 7:
                st = st.ExtSubTable
            if getattr(st, "LookupType", lookup.LookupType) != 4 or not hasattr(st, "ligatures"):
                continue
            for first, ligs in st.ligatures.items():
                for lig in ligs:
                    comps = [first, *lig.Component]
                    if all(c in rev for c in comps):
                        out.setdefault("".join(rev[c] for c in comps), lig.LigGlyph)
    return out


def used_icon_names(known: set[str]) -> set[str]:
    """Nama ikon yang muncul sebagai literal string di design/ (jsx/js) + extra-icons.txt."""
    names: set[str] = set()
    literal = re.compile(r"""['"]([a-z][a-z0-9_]{1,40})['"]""")
    for p in (ROOT / "design").rglob("*"):
        if p.suffix in {".jsx", ".js"} and p.name != "_ds_bundle.js":
            for m in literal.finditer(p.read_text(encoding="utf-8")):
                if m.group(1) in known:
                    names.add(m.group(1))
    extra = ROOT / "tools" / "fonts" / "extra-icons.txt"
    for line in extra.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line and not line.startswith("#"):
            if line not in known:
                raise SystemExit(f"extra-icons.txt: '{line}' bukan ligatur Material Symbols")
            names.add(line)
    return names


def build_symbols() -> list[str]:
    font = TTFont(SRC / "MaterialSymbolsRounded-VF.ttf")
    ligs = ligature_map(font)
    names = sorted(used_icon_names(set(ligs)))
    pinned = instancer.instantiateVariableFont(font, {"GRAD": 0}, updateFontNames=False)
    # Simpan lalu muat ulang: tabel gvar hasil instansiasi dimuat malas dan bisa tidak lengkap untuk subsetter.
    tmp = SRC / "_symbols_grad0.ttf"
    pinned.save(tmp)
    font = TTFont(tmp)

    options = subset.Options()
    options.layout_features = ["*"]
    options.layout_closure = False
    options.notdef_outline = True
    options.name_IDs = ["*"]
    options.drop_tables = []
    sub = subset.Subsetter(options)
    letters = [ord(c) for c in "abcdefghijklmnopqrstuvwxyz0123456789_ "]
    sub.populate(unicodes=letters, glyphs=[ligs[n] for n in names])
    sub.subset(font)

    out = RES_FONT / "material_symbols_rounded.ttf"
    font.save(out)
    print(f"  {out.name}: {out.stat().st_size // 1024} KB, {len(names)} ikon")

    # Verifikasi: setiap nama masih membentuk ligatur di font hasil.
    remaining = ligature_map(TTFont(out))
    missing = [n for n in names if n not in remaining]
    if missing:
        raise SystemExit(f"ligatur hilang setelah subset: {missing}")
    return names


def write_kotlin(names: list[str]) -> None:
    KT_OUT.parent.mkdir(parents=True, exist_ok=True)
    body = ",\n".join(f'    "{n}"' for n in names)
    KT_OUT.write_text(
        "// DIHASILKAN oleh tools/fonts/build_fonts.py — jangan diedit manual.\n"
        "package id.sigapri.designsystem.icon.generated\n\n"
        "/** Nama ligatur yang tersedia di res/font/material_symbols_rounded.ttf (subset). */\n"
        f"internal val SigapIconSubset: Set<String> = setOf(\n{body},\n)\n",
        encoding="utf-8",
    )


def main() -> None:
    RES_FONT.mkdir(parents=True, exist_ok=True)
    LICENSES.mkdir(parents=True, exist_ok=True)
    print("Inter:")
    build_inter()
    shutil.copy(SRC / "OFL-Inter.txt", LICENSES / "OFL-Inter.txt")
    if (SRC / "MaterialSymbolsRounded-VF.ttf").exists():
        print("Material Symbols Rounded:")
        names = build_symbols()
        write_kotlin(names)
        shutil.copy(SRC / "LICENSE-MaterialSymbols.txt", LICENSES / "LICENSE-MaterialSymbols.txt")
    else:
        print("Material Symbols Rounded: sumber tidak ada, subset yang sudah di-commit dipakai apa adanya.")
    print("OK")


if __name__ == "__main__":
    main()
