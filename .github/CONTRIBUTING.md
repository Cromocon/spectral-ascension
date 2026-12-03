# Contributing

Thanks for helping with Spectral Ascension. Bug reports and suggestions go to the [issue tracker](https://github.com/Cromocon/spectral-ascension/issues/new/choose); for a security problem, see [SECURITY.md](SECURITY.md).

## Branches

- `development` is the main branch: open pull requests against it.
- `release/spectrum-X.Y` (for example `release/spectrum-1.13`) follows one Spectrum line. A fix for an older Spectrum line targets that branch instead.

A pull request must pass the `Check` workflow (the same checks as below) before it is merged. The pull request template lists what to tick.

## Checks to run locally

From the repository root, with `JAVA_TOOL_OPTIONS=-Xmx3g`:

```
./gradlew build compileDevJava runGameTestServer
python3 -I tools/check_log.py run/gametest/logs/latest.log
python3 -I tools/check_jar.py
python3 -I -m unittest discover -s tools/tests
python3 -I tools/validate.py
python3 -I tools/gen_data.py
```

- `check_log.py` must report `All N required tests passed`, with N equal to the number in `tools/gametest_count.txt`.
- `check_jar.py` checks the jar of the current `mod_version` in `build/libs`, so run it after the build.
- The `validate.py` tests in `tools/tests` skip when the Spectrum and Allthemodium jars are not in the Gradle cache (before the first build). `SA_REQUIRE_JARS=1` makes them fail instead, as in CI.
- `validate.py` reads the Spectrum and ATM jars from the Gradle cache, so run it after a build.
- `gen_data.py` must leave `git status -- src/` clean.
- The compatibility profiles `-Papothic`, `-Pultimine` and `-Patm` load real ATM10 mods and run on CI (job `compat`, not required). Locally: `./gradlew build compileDevJava runGameTestServer -P<profile>` then `python3 -I tools/check_log.py --expected N run/gametest/logs/latest.log`, with N from `tools/gametest_count_<profile>.txt`. The mods come from Modrinth (`apothic`) or curse.maven (`ultimine`, `atm`: ATM10 8.5 versions, listed in `build.gradle`, block `compatMods`); if `libs/<profile>/*.jar` exists (local copy from an ATM10 instance, gitignored) those jars are used instead. For `-Patm`, `build.gradle` also downloads two files of the public AllTheMods/ATM-10 repository (tag 8.5, SHA-256 checked) into `build/`; nothing of ATM10 is committed.
- With `-Pmeasure` there are more GameTests: pass `--no-count` to `check_log.py`.

## Generated data

The data under `src/` comes from `tools/gen_data.py`. Change the generator, not its output, and commit both.

When you add or remove a GameTest, update `tools/gametest_count.txt` (and `tools/gametest_count_<profile>.txt` for the compatibility profiles).

## Languages

Code, README, CHANGELOG and commit messages are in English. Comments in `build.gradle`, docstrings in `tools/` and the notes in `ricerca/` are in Italian.

Add a line to `CHANGELOG.md` when players or pack makers will notice the change. Versions and releases are decided by the maintainer.
