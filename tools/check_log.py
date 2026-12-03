"""Legge il log del server di test e riporta ciò che riguarda la mod.

Uso: python3 -I tools/check_log.py [--expected N | --no-count] [run/gametest/logs/latest.log]
Esce con codice 1 se trova errori, test falliti o se il numero di test eseguiti non è quello atteso.

Il numero atteso della run di default (quella della CI) sta in tools/gametest_count.txt: quando si aggiunge o si toglie
un GameTest, va aggiornato nello stesso commit (così un test che sparisce in silenzio fa fallire il controllo, invece di
restare sopra una soglia). I profili -Papothic, -Patm, -Pultimine (job `compat` della CI) e -Pmeasure eseguono altri test:
con quelli si passa --expected N (per i primi tre il numero sta in tools/gametest_count_<profilo>.txt) oppure --no-count (basta che la riga "All N required tests passed" ci sia).
"""
import argparse
import os
import re
import sys

parser = argparse.ArgumentParser(description="Controlla il log del server di GameTest.")
parser.add_argument("log", nargs="?", default="run/gametest/logs/latest.log")
group = parser.add_mutually_exclusive_group()
group.add_argument("--expected", type=int, metavar="N", help="numero esatto di test attesi, al posto di tools/gametest_count.txt")
group.add_argument("--no-count", action="store_true", help="non confronta il numero di test (profili locali)")
args = parser.parse_args()
path = args.log
text = open(path, encoding="utf-8", errors="replace").read()
lines = text.splitlines()

ours = re.compile(r"spectral_ascension|cromocon\.spectralascension|unlock_overenchanting_with_enchanter|overchanting", re.I)
problem = re.compile(r"\b(ERROR|FATAL)\b|Exception|Failed to (load|parse)|Couldn't (load|parse)|Unknown|Invalid", re.I)

sections = {
    "Errori che citano la mod": [l for l in lines if ours.search(l) and problem.search(l)],
    "Avvisi [SANITY] di Spectrum sulla mod": [l for l in lines if "[SANITY" in l and ours.search(l)],
    "Esito GameTest": [l for l in lines if re.search(r"GameTest|tests? (passed|failed)|required tests", l)
                       and re.search(r"pass|fail|run|All", l, re.I)],
    "Errori generici (prime 25 righe)": [l for l in lines if re.search(r"\]: ?.*\b(ERROR|FATAL)\b|/ERROR\]|/FATAL\]", l)][:25],
}
bad = bool(sections["Errori che citano la mod"]) or any(re.search(r"fail", l, re.I) and not re.search(r"0 failed|passed", l, re.I)
                                                       for l in sections["Esito GameTest"])

# Conteggio: "All N required tests passed" deve esserci sempre; N deve essere quello atteso, salvo --no-count.
# Atteso: --expected N, altrimenti tools/gametest_count.txt (run di default, quella della CI).
source = "--expected"
expected = args.expected
if expected is None and not args.no_count:
    count_file = os.path.join(os.path.dirname(os.path.abspath(__file__)), "gametest_count.txt")
    source = "tools/gametest_count.txt"
    try:
        with open(count_file, encoding="utf-8") as f:
            expected = int(f.read().strip())
    except (OSError, ValueError):
        print(f"ERRORE conteggio GameTest: {count_file} manca o non contiene un numero intero")
        sys.exit(1)
ran = re.findall(r"All (\d+) required tests passed", text)
actual = int(ran[-1]) if ran else None
count_error = None
if actual is None:
    count_error = "riga 'All N required tests passed' non trovata nel log"
elif args.no_count:
    print(f"== Conteggio GameTest: {actual} (non confrontato, --no-count)")
elif actual != expected:
    count_error = (f"test eseguiti: {actual}, attesi: {expected} ({source}). Con un profilo locale (-Papothic, -Patm, "
                   "-Pultimine, -Pmeasure) usa --expected N o --no-count; se hai aggiunto o tolto un GameTest di proposito, "
                   "aggiorna tools/gametest_count.txt; altrimenti dei test sono spariti")
else:
    print(f"== Conteggio GameTest: {actual} come atteso ({source})")
if count_error:
    bad = True

for title, found in sections.items():
    print(f"== {title}: {len(found)}")
    for l in found[:40]:
        print("   ", l[:300])

if count_error:
    print("ERRORE conteggio GameTest: " + count_error)
sys.exit(1 if bad else 0)
