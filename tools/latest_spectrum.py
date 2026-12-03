"""Stampa l'ultima release di Spectrum della linea dichiarata in gradle.properties (spectrum_version_range).

Uso: python3 -I tools/latest_spectrum.py
Spectrum 1.13 è solo su Modrinth (il maven di DaFuqs si ferma a 1.12.5, vedi build.gradle), quindi chiede a
https://api.modrinth.com/v2 le release NeoForge 1.21.1 e prende la più alta fra quelle che iniziano come il minimo del range
(range [1.13.0-1.21.1-neo,1.14) -> linea "1.13."). Solo libreria standard; usato da .github/workflows/bounds.yml, che la
passa a Gradle con -Pspectrum_version=. Esce con codice 1 se non trova nessuna versione o la rete non risponde.
"""
import json
import os
import re
import sys
import urllib.parse
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
API = "https://api.modrinth.com/v2/project/spectrum/version"


def line(version_range):
    """Prefisso della linea dal minimo del range: '[1.13.0-1.21.1-neo,1.14)' -> '1.13.'."""
    m = re.match(r"\s*[\[(]\s*(\d+)\.(\d+)\.", version_range)
    if not m:
        sys.exit(f"ERRORE spectrum_version_range non riconosciuto: {version_range!r}")
    return f"{m.group(1)}.{m.group(2)}."


def key(number):
    return tuple(int(x) for x in re.findall(r"\d+", number.split("-")[0]))


def pick(versions, version_range):
    """Numero di versione più alto fra le release della linea del range (build NeoForge 1.21.1)."""
    prefix = line(version_range)
    found = [x["version_number"] for x in versions
             if x.get("version_type") == "release" and x["version_number"].startswith(prefix)
             and x["version_number"].endswith("-1.21.1-neo")]
    if not found:
        sys.exit(f"ERRORE nessuna release di Spectrum nella linea {prefix}x trovata")
    return max(found, key=key)


def main():
    props = {}
    with open(os.path.join(ROOT, "gradle.properties"), encoding="utf-8") as f:
        for raw in f:
            if "=" in raw and not raw.lstrip().startswith("#"):
                k, _, val = raw.partition("=")
                props[k.strip()] = val.strip()
    query = urllib.parse.urlencode({"loaders": '["neoforge"]', "game_versions": '["1.21.1"]'})
    req = urllib.request.Request(f"{API}?{query}", headers={"User-Agent": "github.com/Cromocon/spectral-ascension (bounds check)"})
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            versions = json.load(r)
    except OSError as e:
        sys.exit(f"ERRORE Modrinth non risponde: {e}")
    print(pick(versions, props["spectrum_version_range"]))


if __name__ == "__main__":
    main()
