"""Trova i jar di Spectrum e Allthemodium usati da gen_data.py e validate.py.

Ordine di ricerca:
  1. variabili d'ambiente SA_SPECTRUM_JAR e SA_ATM_JAR (percorso completo del jar);
  2. variabile SA_MODS_DIR: cartella mods di un'istanza (es. quella di CurseForge), dove cerca
     spectrum-*.jar e allthemodium-*.jar;
  3. cache di Gradle (~/.gradle/caches/modules-2/files-2.1, o $GRADLE_USER_HOME): Gradle scarica già
     questi jar per compilare la mod, basta aver lanciato almeno una volta ./gradlew build. Per Spectrum prende la
     versione scritta in gradle.properties (spectrum_version), così ogni branch usa il suo jar.
Se non trova nulla, esce con un errore che spiega cosa impostare.

Uso: from sa_paths import spectrum_jar, atm_jar   (dopo sys.path.insert della cartella tools)
"""
import glob
import os
import sys


def _gradle_cache():
    home = os.environ.get("GRADLE_USER_HOME") or os.path.join(os.path.expanduser("~"), ".gradle")
    return os.path.join(home, "caches", "modules-2", "files-2.1")


def _find(env_jar, mods_prefix, gradle_pattern, nome):
    p = os.environ.get(env_jar)
    if p:
        if not os.path.isfile(p):
            sys.exit(f"{env_jar}={p} non è un file")
        return p
    mods = os.environ.get("SA_MODS_DIR")
    if mods:
        trovati = sorted(glob.glob(os.path.join(mods, mods_prefix + "*.jar")))
        if not trovati:
            sys.exit(f"SA_MODS_DIR={mods}: nessun {mods_prefix}*.jar")
        return trovati[-1]
    trovati = sorted(glob.glob(os.path.join(_gradle_cache(), gradle_pattern)))
    if trovati:
        return trovati[-1]
    sys.exit(f"jar di {nome} non trovato.\n"
             f"  - lancia una volta './gradlew build' (Gradle lo scarica nella sua cache), oppure\n"
             f"  - imposta {env_jar}=/percorso/del/jar, oppure\n"
             f"  - imposta SA_MODS_DIR=/percorso/della/cartella/mods della tua istanza (es. CurseForge).")


def _gradle_property(name):
    path = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "gradle.properties")
    with open(path, encoding="utf-8") as f:
        for line in f:
            key, sep, value = line.partition("=")
            if sep and key.strip() == name:
                return value.strip()
    sys.exit(f"{name} non trovato in {path}")


def spectrum_jar():
    v = _gradle_property("spectrum_version")
    return _find("SA_SPECTRUM_JAR", "spectrum-",
                 f"maven.modrinth/spectrum/{glob.escape(v)}/*/spectrum-{glob.escape(v)}.jar", f"Spectrum {v}")


def spectrum_jars():
    """Il jar di Spectrum di gradle.properties e gli altri della stessa linea (1.13.x) già nella cache di Gradle."""
    main = spectrum_jar()
    line = ".".join(_gradle_property("spectrum_version").split(".")[:2])
    others = glob.glob(os.path.join(_gradle_cache(), f"maven.modrinth/spectrum/{line}.*/*/spectrum-{line}.*.jar"))
    return sorted({main, *others})


def decorations_jar():
    v = _gradle_property("spectral_decorations_version")
    return _find("SA_DECORATIONS_JAR", "SpectralDecorations-",
                 f"maven.modrinth/spectral-decorations/{glob.escape(v)}/*/spectral-decorations-{glob.escape(v)}.jar",
                 f"Spectral Decorations {v}")


def atm_jar():
    return _find("SA_ATM_JAR", "allthemodium-",
                 "curse.maven/allthemodium-*/*/*/allthemodium-*.jar", "Allthemodium")
