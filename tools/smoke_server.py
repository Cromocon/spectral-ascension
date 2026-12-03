"""Smoke test sul server dedicato: avvia `./gradlew runServer`, aspetta "Done (", manda `stop` e controlla il log.

Uso (dalla radice del repo): python3 -I tools/smoke_server.py [--start-timeout SECONDI] [--stop-timeout SECONDI]
Solo libreria standard. La cartella della run è run/server (build.gradle, run `server`): lo script ne cancella il
mondo, così parte sempre da zero. La EULA non serve e lo script non la scrive: nelle run di sviluppo NeoForge la
considera accettata (Eula: SharedConstants.IS_RUNNING_IN_IDE = !FMLLoader.isProduction()).
Serve a prendere il nostro codice comune che carica classi client:
sul server dedicato il gioco non crasha sempre, scrive soltanto una riga `RuntimeDistCleaner` (una sola riga, senza stack).
Esce con codice 1 se:
  - il server non scrive "Done (" entro il timeout di avvio (default 900 s: dentro c'è anche la compilazione a freddo);
  - il server crasha o il caricamento delle mod fallisce ("Crash report saved", "Mod loading has failed", ...);
  - la mod spectral_ascension non risulta caricata (manca dall'elenco delle mod del log);
  - compare QUALSIASI riga `RuntimeDistCleaner` / "invalid dist" (l'errore riporta la classe citata): un avvio normale
    della mod non ne scrive nessuna (quella nota di Spectrum compare solo nei GameTest);
  - dopo `stop` il server non si chiude entro il timeout di chiusura (default 120 s) o esce con un codice diverso da 0.
"""
import argparse
import os
import re
import shutil
import subprocess
import sys
import threading
import time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RUN_DIR = os.path.join(ROOT, "run", "server")

DONE = re.compile(r"\]: Done \(")
MOD_LISTED = re.compile(r"\(spectral_ascension\)")
CRASH = re.compile(r"Crash report saved|Encountered an unexpected exception|Exception in server tick loop"
                   r"|Failed to start the minecraft server|Mod loading has failed|Missing or unsupported mandatory dependencies")
DIST = re.compile(r"RuntimeDistCleaner|invalid dist")
DIST_CLASS = re.compile(r"Attempted to load class (\S+)")


def analyze(lines):
    """Elenco degli errori trovati nel log del server (vuoto se è a posto)."""
    errors = []
    text = "\n".join(lines)
    if not DONE.search(text):
        errors.append("il server non ha scritto la riga \"Done (\": non è arrivato alla fine dell'avvio")
    if not MOD_LISTED.search(text):
        errors.append("la mod spectral_ascension non risulta caricata: manca dall'elenco delle mod nel log")
    for line in lines:
        if CRASH.search(line):
            errors.append("crash o caricamento fallito: " + line.strip()[:200])
    for line in lines:
        if DIST.search(line):
            m = DIST_CLASS.search(line)
            errors.append("classe client caricata sul server dedicato" + (f" ({m.group(1)})" if m else "")
                          + ": " + line.strip()[:200])
    return errors


def main():
    parser = argparse.ArgumentParser(description="Smoke test sul server dedicato.")
    parser.add_argument("--start-timeout", type=int, default=900, metavar="S", help="secondi per arrivare a \"Done (\"")
    parser.add_argument("--stop-timeout", type=int, default=120, metavar="S", help="secondi per la chiusura dopo `stop`")
    args = parser.parse_args()

    shutil.rmtree(os.path.join(RUN_DIR, "world"), ignore_errors=True)
    os.makedirs(RUN_DIR, exist_ok=True)

    proc = subprocess.Popen([os.path.join(ROOT, "gradlew"), "runServer", "--console=plain"], cwd=ROOT,
                            stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                            text=True, errors="replace", start_new_session=True)
    lines = []
    done = threading.Event()

    def read():
        for raw in proc.stdout:
            line = raw.rstrip("\n")
            lines.append(line)
            print(line, flush=True)
            if DONE.search(line):
                done.set()
        done.set()  # il processo è finito (o è morto): non si aspetta oltre

    reader = threading.Thread(target=read, daemon=True)
    reader.start()

    failures = []
    try:
        deadline = time.monotonic() + args.start_timeout
        while not done.wait(1.0):
            if time.monotonic() > deadline:
                failures.append(f"timeout: il server non è partito entro {args.start_timeout} s")
                break
        started = any(DONE.search(l) for l in lines)
        if started:
            try:
                proc.stdin.write("stop\n")
                proc.stdin.flush()
            except OSError:
                failures.append("impossibile mandare `stop` al server (stdin chiuso)")
        try:
            code = proc.wait(timeout=args.stop_timeout if started else 30)
            if code != 0:
                failures.append(f"il server è uscito con codice {code}")
        except subprocess.TimeoutExpired:
            failures.append("il server non si è chiuso dopo `stop` (o è morto durante l'avvio): terminato a forza")
        reader.join(10)
    finally:
        # Ctrl-C o eccezione inattesa: il gruppo di processi di Gradle (e il suo Java) non deve restare vivo.
        if proc.poll() is None:
            try:
                os.killpg(proc.pid, 9)
            except OSError:
                proc.kill()
            proc.wait()

    failures += analyze(lines)
    if failures:
        print("\n== SMOKE TEST SERVER FALLITO", file=sys.stderr)
        for f in failures:
            print("ERRORE " + f, file=sys.stderr)
        sys.exit(1)
    print("\n== Smoke test server riuscito: avvio, stop e nessuna classe client dal nostro codice")


if __name__ == "__main__":
    main()
