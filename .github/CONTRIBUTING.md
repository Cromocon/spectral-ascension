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
- With the local profiles `-Papothic`, `-Patm`, `-Pultimine` or `-Pmeasure` there are more GameTests: pass `--expected N` (the exact number of that run) or `--no-count` to `check_log.py`.

## Generated data

The data under `src/` comes from `tools/gen_data.py`. Change the generator, not its output, and commit both.

When you add or remove a GameTest, update `tools/gametest_count.txt`.

## Languages

Code, README, CHANGELOG and commit messages are in English. Comments in `build.gradle`, docstrings in `tools/` and the notes in `ricerca/` are in Italian.

Add a line to `CHANGELOG.md` when players or pack makers will notice the change. Versions and releases are decided by the maintainer.
