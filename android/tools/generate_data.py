#!/usr/bin/env python3
"""Gera DebloatData.kt a partir de ../../src/data/debloatDb.ts (fonte única)."""
import re, sys
from pathlib import Path
root = Path(__file__).resolve().parents[2]
ts = (root / "src/data/debloatDb.ts").read_text(encoding="utf-8")
out = root / "android/app/src/main/java/br/com/robyy2k/droidboost/DebloatData.kt"

def block(name):
    m = re.search(rf"export const {name}[^=]*= (.*?);\n", ts, re.S)
    assert m, name
    return m.group(1)

def strings(s):
    return re.findall(r"'([^']+)'", s)

def kstr(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'

def kset(name, items):
    body = ",\n        ".join(kstr(i) for i in items)
    return f"    val {name}: Set<String> = setOf(\n        {body}\n    )\n"

def kmap(name, pairs):
    body = ",\n        ".join(f"{kstr(k)} to {kstr(v)}" for k, v in pairs)
    return f"    val {name}: Map<String, String> = mapOf(\n        {body}\n    )\n"

def kbrandmap(name, src):
    parts = []
    for brand, lst in re.findall(r"(\w+): \[([^\]]*)\]", src):
        items = ", ".join(kstr(i) for i in strings(lst))
        parts.append(f"{kstr(brand)} to listOf({items})")
    body = ",\n        ".join(parts)
    return f"    val {name}: Map<String, List<String>> = mapOf(\n        {body}\n    )\n"

entries = []
# Entradas com campos opcionais de risco (riskLevel/riskNote/riskNoteEn).
for m in re.finditer(
    r"\{\s*pkg: '([^']+)',\s*name: '([^']*)',\s*brand: '([^']+)',\s*"
    r"category: '([^']+)',\s*tier: '([^']+)',\s*description: '([^']*)'"
    r"(?:,\s*riskLevel: '([^']*)')?(?:,\s*riskNote: '([^']*)')?"
    r"(?:,\s*riskNoteEn: '([^']*)')?,?\s*\}", ts):
    entries.append(tuple(g or "" for g in m.groups()))
assert len(entries) >= 70, len(entries)
entry_lines = ",\n        ".join(
    "Entry(%s)" % ", ".join(kstr(x) for x in e) for e in entries)

candidates = re.findall(r"'([^']+)': '([^']*)'", block("BACKGROUND_RESTRICT_CANDIDATES"))
battery_extra = re.findall(r"'([^']+)': '([^']*)'", block("BATTERY_EXTRA_BG_CANDIDATES"))

kotlin = f'''package br.com.robyy2k.droidboost

// GERADO AUTOMATICAMENTE por android/tools/generate_data.py a partir de
// src/data/debloatDb.ts — não edite na mão; rode o script para atualizar.

object DebloatData {{
    data class Entry(
        val pkg: String,
        val name: String,
        val brand: String,
        val category: String,
        val tier: String,
        val description: String,
        val riskLevel: String = "",
        val riskNote: String = "",
        val riskNoteEn: String = ""
    )

{kset("VITAL_PACKAGES", strings(block("VITAL_PACKAGES")))}
{kset("BACKGROUND_PROTECTED_PACKAGES", strings(block("BACKGROUND_PROTECTED_PACKAGES")))}
{kmap("BACKGROUND_RESTRICT_CANDIDATES", candidates)}
{kset("GAME_MEDIA_PACKAGES", strings(block("GAME_MEDIA_PACKAGES")))}
{kmap("BATTERY_EXTRA_BG_CANDIDATES", battery_extra)}
    val DEBLOAT_DATABASE: List<Entry> = listOf(
        {entry_lines}
    )

{kbrandmap("CAMERA_PACKAGES", block("CAMERA_PACKAGES"))}
{kbrandmap("CORE_APPS_TO_COMPILE", block("CORE_APPS_TO_COMPILE"))}
    val COMMON_USER_APPS_TO_COMPILE: List<String> = listOf(
        {", ".join(kstr(i) for i in strings(block("COMMON_USER_APPS_TO_COMPILE")))}
    )

    fun detectBrand(manufacturer: String, brand: String): Pair<String, String> {{
        val m = "$manufacturer $brand".lowercase()
        return when {{
            m.contains("samsung") -> "samsung" to "Samsung (One UI)"
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ->
                "xiaomi" to "Xiaomi / Redmi / POCO"
            m.contains("motorola") || m.contains("moto") -> "motorola" to "Motorola"
            m.contains("realme") || m.contains("oppo") || m.contains("oneplus") ->
                "oppo_realme" to "Realme / OPPO / OnePlus"
            m.contains("google") || m.contains("pixel") -> "google" to "Google Pixel"
            else -> "generic" to manufacturer.ifEmpty {{ "Android" }}
        }}
    }}
}}
'''
out.parent.mkdir(parents=True, exist_ok=True)
out.write_text(kotlin, encoding="utf-8")
print(f"OK: {len(entries)} entradas de debloat -> {out}")
