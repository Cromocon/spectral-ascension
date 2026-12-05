<!--
Single source for the CurseForge and Modrinth pages. Markdown, no HTML: on CurseForge use the Markdown editor mode
and check that the requirements table renders before saving.
Paste the title and the summary into the site fields, and everything from "## What it is" into the description.
Images are made by hand by the author (no AI-generated images: Modrinth does not allow them,
https://modrinth.com/news/article/ai-policy-and-disclosures/).
-->

# Spectral Ascension

Summary for Modrinth (plain text, under 120 characters):

```
Four tiers of Spectrum gear for the ATM10 late game, tied to the metals of Allthemodium.
```

Summary for CurseForge:

```
Unofficial addon for Spectrum, made for All the Mods 10. Four new tiers of tools, weapons and armor (Trichromatic, Umbral, Argent and Prismatic) tied to the metals of Allthemodium.
```

---

<!-- image: banner or logo of the mod -->

## What it is

Spectral Ascension is an unofficial addon for [Spectrum](https://github.com/DaFuqs/Spectrum), made for the **All the Mods 10** modpack. In Spectrum, bedrock gear is where the road ends; in ATM10, that point comes long before the game is over. This addon continues the climb with four tiers, each one tied to the metals of Allthemodium and built on the tools, weapons and armor you already know from Spectrum.

It is not affiliated with or endorsed by DaFuqs or the Spectrum team.

## Four tiers, one climb

- **Trichromatic** opens the path once you reach Spectrum's late game and start working with Allthemodium.
- **Umbral** follows with vibranium.
- **Argent** follows with unobtainium.
- **Prismatic** crowns the climb with Allthemodium's alloys.

Each tier mines like the Allthemodium tools of its metal, hits harder than the one before, and comes pre-enchanted with stronger signature enchantments. Everything is unbreakable and fireproof, like Spectrum's bedrock gear, and Prismatic gear is animated.

<!-- image: the four tiers side by side -->

## What is in a tier

Each tier has 16 pieces, and every tier is built from the gear of the tier below. The first one starts from Spectrum's own endgame equipment.

- **Tools:** workstaff (the pickaxe of each tier), axe, shovel, hoe and shears.
- **Weapons:** sword, mace, bow, ultra greatsword, crossbow and bident.
- **Utility:** a fishing rod that, like Spectrum's bedrock rod, can fish in lava.
- **Armor:** helmet, chestplate, leggings and boots.

The special weapons keep everything that makes their Spectrum counterparts unique: the ultra greatsword keeps its ground slam and gains more reach with every tier, the crossbow keeps its overcharge, and the bow keeps its zoom and precision.

## Armor, Azure Dike and flight

Wearing a full set of four pieces, from any mix of tiers, grants the Azure Dike of Spectrum's whole line of Dike accessories at once.

- **Umbral and up:** a full set is immune to fire and lava, with faster movement and clearer sight in lava.
- **Argent and up:** the chestplate keeps Inexorable I.
- **Prismatic:** a full Prismatic set flies like in creative mode, using the White Ink you carry. The boots keep their own White Ink, filled in Spectrum's Color Picker: the more they hold, the cheaper the flight, but it never becomes free. When the Ink runs out, flight ends and you fall; Feather Falling on the boots cushions the landing.

With Apotheosis installed, every item has gem sockets: 1 on Trichromatic and Umbral, 2 on Argent and Prismatic.

## Enchantments and the ATM10 caps

Spectral Ascension aligns Spectrum's enchanting with the enchantment caps of ATM10:

- the Enchanter never copies a vanilla enchantment above the ATM10 cap;
- overenchanting at the Enchanter unlocks with an advancement, earned with both an enchanted book or item above the vanilla maximum and a built Enchanter, in either order;
- upgrading from one tier to the next keeps your enchantments, and the higher level wins when both pieces share one;
- neither the vanilla anvil nor Spectrum's Bedrock Anvil lowers the enchantments already on our gear.

## World changes and configuration

- **Shooting stars:** Colorful and Gemstone shooting stars fall more often.
- **Mining Dimension:** shimmerstone, azurite, stratine and paltaeria ores generate in Allthemodium's Mining Dimension.

Pack makers can turn these off, choose when the alloy recipes are added and tune the FTB Ultimine integration in `config/spectral_ascension-common.toml`. The defaults are described in the [README](https://github.com/Cromocon/spectral-ascension#configuration).

## Learn in game

Spectral Ascension adds its own chapters to Spectrum's guidebook, written as journal entries like the rest of the book. Each tier, its guidebook chapter and its recipes unlock with an advancement as you progress. All items, already enchanted, appear in the Equipment section of Spectrum's creative tab.

<!-- image: a guidebook chapter -->

## Requirements and compatibility

| | Version | Notes |
|---|---|---|
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.265 or newer | Not Forge, not Fabric |
| Spectrum | 1.13.x | Required. **Not included in ATM10**: add it yourself |
| Revelationary | 1.5.2 | Required by Spectrum. Not included in ATM10: add it yourself |
| Allthemodium | 3.2.1 or newer | Required. Included in ATM10 |
| Curios | 9.5.1 or newer | Required. Included in ATM10 |
| Apothic Enchanting, Apotheosis | any | Optional. Part of ATM10 |
| SpectrumJEI | any | Optional. Shows Spectrum's recipes in JEI. Not part of ATM10 |
| Overloaded Armor Bar | any | Optional. Shows the armor points above a full bar. Part of ATM10 |
| AttributeFix | 21.1.x | Optional, recommended. Vanilla caps armor at 30 points: without it the higher tiers give 30 armor at most. Part of ATM10 |

Spectrum's own dependencies must be installed as well: Spectrum also needs Modonomicon, and Allthemodium needs GeckoLib (ATM10 includes both). Java 21.

## FAQ

**Client or server?** Install it on both.

**Forge or Fabric?** NeoForge only.

**Is it part of a modpack?** It is made for All the Mods 10, but ATM10 does not include Spectrum: add Spectrum and Revelationary to the pack yourself.

**Does it work without ATM10?** It needs Spectrum and Allthemodium, with their dependencies.

**Where do I report a bug?** On the [issue tracker](https://github.com/Cromocon/spectral-ascension/issues).

## Links

- Source code: https://github.com/Cromocon/spectral-ascension
- Bug reports and suggestions: https://github.com/Cromocon/spectral-ascension/issues

## Credits

- [Spectrum](https://github.com/DaFuqs/Spectrum) by DaFuqs and the Spectrum team.
- Allthemodium by thevortex and whatthedrunk.
- [Modonomicon](https://github.com/klikli-dev/modonomicon) by klikli-dev.

## License

LGPL-3.0-only.

## How it is made

This addon is developed together with AI, which is used to write the code. The textures are made by hand, and the author tests that everything works.
