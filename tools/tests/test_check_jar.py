"""check_jar.py si mette alla prova: un jar giusto passa, ognuno dei guasti elencati nella sua docstring lo fa fallire.

Uso: python3 -I -m unittest discover -s tools/tests
"""
import importlib.util
import os
import tempfile
import unittest
import zipfile

_spec = importlib.util.spec_from_file_location(
    "check_jar", os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "check_jar.py"))
check_jar = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(check_jar)

GIUSTO = {
    "META-INF/COPYING": "gpl",
    "META-INF/COPYING.LESSER": "lgpl",
    "META-INF/neoforge.mods.toml": 'modId="spectral_ascension"\nversion="1.0.0"\n',
    "spectral_ascension.mixins.json": "{}",
    "cromocon/spectralascension/SpectralAscension.class": "x",
}


class CheckJarTest(unittest.TestCase):
    def jar(self, aggiungi=None, togli=(), pieno=0):
        files = {k: v for k, v in GIUSTO.items() if k not in togli}
        files.update(aggiungi or {})
        d = tempfile.mkdtemp(prefix="sa-jar-")
        self.addCleanup(lambda: [os.remove(os.path.join(d, f)) for f in os.listdir(d)] and os.rmdir(d))
        path = os.path.join(d, "t.jar")
        with zipfile.ZipFile(path, "w", zipfile.ZIP_STORED) as z:
            for k, v in files.items():
                z.writestr(k, v)
            if pieno:
                z.writestr("assets/grosso.bin", os.urandom(pieno))
        return path

    def test_jar_giusto(self):
        self.assertEqual(check_jar.check(self.jar()), [])

    def test_classe_di_sviluppo(self):
        self.assertTrue(check_jar.check(self.jar({"cromocon/spectralascension/dev/SADev.class": "x"})))

    def test_classe_dei_gametest(self):
        self.assertTrue(check_jar.check(self.jar({"cromocon/spectralascension/gametest/SAGameTests.class": "x"})))

    def test_segnaposto_non_sostituito(self):
        errori = check_jar.check(self.jar({"META-INF/neoforge.mods.toml": 'version="${mod_version}"\n'}))
        self.assertTrue(any("segnaposto" in e for e in errori))

    def test_file_mancanti(self):
        for nome in ("META-INF/COPYING", "META-INF/COPYING.LESSER", "spectral_ascension.mixins.json"):
            with self.subTest(nome):
                self.assertTrue(any(nome in e for e in check_jar.check(self.jar(togli=(nome,)))))

    def test_troppo_grande(self):
        self.assertTrue(any("tetto" in e for e in check_jar.check(self.jar(pieno=check_jar.MAX_BYTES + 1024))))


if __name__ == "__main__":
    unittest.main()
