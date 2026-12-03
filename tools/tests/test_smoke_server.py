"""L'analisi del log di smoke_server.py si mette alla prova: un log giusto passa, ogni guasto elencato nella docstring
dello script lo fa fallire (anche una sola riga RuntimeDistCleaner senza stack trace).

Uso: python3 -I -m unittest discover -s tools/tests
"""
import importlib.util
import os
import unittest

_spec = importlib.util.spec_from_file_location(
    "smoke_server", os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "smoke_server.py"))
smoke_server = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(smoke_server)

MODS = "\t\tSpectral Ascension 1.1.0-1.21.1-neo (spectral_ascension)"
DONE = "[14:54:22] [Server thread/INFO] [minecraft/DedicatedServer]: Done (5.502s)! For help, type \"help\""
GIUSTO = [MODS, "[14:54:15] [main/INFO] [cr.sp.SpectralAscension/]: avviata", DONE]

# Formato reale: una riga sola, senza stack trace, seguita direttamente da una riga INFO.
DIST_RIGA = [
    "[14:54:16] [Server thread/ERROR] [ne.ne.fm.co.as.RuntimeDistCleaner/DISTXFORM]: Attempted to load class net/minecraft/client/gui/screens/Screen for invalid dist DEDICATED_SERVER",
    "[14:54:16] [Server thread/INFO] [minecraft/MinecraftServer]: altro",
]


class SmokeServerTest(unittest.TestCase):
    def test_log_giusto(self):
        self.assertEqual(smoke_server.analyze(GIUSTO), [])

    def test_manca_done(self):
        errori = smoke_server.analyze([MODS])
        self.assertTrue(any("Done" in e for e in errori), errori)

    def test_mod_non_caricata(self):
        errori = smoke_server.analyze([DONE])
        self.assertTrue(any("spectral_ascension" in e for e in errori), errori)

    def test_crash(self):
        errori = smoke_server.analyze(GIUSTO + ["[14:55:00] [Server thread/ERROR] [minecraft/DedicatedServer]: Encountered an unexpected exception"])
        self.assertTrue(any("crash" in e.lower() for e in errori), errori)

    def test_mod_loading_fallito(self):
        errori = smoke_server.analyze([MODS, "Mod loading has failed"])
        self.assertTrue(any("crash" in e.lower() for e in errori), errori)

    def test_avvio_pulito_senza_dist_cleaner(self):
        self.assertEqual(smoke_server.analyze(GIUSTO), [])

    def test_riga_dist_senza_stack_fallisce(self):
        errori = smoke_server.analyze(GIUSTO + DIST_RIGA)
        dist = [e for e in errori if "client" in e.lower()]
        self.assertEqual(len(dist), 1, errori)
        self.assertIn("net/minecraft/client/gui/screens/Screen", dist[0])


if __name__ == "__main__":
    unittest.main()
