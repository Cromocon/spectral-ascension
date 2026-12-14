# Changelog

## 1.3.0

### Changes
- **Umbral and better armor, Primordial Fire:** the full set now does what the Ashen Circlet does: it puts out Primordial Fire, with the same cooldown, and its damage is no longer cut to a quarter by the set's fire immunity.
- **AttributeFix is now required** (21.1.3 or newer, part of ATM10; it brings Bookshelf and Prickle). Vanilla stops the armor attribute at 30 points, and every tier of our armor goes past it. Outside ATM10, add it before updating.

### Fixes
- **Prismatic set and fall damage:** the set cancelled all fall damage even without White Ink. Now, when there is not enough Ink to take off, you fall as usual (Feather Falling and the Puff Circlet's powers still help).
- **Guidebook, alloys:** each alloy recipe page is now shown only if that recipe exists (another mod may already make some of the alloys), instead of leaving empty pages, and each one tells the time or weather its pair needs, instead of the first page listing all three.
- **Prismatic flight:** the White Ink of one second is now paid as soon as you take off, then every second in the air, so short flights are no longer free; flight is also granted right away instead of up to a second late.
- **Prismatic flight without Ink:** with the full set you can always try to take off; if there is not enough White Ink you drop back at once and a red message says so, at every attempt when there isn't enough White Ink. Only Ink that can actually be spent counts (a Pigment Palette or an Ink flask, not the Ink stored in boots or trinkets), and a failed attempt takes none of it.
- **Workstaff:** the "area mining locked" message now points to the right step (upgrading the Pigment Pedestal with Onyx).
- **Powder snow:** the Trichromatic, Umbral, Argent and Prismatic armor pieces keep you from freezing, like Spectrum's bedrock armor.
- **Modern Industrialization:** our items can no longer be copied with the Replicator, like Spectrum's gear.
- **Guidebook:** with Spectral Decorations installed, the "Allthemodium Alloys" entry no longer sits on top of its "Bottomless Bundle Coloring" entry; it now branches off below the Umbral equipment.
- **Puff Circlet in the helmet:** the Trichromatic, Umbral, Argent and Prismatic helmets only passed on the circlet's Azure Dike. With a full set you now also get its powers, as if you wore it: projectiles are deflected, falls are cushioned and farmland is not trampled. Like in Spectrum, deflecting and cushioning use up some Azure Dike. The armor tooltip and "The Full Set" page of the guidebook now mention the powers.

### Requirements
Minecraft 1.21.1, NeoForge 21.1.265 or newer, Spectrum 1.13.0 and Revelationary 1.5.2 (not part of ATM10), Allthemodium 3.2.1 or newer, Curios 9.5.1 or newer (already required by Spectrum and part of ATM10), AttributeFix 21.1.3 or newer with Bookshelf and Prickle (all part of ATM10). Install on both client and server. Optional: Overloaded Armor Bar (part of ATM10) shows the armor points past a full bar, and SpectrumJEI shows Spectrum's recipes in JEI.

## 1.2.0

### Changes
- **Prismatic flight:** flying costs more at the start and never becomes free: 456 White Ink per second with empty boots (a full Pigment Palette lasts about 15 minutes), then 380, 300, 230, 160 and 100 for levels 1 to 5, and 50 with full boots (about 2 hours and 15 minutes). Spectrum 1.13's Vantaclast makes filling the boots easy, so flying keeps asking for Ink.
- **The Scenic Route:** a hidden advancement for making a Hoverblock from our gem blocks instead of floatblocks.
- **Weapon damage:** Umbral, Argent and Prismatic weapons hit much harder (the tier bonus goes from 19/25/32 to 35/51/67), and the swords attack at speed 2.0 instead of 1.6. Sword damage is now 19 / 40 / 56 / 72; axes, ultra greatswords, workstaffs, shovels, hoes and maces gain the same bonus. Bident, bows and crossbows are unchanged.
- **Armor:** total armor is now 36 / 46 / 58 / 72 (Trichromatic / Umbral / Argent / Prismatic; the Argent pieces are 10 / 22 / 16 / 10 and the Prismatic ones 12 / 28 / 20 / 12). Armor points above 30 only count with a mod that raises vanilla's limit (ATM10 has one, AttributeFix). The Azure Dike of the set is unchanged.
- **Prismatic recipes:** the seven simple Prismatic tools (axe, shovel, hoe, sword, bow, fishing rod, shears) no longer need a Colorful Shooting Star: they use Pure Diamond instead (4 for the axe, sword and bow, 3 for the shovel, hoe and fishing rod, 2 for the shears). The other nine pieces need one star each, 9 for the whole set instead of 22.
- **AttributeFix:** it is now an optional, recommended dependency (it is part of ATM10). Vanilla stops the armor attribute at 30 points, so without AttributeFix the higher tiers give 30 armor at most.
- **Boots:** Umbral, Argent and Prismatic boots no longer carry Fire Protection (the Ashen Circlet makes it redundant); fusing Trichromatic boots into Umbral drops it. Boots you already own keep theirs. Umbral, Argent and Prismatic boots come with Feather Falling instead (X / XI / XIII with Apothic Enchanting, VI / VII / IX without). Without Apothic Enchanting, Feather Falling now also has a cap of VII (the Argent level) at the Enchanter and the anvil; it had none before. The Umbral helmet recipe now also takes a pair of Trichromatic boots and gives them back without Fire Protection (Ink, Dike bonus, gems, name and other enchantments stay). It is best to make the Umbral helmet before upgrading the boots: if you have already upgraded them, you will need to build another pair of Trichromatic boots for the helmet.
- **Umbral boots:** the recipe now also takes an enchanted book of Feather Falling V (exactly V, one above vanilla's maximum), so you need to unlock overenchanting at the Enchanter first, and the Feather Falling upgrade recipe. The book is used up.
- **Prismatic flight, no slow fall:** when the Ink runs out or a piece of the set is taken off, flight ends and you fall normally instead of drifting down with Slow Falling; the Feather Falling on the Prismatic boots cushions the landing.
- **Guidebook:** the pages of the Trichromatic, Umbral, Argent and Prismatic tiers are rewritten, with Spectrum's colors and links; the pages of single pieces no longer describe what the full set does.
- **Worn armor:** the Trichromatic, Umbral, Argent and Prismatic armor pieces have extra details when worn (small cubes taken from the item icons, and a mirrored eye pupil on the Prismatic helmet).
- **Shorter tooltips:** armor, bident and workstaff tooltips only show what matters now. Armor lists the set's total Azure Dike, flight (Prismatic), fire immunity and disabled trinkets; the bident shows its mode and the active enchantments two to a line; the workstaff shows its area (with the White Ink it costs) and the active enchantments three to a line. Enchantments that are off or paused (Foundry, Inventory Insertion) are left out; Spectrum's "Able to Till" and "Ranged Mining disabled" lines stay.
- **Workstaff menu:** all the mining areas are on one page, placed on the corners of a polygon (square for Umbral and Argent, pentagon for Prismatic) with "Back" in the middle, instead of a second "larger area" page. The boxes get a little smaller the more entries a page has (38 to 34 pixels), and the spell page keeps its labels clear of the controls hint. The Silk Touch, Fortune, Resonance and Drops entries show which one is active, the Fortune level the staff remembers, and whether Foundry and Inventory Insertion are on.
- **Bident menu:** each mode lists the enchantments it adds, with "(conflict)" on those that would not apply; the list matches what the bident really has, also for a bident that was never switched.
- **No item list in the menus:** the workstaff and bident menus no longer show JEI's item list (EMI already skipped them).
- **White Ink:** its color in the guidebook is a little darker, so it reads better on the page.
- **Italian removed:** the mod is English-only, like Spectrum (which has no Italian either, so menus mixed both languages). The Italian translation (`it_it.json`) and Italian pages of Spectrum's Overenchanting entry are gone; with the game in Italian you now see English.
- **JEI:** with SpectrumJEI, the Fusion Shrine recipe of the Umbral helmet now also shows the Trichromatic boots it gives back, as EMI already did.

### Requirements
Minecraft 1.21.1, NeoForge 21.1.265 or newer, Spectrum 1.13.0 and Revelationary 1.5.2 (not part of ATM10), Allthemodium 3.2.1 or newer, Curios 9.5.1 or newer (already required by Spectrum and part of ATM10). Install on both client and server. Optional: AttributeFix (part of ATM10, recommended: without it armor stops at 30 points), Overloaded Armor Bar (part of ATM10) shows the armor points past a full bar, and SpectrumJEI shows Spectrum's recipes in JEI.

## 1.1.0

### Changes
- **Configuration:** a new file, `config/spectral_ascension-common.toml`, lets pack makers turn off the ores in the Mining Dimension, the higher odds of Colorful shooting stars and the workstaff integration with FTB Ultimine, and choose when the alloy recipes are added (`AUTO`, `ALWAYS` or `NEVER`). The defaults keep the behavior of 1.0.0.
- **Trichromatic boots:** they keep the Blue Ink of the Shieldgrasp Amulet fused into them, and you can top them up in a Color Picker like the amulet itself: the more Ink, the stronger the Azure Dike of the set. When you upgrade them to Umbral, the Dike they reached stays as it is and they can no longer be charged. Boots crafted before this version keep their Dike.
- **Umbral helmet:** its recipe now also takes an Ashen Circlet. A full set of Umbral armor or better makes you immune to fire and lava (you never catch fire), and gives the Ashen Circlet's lava speed and lava vision, with no cooldown.
- **Argent chestplate:** its recipe now also takes an enchanted book of Inexorable, and the chestplate comes with Inexorable I, which it keeps when upgraded to Prismatic.
- **Prismatic boots:** their recipe now also takes a Ring of Aerial Grace. A full Prismatic set lets you fly like in creative mode, using White Ink while flying (from an Ink container in your hands, trinket slots or inventory). The boots keep the White Ink of the ring you fuse into them, and you can top them up in a Color Picker like the ring itself. The more Ink they hold, the less flying costs (levels 0 to 6, like the ring): 228 per second when empty (a full Pigment Palette lasts about 30 minutes), then 205, 185, 150, 125 and 90 for levels 1 to 5 (about 75 minutes with a full Palette at level 5), and no Ink at all when full. Without Ink, or when you take off a piece, the flight stops and you float down slowly instead of falling.
- **Azure Dike bar:** above the first row of the Azure Dike bar, extra Dike is now shown as half-size drops, two rows in the height of one, instead of Spectrum's small counters. It flashes when hit like the first row. Turn it off with `compact_azure_dike_hud` in `config/spectral_ascension-client.toml` to get Spectrum's original bar back.
- **Apotheosis:** when Apotheosis is installed, our gear has gem sockets: 1 on Trichromatic and Umbral, 2 on Argent and Prismatic. Upgrading to the next tier keeps the socketed gems and any sockets added with a Sigil of Socketing.

### Fixes
- **Wind Burst:** our leggings (Blast Protection VII and up) no longer stop Wind Burst from launching you into the air. Your own Wind Burst and your own Wind Charges now ignore your resistance to explosion knockback; explosions from others (creepers, TNT) are unchanged.
- **JEI:** crafting table recipes that need an advancement (from Spectrum and from this mod, like the compact blocks of Stratine, Paltaeria and Midnight Chips) now show up in JEI. Until you have the advancement, the recipe page says you have not discovered it yet, like Spectrum's other recipes. The Hoverblock, which has no recipe, gets an information page.
- **Names:** the Block of Stratine and the Block of Paltaeria are now called Block of Stratine Gems and Block of Paltaeria Gems, so they don't look like blocks of fragments.
- **Blocks of Stratine and Paltaeria Gems:** they now behave like Spectrum's floatblocks: the Stratine one falls and the Paltaeria one floats up, carrying them makes you heavier or lighter, and when the two collide they make a Hoverblock.

### Requirements
Minecraft 1.21.1, NeoForge 21.1.265 or newer, Spectrum 1.13.0 and Revelationary 1.5.2 (not part of ATM10), Allthemodium 3.2.1 or newer, Curios 9.5.1 or newer (already required by Spectrum and part of ATM10). Install on both client and server. Optional: Overloaded Armor Bar (part of ATM10) shows the armor points past a full bar, and SpectrumJEI shows Spectrum's recipes in JEI.

## 1.0.0

Port to Spectrum 1.13.

### Changes
- **Spectrum 1.13:** Spectral Ascension now requires Spectrum 1.13. If you play on Spectrum 1.12.9, stay on Spectral Ascension 0.4.x.
- **Bidents:** every bident now has extra reach, growing with the tier: +0.25 on Trichromatic, +0.5 on Umbral, +0.75 on Argent and +1 on Prismatic.
- **Bident throw damage:** follows Spectrum's fix to bident damage, so thrown bidents now hit for less than before. Melee damage is unchanged.
- **Tags:** like in Spectrum, bidents are no longer shovels and workstaffs are.

### Fixes
- **Enchanter:** with Spectrum 1.13, an upgrade of several levels past the vanilla maximum, unlocked after the Enchanter was placed, moves from one level to the next without dropping and restarting.
- **Overenchanting:** finding a book or item above the vanilla maximum no longer unlocks overenchanting before the Enchanter is built. It now needs both, in either order.

### Requirements
Minecraft 1.21.1, NeoForge 21.1.265 or newer, Spectrum 1.13.0 and Revelationary 1.5.2 (not part of ATM10), Allthemodium 3.2.1 or newer, Curios 9.5.1 or newer (already required by Spectrum and part of ATM10). Install on both client and server.

## 0.4.1

Bug fix release.

### Fixes
- **Overenchanting:** finding a book or item above the vanilla maximum no longer unlocks overenchanting before the Enchanter is built. It now needs both, in either order.

### Requirements
Minecraft 1.21.1, NeoForge 21.1.265 or newer, Spectrum 1.12.9 and Revelationary 1.5.2 (not part of ATM10), Allthemodium 3.2.1 or newer, Curios 9.5.1 or newer (already required by Spectrum and part of ATM10). Install on both client and server.

## 0.4.0

Maces, Allthemodium alloys and a round of workstaff and armor improvements.

### New
- **Maces:** a bedrock mace and one mace per tier. Every Spectral Ascension mace always has Wind Burst, however you get it: IV on the bedrock mace, then VI, VII, VIII and X from Trichromatic to Prismatic.
- **Allthemodium alloys at the Fusion Shrine:** recipes for the three Allthemodium alloys, each with its own weather or time of day, and a new guidebook entry. A recipe is active only when nothing else in the pack already makes that alloy, so packs with their own alloy recipes (like ATM10) keep theirs.
- **Gem blocks:** Block of Midnight Chip, Block of Stratine and Block of Paltaeria, crafted from 9 gems and back. The Block of Midnight Chip gives off dark particles.
- **Infused boots:** fusing an Ink-upgraded Shieldgrasp Amulet into the Trichromatic boots keeps its upgrades, and the bonus Azure Dike carries over to every later tier of those boots.

### Changes
- **Enchantments:** the main enchantment of each item now follows the ATM10 cap: 2 below it on Trichromatic, 1 below on Umbral, at the cap on Argent and 2 above on Prismatic. Secondary enchantments are unchanged.
- **Workstaff menu:** the mode menu is now radial, with a smaller Back button in the middle of the sub-menus.
- **Workstaff area mining:** the whole area breaks at once instead of a moment after the targeted block, with far fewer break particles.
- **FTB Ultimine:** with the workstaff area active, the area breaks first, then Ultimine breaks the nearest blocks outside it, up to Ultimine's own limit (FTB Ranks limits included).
- **Azure Dike:** with the full set, Dike trinkets that are not part of the armor, like Aether-Graced Nectar Gloves, still add their Azure Dike.
- **Eternal Classics:** the sword and the mace are redrawn for all four tiers.
- **Textures:** Trichromatic, Umbral and Argent items and armor are no longer animated; Prismatic and the Eternal Classics pack still are.

### Requirements
Minecraft 1.21.1, NeoForge 21.1.265 or newer, Spectrum 1.12.9 and Revelationary 1.5.2 (not part of ATM10), Allthemodium 3.2.1 or newer, Curios 9.5.1 or newer (already required by Spectrum and part of ATM10). Install on both client and server.

## 0.3.0

Texture update.

### New
- **Eternal Classics textures:** an optional built-in resource pack, **Spectral Ascension: Eternal Classics**, redraws all four tiers (Trichromatic, Umbral, Argent and Prismatic) in the style of the Eternal Classics resource pack for Spectrum. It is off by default: turn it on in Options > Resource Packs.

### Changes
- **Animations:** item and armor textures now animate much more slowly (one full cycle every 15 seconds, 30 seconds for Prismatic).

### Requirements
Unchanged: Minecraft 1.21.1, NeoForge 21.1.265 or newer, Spectrum 1.12.9 and Revelationary 1.5.2 (not part of ATM10), Allthemodium 3.2.1 or newer. Install on both client and server.

## 0.1.1

Bug fix release.

### Fixes
- **Prismatic Web:** Apothic Enchanting's Prismatic Web now removes curses from Spectral Ascension gear. Before, the curse came back and the Web consumed its levels for nothing.
- **Workstaff upgrades:** upgrading a workstaff to the next Spectral tier keeps the selected mining mode (Silk Touch or Resonance) instead of switching back to Fortune. Foundry stays paused while Silk Touch is selected, and switching back to Fortune restores the new tier's Fortune.
- **Azure Dike:** swapping a piece while keeping the full set no longer shortens the Azure Dike recharge delay after a hit.
- **Enchanter:** an idle Enchanter holding a book upgrade now starts on its own when its owner unlocks overenchanting, without touching its inventory.
- **Development:** `runClient` works from a clean clone of the repository.

Thanks to brz-master for reporting and fixing the first four issues.

### Requirements
Unchanged: Minecraft 1.21.1, NeoForge 21.1.265 or newer, Spectrum 1.12.9 and Revelationary 1.5.2 (not part of ATM10), Allthemodium 3.2.1 or newer. Install on both client and server.

## 0.1.0

First release of Spectral Ascension, an unofficial Spectrum addon for the All the Mods 10 late game.

### What's in it
- Four tiers of Spectrum equipment: **Trichromatic**, **Umbral**, **Argent** and **Prismatic**, 15 pieces each (tools, Spectrum's special weapons and armor).
- Each tier is unlocked by an advancement and documented in Spectrum's guidebook.
- Enchanting aligned with the ATM10 caps, with overenchanting at the Enchanter unlocked by finding an enchanted book or item above the vanilla maximum.
- Colorful shooting stars fall more often, and Spectrum ores generate in Allthemodium's Mining Dimension.
- Prismatic bow and crossbow arrows leave a trail of colored sparkles.

### Requirements
- Minecraft 1.21.1, NeoForge 21.1.265 or newer
- Spectrum 1.12.9 and Revelationary 1.5.2 (**not part of ATM10**, add them yourself)
- Allthemodium 3.2.1 or newer
- Install on both client and server.

Balance is still being tuned, and some values may change in future versions.
