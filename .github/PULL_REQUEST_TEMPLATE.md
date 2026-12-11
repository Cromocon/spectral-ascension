## What and why

<!-- What changes for players or pack makers, and why. -->

## Checklist

- [ ] Targets `development`, or `release/spectrum-X.Y` for a fix to an older Spectrum line
- [ ] `python3 -I tools/gen_data.py` leaves `git status -- src/` clean
- [ ] `CHANGELOG.md` updated if players or pack makers will notice the change
- [ ] Release PR (`development` into `release/spectrum-X.Y`): `mod_version` in `gradle.properties` bumped and a matching `## X.Y.Z` section in `CHANGELOG.md`
