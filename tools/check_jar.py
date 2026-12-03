"""Controlla il contenuto del jar di rilascio (build/libs/*.jar) dopo la build.

Uso: python3 -I tools/check_jar.py [percorso del jar]
Senza argomento prende build/libs/spectral_ascension-<mod_version>.jar (mod_version da gradle.properties); se manca,
l'unico jar di build/libs (senza -sources/-javadoc). Solo libreria standard.
Esce con codice 1 se il jar:
  - contiene classi di sviluppo (src/dev: .../dev/) o dei GameTest (.../gametest/): non devono mai entrare nel rilascio;
  - ha ancora segnaposto `${...}` in META-INF/neoforge.mods.toml (le proprietà non sono state sostituite);
  - non ha META-INF/COPYING, META-INF/COPYING.LESSER o la config dei mixin (spectral_ascension.mixins.json);
  - supera il tetto di dimensione (oggi ~2,1 MB, tetto 3 MB: un salto grande è quasi sempre un file entrato per sbaglio).
"""
import glob
import os
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MAX_BYTES = 3 * 1024 * 1024
REQUIRED = ("META-INF/COPYING", "META-INF/COPYING.LESSER", "META-INF/neoforge.mods.toml", "spectral_ascension.mixins.json")
FORBIDDEN_DIRS = ("cromocon/spectralascension/dev/", "cromocon/spectralascension/gametest/")


def check(jar):
    """Elenco degli errori del jar (vuoto se è a posto)."""
    errors = []
    size = os.path.getsize(jar)
    if size > MAX_BYTES:
        errors.append(f"jar di {size / 1048576:.2f} MB, oltre il tetto di {MAX_BYTES / 1048576:.0f} MB")
    with zipfile.ZipFile(jar) as z:
        names = z.namelist()
        for n in names:
            if n.endswith(".class") and n.startswith(FORBIDDEN_DIRS):
                errors.append(f"classe che non deve stare nel rilascio: {n}")
        for n in REQUIRED:
            if n not in names:
                errors.append(f"manca {n}")
        if "META-INF/neoforge.mods.toml" in names:
            toml = z.read("META-INF/neoforge.mods.toml").decode("utf-8", "replace")
            if "${" in toml:
                righe = [r.strip() for r in toml.splitlines() if "${" in r]
                errors.append(f"neoforge.mods.toml con segnaposto non sostituiti: {righe[0]}")
    return errors


def mod_version():
    """mod_version di gradle.properties, o None se il file o la riga mancano."""
    try:
        with open(os.path.join(ROOT, "gradle.properties"), encoding="utf-8") as f:
            for riga in f:
                if riga.startswith("mod_version="):
                    return riga.split("=", 1)[1].strip()
    except OSError:
        pass
    return None


def default_jar():
    """Il jar della mod_version corrente (spectral_ascension-<mod_version>.jar). In locale build/libs accumula i jar
    delle versioni precedenti fino a ./gradlew clean: solo se quel file manca vale la regola "esattamente un jar"."""
    libs = os.path.join(ROOT, "build", "libs")
    version = mod_version()
    if version:
        jar = os.path.join(libs, f"spectral_ascension-{version}.jar")
        if os.path.isfile(jar):
            return jar
    jars = [j for j in glob.glob(os.path.join(libs, "*.jar")) if not j.endswith(("-sources.jar", "-javadoc.jar"))]
    if len(jars) != 1:
        sys.exit(f"build/libs: manca spectral_ascension-{version}.jar e non c'è un jar solo ({len(jars)}): "
                 "lancia ./gradlew build o passa il percorso")
    return jars[0]


def main():
    jar = sys.argv[1] if len(sys.argv) > 1 else default_jar()
    errors = check(jar)
    for e in errors:
        print(f"ERRORE: {e}")
    print(f"{os.path.basename(jar)}: {'OK' if not errors else str(len(errors)) + ' errori'}")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
