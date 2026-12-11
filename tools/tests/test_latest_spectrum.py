"""latest_spectrum.py si mette alla prova: sceglie l'ultima release della linea di Spectrum dichiarata nel range.

Uso: python3 -I -m unittest discover -s tools/tests
"""
import importlib.util
import os
import unittest

_spec = importlib.util.spec_from_file_location(
    "latest_spectrum", os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "latest_spectrum.py"))
latest_spectrum = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(latest_spectrum)

RANGE = "[1.13.0-1.21.1-neo,1.14)"


def v(number, kind="release"):
    return {"version_number": number, "version_type": kind}


class LatestSpectrumTest(unittest.TestCase):
    def test_linea_dal_range(self):
        self.assertEqual(latest_spectrum.line(RANGE), "1.13.")

    def test_ultima_della_linea_in_ordine_numerico(self):
        versioni = [v("1.13.2-1.21.1-neo"), v("1.13.10-1.21.1-neo"), v("1.13.0-1.21.1-neo"), v("1.12.9-1.21.1-neo")]
        self.assertEqual(latest_spectrum.pick(versioni, RANGE), "1.13.10-1.21.1-neo")

    def test_ignora_altre_linee_e_non_release(self):
        versioni = [v("1.14.0-1.21.1-neo"), v("1.13.3-1.21.1-neo", "beta"), v("1.13.1-1.21.1-neo"), v("1.13.4-1.20.1-fabric")]
        self.assertEqual(latest_spectrum.pick(versioni, RANGE), "1.13.1-1.21.1-neo")

    def test_nessuna_versione(self):
        with self.assertRaises(SystemExit):
            latest_spectrum.pick([v("1.12.9-1.21.1-neo")], RANGE)


if __name__ == "__main__":
    unittest.main()
