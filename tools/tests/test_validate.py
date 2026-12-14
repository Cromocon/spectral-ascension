"""Il validatore si mette alla prova: validate.py deve segnalare dati rotti (exit 1) e accettare quelli giusti (exit 0).

Ogni test lavora su una COPIA di src/, tools/ e gradle.properties in una cartella temporanea (validate.py calcola la
radice dal proprio percorso, quindi la copia si valida da sola e il repo non viene toccato), vi introduce un guasto e
lancia la copia di validate.py. Servono i jar di Spectrum e Allthemodium come per validate.py (cache di Gradle dopo una
build, o SA_*): se non ci sono i test vengono saltati, non falliscono.

Uso: python3 -I -m unittest discover -s tools/tests
"""
import os
import shutil
import subprocess
import sys
import tempfile
import unittest

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RICETTA_ITEM = "src/main/resources/data/spectral_ascension/recipe/crafting_table/compacting/stratine_gem_block.json"
RICETTA_TAG = "src/main/resources/data/spectral_ascension/recipe/fusion_shrine/t6/trichromatic_bow.json"


def copia_repo(dest):
    """Copia solo ciò che validate.py legge, senza build, run, .git e cache."""
    for d in ("src", "tools"):
        shutil.copytree(os.path.join(REPO, d), os.path.join(dest, d),
                        ignore=shutil.ignore_patterns("__pycache__", "tests"))
    shutil.copy(os.path.join(REPO, "gradle.properties"), dest)


class ValidatorTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.mkdtemp(prefix="sa-validate-")
        self.addCleanup(shutil.rmtree, self.tmp, ignore_errors=True)
        copia_repo(self.tmp)

    def valida(self):
        env = {k: v for k, v in os.environ.items() if k != "PYTHONPATH"}
        r = subprocess.run([sys.executable, "-I", os.path.join(self.tmp, "tools", "validate.py")],
                           capture_output=True, text=True, env=env, cwd=self.tmp, timeout=300)
        out = r.stdout + r.stderr
        if r.returncode != 0 and ("non trovato" in out or "SA_SPECTRUM_JAR" in out) and "ERRORE" not in out.upper():
            # In CI i jar ci sono sempre (la build li ha appena scaricati): SA_REQUIRE_JARS=1 trasforma lo skip in errore,
            # così un cambio della cache di Gradle non fa passare i test senza eseguirli.
            if os.environ.get("SA_REQUIRE_JARS") == "1":
                self.fail("jar di Spectrum/Allthemodium non trovati e SA_REQUIRE_JARS=1: " + out.strip().splitlines()[-1])
            self.skipTest("jar di Spectrum/Allthemodium non trovati: " + out.strip().splitlines()[-1])
        return r.returncode, out

    def modifica(self, rel, fn):
        p = os.path.join(self.tmp, rel)
        with open(p, encoding="utf-8") as f:
            testo = f.read()
        nuovo = fn(testo)
        self.assertNotEqual(testo, nuovo, "la modifica non ha cambiato niente: il caso rotto non è rotto")
        with open(p, "w", encoding="utf-8") as f:
            f.write(nuovo)

    def test_dati_puliti_passano(self):
        rc, out = self.valida()
        self.assertEqual(rc, 0, out[-2000:])

    def test_voce_del_libro_sovrapposta(self):
        # La cella delle leghe fino al 2026-12-14: lì Spectral Decorations mette la colorazione delle Bottomless Bundle.
        self.modifica("src/main/resources/data/spectrum/modonomicon/books/guidebook/entries/equipment/spectral_ascension_alloys.json",
                      lambda t: t.replace('"x": 1', '"x": 3'))
        rc, out = self.valida()
        self.assertEqual(rc, 1, out[-2000:])
        self.assertIn("stessa cella", out)
        self.assertIn("colored_bottomless_bundles", out)

    def test_json_malformato(self):
        self.modifica(RICETTA_ITEM, lambda t: t.replace('"count": 1', '"count": 1,,'))
        rc, out = self.valida()
        self.assertEqual(rc, 1, out[-2000:])
        self.assertIn("JSON non valido", out)

    def test_ricetta_con_oggetto_inesistente(self):
        self.modifica(RICETTA_ITEM, lambda t: t.replace("spectrum:stratine_gem", "spectrum:zz_non_esiste"))
        rc, out = self.valida()
        self.assertEqual(rc, 1, out[-2000:])
        self.assertIn("inesistente", out)

    def test_ricetta_con_tag_sbagliato(self):
        self.modifica(RICETTA_TAG, lambda t: t.replace("c:ingots/allthemodium", "c:zz_tag_che_non_esiste"))
        rc, out = self.valida()
        self.assertEqual(rc, 1, out[-2000:])
        self.assertIn("tag inesistente", out)


if __name__ == "__main__":
    unittest.main()
