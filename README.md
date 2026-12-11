# Spectral Ascension

[![CurseForge downloads](https://img.shields.io/curseforge/dt/1828261?logo=curseforge&label=CurseForge)](https://www.curseforge.com/minecraft/mc-mods/spectral-ascension)
[![Latest release](https://img.shields.io/github/v/release/Cromocon/spectral-ascension?label=release)](https://github.com/Cromocon/spectral-ascension/releases)
[![License: LGPL-3.0](https://img.shields.io/badge/license-LGPL--3.0-blue)](COPYING.LESSER)
![Minecraft 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-62b47a)
![NeoForge](https://img.shields.io/badge/loader-NeoForge-e68c2c)

Four new tiers of Spectrum equipment for the late game of All the Mods 10.

Spectral Ascension is an unofficial addon for [Spectrum](https://github.com/DaFuqs/Spectrum), made for the **All the Mods 10** modpack. In Spectrum, bedrock gear is where the road ends; in ATM10, that point comes long before the game is over. This addon continues the climb with four tiers, **Trichromatic**, **Umbral**, **Argent** and **Prismatic**, each one tied to the metals of Allthemodium and built on the tools, weapons and armor you already know from Spectrum.

## Showcase

| Trichromatic | Umbral |
|---|---|
| ![Trichromatic](docs/vetrina/trichromatic.png) | ![Umbral](docs/vetrina/umbral.png) |
| **Argent** | **Prismatic** |
| ![Argent](docs/vetrina/argent.png) | ![Prismatic](docs/vetrina/prismatic.png) |

*Prismatic gear is animated: its image shows the two phases of the animation, split along the diagonal.*

## Four tiers, one climb

Each tier has 16 pieces: a full set of tools, Spectrum's special weapons, a mace and a full suit of armor. Every tier is built from the gear of the tier below, and the first one starts from Spectrum's own endgame equipment, so your gear grows with you instead of being replaced.

- **Trichromatic** opens the path once you reach Spectrum's late game and start working with Allthemodium.
- **Umbral** follows with vibranium.
- **Argent** follows with unobtainium.
- **Prismatic** crowns the climb with Allthemodium's alloys.

Each tier mines like the Allthemodium tools of its metal, hits harder than the one before, and comes pre-enchanted with stronger signature enchantments. Everything is unbreakable and fireproof, like Spectrum's bedrock gear, and Prismatic gear is animated.

## What is in a tier

- **Tools:** workstaff (the pickaxe of each tier), axe, shovel, hoe and shears.
- **Weapons:** sword, mace, bow, ultra greatsword, crossbow and bident.
- **Utility:** a fishing rod that, like Spectrum's bedrock rod, can fish in lava.
- **Armor:** helmet, chestplate, leggings and boots.

The special weapons keep everything that makes their Spectrum counterparts unique: the ultra greatsword keeps its ground slam and gains more reach with every tier, the crossbow keeps its overcharge, and the bow keeps its zoom and precision.

## Armor and Azure Dike

Wearing a full set of four pieces, from any mix of tiers, grants the Azure Dike of Spectrum's whole line of Dike accessories at once. While the set is worn, the Dike accessories already fused into the armor stop counting, so those slots are free for something else; other Dike accessories, such as gloves, still add their Azure Dike on top.

The higher tiers fuse more of Spectrum's trinkets into the armor:
- **Umbral and up:** the Ashen Circlet in the Umbral helmet makes a full set (Umbral, Argent or Prismatic pieces, in any mix) immune to fire and lava, with faster movement and clearer sight in lava.
- **Argent and up:** the Argent chestplate is made with a book of Inexorable and keeps Inexorable I.
- **Prismatic:** the Ring of Aerial Grace in the Prismatic boots lets a full Prismatic set fly like in creative mode, using the White Ink you carry (an Ink container in your hands, trinket slots or inventory). The boots keep their own White Ink, filled in Spectrum's Color Picker: the more they hold, the cheaper the flight, but it never becomes free. When the Ink runs out, or a piece of the set is taken off, flight ends and you fall normally; the Prismatic boots' Feather Falling cushions the landing.


With Apotheosis installed, every item of the four tiers has gem sockets: 1 on Trichromatic and Umbral, 2 on Argent and Prismatic. Gems and extra sockets carry over when you upgrade to the next tier.

## Enchantments and caps

Each piece of Spectral Ascension gear has a main enchantment (the Workstaff has two: Fortune and Efficiency) that grows with every tier. How far it goes depends on whether Apothic Enchanting is installed.

**With Apothic Enchanting (as in ATM10)**
- the caps are ATM10's enchantment maxima;
- the main enchantment is the cap − 2 on Trichromatic gear, the cap − 1 on Umbral, the cap on Argent and the cap + 2 on Prismatic.

**Without Apothic Enchanting**
- the main enchantment starts from the Spectrum piece you upgrade (Bedrock or Glass Crest gear): Trichromatic gets that piece's level + 1 (the vanilla maximum + 1 if the piece does not have it), Umbral one more, Argent one more and Prismatic two more. For example, the Bedrock Hoe has Fortune IV, so the hoe goes Fortune V, VI, VII, IX;
- the cap of each of these enchantments is its Argent level; other enchantments follow Spectrum's rules.

**In both cases**
- the Enchanter never copies an enchantment above its cap, from any book or item;
- Spectrum's enchantment upgrade recipes stop at the cap;
- only Prismatic gear goes past the cap: books extracted from our gear come out at the cap;
- overenchanting at the Enchanter unlocks with an advancement, earned with both an enchanted book or item above the vanilla maximum and a built Enchanter, in either order (Spectral Ascension's own gear does not count);
- upgrading from one tier to the next keeps your enchantments, and when both pieces share one the higher level wins;
- neither the vanilla anvil nor Spectrum's Bedrock Anvil lowers the enchantments already on our gear.

## World changes

- **Shooting stars:** Colorful and Gemstone shooting stars fall more often. How many stars fall is unchanged.
- **Mining Dimension:** shimmerstone, azurite, stratine and paltaeria ores generate in Allthemodium's Mining Dimension.

## Configuration

The file `config/spectral_ascension-common.toml` is created on the first start. It applies to the whole game (client or server), not to a single world:

- `mining_dimension_ores` (default `true`): shimmerstone, azurite, stratine and paltaeria ores in Allthemodium's Mining Dimension. Only newly generated chunks change, after a restart.
- `colorful_shooting_stars` (default `true`): Colorful and Gemstone shooting stars fall more often; `false` restores Spectrum's original odds.
- `alloy_recipes` (default `AUTO`): the Fusion Shrine recipes for Allthemodium's alloys. `AUTO` adds them only for alloys that no other recipe makes, `ALWAYS` always, `NEVER` never. The guidebook entry follows. Applied on world load and `/reload`.
- `workstaff_ultimine` (default `true`): with FTB Ultimine, a workstaff's mining area counts toward Ultimine's block limit; `false` lets the two work independently.

The file `config/spectral_ascension-client.toml` holds the options of each player's game:

- `compact_azure_dike_hud` (default `true`): above the first row, extra Azure Dike is shown as half-size drops, two rows in the height of one; `false` restores Spectrum's original bar.

## Learn in game

Spectral Ascension adds its own chapters to Spectrum's guidebook, written as journal entries like the rest of the book, and an Idea that hints at the first step. Each tier, its guidebook chapter and its recipes unlock with an advancement as you progress, and recipe viewers show them as locked until then. Controls and switches are explained in the item tooltips. All items, already enchanted, appear in the Equipment section of Spectrum's creative tab.

## Download

Get the latest version on [CurseForge](https://www.curseforge.com/minecraft/mc-mods/spectral-ascension).

Every version is also published as a release, with the jar attached, on [GitHub](https://github.com/Cromocon/spectral-ascension/releases).

## Requirements

Install on both client and server.

Tested setup:

- Minecraft 1.21.1
- NeoForge 21.1.265
- Spectrum 1.13.0
- Revelationary 1.5.2
- Allthemodium 3.2.1
- Java 21

| | Version | In ATM10? |
|---|---|---|
| Minecraft | 1.21.1 | yes |
| NeoForge | 21.1.265 or newer | yes |
| Spectrum | 1.13.x | **no**: add it yourself |
| Revelationary | 1.5.2 | **no**: add it yourself |
| Allthemodium | 3.2.1 or newer | yes |
| Curios | 9.5.1 or newer | yes |
| Apothic Enchanting, Apotheosis (optional) | any | yes |
| SpectrumJEI (optional) | any | no |
| Overloaded Armor Bar (optional) | any | yes |
| AttributeFix (optional, recommended) | 21.1.x | yes |

Spectrum also needs Modonomicon, and Allthemodium needs GeckoLib: ATM10 includes both.

Spectrum and Allthemodium are required and must be installed separately, together with their own dependencies. **Spectrum is not part of ATM10**: add Spectrum and Revelationary to the pack yourself. Allthemodium, Modonomicon, Curios and GeckoLib are already included in ATM10.

The addon also works with Apothic Enchanting and Apotheosis, which are part of ATM10. To see Spectrum's recipes in JEI, add SpectrumJEI as well (optional, not part of ATM10). Our higher tiers go past a full armor bar: Overloaded Armor Bar (optional, part of ATM10) shows the extra armor points on the bar. Vanilla stops the armor attribute at 30 points, so Umbral, Argent and Prismatic armor only count in full with AttributeFix (part of ATM10, optional but recommended: without it every tier gives 30 armor at most).

This release targets NeoForge, not Forge or Fabric.

Spectral Ascension is an unofficial addon. It is not affiliated with or endorsed by DaFuqs or the Spectrum team.

Known limitations:

- Balance is still being tuned, and some values may change between versions.
- With Apothic Enchanting installed, the ATM10 enchantment caps are a fixed table matching ATM10's defaults; they do not follow changes to Apothic Enchanting's configuration.
- On a dedicated server, the tooltips of the ultra greatsword and crossbow can fail if another mod asks for them on the server side. The error comes from inside Spectrum and affects Spectrum's own glass crest items too.

## FAQ

**Client or server?** Both: install it on the client and on the server.

**Forge or Fabric?** NeoForge only.

**Can I use it outside ATM10?** It is made for ATM10, but it only needs Spectrum and Allthemodium with their dependencies.

**Is Spectrum included in ATM10?** No. Add Spectrum and Revelationary to the pack yourself.

**Something does not work.** Open an [issue](https://github.com/Cromocon/spectral-ascension/issues/new/choose) with your versions and the log.

## How it is made

This addon is developed together with AI, which is used to write the code. I, Cromocon, make the textures and test that everything works.

## License

LGPL-3.0-only. The license text is in [COPYING.LESSER](COPYING.LESSER); it builds on the GNU GPL-3.0, in [COPYING](COPYING). Both files are also inside the jar, in `META-INF/`.

## Source code and issues

- Source code: https://github.com/Cromocon/spectral-ascension
- Bug reports and suggestions: https://github.com/Cromocon/spectral-ascension/issues

To contribute, read [CONTRIBUTING](.github/CONTRIBUTING.md).
