"""Generatore dei dati della mod: ricette, advancement, modelli, texture provvisorie, tag, traduzioni e
pagine del guidebook, a partire dalla tabella OBJECTS qui sotto (una riga per oggetto).

È l'equivalente semplificato del "datagen" dei modder: i file generati NON vanno modificati a mano,
si cambia la riga e si rilancia. Il codice Java degli item (SAItems) resta scritto a mano.

Uso: python3 -I tools/gen_data.py [jar di spectrum]
Poi: python3 -I tools/validate.py
"""
import json
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
MOD = "spectral_ascension"
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sa_paths import spectrum_jar  # noqa: E402
JAR = sys.argv[1] if len(sys.argv) > 1 else spectrum_jar()

# ---------- Tier ----------
# Materiale ATM (ingot) e prefisso degli id = nome del tier.
TIERS = {
    "t6": {
        "prefix": "trichromatic", "ingot": "c:ingots/allthemodium",
        "name_en": "Trichromatic",
        # Aggettivo italiano per genere/numero: m, f, mp (maschile plurale), fp.
        "name_it": {"m": "tricromatico", "f": "tricromatica", "mp": "tricromatici", "fp": "tricromatiche"},
        "entry": {"x": 0, "y": 3, "parent": "spectrum:equipment/tools_and_armor/bedrock_tools"},
        "entry_name_en": "Trichromatic Equipment", "entry_name_it": "Equipaggiamento tricromatico",
        "page0_en": "Bedrock was only the beginning. Deep in the ancient cities I found a golden metal, "
                    "[#](bb00bb)Allthemodium[#](), and I could not leave it alone. In a [Fusion "
                    "Shrine](entry://general/fusion_shrine) filled with "
                    "[Dragonrot](entry://dimension/dragonrot) it drank in the three pigments as if it "
                    "had been waiting for them.\\\n\\\nBedrock's stubbornness and the magic of "
                    "[#](bb00bb)Allthemodium[#]() in the same piece: it knows no wear, and no "
                    "enchantment has to guard it any more. I may have outdone myself.\\\n\\\n*Three "
                    "colors, one metal.*",
        "page0_it": "La bedrock era solo l'inizio. Nelle profondità delle ancient city ho trovato un "
                    "metallo dorato, l'[#](bb00bb)allthemodium[#](), e non riuscivo a lasciarlo stare. "
                    "In una [Fusion Shrine](entry://general/fusion_shrine) piena di "
                    "[Dragonrot](entry://dimension/dragonrot) ha assorbito i tre pigmenti come se li "
                    "stesse aspettando.\\\n\\\nLa testardaggine della bedrock e la magia "
                    "dell'[#](bb00bb)allthemodium[#]() nello stesso pezzo: non conosce usura, e nessun "
                    "incanto deve più proteggerlo. Forse mi sono superato.\\\n\\\n*Tre colori, un solo "
                    "metallo.*",
    },
    # T7: tema nero (onice).
    # Ogni pezzo si fa dal pezzo T6 corrispondente (base) più vibranium, con la stessa macchina e lo stesso schema.
    "t7": {
        "prefix": "umbral", "ingot": "c:ingots/vibranium",
        "name_en": "Umbral",
        "name_it": {"m": "umbrale", "f": "umbrale", "mp": "umbrali", "fp": "umbrali"},
        # Accanto alla voce T6 (0,3), che è anche il genitore: la linea nel libro mostra la catena dei tier.
        "entry": {"x": 1, "y": 3, "parent": "spectrum:equipment/spectral_ascension_t6_equipment"},
        # Lucchetto del tier: il tier precedente (checklist C: T6 -> T7), che porta con sé il Pedestal Moonstone.
        "requires_tier": "t6",
        # Nome e prima pagina della voce. Diario in prima persona.
        "entry_name_en": "Umbral Equipment", "entry_name_it": "Equipaggiamento umbrale",
        "page0_en": "Allthemodium has relatives. In the Nether I found a green one, "
                    "[#](bb00bb)Vibranium[#](), and when I held it up to the light it *drank* it, the "
                    "way [Onyx](entry://general/onyx_shards) does: a metal that keeps a little of the "
                    "dark inside.\\\n\\\n*Whatever it drinks, it keeps.*",
        "page0_it": "L'allthemodium ha dei parenti. Nel nether ne ho trovato uno verde, il "
                    "[#](bb00bb)vibranium[#](), e quando l'ho alzato verso la luce l'ha *bevuta*, come "
                    "fa l'[onice](entry://general/onyx_shards): un metallo che trattiene dentro un po' "
                    "di buio.\\\n\\\n*Quello che beve, lo tiene.*",
    },
    # T8: tema bianco (moonstone). Dal 2026-11-19 tutti i pezzi alla Fusion Shrine.
    # Ogni pezzo si fa dal pezzo T7 corrispondente (base) più unobtainium e polvere di moonstone.
    "t8": {
        "prefix": "argent", "ingot": "c:ingots/unobtainium",
        "name_en": "Argent",
        "name_it": {"m": "argenteo", "f": "argentea", "mp": "argentei", "fp": "argentee"},
        # Accanto alla voce T7 (1,3), che è il genitore: la catena dei tier continua nel libro.
        "entry": {"x": 2, "y": 3, "parent": f"spectrum:equipment/{MOD}_t7_equipment"},
        # Lucchetto del tier: il T7 (checklist C: T7 -> T8) e, come da ricerca/04 §5.1, gli attrezzi glass crest.
        "requires_tier": "t7",
        "extra_unlocks": ["spectrum:unlocks/malachite/glass_crest_tools"],
        "entry_name_en": "Argent Equipment", "entry_name_it": "Equipaggiamento argenteo",
        "page0_en": "The dark kept everything I gave it, but gave nothing back. Then, in the End, I "
                    "found a violet metal, [#](bb00bb)Unobtainium[#](), and it does the opposite: hold "
                    "it under the moon and it *returns* the light, pale and whole, the way "
                    "[Moonstone](entry://general/moonstone_shards) does.\\\n\\\n*The shadow is still in "
                    "there. Now it shines.*",
        "page0_it": "Il buio teneva tutto quello che gli davo, ma non restituiva niente. Poi nell'end "
                    "ho trovato un metallo viola, l'[#](bb00bb)unobtainium[#](), che fa il contrario: "
                    "tenuto sotto la luna *restituisce* la luce, pallida e intera, come fa la "
                    "[moonstone](entry://general/moonstone_shards).\\\n\\\n*L'ombra è ancora lì dentro. "
                    "Adesso brilla.*",
    },
    # T9 = tier Alloy «Prismatic» (SATier.ALLOY in Java; qui "t9" come nelle cartelle delle texture). Tema prismatico:
    # Ogni pezzo si fa alla Fusion Shrine (dal 2026-11-19) dal pezzo T8 (base) più 1 lingotto di
    # ciascuna delle 3 leghe di Allthemodium (ricerca/README.md «Materiali per tier», ricerca/14): niente Piglich Heart
    # come ingrediente (decisione dell'utente 2026-11-18), niente aste (le leghe hanno solo lingotto, polvere e
    # blocco). "ingot" = ingrediente di riparazione nominale di SATier.ALLOY; "alloys" = le 3 leghe della ricetta e
    # del lucchetto. RICETTE PROVVISORIE: T7/T8/T9 aspettano le liste dell'utente (PASSAGGIO.md, «Da fare» n. 2).
    "t9": {
        "prefix": "prismatic", "ingot": "c:ingots/unobtainium_allthemodium_alloy",
        "alloys": ["c:ingots/vibranium_allthemodium_alloy", "c:ingots/unobtainium_allthemodium_alloy",
                   "c:ingots/unobtainium_vibranium_alloy"],
        "name_en": "Prismatic",
        "name_it": {"m": "prismatico", "f": "prismatica", "mp": "prismatici", "fp": "prismatiche"},
        # Accanto alla voce T8 (2,3), che è il genitore: la catena dei tier continua nel libro.
        "entry": {"x": 3, "y": 3, "parent": f"spectrum:equipment/{MOD}_t8_equipment"},
        # Lucchetto del tier (ricerca/04 §5.1): il T8 e UNO QUALSIASI dei tre lingotti di lega (OR). Gate: vedi gate_path().
        "requires_tier": "t8",
        "entry_name_en": "Prismatic Equipment", "entry_name_it": "Equipaggiamento prismatico",
        "page0_en": "Three metals, and I kept them apart as if they were rivals. Melted two by two they stop fighting: "
                    "now the light that hits them splits into *every* color at once.\\\n\\\n"
                    "*Every color, all of them in one place.*",
        "page0_it": "Tre metalli, e li ho tenuti separati come se fossero rivali. Fusi a due a due smettono di "
                    "combattersi: ora la luce che li colpisce si apre in *tutti* i colori insieme.\\\n\\\n"
                    "*Tutti i colori, in un posto solo.*",
    },
}

# ---------- Oggetti ----------
# kind: tipo di attrezzo o pezzo d'armatura (decide tag, modello e pattern). base: oggetto Spectrum da consumare
# nella ricetta (alla Fusion Shrine è il PRIMO ingrediente). fusion_extras (facoltativo): altri oggetti
# di Spectrum subito dopo la base. Se hanno un advancement di sblocco (EXTRA_UNLOCKS), l'advancement dell'oggetto lo
# richiede (checklist §A/§B).
# it_full (facoltativo): nome italiano completo quando l'accordo non segue "<nome> <tier>" (eccezioni all'accordo automatico).
# enchantments: quelli con cui esce l'oggetto. DEVONO coincidere con SAItems.java (lo verifica il GameTest).
#
# T6 (riscritto su indicazione dell'utente, 2026-11-18): TUTTO alla Fusion Shrine con Dragonrot. Ogni ricetta ha la
# base (bedrock o glass crest), gli eventuali accessori, `allthemodium` lingotti di allthemodium, `bedrock_dust`
# Shattered Bedrock (spectrum:bedrock_dust) e 32 polveri di topazio, ametista e citrino (FUSION["t6"]). Massimo 7
# ingredienti, liquido escluso (FusionShrineBlockEntity ha 7 slot): lo controllano gen_fusion_recipe e validate.py.
# copy_components su tutte e 15 (le basi bedrock conservano i loro incantesimi). Tempo e xp: FUSION_TIME_XP.
#
# Tempo (tick) e xp di TUTTE le ricette Fusion Shrine, per tier e classe (decisione dell'utente 2026-11-23):
# "pesanti" = workstaff, ultra greatsword, bident, balestra e mazza (dal 2026-11-25); "leggeri" = gli altri 11 pezzi.
FUSION_HEAVY_KINDS = {"workstaff", "ultra_greatsword", "bident", "crossbow", "mace"}
FUSION_TIME_XP = {  # tier: {classe: (tick, xp)}
    "t6": {"light": (1600, 24.0), "heavy": (2000, 48.0)},
    "t7": {"light": (1600, 24.0), "heavy": (2000, 48.0)},
    "t8": {"light": (2000, 48.0), "heavy": (2400, 64.0)},
    "t9": {"light": (2000, 48.0), "heavy": (2400, 64.0)},
}
OBJECTS = [
    # Workstaff: è il piccone di ogni tier (decisione di design). Upgrade della workstaff glass crest alla Fusion
    # Shrine con copy_components (vedi FUSION): conserva incantesimi, area di scavo e opzioni del menu.
    # Fortune è la selezione di default del menu, come la workstaff di Spectrum che esce con Fortune IV.
    {"tier": "t6", "kind": "workstaff", "machine": "fusion", "base": "spectrum:glass_crest_workstaff",
     "copy_components": True, "allthemodium": 6, "bedrock_dust": 6,
     "enchantments": {"minecraft:efficiency": 7, "minecraft:fortune": 6},
     "en": "Workstaff", "it": "Workstaff",
     "guide_en": "My Glass Crest Workstaff went into the fusion and came out greedier: every vein I "
                 "open gives me more than I expected. I have stopped counting what I carry home.",
     "guide_it": "La mia workstaff glass crest è entrata nella fusione ed è uscita più avida: ogni vena "
                 "che apro mi rende più di quanto mi aspettassi. Ho smesso di contare quello che porto "
                 "a casa."},
    # Oggetti speciali: upgrade alla Fusion Shrine delle versioni glass crest, come la workstaff.
    {"tier": "t6", "kind": "ultra_greatsword", "machine": "fusion", "base": "spectrum:glass_crest_ultra_greatsword",
     "copy_components": True, "allthemodium": 8, "bedrock_dust": 8,
     "enchantments": {"minecraft:sweeping_edge": 6},
     "en": "Ultra Greatsword", "it": "Ultra spadone",
     "guide_en": "The Glass Crest Ultra Greatsword gained reach. Enemies I used to call out of range "
                 "are not any more, and when I slam it into the ground, everything around me goes "
                 "flying. I should warn the neighbors.",
     "guide_it": "Lo spadone glass crest ha guadagnato portata. I nemici che prima ritenevo fuori tiro "
                 "ora non lo sono più, e quando lo abbatto a terra tutto quello che ho intorno vola "
                 "via. Dovrei avvisare i vicini."},
    {"tier": "t6", "kind": "crossbow", "machine": "fusion", "base": "spectrum:glass_crest_crossbow",
     "copy_components": True, "allthemodium": 6, "bedrock_dust": 6,
     "enchantments": {"minecraft:quick_charge": 3, "minecraft:piercing": 6},
     "en": "Crossbow", "it": "Balestra",
     "guide_en": "The Glass Crest Crossbow came out of the fusion docile: it loads in no time, and the "
                 "bolts fly so straight that I almost feel sorry for whatever is at the end of them.",
     "guide_it": "La balestra glass crest è uscita dalla fusione docile: si carica in un attimo, e i "
                 "dardi volano così dritti che quasi mi dispiace per chi si trova dall'altra parte."},
    # Bident: fonde i due glass crest (decisione di design). Il Ferocious è il primo ingrediente (copy_components copia
    # da lì), il Fractal il secondo (fusion_extras, letto da FusionShrineRecipeMixin). Modalità scelte dal menu (SABident, BidentMenu).
    {"tier": "t6", "kind": "bident", "machine": "fusion", "base": "spectrum:ferocious_glass_crest_bident",
     "fusion_extras": ["spectrum:fractal_glass_crest_bident"],
     "copy_components": True, "allthemodium": 8, "bedrock_dust": 8,
     "enchantments": {"minecraft:impaling": 8},
     "en": "Bident", "it": "Bidente",
     "guide_en": "I melted a Ferocious Bident and a Fractal Bident into one. No more choosing which of "
                 "the two to carry before I leave: I choose on the spot.",
     "guide_it": "Ho fuso un bidente Ferocious e uno Fractal in uno solo. Non devo più scegliere quale "
                 "dei due portarmi prima di partire: scelgo sul momento."},
    {"tier": "t6", "kind": "axe", "machine": "fusion", "base": "spectrum:bedrock_axe",
     "allthemodium": 6, "bedrock_dust": 6,
     "enchantments": {"minecraft:efficiency": 7},
     "en": "Axe", "it": "Ascia",
     "guide_en": "My Bedrock Axe, reborn. Trees and foes alike go down before I have finished the "
                 "swing, and I am slowly running out of forests to try it on.",
     "guide_it": "La mia ascia di bedrock, rinata. Alberi e nemici vanno giù prima che io finisca il "
                 "colpo, e le foreste su cui provarla stanno finendo."},
    {"tier": "t6", "kind": "shovel", "machine": "fusion", "base": "spectrum:bedrock_shovel",
     "allthemodium": 4, "bedrock_dust": 4,
     "enchantments": {"minecraft:efficiency": 7},
     "en": "Shovel", "it": "Pala",
     "guide_en": "I barely push it into the ground and whole mountains of earth are already gone. Note "
                 "to self: never point it toward my own house.",
     "guide_it": "La spingo appena nel terreno e intere montagne di terra sono già sparite. Appunto per "
                 "me: mai puntarla verso casa mia."},
    {"tier": "t6", "kind": "hoe", "machine": "fusion", "base": "spectrum:bedrock_hoe",
     "allthemodium": 4, "bedrock_dust": 4,
     "enchantments": {"minecraft:fortune": 6},
     "en": "Hoe", "it": "Zappa",
     "guide_en": "Every harvest I gather with it is richer than the last. I have started planting more just to see "
                 "how far it goes.",
     "guide_it": "Ogni raccolto che faccio con lei è più ricco del precedente. Ho iniziato a piantare di più solo "
                 "per vedere fin dove arriva."},
    {"tier": "t6", "kind": "sword", "machine": "fusion", "base": "spectrum:bedrock_sword",
     "allthemodium": 6, "bedrock_dust": 6,
     "enchantments": {"minecraft:sharpness": 7},
     "en": "Sword", "it": "Spada",
     "guide_en": "No whetstone could ever give it this edge, and it will never need one: it does not dull.",
     "guide_it": "Nessuna pietra per affilare potrebbe darle questo filo, e non ne avrà mai bisogno: non si smussa."},
    {"tier": "t6", "kind": "bow", "machine": "fusion", "base": "spectrum:bedrock_bow",
     "allthemodium": 6, "bedrock_dust": 6,
     "enchantments": {"minecraft:power": 7},
     "en": "Bow", "it": "Arco",
     "guide_en": "It keeps the steady aim and the long sight of the Bedrock Bow, but now its arrows "
                 "strike with a force that surprises even me. The skeletons have stopped looking so "
                 "sure of themselves.",
     "guide_it": "Tiene la mira salda e la vista lunga dell'arco di bedrock, ma ora le frecce "
                 "colpiscono con una forza che sorprende anche me. Gli scheletri hanno smesso di "
                 "sembrare così sicuri di sé."},
    {"tier": "t6", "kind": "fishing_rod", "machine": "fusion", "base": "spectrum:bedrock_fishing_rod",
     "allthemodium": 4, "bedrock_dust": 4,
     "enchantments": {"minecraft:luck_of_the_sea": 6, "minecraft:lure": 3},
     "en": "Fishing Rod", "it": "Canna da pesca",
     "guide_en": "Like the Bedrock one it fishes even in [#](bb00bb)Lava[#](), and the sea has become "
                 "far more generous with me. I am less sure about the Lava's motives.",
     "guide_it": "Come quella di bedrock pesca anche nella [#](bb00bb)lava[#](), e il mare è diventato "
                 "molto più generoso con me. Sulle intenzioni della lava ho qualche dubbio."},
    {"tier": "t6", "kind": "shears", "machine": "fusion", "base": "spectrum:bedrock_shears",
     "allthemodium": 2, "bedrock_dust": 2,
     "enchantments": {"minecraft:efficiency": 7},
     "en": "Shears", "it": "Cesoie",
     "guide_en": "Wool, leaves, cobwebs: they cut through everything as if it were not there. The sheep "
                 "have not noticed yet.",
     "guide_it": "Lana, foglie, ragnatele: tagliano tutto come se non fossero lì. Le pecore non se ne "
                 "sono ancora accorte."},
    # Mazza (2026-11-25, 16° oggetto del tier): upgrade della NOSTRA mazza di bedrock (BEDROCK_MACE qui sotto: Spectrum
    # non ne ha una). Oggetto pesante: tempo/xp della classe "heavy" e quantità come lo spadone e il bident (8 + 8).
    # Wind Burst: bedrock IV, poi la regola del tetto ATM10 VIII (2026-11-27): T6 VI, T7 VII, T8 VIII, T9 X. TESTI: BOZZE da far
    # rivedere all'utente (design/testi_mace.md).
    {"tier": "t6", "kind": "mace", "machine": "fusion", "base": "spectral_ascension:bedrock_mace",
     "copy_components": True, "allthemodium": 8, "bedrock_dust": 8,
     "enchantments": {"minecraft:wind_burst": 6},
     "en": "Mace", "it": "Mazza",
     "guide_en": "My Bedrock Mace drank in the three pigments too. It falls heavier than before, and "
                 "the wind it raises lifts me higher. My knees are not so sure about this.",
     "guide_it": "Anche la mia mazza di bedrock ha assorbito i tre pigmenti. Cade più pesante di prima, "
                 "e il vento che solleva mi porta più in alto. Le mie ginocchia non sono troppo "
                 "convinte."},
    # Armatura: gli accessori Azure Dike della ricetta tornano come Dike del set completo (SAArmorSet).
    {"tier": "t6", "kind": "helmet", "machine": "fusion", "base": "spectrum:bedrock_helmet",
     "fusion_extras": ["spectrum:puff_circlet"], "allthemodium": 5, "bedrock_dust": 5,
     "enchantments": {"minecraft:projectile_protection": 9},
     "en": "Helmet", "it": "Elmo",
     "guide_en": "I set a [Puff Circlet](entry://equipment/trinkets/puff_circlet) into the Bedrock "
                 "Helmet, and it looks as if it was always meant to be there.",
     "guide_it": "Ho incastonato un [Puff Circlet](entry://equipment/trinkets/puff_circlet) nell'elmo "
                 "di bedrock, e sembra che sia sempre stato destinato a stare lì."},
    {"tier": "t6", "kind": "chestplate", "machine": "fusion", "base": "spectrum:bedrock_chestplate",
     "fusion_extras": ["spectrum:azure_dike_ring"], "allthemodium": 8, "bedrock_dust": 8,
     "enchantments": {"minecraft:protection": 6},
     "en": "Chestplate", "it": "Corazza",
     "guide_en": "An [Azure Dike Ring](entry://equipment/trinkets/azure_dike_equipment) went into this "
                 "one. It shields me from every kind of harm, and the bedrock cape still falls from my "
                 "shoulders.",
     "guide_it": "In questa è finito un [Azure Dike "
                 "Ring](entry://equipment/trinkets/azure_dike_equipment). Mi protegge da ogni tipo di "
                 "danno, e dalle mie spalle scende ancora il mantello di bedrock."},
    {"tier": "t6", "kind": "leggings", "machine": "fusion", "base": "spectrum:bedrock_leggings",
     "fusion_extras": ["spectrum:azure_dike_belt"], "allthemodium": 7, "bedrock_dust": 7,
     "enchantments": {"minecraft:blast_protection": 7},
     "en": "Leggings", "it": "Gambali",
     "guide_en": "With an [Azure Dike Belt](entry://equipment/trinkets/azure_dike_equipment) inside, "
                 "explosions have lost almost all their bite. I have caught myself standing a little "
                 "too close to things that go bang, just to check.",
     "guide_it": "Con dentro un [Azure Dike Belt](entry://equipment/trinkets/azure_dike_equipment), le "
                 "esplosioni hanno perso quasi tutta la loro forza. Mi sono sorpreso a stare un po' "
                 "troppo vicino a cose che fanno bum, giusto per controllare."},
    # Stivali: niente Shattered Bedrock, al suo posto lo Shieldgrasp Amulet e l'Azuresque Dike Core (1 + 2 + 1 + 3 = 7).
    {"tier": "t6", "kind": "boots", "machine": "fusion", "base": "spectrum:bedrock_boots",
     "fusion_extras": ["spectrum:shieldgrasp_amulet", "spectrum:azuresque_dike_core"], "allthemodium": 4, "bedrock_dust": 0,
     "enchantments": {"minecraft:fire_protection": 7},
     "en": "Boots", "it": "Stivali",
     "guide_en": "A [Shieldgrasp Amulet](entry://equipment/trinkets/azure_dike_equipment) and an "
                 "[Azuresque Dike Core](entry://equipment/trinkets/azuresque_dike_core) went into "
                 "these. Fire and [#](bb00bb)Lava[#]() hardly frighten me anymore.\\\nThe Shieldgrasp "
                 "Amulet's Ink stayed in the boots, and for now I can keep filling them up.",
     "guide_it": "Qui dentro sono finiti uno [Shieldgrasp "
                 "Amulet](entry://equipment/trinkets/azure_dike_equipment) e un [Azuresque Dike "
                 "Core](entry://equipment/trinkets/azuresque_dike_core). Fuoco e [#](bb00bb)lava[#]() "
                 "non mi fanno quasi più paura.\\\nL'Ink dello Shieldgrasp Amulet è rimasto negli "
                 "stivali, e posso continuare a riempirli per ora."},
]

# Incantesimo principale di ogni oggetto (2026-11-27, regola utente): T6 tetto ATM10 - 2, T7 tetto - 1, T8 tetto, T9 tetto + 2
# (tetto = SAEnchantCap.ATM10_MAX; workstaff: fortune ed efficiency entrambi principali). Secondari invariati.
# T7 (2026-11-19): TUTTI e 15 alla Fusion Shrine con Dragonrot (pezzo T6 + vibranium + polvere di onice).
# T8 (2026-11-19): idem, con pezzo T7 + unobtainium + polvere di moonstone (T8_SPEC).
# T9 (2026-11-19): idem, con pezzo T8 + un lingotto per lega + Colorful Shooting Star o Pure Diamond + Stardust (T9_SPEC). Gli
# incantesimi del T9 sono in T9_ENCHANTMENTS.
# kind: (lingotti di vibranium, polvere di onice, incantesimi). Tempo e xp: FUSION_TIME_XP. Quantità decise dall'utente.
T7_SPEC = {
    # Workstaff: + Foundry dal T7 (menu nostro, SATools.Workstaff / WorkstaffOption; 2026-11-19).
    "workstaff": (8, 64, {"minecraft:fortune": 7, "minecraft:efficiency": 8, "spectrum:foundry": 1}),
    "axe": (8, 64, {"minecraft:efficiency": 8}),
    "shovel": (4, 32, {"minecraft:efficiency": 8}),
    "hoe": (4, 32, {"minecraft:fortune": 7}),
    "sword": (6, 48, {"minecraft:sharpness": 8}),
    "bow": (6, 48, {"minecraft:power": 8}),
    "fishing_rod": (4, 32, {"minecraft:luck_of_the_sea": 7, "minecraft:lure": 4}),
    "shears": (2, 16, {"minecraft:efficiency": 8}),
    "mace": (8, 64, {"minecraft:wind_burst": 7}),
    "ultra_greatsword": (8, 64, {"minecraft:sweeping_edge": 7}),
    "crossbow": (6, 48, {"minecraft:piercing": 7, "minecraft:quick_charge": 4}),
    "bident": (8, 64, {"minecraft:impaling": 9}),
    "helmet": (5, 32, {"minecraft:projectile_protection": 10}),
    "chestplate": (8, 64, {"minecraft:protection": 7}),
    "leggings": (7, 64, {"minecraft:blast_protection": 8}),
    "boots": (4, 32, {"minecraft:feather_falling": 10}),  # G1: Fire Protection solo sul T6, dal T7 Feather Falling
}
# kind: (lingotti di unobtainium, polvere di moonstone, incantesimi). Tempo e xp: FUSION_TIME_XP. Quantità decise dall'utente.
T8_SPEC = {
    # Workstaff: Foundry + Inventory Insertion dal T8 (2026-11-19).
    "workstaff": (8, 64, {"minecraft:fortune": 8, "minecraft:efficiency": 9, "spectrum:foundry": 1,
                          "spectrum:inventory_insertion": 1}),
    "axe": (8, 64, {"minecraft:efficiency": 9}),
    "shovel": (4, 32, {"minecraft:efficiency": 9}),
    "hoe": (4, 32, {"minecraft:fortune": 8}),
    "sword": (6, 48, {"minecraft:sharpness": 9}),
    "bow": (6, 48, {"minecraft:power": 9}),
    "fishing_rod": (4, 32, {"minecraft:luck_of_the_sea": 8, "minecraft:lure": 5}),
    "shears": (2, 16, {"minecraft:efficiency": 9}),
    "mace": (8, 64, {"minecraft:wind_burst": 8}),
    "ultra_greatsword": (8, 64, {"minecraft:sweeping_edge": 8}),
    # Balestra: Quick Charge IV (con V la carica era istantanea) + Sniping I di Spectrum (2026-11-20).
    "crossbow": (6, 48, {"minecraft:piercing": 8, "minecraft:quick_charge": 4, "spectrum:sniping": 1}),
    "bident": (8, 64, {"minecraft:impaling": 10}),
    "helmet": (5, 32, {"minecraft:projectile_protection": 11}),
    # Corazza: + Inexorable I di Spectrum, dal libro fuso nella ricetta (T8_EXTRAS, 2026-12-02).
    "chestplate": (8, 64, {"minecraft:protection": 8, "spectrum:inexorable": 1}),
    "leggings": (7, 64, {"minecraft:blast_protection": 9}),
    "boots": (4, 32, {"minecraft:feather_falling": 11}),
}
# kind: (Colorful Shooting Star, Pure Diamond, Stardust). Tempo e xp: FUSION_TIME_XP. Quantità decise dall'utente; gli incantesimi sono T9_ENCHANTMENTS.
# 2026-12-04: stelle variante B (1 sui 5 pezzi speciali e sui 4 d'armatura = 9 in tutto, nessuna sui 7 attrezzi semplici, che
# usano invece Pure Diamond: 23 in tutto). Per tornare a 2 stelle su un pezzo basta cambiare il primo numero, con due limiti (ogni stella è uno slot, massimo 7 alla Fusion Shrine): gli stivali hanno già 7 slot col Ring of Aerial Grace (niente seconda stella) e gli attrezzi col Pure Diamond ne hanno 6 (al più 1 stella in più).
T9_SPEC = {
    "workstaff": (1, 0, 32),
    "ultra_greatsword": (1, 0, 32),
    "bident": (1, 0, 32),
    "crossbow": (1, 0, 24),
    "axe": (0, 4, 32),
    "shovel": (0, 3, 16),
    "hoe": (0, 3, 16),
    "sword": (0, 4, 24),
    "bow": (0, 4, 24),
    "fishing_rod": (0, 3, 16),
    "shears": (0, 2, 8),
    "mace": (1, 0, 32),
    "helmet": (1, 0, 20),
    "chestplate": (1, 0, 32),
    "leggings": (1, 0, 28),
    "boots": (1, 0, 16),
}
# Incantesimi del T9 (Alloy): incantesimo principale = tetto ATM10 + 2 (regola utente 2026-11-27, per tutti gli
# oggetti: T6 tetto - 2, T7 tetto - 1, T8 tetto, T9 tetto + 2; tetto = SAEnchantCap.ATM10_MAX). Gli incantesimi
# secondari (Quick Charge, Sniping, Lure, Foundry, Inventory Insertion) restano come prima. DEVONO coincidere con SAItems.PRISMATIC_*.
T9_ENCHANTMENTS = {
    # Workstaff: fortune ed efficiency contano entrambi come principali; + Foundry e Inventory Insertion come il T8.
    "workstaff": {"minecraft:fortune": 10, "minecraft:efficiency": 11, "spectrum:foundry": 1,
                  "spectrum:inventory_insertion": 1},
    "ultra_greatsword": {"minecraft:sweeping_edge": 10},
    # Balestra: Quick Charge IV + Sniping II di Spectrum (2026-11-20).
    "crossbow": {"minecraft:piercing": 10, "minecraft:quick_charge": 4, "spectrum:sniping": 2},
    "bident": {"minecraft:impaling": 12},
    "axe": {"minecraft:efficiency": 11},
    "shovel": {"minecraft:efficiency": 11},
    "hoe": {"minecraft:fortune": 10},
    "sword": {"minecraft:sharpness": 11},
    "bow": {"minecraft:power": 11},
    "fishing_rod": {"minecraft:luck_of_the_sea": 10, "minecraft:lure": 5},
    "shears": {"minecraft:efficiency": 11},
    "mace": {"minecraft:wind_burst": 10},
    "helmet": {"minecraft:projectile_protection": 13},
    "chestplate": {"minecraft:protection": 10},
    "leggings": {"minecraft:blast_protection": 11},
    "boots": {"minecraft:feather_falling": 13},
}

# ---------- Livelli senza Apothic Enchanting (ricerca/03) ----------
# Le tabelle sopra (T6 in OBJECTS, T7_SPEC, T8_SPEC, T9_ENCHANTMENTS) sono i livelli CON Apothic (tetto ATM10 - 2 / - 1 / 0 / + 2):
# invariate. Senza Apothic l'incantesimo principale parte dal livello che ha sul pezzo di Spectrum da cui si fa l'oggetto T6
# (+1), poi T7 = T6 + 1, T8 = T7 + 1, T9 = T8 + 2; il tetto di un incantesimo principale è il livello T8 più alto fra i nostri oggetti.
# Livelli sui pezzi di Spectrum 1.13.0 (jar Gradle: ricetta data/spectrum/recipe/fusion_shrine/bedrock/<pezzo>.json, result
# components; glass crest: getDefaultEnchantments di MalachiteCrossbowItem, GreatswordItem, WorkstaffItem, MalachiteBidentItem, che
# le ricette malachite/glass_crest_*.json ereditano con copy_components). La mazza parte dalla NOSTRA mazza di bedrock
# (BEDROCK_MACE, Wind Burst IV). Dove il pezzo non ha l'incantesimo vale il massimo vanilla (workstaff: Efficiency V).
# DEVE coincidere con SAEnchantLevels.PLAIN_BASE (lo controlla validate.py; il GameTest enchant_base_levels_match_spectrum
# confronta questi numeri con gli oggetti veri di Spectrum).
SPECTRUM_BASE_LEVELS = {
    "workstaff": {"fortune": 4},
    "ultra_greatsword": {"sweeping_edge": 4},
    "crossbow": {"piercing": 5},
    "bident": {"impaling": 6},
    "axe": {"efficiency": 6},
    "shovel": {"efficiency": 6},
    "hoe": {"fortune": 4},
    "sword": {"sharpness": 6},
    "bow": {"power": 6},
    "fishing_rod": {"luck_of_the_sea": 4},
    "shears": {"efficiency": 6},
    "mace": {"wind_burst": 4},
    "helmet": {"projectile_protection": 5},
    "chestplate": {"protection": 5},
    "leggings": {"blast_protection": 5},
    "boots": {"fire_protection": 5},  # Feather Falling (T7+): gli stivali bedrock non ce l'hanno, parte dal massimo vanilla (IV)
}
# Incantesimi principali per oggetto (quelli a cui si applica la regola del tetto; i secondari restano come sono).
MAIN_ENCHANTMENTS = {
    "workstaff": ["fortune", "efficiency"], "ultra_greatsword": ["sweeping_edge"], "crossbow": ["piercing"],
    "bident": ["impaling"], "axe": ["efficiency"], "shovel": ["efficiency"], "hoe": ["fortune"],
    "sword": ["sharpness"], "bow": ["power"], "fishing_rod": ["luck_of_the_sea"], "shears": ["efficiency"],
    "mace": ["wind_burst"], "helmet": ["projectile_protection"], "chestplate": ["protection"],
    "leggings": ["blast_protection"], "boots": ["fire_protection", "feather_falling"],  # G1: Fire Protection solo T6, Feather Falling dal T7
}
PLAIN_STEP = {"t6": 1, "t7": 2, "t8": 3, "t9": 5}      # senza Apothic: livello base + scarto
APOTHIC_STEP = {"t6": -2, "t7": -1, "t8": 0, "t9": 2}  # con Apothic: tetto ATM10 + scarto


def plain_base(kind, ench):
    """Livello di partenza senza Apothic: quello del pezzo di Spectrum, o il massimo vanilla se non ce l'ha."""
    return SPECTRUM_BASE_LEVELS[kind].get(ench, VANILLA_MAX[ench])


def plain_level(kind, ench, tier):
    return plain_base(kind, ench) + PLAIN_STEP[tier]


def plain_caps():
    """Tetto senza Apothic per ogni incantesimo principale: il livello T8 più alto fra gli oggetti che lo hanno principale."""
    caps = {}
    for kind, enchs in MAIN_ENCHANTMENTS.items():
        for ench in enchs:
            caps[ench] = max(caps.get(ench, 0), plain_level(kind, ench, "t8"))
    return caps


def atm10_max():
    """La tabella ATM10 di SAEnchantCap.java (Map.entry("nome", n)): unica fonte, qui solo letta."""
    path = os.path.join(ROOT, "src", "main", "java", "cromocon", "spectralascension", "item", "SAEnchantCap.java")
    with open(path, encoding="utf-8") as f:
        return {k: int(v) for k, v in re.findall(r'Map\.entry\("(\w+)", (\d+)\)', f.read())}


def check_levels():
    """I livelli CON Apothic scritti nelle tabelle devono essere tetto ATM10 + scarto (come fa SAEnchantLevels in Java)."""
    atm = atm10_max()
    # OBJECTS contiene tutti e quattro i tier (T7-T9 derivati da T7_SPEC, T8_SPEC, T9_ENCHANTMENTS).
    per_tier = {t: {o["kind"]: o["enchantments"] for o in OBJECTS if o["tier"] == t} for t in ("t6", "t7", "t8", "t9")}
    for tier, by_kind in per_tier.items():
        for kind, enchs in MAIN_ENCHANTMENTS.items():
            for ench in enchs:
                if kind == "boots" and (ench == "fire_protection") != (tier == "t6"):
                    continue  # G1: stivali T6 Fire Protection, T7+ Feather Falling
                got = by_kind[kind][f"minecraft:{ench}"]
                want = atm[ench] + APOTHIC_STEP[tier]
                assert got == want, f"{tier} {kind} {ench}: {got} nelle tabelle, tetto ATM10 + scarto = {want}"


# ---------- T7 Umbral ----------
# Un pezzo per ogni pezzo T6, un tier sopra: stessa macchina, con il pezzo T6 come base (primo
# ingrediente alla Fusion Shrine) e i lingotti di vibranium. Gli accessori Dike
# dell'armatura T6 non tornano: sono già nel pezzo T6. Alla Fusion Shrine copy_components porta con sé incantesimi, area di scavo e, per il
# bident, modalità e set di incantesimi (FusionShrineRecipeMixin non interviene: il primo ingrediente è già un bident
# nostro). Incantesimi: regola del tetto ATM10 (tetto - 1, vedi sopra T7_SPEC).
# TODO Alloy (Prismatic): quando si crea il tier, SATier.ALLOY ha già freeAoE = true (area della workstaff senza Ink,
# SATools.Workstaff.hasFreeAoE) e il bonus danno per tier (vedi SATier): scrivere nel testo del libro dell'Alloy che
# l'area è gratis (chiave lang item.<mod>.workstaff.aoe_free già presente). T6, T7 e T8 restano a pagamento.
# Workstaff T7+: menu nostro (2026-11-19, ricerca/13) con Foundry (T7), area 7x7 a 9 White Ink per blocco (T7/T8),
# Inventory Insertion (T8) e area 9x9 gratis (Alloy). Lingua del menu in main() (gui.<mod>.workstaff_menu.*).
T7_GUIDE = {
    "workstaff": ("Stone gives way to it as if it were afraid, and whatever I pull out of the rock "
                  "comes out still warm. I have burned my fingers twice already, and I keep forgetting.",
                  "La pietra le cede come se avesse paura, e quello che estraggo dalla roccia esce "
                  "ancora caldo. Mi sono già scottato le dita due volte, e continuo a dimenticarmene."),
    "ultra_greatsword": ("Lighter than the last one, and yet it reaches farther still. When I slam it "
                         "into the ground, everything near me remembers it was standing too close.",
                         "Più leggero del precedente, eppure arriva ancora più lontano. Quando lo "
                         "abbatto a terra, tutto quello che mi sta intorno si ricorda di essere stato "
                         "troppo vicino."),
    "crossbow": ("It loads faster than ever, and the bolts fly truer. I barely have to aim anymore, "
                 "which is a little worrying: I am no longer sure who is aiming.",
                 "Si carica più in fretta che mai, e i dardi volano più precisi. Quasi non devo più "
                 "prendere la mira, ed è un po' preoccupante: non sono più sicuro di chi stia mirando."),
    "bident": ("Its strikes slip deeper through armor and protection. Whatever my enemies hide behind, "
               "it hardly notices.",
               "I suoi colpi passano più a fondo armature e protezioni. Qualunque cosa i miei nemici "
               "usino per ripararsi, quasi non se ne accorge."),
    "axe": ("It falls like a shadow, and the tree is down before I hear it.",
            "Cade come un'ombra, e l'albero è a terra prima che io lo senta."),
    "shovel": ("The earth opens before it as if it remembered the dark below.",
               "La terra le si apre davanti come se ricordasse il buio di sotto."),
    "hoe": ("The soil it turns gives back more than I ever gave it. I am starting to feel I owe it "
            "something.",
            "Il terreno che rivolta mi restituisce più di quanto gli abbia mai dato. Comincio a sentire "
            "di dovergli qualcosa."),
    "sword": ("Its edge is so dark it seems to cut the light itself. I try not to stare at it.",
              "Il filo è così scuro che sembra tagliare la luce stessa. Cerco di non fissarlo troppo."),
    "bow": ("Its arrows leave the string like shadows, and hit harder than any before them.",
            "Le frecce lasciano la corda come ombre, e colpiscono più forte di tutte quelle di prima."),
    "fishing_rod": ("Water and [#](bb00bb)Lava[#]() give up their treasures to it, a little more "
                    "willingly each time.",
                    "Acqua e [#](bb00bb)lava[#]() le cedono i loro tesori, ogni volta un po' più "
                    "volentieri."),
    "shears": ("They close without a sound, and the cut is already made.",
               "Si chiudono senza un suono, e il taglio è già fatto."),
    "mace": ("It falls from the sky like a shadow, and the gust that follows carries me even higher.",
             "Cade dal cielo come un'ombra, e la folata che segue mi porta ancora più in alto."),
    "helmet": ("Arrows and projectiles slide off it like rain off onyx. I also set an [Ashen "
               "Circlet](entry://equipment/trinkets/ashen_circlet) into it, curious about what it would "
               "do.",
               "Frecce e proiettili ci scivolano sopra come pioggia sull'onice. Ci ho incastonato anche "
               "un [Ashen Circlet](entry://equipment/trinkets/ashen_circlet), curioso di vedere cosa "
               "avrebbe fatto."),
    "chestplate": ("It takes hits I would not have dared to take before, and the cape still flows from "
                   "my shoulders as if nothing had changed.",
                   "Regge colpi che prima non avrei osato prendere, e dalle mie spalle scende ancora il "
                   "mantello come se niente fosse cambiato."),
    "leggings": ("An explosion barely reaches me now. The Creepers have started to look at me with "
                 "something like disappointment.",
                 "Un'esplosione ormai mi arriva appena. I Creeper hanno cominciato a guardarmi con "
                 "qualcosa che somiglia alla delusione."),
    "boots": ("After that mistake in the helmet experiment, my boots felt strange. I did not like this "
              "absence of magic, so I added something I thought fitting: my falls feel gentler.",
              "Dopo quell'errore nell'esperimento dell'elmo mi sembravano strani. Non mi piaceva questa "
              "assenza di magia, così ho aggiunto qualcosa che mi pareva adatto: ora le mie cadute sono "
              "più morbide."),
}


# Accessori/libri fusi dopo il T6 (decisioni utente 2026-12-02), subito dopo la base; "locks" = sblocchi di Spectrum in più.
# Effetti nel codice (SAArmorPowers): Ashen Circlet → set T7+ immune a fuoco e lava; Ring of Aerial Grace → volo del set T9.
# Il libro di Inexorable è un ingrediente con predicato, come il libro di Resonance in
# jar:data/spectrum/recipe/fusion_shrine/malachite/glass_crest_workstaff.json.
INEXORABLE_BOOK = {"item": "minecraft:enchanted_book",
                   "predicates": {"minecraft:stored_enchantments": [{"enchantments": "spectrum:inexorable", "levels": {"min": 1}}]},
                   "preview_components": {"minecraft:stored_enchantments": {"levels": {"spectrum:inexorable": 1}}}}
# Elmo T7: anche gli stivali T6 (decisione utente 2026-12-04): la loro Fire Protection sparisce (l'Ashen Circlet nell'elmo la rende ridondante) e
# FusionShrineRecipeMixin li restituisce senza; copy_components copia solo dal primo ingrediente (l'elmo T6).
T6_BOOTS = f"{MOD}:trichromatic_boots"
# Stivali T7 (decisione utente 2026-12-04): anche un libro di Feather Falling V, esattamente V (min e max): un livello sopra il
# massimo vanilla (IV), quindi solo con l'overenchanting dell'Enchanter (ricetta spectrum:enchantment_upgrade, tetto VI). Il libro
# è consumato; Feather Falling lo danno già i preimpostati (SAEnchantLevels). Lucchetti: l'overenchanting (da noi: Enchanter
# costruito + un oggetto sopra il vanilla, vedi gen_overenchanting_unlock) e la ricetta di upgrade di Feather Falling.
FEATHER_FALLING_BOOK = {"item": "minecraft:enchanted_book",
                        "predicates": {"minecraft:stored_enchantments": [{"enchantments": "minecraft:feather_falling", "levels": {"min": 5, "max": 5}}]},
                        "preview_components": {"minecraft:stored_enchantments": {"levels": {"minecraft:feather_falling": 5}}}}
T7_EXTRAS = {"helmet": (["spectrum:ashen_circlet", T6_BOOTS], []),
             "boots": ([FEATHER_FALLING_BOOK], [("unlocked_unlock_overenchanting_with_enchanter", "spectrum:milestones/unlock_overenchanting_with_enchanter"),
                                                ("unlocked_vanilla_quitoxic", "spectrum:unlocks/enchantments/vanilla_quitoxic")])}
T8_EXTRAS = {"chestplate": ([INEXORABLE_BOOK], [("unlocked_inexorable", "spectrum:unlocks/enchantments/inexorable")])}
# T9: negli stivali, gli unici pezzi con uno slot libero (elmo e stivali hanno 6 ingredienti, corazza e gambali 7).
T9_EXTRAS = {"boots": (["spectrum:ring_of_aerial_grace"], [])}


def _with_extras(row, extras):
    if row["kind"] in extras:
        row["fusion_extras"], row["extra_locks"] = extras[row["kind"]]
    return row


def _t7_row(t6):
    row = {"tier": "t7", "kind": t6["kind"], "base": f"spectral_ascension:{TIERS['t6']['prefix']}_{t6['kind']}",
           "enchantments": dict(T7_SPEC[t6["kind"]][2]), "en": t6["en"], "it": t6["it"],
           "guide_en": T7_GUIDE[t6["kind"]][0], "guide_it": T7_GUIDE[t6["kind"]][1],
           "machine": "fusion", "copy_components": True, "vibranium": T7_SPEC[t6["kind"]][0],
           "onyx": T7_SPEC[t6["kind"]][1]}
    return _with_extras(row, T7_EXTRAS)


OBJECTS += [_t7_row(o) for o in list(OBJECTS) if o["tier"] == "t6"]

# ---------- T8 Argent ----------
# Come il T7, un tier sopra: un pezzo per ogni pezzo T7, TUTTI alla Fusion Shrine con Dragonrot (dal 2026-11-19), con
# il pezzo T7 come base (primo ingrediente), lingotti di unobtainium e polvere di moonstone (T8_SPEC, decisioni dell'utente).
T8_GUIDE = {
    "workstaff": ("Stone parts before it like mist in moonlight, and what it digs never even touches "
                  "the ground: I find it already in my pack. I keep looking at the floor for things I "
                  "already have.",
                  "La pietra le si apre davanti come nebbia al chiaro di luna, e quello che scava non "
                  "tocca nemmeno terra: me lo ritrovo già nello zaino. Continuo a guardare per terra in "
                  "cerca di cose che ho già."),
    "ultra_greatsword": ("When I slam it into the ground it hits harder than ever, and few enemies are "
                         "still standing afterward.",
                         "Quando lo abbatto a terra colpisce più forte che mai, e dopo restano in piedi "
                         "pochi nemici."),
    "crossbow": ("Its bolts leave so fast they seem to arrive before the sound. I have started waiting "
                 "for the thud, just to be sure it happened.",
                 "I dardi partono così veloci che sembrano arrivare prima del suono. Ho iniziato ad "
                 "aspettare il tonfo, solo per essere sicuro che sia successo."),
    "bident": ("Armor and protection hardly seem to slow it down.",
               "Armature e protezioni sembrano rallentarlo a stento."),
    "axe": ("A pale flash, and the tree is already down.",
            "Un lampo pallido, e l'albero è già a terra."),
    "shovel": ("The earth opens before it as if the moon had asked.",
               "La terra le si apre davanti come se gliel'avesse chiesto la luna."),
    "hoe": ("Since I started using this hoe, the harvest keeps surprising me. Maybe I miscounted the "
            "seeds.",
            "Da quando uso questa zappa, il raccolto continua a sorprendermi. Forse ho contato male i "
            "semi."),
    "sword": ("Its edge gleams like moonlight on still water, and cuts just as cleanly.",
              "Il filo brilla come la luna sull'acqua ferma, e taglia altrettanto pulito."),
    "bow": ("Its arrows fly like shards of moonlight, and where they land, things stay down.",
            "Le frecce volano come schegge di luna, e dove arrivano le cose restano a terra."),
    "fishing_rod": ("The bites come sooner now, in water and in [#](bb00bb)Lava[#]() alike; I hardly "
                    "have time to sit down.",
                    "I pesci abboccano prima, in acqua come nella [#](bb00bb)lava[#](); non faccio "
                    "quasi in tempo a sedermi."),
    "shears": ("They close with a glint, and the cut is already made.",
               "Si chiudono con un riflesso, e il taglio è già fatto."),
    "mace": ("A pale flash from above, and the wind throws me back up toward the moon.",
             "Un lampo pallido dall'alto, e il vento mi rilancia su verso la luna."),
    "helmet": ("Arrows and projectiles glance off it like light off "
               "[Moonstone](entry://general/moonstone_shards).",
               "Frecce e proiettili ci rimbalzano sopra come la luce sulla "
               "[moonstone](entry://general/moonstone_shards)."),
    "chestplate": ("Tougher than before, and the cape still flows from my shoulders. I melted a book "
                   "into it too, and now nothing manages to slow my steps.",
                   "Più resistente di prima, e dalle mie spalle scende ancora il mantello. Ci ho fuso "
                   "dentro anche un libro, e ora niente riesce a rallentare i miei passi."),
    "leggings": ("An explosion right beside me now sounds like distant thunder.",
                 "Un'esplosione accanto a me ora sembra un tuono lontano."),
    "boots": ("These are the lightest boots I have ever worn. I keep checking that my feet are still "
              "there.",
              "Sono gli stivali più leggeri che abbia mai indossato. Continuo a controllare che i miei "
              "piedi ci siano ancora."),
}


def _t8_row(t7):
    row = {"tier": "t8", "kind": t7["kind"], "base": f"spectral_ascension:{TIERS['t7']['prefix']}_{t7['kind']}",
           "enchantments": dict(T8_SPEC[t7["kind"]][2]), "en": t7["en"], "it": t7["it"],
           "guide_en": T8_GUIDE[t7["kind"]][0], "guide_it": T8_GUIDE[t7["kind"]][1],
           "machine": "fusion", "copy_components": True, "unobtainium": T8_SPEC[t7["kind"]][0],
           "moonstone": T8_SPEC[t7["kind"]][1]}
    return _with_extras(row, T8_EXTRAS)


OBJECTS += [_t8_row(o) for o in list(OBJECTS) if o["tier"] == "t7"]

# ---------- T9 Alloy «Prismatic» ----------
# Come il T8, un tier sopra: un pezzo per ogni pezzo T8, TUTTI alla Fusion Shrine con Dragonrot (dal 2026-11-19), con
# il pezzo T8 come base (primo ingrediente), 1 lingotto per ciascuna delle 3 leghe (TIERS["t9"]["alloys"]), Colorful
# Shooting Star (o Pure Diamond per i 7 attrezzi semplici) e Stardust (T9_SPEC, decisioni dell'utente). Niente polveri di gemma.
# Incantesimi = tetto ATM10 + 2 (regola 2026-11-27), in T9_ENCHANTMENTS (DEVONO coincidere con SAItems.PRISMATIC_*). Area della workstaff gratis (SATier.ALLOY.freeAoE).
# Menu della workstaff (9x9 gratis): fatto il 2026-11-19.
T9_GUIDE = {
    "workstaff": ("This version I discovered seems to need no White Ink at all: the alloys carry the light themselves.",
                  "Questa versione che ho scoperto sembra non usare più Ink bianco: la luce la portano le leghe stesse."),
    "ultra_greatsword": ("My experiments led me to this longer version that is remarkably powerful.",
                         "I miei esperimenti mi hanno portato a questa versione più lunga che è "
                         "particolarmente potente."),
    "crossbow": ("These experiments help me a great deal: this new crossbow loads in a heartbeat and its bolts fly so "
                 "close to the target that it takes real effort to miss.",
                 "Questi esperimenti mi aiutano molto, questa nuova balestra si carica in un battito e i dardi volano "
                 "molto più vicini al bersaglio, ora ci vuole impegno a mancarlo."),
    "bident": ("This improvement furthers its ability to slip past the enemy's armor and protection. Very little can stop it now.",
               "Questo miglioramento che ho trovato migliora ulteriormente le sue proprietà che gli permettono di ignorare "
               "parte delle protezioni del nemico."),
    "axe": ("This new axe fells trees in an instant; I marvel at its speed.",
            "Questa nuova ascia rimuove alberi in un istante, mi meraviglio della sua velocità."),
    "shovel": ("This improvement brought such speed that I seem to see rainbows when I use it. Maybe I should get myself checked…",
               "Questo miglioramento ha portato ad una velocità tale che mi sembra di vedere arcobaleni quando la uso, "
               "forse dovrei farmi controllare..."),
    "hoe": ("Harvest day has turned into moving day.",
            "Il giorno del raccolto è diventato un giorno di trasloco."),
    "sword": ("This sword is far too light to be called one, yet it seems to have a devastating effect and shows no sign "
              "of breaking despite how thin it is.",
              "Questa spada è fin troppo leggera per esserne considerata una, eppure sembra avere un effetto devastante e "
              "che non si rompa nonostante il suo spessore."),
    "bow": ("The arrows I shoot from this bow strike with a force and precision I did not think possible, and now they seem to leave a trail of shining colors behind them.",
            "Le frecce che lancio da questo arco colpiscono con una forza e precisione che non credevo possibili, e ora sembrano lasciare una fila di colori splendenti."),
    "fishing_rod": ("The new colors of the hook seem to call everything that lives, and doesn't, in "
                    "water and [#](bb00bb)Lava[#]().",
                    "Questi nuovi colori dell'amo sembrano chiamare tutto ciò che vive, e non, "
                    "nell'acqua e [#](bb00bb)lava[#]()."),
    "shears": ("They close in a shimmer, and the cut is already made.",
               "Si chiudono in un luccichio, e il taglio è già fatto."),
    "mace": ("These alloys make it light in my hand and terribly heavy when it lands. The wind it raises now throws "
             "me higher than I would ever dare to jump.",
             "Queste leghe la rendono leggera in mano e pesantissima quando colpisce. Il vento che solleva ora mi "
             "lancia più in alto di quanto oserei mai saltare."),
    "helmet": ("Arrows and projectiles scatter off it like light through a prism.",
               "Frecce e proiettili ci si sparpagliano sopra come la luce in un prisma."),
    "chestplate": ("Lighter than it looks and tougher than ever; these materials work wonders.",
                   "Più leggera di quanto sembri e più resistente di prima, questi materiali fanno miracoli."),
    "leggings": ("My leggings now keep me from even realizing the danger of an explosion.",
                 "I miei gambali ora non mi fanno neanche realizzare il pericolo di un'esplosione."),
    "boots": ("A [Ring of Aerial Grace](entry://equipment/trinkets/ring_of_aerial_grace) went into "
              "these boots, and I keep looking up at the sky with ideas.",
              "Un [Ring of Aerial Grace](entry://equipment/trinkets/ring_of_aerial_grace) è finito "
              "dentro questi stivali, e continuo a guardare il cielo con certe idee."),
}


def _t9_row(t8):
    row = {"tier": "t9", "kind": t8["kind"], "base": f"spectral_ascension:{TIERS['t8']['prefix']}_{t8['kind']}",
           "enchantments": dict(T9_ENCHANTMENTS[t8["kind"]]),
           "en": t8["en"], "it": t8["it"],
           "guide_en": T9_GUIDE[t8["kind"]][0], "guide_it": T9_GUIDE[t8["kind"]][1],
           "machine": "fusion", "copy_components": True, "stars": T9_SPEC[t8["kind"]][0],
           "pure_diamond": T9_SPEC[t8["kind"]][1], "stardust": T9_SPEC[t8["kind"]][2]}
    return _with_extras(row, T9_EXTRAS)


OBJECTS += [_t9_row(o) for o in list(OBJECTS) if o["tier"] == "t8"]

# Advancement di sblocco degli oggetti di Spectrum usati come base o fusion_extras (id verificati nel jar e in
# SpectrumAdvancements.java). L'advancement dell'oggetto li richiede tutti, oltre al tier.
EXTRA_UNLOCKS = {
    # Sblocca la ricetta della workstaff glass crest (richiede a sua volta unlocks/malachite/glass_crest_tools).
    "spectrum:glass_crest_workstaff": "spectrum:unlocks/malachite/glass_crest_workstaff",
    "spectrum:glass_crest_ultra_greatsword": "spectrum:unlocks/malachite/glass_crest_ultra_greatsword",
    "spectrum:glass_crest_crossbow": "spectrum:unlocks/malachite/glass_crest_crossbow",
    "spectrum:ferocious_glass_crest_bident": "spectrum:unlocks/malachite/ferocious_glass_crest_bident",
    "spectrum:fractal_glass_crest_bident": "spectrum:unlocks/malachite/fractal_glass_crest_bident",
    "spectrum:puff_circlet": "spectrum:unlocks/trinkets/puff_circlet",
    "spectrum:azure_dike_ring": "spectrum:unlocks/trinkets/azure_dike_ring",
    "spectrum:shieldgrasp_amulet": "spectrum:unlocks/trinkets/shieldgrasp_amulet",
    "spectrum:azure_dike_belt": "spectrum:unlocks/trinkets/azure_dike_belt",
    "spectrum:azuresque_dike_core": "spectrum:unlocks/trinkets/azuresque_dike_core",
    "spectrum:ashen_circlet": "spectrum:unlocks/trinkets/ashen_circlet",
    "spectrum:ring_of_aerial_grace": "spectrum:unlocks/trinkets/ring_of_aerial_grace",
    # Tutte le ricette Fusion Shrine bedrock di Spectrum (attrezzi e armatura) richiedono questo advancement
    # (verificato in jar:data/spectrum/recipe/fusion_shrine/bedrock/*.json).
    **{f"spectrum:bedrock_{kind}": "spectrum:unlocks/equipment/bedrock_tools"
       for kind in ("axe", "shovel", "hoe", "sword", "bow", "fishing_rod", "shears",
                    "helmet", "chestplate", "leggings", "boots")},
    # Mazza T6: la base è la NOSTRA mazza di bedrock, che si sblocca come gli attrezzi bedrock di Spectrum (BEDROCK_MACE).
    f"{MOD}:bedrock_mace": "spectrum:unlocks/equipment/bedrock_tools",
    # T7: ogni pezzo richiede lo sblocco del pezzo T6 da cui parte (stesso advancement di ricetta e pagina T6).
    **{f"{MOD}:{TIERS['t6']['prefix']}_{o['kind']}": f"{MOD}:unlocks/equipment/t6/{TIERS['t6']['prefix']}_{o['kind']}"
       for o in OBJECTS if o["tier"] == "t6"},
    # T8: lo stesso col pezzo T7 da cui parte.
    **{f"{MOD}:{TIERS['t7']['prefix']}_{o['kind']}": f"{MOD}:unlocks/equipment/t7/{TIERS['t7']['prefix']}_{o['kind']}"
       for o in OBJECTS if o["tier"] == "t7"},
    # T9 (Alloy): lo stesso col pezzo T8 da cui parte.
    **{f"{MOD}:{TIERS['t8']['prefix']}_{o['kind']}": f"{MOD}:unlocks/equipment/t8/{TIERS['t8']['prefix']}_{o['kind']}"
       for o in OBJECTS if o["tier"] == "t8"},
}
# Genere/numero grammaticale del nome italiano di ogni tipo (per accordare l'aggettivo del tier).
# "workstaff": femminile ("la workstaff", come la staff).
IT_GENDER = {"workstaff": "f", "ultra_greatsword": "m", "crossbow": "f", "bident": "m", "axe": "f", "shovel": "f", "hoe": "f", "sword": "f", "bow": "m", "fishing_rod": "f",
             "shears": "fp", "mace": "f", "helmet": "m", "chestplate": "f", "leggings": "mp", "boots": "mp"}
ARMOR_KINDS = ("helmet", "chestplate", "leggings", "boots")
# Pagina di testo dopo i pezzi d'armatura: solo per i tier che la possiedono (T6, T7 dal 2026-12-02, e T9).
ARMOR_SET_PAGES = {
    "t6": {
        "title_en": "The Full Set", "title_it": "Il set completo",
        "text_en": "The Dike trinkets I fused into the armor did not vanish. With all four pieces on, "
                   "an [Azure Dike](entry://equipment/trinkets/azure_dike_equipment) surrounds me as "
                   "strong as all of them together, and it recharges just as quickly.\\\n\\\nThere is a "
                   "catch: once the set is complete, the trinkets I fused into it stop working in my "
                   "trinket slots, because their power already lives in the armor. The other Dike "
                   "trinkets, like my nectar gloves, still add theirs.",
        "text_it": "Gli accessori Dike che ho fuso nell'armatura non sono spariti. Con tutti e quattro "
                   "i pezzi addosso mi avvolge un [Azure "
                   "Dike](entry://equipment/trinkets/azure_dike_equipment) forte quanto tutti loro "
                   "insieme, che si ricarica altrettanto in fretta.\\\n\\\nC'è un però: con il set "
                   "completo addosso, gli accessori che ci ho fuso smettono di funzionare negli slot "
                   "degli accessori, perché il loro potere vive già nell'armatura. Gli altri accessori "
                   "Dike, come i miei guanti di nettare, aggiungono ancora il loro.",
    },
    "t7": {
        "title_en": "The Full Set", "title_it": "Il set completo",
        "text_en": "While I was working the green metal into the helmet, along with an [Ashen "
                   "Circlet](entry://equipment/trinkets/ashen_circlet), my boots slipped into the "
                   "[Fusion Shrine](entry://general/fusion_shrine) too. Nothing got destroyed. "
                   "Strangely, the experiment went well: the helmet took everything in, even something "
                   "that was not its own. But the boots have lost some of their magic. I only hope I "
                   "will not have to start over.\\\n\\\n*My experience ;(*\\\n\\\nWith all four pieces "
                   "on, fire and [#](bb00bb)Lava[#]() no longer hurt me, I never catch fire, and in "
                   "[#](bb00bb)Lava[#]() I move and see better. It seems to stay with every armor I "
                   "make from this one.",
        "text_it": "Mentre lavoravo il metallo verde sull'elmo, insieme a un [Ashen "
                   "Circlet](entry://equipment/trinkets/ashen_circlet), anche i miei stivali sono "
                   "scivolati nella [Fusion Shrine](entry://general/fusion_shrine). Non si è distrutto "
                   "niente. Stranamente l'esperimento è andato bene: l'elmo ha assorbito tutto, perfino "
                   "qualcosa che non era suo. Ma gli stivali hanno perso un po' della loro magia. Spero "
                   "solo di non dover ricominciare da capo.\\\n\\\n*La mia esperienza ;(*\\\n\\\nCon "
                   "tutti e quattro i pezzi addosso, fuoco e [#](bb00bb)lava[#]() non mi fanno più "
                   "male, non prendo mai fuoco, e nella [#](bb00bb)lava[#]() mi muovo e vedo meglio. "
                   "Sembra restare in ogni armatura che ne ricaverò.",
    },
    "t9": {
        "title_en": "The Full Set", "title_it": "Il set completo",
        "text_en": "With all four pieces on, the Ring of Aerial Grace in the boots lets me fly as I please.\\\n\\\n"
                   "It drinks the [#](b9bebe)White Ink[#]() I carry with me, though, so I keep an eye on my supply. I found "
                   "out what happens when it runs dry. The boots soften the landing, but I would rather not test them again.",
        "text_it": "Con tutti e quattro i pezzi addosso, il Ring of Aerial Grace negli stivali mi lascia volare come voglio.\\\n\\\n"
                   "Beve però l'[#](b9bebe)Ink bianco[#]() che porto con me, quindi tengo d'occhio le scorte. Ho scoperto "
                   "cosa succede quando finisce. Gli stivali attutiscono l'atterraggio, ma preferirei non rimetterli alla prova.",
    },
}


# ---------- Mazza di bedrock (2026-11-25) ----------
# Spectrum non ha una mazza di bedrock: la facciamo noi, nello stile dei suoi attrezzi bedrock (SAItems.BEDROCK_MACE:
# indistruttibile, UNCOMMON, resistente al fuoco, fuori da minecraft:enchantable/durability) con Wind Burst IV.
# Ricetta COPIATA da jar:data/spectrum/recipe/fusion_shrine/bedrock/sword.json (stesso liquido, tempo, xp e materiali;
# base minecraft:mace al posto della spada d'oro), più disable_yield_upgrades (checklist D2, obbligatorio con
# copy_components). Sblocco: quello degli attrezzi bedrock di Spectrum, e basta (decisione dell'utente 2026-11-25: la
# mazza bedrock è un attrezzo bedrock come gli altri e la ricetta li segue; niente advancement nostro, né Pedestal
# Moonstone). Lo stesso advancement per ricetta e pagina del libro (checklist §A), come per la spada bedrock di Spectrum.
# TESTI: BOZZE (design/testi_mace.md).
BEDROCK_MACE = {
    "id": "bedrock_mace",
    "unlock": "spectrum:unlocks/equipment/bedrock_tools",
    "recipe": "fusion_shrine/bedrock/bedrock_mace",
    "group": f"{MOD}_bedrock_tools",
    "fluid": "spectrum:midnight_solution", "time": 1200, "experience": 16.0,
    "ingredients": ["minecraft:mace",
                    {"item": "spectrum:bedrock_dust", "count": 2},
                    {"item": "spectrum:black_pigment", "count": 2},
                    {"item": "spectrum:onyx_powder", "count": 2},
                    {"item": "spectrum:stratine_gem", "count": 1},
                    {"item": "spectrum:stratine_fragments", "count": 2}],
    "enchantments": {"minecraft:wind_burst": 4},
    # Colore d'inchiostro come gli attrezzi bedrock di Spectrum (jar:data/spectrum/ink_color_mapping/item/spectrum.json).
    "ink": "spectrum:black",
    # La mazza vanilla (base della ricetta) non ha colore in Spectrum: grigio come il nucleo pesante e la Breeze Head
    # (spectrum:breeze_head è grigia in jar:data/spectrum/ink_color_mapping/item/spectrum.json). Toglie l'avviso
    # [SANITY: Fusion Shrine Recipe] e dà gli effetti colorati alla Fusion Shrine.
    "base_ink": ("spectrum:gray", "minecraft:mace"),
    # Texture disegnata dall'utente e approvata il 2026-11-26 (proposta in design/texture/proposte/mace_bedrock/).
    "texture": "spectral_ascension:item/bedrock_mace",
    # Voce del libro accanto agli attrezzi bedrock di Spectrum (1,1), a sinistra della colonna 0 (posto libero).
    "entry": {"x": -1, "y": 2, "parent": "spectrum:equipment/tools_and_armor/bedrock_tools"},
    "name_en": "Bedrock Mace", "name_it": "Mazza di bedrock",
    "group_en": "Bedrock Tools", "group_it": "Attrezzi di bedrock",
    "page0_en": "My mace hits hard when I drop on something from high above, but every blow wears it down a little. "
                "So I tried what had already worked for my other tools, and the bedrock took to it without "
                "complaint.\\\n\\\n*Heavier than the sky, and it will never break.*",
    "page0_it": "La mia mazza colpisce forte quando piombo su qualcosa dall'alto, ma ogni colpo la consuma un po'. "
                "Così ho provato quello che aveva già funzionato con gli altri miei attrezzi, e la bedrock l'ha "
                "accolta senza fare storie.\\\n\\\n*Più pesante del cielo, e non si romperà mai.*",
    "page1_en": "Now every blow from above ends in a gust of wind that throws me back up toward the sky.",
    "page1_it": "Ora ogni colpo dall'alto finisce in una folata di vento che mi rilancia verso il cielo.",
}


def gen_bedrock_mace(lang):
    """Mazza di bedrock: ricetta, modello, traduzioni e voce del libro (BEDROCK_MACE)."""
    m = BEDROCK_MACE
    write_json(f"data/{MOD}/recipe/{m['recipe']}.json", {
        "type": "spectrum:fusion_shrine",
        "group": m["group"],
        "time": m["time"],
        "experience": m["experience"],
        "fluid": {"fluid": m["fluid"]},
        "copy_components": True,
        "disable_yield_upgrades": True,
        "ingredients": m["ingredients"],
        "result": {"id": f"{MOD}:{m['id']}", "count": 1,
                   "components": {"minecraft:enchantments": {"levels": m["enchantments"]}}},
        "required_advancement": m["unlock"],
    })
    write_json(f"assets/{MOD}/models/item/{m['id']}.json",
               {"parent": MODEL_PARENT["mace"], "textures": {"layer0": m["texture"]}})
    key = f"book.{MOD}.guidebook.{m['id']}"
    for code, sfx in (("en_us", "en"), ("it_it", "it")):
        lang[code][f"item.{MOD}.{m['id']}"] = m["name_" + sfx]
        lang[code][f"{key}.name"] = m["name_" + sfx]
        lang[code][f"{key}.page0.text"] = m["page0_" + sfx]
        lang[code][f"{key}.page1.text"] = m["page1_" + sfx]
        lang[code][f"recipeGroup.spectrum.{m['group']}"] = m["group_" + sfx]
    write_json(f"data/spectrum/modonomicon/books/guidebook/entries/equipment/{MOD}_{m['id']}.json", {
        "name": f"{key}.name",
        "description": f"book.{MOD}.added_by",
        "condition": {"type": "modonomicon:advancement", "advancement_id": m["unlock"]},
        "icon": {"item": f"{MOD}:{m['id']}"},
        "category": "spectrum:equipment",
        "hide_while_locked": True,
        "parents": [{"entry": m["entry"]["parent"]}],
        "background_u_index": 0,
        "background_v_index": 0,
        "x": m["entry"]["x"],
        "y": m["entry"]["y"],
        "pages": [
            {"type": "modonomicon:text", "title": f"{key}.name", "text": f"{key}.page0.text"},
            {"type": "spectrum:fusion_shrine_crafting", "title": f"item.{MOD}.{m['id']}",
             "recipe_id": f"{MOD}:{m['recipe']}",
             "condition": {"type": "modonomicon:advancement", "advancement_id": m["unlock"]},
             "text": f"{key}.page1.text"},
        ],
    })


def category(obj):
    """Gruppo della ricetta (e del suo nome tradotto): attrezzi o armatura."""
    return "armor" if obj["kind"] in ARMOR_KINDS else "tools"

# Ricette Fusion Shrine (oggetti con "machine": "fusion"): upgrade di un oggetto di Spectrum che resta il PRIMO
# ingrediente, da cui copy_components copia incantesimi e componenti (checklist D2). Valori PROVVISORI, ispirati a
# jar:data/spectrum/recipe/fusion_shrine/{bedrock,malachite}/*.json (1200 tick, 16 xp, max 7 ingredienti).
# Polveri di gemma = tema del tier (T6: ciano, magenta, giallo, i tre pigmenti).
FUSION = {
    # T6 (2026-11-18, indicazioni dell'utente): Dragonrot; lingotti di allthemodium e Shattered Bedrock in quantità
    # per oggetto (campi "allthemodium" e "bedrock_dust" della riga, vedi t6_fusion_ingredients), poi 32 polveri di
    # ogni pigmento. Tempo e xp: FUSION_TIME_XP.
    "t6": {
        "fluid": "spectrum:dragonrot",
        "ingredients": [
            {"item": "spectrum:amethyst_powder", "count": 32},
            {"item": "spectrum:citrine_powder", "count": 32},
            {"item": "spectrum:topaz_powder", "count": 32},
        ],
        # Colori d'inchiostro per gli effetti della Fusion Shrine (altrimenti /spectrum sanity li segnala).
        "ink_colors": {"spectrum:orange": ["allthemodium:allthemodium_ingot", "allthemodium:allthemodium_block"]},
    },
    # T7 (2026-11-19, indicazioni dell'utente): Dragonrot; ingredienti = pezzo T6 (primo), lingotti di vibranium e polvere
    # di onice, quantità per oggetto (campi "vibranium" e "onyx" della riga, vedi t7_fusion_ingredients).
    "t7": {
        "fluid": "spectrum:dragonrot",
        "ink_colors": {"spectrum:cyan": ["allthemodium:vibranium_ingot", "allthemodium:vibranium_block"]},
    },
    # T8 (2026-11-19, indicazioni dell'utente): Dragonrot; ingredienti = pezzo T7 (primo), lingotti di unobtainium e polvere
    # di moonstone, quantità per oggetto (campi "unobtainium" e "moonstone" della riga, vedi t8_fusion_ingredients).
    "t8": {
        "fluid": "spectrum:dragonrot",
        # Unobtainium viola (come il suo colore in ATM).
        "ink_colors": {"spectrum:purple": ["allthemodium:unobtainium_ingot", "allthemodium:unobtainium_block"]},
    },
    # T9 Alloy (2026-11-19, indicazioni dell'utente): Dragonrot; ingredienti = pezzo T8 (primo), 1 lingotto per ciascuna
    # delle 3 leghe, Colorful Shooting Star (1) o Pure Diamond (7 attrezzi semplici) e Stardust, quantità per oggetto (campi
    # "stars", "pure_diamond" e "stardust" della riga, vedi t9_fusion_ingredients): 1 + 3 + 1 + 1 = 6 slot su 7.
    "t9": {
        "fluid": "spectrum:dragonrot",
        # Colori delle leghe (ricerca/14 §6): VA verde-acqua → ciano, UA viola/magenta → magenta, UV viola → viola.
        "ink_colors": {"spectrum:cyan": ["allthemodium:vibranium_allthemodium_alloy_ingot"],
                       "spectrum:magenta": ["allthemodium:unobtainium_allthemodium_alloy_ingot"],
                       "spectrum:purple": ["allthemodium:unobtainium_vibranium_alloy_ingot"]},
    },
}
# Colore d'inchiostro dei nostri oggetti fatti alla Fusion Shrine, per tier: T6 arancio come le versioni glass crest
# (jar:data/spectrum/ink_color_mapping/item/spectrum.json), T7 nero come il suo tema (onice), T8 bianco (moonstone).
# T9 (Alloy) magenta, PROVVISORIO: il tema «prismatico» non ha un colore solo; magenta come l'unobtainium delle leghe.
FUSION_INK = {"t6": "spectrum:orange", "t7": "spectrum:black", "t8": "spectrum:white", "t9": "spectrum:magenta"}

# Tag di tipo (decidono quali incantesimi accetta e come lo vedono le altre mod): gli stessi delle
# versioni bedrock di Spectrum (jar: data/*/tags/item/...).
KIND_TAGS = {
    # Come glass_crest_workstaff: spectrum:pickaxes/axes/hoes finiscono in minecraft:* e c:tools/mining_tool,
    # spectrum:workstaffs in c:tools/knife e altri. Escluso spectrum:glass_crest_equipment (raggruppa il materiale
    # glass crest e fa scattare l'advancement lategame/create_glass_crest_tool).
    "workstaff": ["spectrum:workstaffs", "spectrum:pickaxes", "spectrum:axes", "spectrum:shovels", "spectrum:hoes"],
    # Come le versioni glass crest (escluso spectrum:glass_crest_equipment). spectrum:greatswords → spectrum:swords →
    # minecraft:swords; spectrum:crossbows e spectrum:bidents finiscono in c:tools/* da soli.
    "ultra_greatsword": ["spectrum:greatswords"],
    "crossbow": ["spectrum:crossbows", "minecraft:enchantable/crossbow"],
    # Da Spectrum 1.13 i bident non sono più in spectrum:shovels (ci sono le workstaff). #spectrum:bidents è in
    # minecraft:enchantable/durability: da lì ci toglie il "remove" di gen_tags.
    "bident": ["spectrum:bidents", "minecraft:enchantable/trident"],
    "axe": ["minecraft:axes"],
    "shovel": ["minecraft:shovels"],
    "hoe": ["minecraft:hoes"],
    "sword": ["minecraft:swords", "spectrum:swords"],
    "bow": ["minecraft:enchantable/bow", "c:tools/bow", "c:tools/ranged_weapon"],
    "fishing_rod": ["minecraft:enchantable/fishing", "spectrum:fishing_rods"],
    "shears": ["minecraft:enchantable/mining", "c:tools/shear"],
    # Mazza: come minecraft:mace (Wind Burst, Density, Breach; Smite e Bane; Fire Aspect) e c:tools/mace di NeoForge.
    # Niente minecraft:enchantable/durability (indistruttibile: lo toglie gen_tags, come per gli altri).
    "mace": ["minecraft:enchantable/mace", "minecraft:enchantable/weapon", "minecraft:enchantable/fire_aspect",
             "c:tools/mace"],
    # Come bedrock_helmet ecc. (esclusi i tag spectrum:bedrock_*). Da trimmable_armor Spectrum li toglie: vedi REMOVE_TAGS.
    "helmet": ["minecraft:head_armor"],
    "chestplate": ["minecraft:chest_armor"],
    "leggings": ["minecraft:leg_armor"],
    "boots": ["minecraft:foot_armor"],
}
# Oggetti "oversized" come quelli malachite/glass crest: texture 16×16 nell'inventario e 32×32 (<id>_oversized) in
# mano, scelta dall'override sul predicato "oversized" (registrato in SAClient). Valore = texture di Spectrum di partenza.
OVERSIZED = {"workstaff": "glass_crest_workstaff", "ultra_greatsword": "glass_crest_ultra_greatsword"}
# Oggetti con modelli propri (copiati da quelli glass crest di Spectrum): kind → funzione(iid) che restituisce
# (modello base, {suffisso: modello}, {suffisso texture: texture di Spectrum di partenza}).
CROSSBOW_STATES = [  # stato → predicati, nell'ordine di jar:assets/spectrum/models/item/glass_crest_crossbow.json
    ("pulling_0", {"pulling": 1}), ("pulling_1", {"pulling": 1, "pull": 0.58}), ("pulling_2", {"pulling": 1, "pull": 1.0}),
    ("arrow", {"charged": 1}), ("firework", {"charged": 1, "projectile": 0.1}), ("glass", {"charged": 1, "projectile": 0.2}),
    ("topaz", {"charged": 1, "projectile": 0.3}), ("amethyst", {"charged": 1, "projectile": 0.4}),
    ("citrine", {"charged": 1, "projectile": 0.5}), ("onyx", {"charged": 1, "projectile": 0.6}),
    ("moonstone", {"charged": 1, "projectile": 0.7}),
]


def crossbow_models(iid):
    """Balestra: ogni stato ha un modello 16×16 e uno _oversized 32×32; il modello base è lo stato standby.
    Predicati registrati in SAClient.registerCrossbow (+ oversized)."""
    parent = "spectrum:templates_item/crossbow_oversized"
    src = "glass_crest_crossbow"
    overrides = [{"predicate": {"oversized": 1.0}, "model": f"{MOD}:item/{iid}_standby_oversized"}]
    models = {"_standby_oversized": {"parent": parent, "textures": {"layer0": f"{MOD}:item/{iid}_standby_oversized"}}}
    textures = {"_standby": f"{src}_standby", "_standby_oversized": f"{src}_standby_oversized"}
    for state, pred in CROSSBOW_STATES:
        for suffix, extra in ((f"_{state}", {}), (f"_{state}_oversized", {"oversized": 1.0})):
            overrides.append({"predicate": {**extra, **pred}, "model": f"{MOD}:item/{iid}{suffix}"})
            models[suffix] = {"parent": parent, "textures": {"layer0": f"{MOD}:item/{iid}{suffix}"}}
            textures[suffix] = src + suffix
        # In mano il modello si sceglie DUE volte: ItemRenderer.getModel risolve gli override col seed normale
        # (oversized = 0), poi ItemRendererMixin di Spectrum risolve di nuovo, col seed oversized, gli override del
        # modello GIÀ scelto. Per gli stati diversi da standby il primo passo sceglie il modello 16×16 dello stato
        # (es. _arrow), che senza override propri restava quello: in prima persona, carica o in tensione, la balestra
        # mostrava la texture 16×16 con la posa e la scala 1,25 pensate per la 32×32, cioè pixel doppi e una sagoma
        # enorme. Con questo override il secondo passo arriva alla variante _oversized. (Spectrum ha lo stesso
        # difetto sulla glass crest: i suoi modelli di stato non hanno override.)
        models[f"_{state}"]["overrides"] = [{"predicate": {"oversized": 1.0},
                                             "model": f"{MOD}:item/{iid}_{state}_oversized"}]
    base = {"parent": parent, "textures": {"layer0": f"{MOD}:item/{iid}_standby"}, "overrides": overrides}
    return base, models, textures


def bident_models(iid):
    """Bident: 16×16 nell'inventario, _oversized in mano e lanciato (BidentEntityRenderer usa il seed oversized),
    _oversized_throwing mentre si carica il lancio (predicato bident_throwing 0,5, in SAClient). Texture dal Ferocious."""
    src = "ferocious_glass_crest_bident"
    base = {"parent": "spectrum:templates_item/handheld_oversized", "textures": {"layer0": f"{MOD}:item/{iid}"},
            "overrides": [
                {"predicate": {"oversized": 1.0, "bident_throwing": 0.0}, "model": f"{MOD}:item/{iid}_oversized"},
                {"predicate": {"oversized": 1.0, "bident_throwing": 0.5}, "model": f"{MOD}:item/{iid}_oversized_throwing"}]}
    models = {
        "_oversized": {"parent": "spectrum:templates_item/handheld_oversized",
                       "textures": {"layer0": f"{MOD}:item/{iid}_oversized"}},
        "_oversized_throwing": {"parent": "spectrum:templates_item/handheld_oversized_throwing",
                                "textures": {"layer0": f"{MOD}:item/{iid}_oversized"}},
    }
    return base, models, {"": src, "_oversized": f"{src}_oversized"}


SPECIAL_MODELS = {"crossbow": crossbow_models, "bident": bident_models}
# TEXTURE SEGNAPOSTO (2026-11-25, DA SOSTITUIRE quando l'utente approva le texture vere): tipo → tipo dello stesso
# tier di cui il modello usa la texture già installata. Nessun file nuovo (validate.py lo segnala come AVVISO).
PLACEHOLDER_TEXTURE = {}  # 2026-11-26: le mazze T6-T9 hanno le loro texture (approvate dall utente)
# Modello vanilla da cui ereditare la posa in mano.
MODEL_PARENT = {"bow": "minecraft:item/bow", "fishing_rod": "minecraft:item/handheld_rod",
                "mace": "minecraft:item/handheld_mace",
                "shears": "minecraft:item/generated", **{k: "minecraft:item/generated" for k in ARMOR_KINDS}}
# Varianti animate: suffisso texture → (predicato, modello padre della variante).
VARIANTS = {
    "bow": [("_pulling_0", {"pulling": 1}), ("_pulling_1", {"pulling": 1, "pull": 0.65}),
            ("_pulling_2", {"pulling": 1, "pull": 0.9})],
    "fishing_rod": [("_cast", {"cast": 1})],
}


def gate_path(tier_id):
    """Percorso (sotto advancement/) del lucchetto di un tier, col nome del tier (2026-11-23): unlocks/tiers/trichromatic,
    umbral, argent, prismatic."""
    return f"unlocks/tiers/{TIERS[tier_id]['prefix']}"


def gate(tier_id):
    return f"{MOD}:{gate_path(tier_id)}"


def write_json(rel, data):
    path = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def item_id(obj):
    return f"{TIERS[obj['tier']]['prefix']}_{obj['kind']}"


def is_fusion(obj):
    return obj.get("machine") == "fusion"


def recipe_path(obj):
    return f"fusion_shrine/{obj['tier']}/{item_id(obj)}"


def unlock_path(obj):
    return f"unlocks/equipment/{obj['tier']}/{item_id(obj)}"


# La Fusion Shrine ha 7 slot (FusionShrineBlockEntity, ricerca/01 §2.1): massimo 7 ingredienti, liquido escluso.
FUSION_MAX_INGREDIENTS = 7


def t6_fusion_ingredients(obj):
    """Ingredienti dopo base e fusion_extras per il T6: N lingotti di allthemodium, N Shattered Bedrock (se N > 0),
    poi le polveri di FUSION["t6"]."""
    out = [{"tag": "c:ingots/allthemodium", "count": obj["allthemodium"]}]
    if obj["bedrock_dust"]:
        out.append({"item": "spectrum:bedrock_dust", "count": obj["bedrock_dust"]})
    return out + FUSION["t6"]["ingredients"]


def t7_fusion_ingredients(obj):
    """Ingredienti dopo la base per il T7: N lingotti di vibranium e M polveri di onice."""
    return [{"tag": "c:ingots/vibranium", "count": obj["vibranium"]},
            {"item": "spectrum:onyx_powder", "count": obj["onyx"]}]


def t8_fusion_ingredients(obj):
    """Ingredienti dopo la base per il T8: N lingotti di unobtainium e M polveri di moonstone."""
    return [{"tag": "c:ingots/unobtainium", "count": obj["unobtainium"]},
            {"item": "spectrum:moonstone_powder", "count": obj["moonstone"]}]


def t9_fusion_ingredients(obj):
    """Ingredienti dopo la base per il T9: 1 lingotto per lega, N Colorful Shooting Star, Pure Diamond (se > 0) e M Stardust."""
    # La Colorful Shooting Star si impila a 1 (jar: ShootingStarItem, IS.of(1, UNCOMMON)): uno slot della Fusion Shrine non
    # può tenerne 2, quindi una ricetta con "count": 2 non si completerebbe mai. Ogni stella ha il suo slot (count 1).
    # Il Pure Diamond invece si impila a 64: un solo slot con count N. Base + 3 leghe + stella o Pure Diamond + Stardust = 6 slot.
    return ([{"tag": tag, "count": 1} for tag in TIERS["t9"]["alloys"]]
            + [{"item": "spectrum:colorful_shooting_star", "count": 1}] * obj["stars"]
            + ([{"item": "spectrum:pure_diamond", "count": obj["pure_diamond"]}] if obj["pure_diamond"] else [])
            + [{"item": "spectrum:stardust", "count": obj["stardust"]}])


def gen_fusion_recipe(obj):
    """Upgrade alla Fusion Shrine: la Fusion Shrine non ha tier, quindi il requisito "Pedestal Moonstone" passa
    dall'advancement dell'oggetto (che richiede il gate del tier, gate_path)."""
    fusion = FUSION[obj["tier"]]
    time, experience = FUSION_TIME_XP[obj["tier"]]["heavy" if obj["kind"] in FUSION_HEAVY_KINDS else "light"]
    rest = {"t6": t6_fusion_ingredients, "t7": t7_fusion_ingredients, "t8": t8_fusion_ingredients,
            "t9": t9_fusion_ingredients}[obj["tier"]](obj)
    # Ingredienti extra di Spectrum subito dopo il primo (es. il Fractal per il bident, gli accessori dell'armatura).
    ingredients = [obj["base"]] + obj.get("fusion_extras", []) + rest
    assert len(ingredients) <= FUSION_MAX_INGREDIENTS, \
        f"{item_id(obj)}: {len(ingredients)} ingredienti alla Fusion Shrine (massimo {FUSION_MAX_INGREDIENTS})"
    recipe = {
        "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "allthemodium"}],
        "type": "spectrum:fusion_shrine",
        "group": f"{MOD}_{obj['tier']}_{category(obj)}",
        "time": time,
        "experience": experience,
        "fluid": {"fluid": fusion["fluid"]},
    }
    # Copia dal primo ingrediente (l'oggetto di Spectrum o del tier precedente): incantesimi, area di scavo, opzioni
    # del menu. Sempre, anche sulle basi bedrock del T6 (decisione dell'utente 2026-11-18): per lo stesso incantesimo
    # vince il livello più alto tra pezzo e result (SpectrumEnchantmentHelper.addOrUpgradeEnchantment).
    recipe["copy_components"] = True
    # Senza, l'upgrade Yield della struttura potrebbe duplicare l'oggetto (checklist D2).
    recipe["disable_yield_upgrades"] = True
    recipe["ingredients"] = ingredients
    # Niente `minecraft:enchantments` nel result: i livelli dipendono da Apothic Enchanting (SAEnchantLevels) e li mette il
    # codice dai preimpostati dell'oggetto dopo la copia (GatedSpectrumRecipeMixin). Un JSON solo vale in entrambe le modalità.
    recipe["result"] = {"id": f"{MOD}:{item_id(obj)}", "count": 1}
    if T6_BOOTS in obj.get("fusion_extras", []):
        # Solo per EMI (GatedSpectrumEmiRecipe): gli stivali restituiti dal mixin, mostrati senza incantesimi.
        recipe["additional_recipe_viewer_results"] = [{"id": T6_BOOTS, "count": 1}]
    recipe["required_advancement"] = f"{MOD}:{unlock_path(obj)}"
    write_json(f"data/{MOD}/recipe/{recipe_path(obj)}.json", recipe)


# Le 3 leghe di Allthemodium alla Fusion Shrine (design/proposta_ricetta_leghe.md, proposta A, scelta dall'utente
# 2026-11-27): senza ATM10 e senza Tinkers non hanno ricetta e il T9 sarebbe irraggiungibile. Un rituale per lega, con
# le condizioni del mondo di Spectrum (sintassi di jar:data/spectrum/recipe/fusion_shrine/midnight_aberration.json e
# onyx_shard.json; Spectrum le controlla solo all'avvio del craft, FusionShrineBlockEntity.serverTick con
# craftingTime == 0). Niente pigmento, 1 lingotto, nessuna ricetta del blocco (si compatta già 9 -> 1).
# Lucchetto: il T8 (argent), NON prismatic, che richiede già una lega (stallo).
# Condizione: solo con Allthemodium. Se un'altra mod sa già fare la lega (ATM10 con KubeJS, Tinkers), la nostra ricetta di
# quella lega la toglie il codice dopo il caricamento (AlloyRecipeGate + RecipeManagerMixin): un pack non basta come segnale.
SCENIC_ROUTE_ADV = "hidden/the_scenic_route"  # dato dal codice (FloatBlockEntityMixin)
ALLOY_ACTIVE_ADV = "hidden/alloy_recipes_active"  # dato dal codice se resta attiva almeno una nostra ricetta
ALLOY_GATE = "t8"
ALLOY_TIME, ALLOY_XP = 1200, 32.0
ALLOYS = [
    {"id": "vibranium_allthemodium_alloy", "fluid": "spectrum:liquid_crystal",
     "metals": ["allthemodium", "vibranium"], "gem": (f"{MOD}:stratine_gem_block", 1),
     "pure": ["spectrum:pure_azurite_block", "spectrum:pure_malachite_block"],
     "world": {"time_of_day": "day", "weather": "clear_sky"},
     "explain_en": "Daytime with sunny weather", "explain_it": "Di giorno, col sereno"},
    {"id": "unobtainium_allthemodium_alloy", "fluid": "spectrum:midnight_solution",
     "metals": ["allthemodium", "unobtainium"], "gem": (f"{MOD}:paltaeria_gem_block", 1),
     "pure": ["spectrum:pure_azurite_block", "spectrum:pure_bloodstone_block"],
     "world": {"time_of_day": "night"},
     "explain_en": "Nights only", "explain_it": "Solo di notte"},
    {"id": "unobtainium_vibranium_alloy", "fluid": "spectrum:dragonrot",
     "metals": ["vibranium", "unobtainium"], "gem": (f"{MOD}:midnight_chip_block", 1),
     "pure": ["spectrum:pure_malachite_block", "spectrum:pure_bloodstone_block"],
     "world": {"weather": "rain"},
     "explain_en": "Only while it rains", "explain_it": "Solo quando piove"},
]
ALLOY_ENTRY = {
    "x": 3, "y": 4, "parent": f"spectrum:equipment/{MOD}_t8_equipment",
    "name_en": "Allthemodium Alloys", "name_it": "Leghe di allthemodium",
    # BOZZA da far approvare all'utente (2026-11-27).
    "page0_en": "Gold from the ancient cities, green from the Nether, violet from the End: on their "
                "own, these three metals would never mix. At the [Fusion "
                "Shrine](entry://general/fusion_shrine) each pair wanted its own hour. Gold and green "
                "came together only in daylight under a clear sky, gold and violet only after dark, "
                "green and violet only in the rain.\\\n\\\n*Every pair has its hour.*",
    "page0_it": "Oro dalle ancient city, verde dal nether, viola dall'end: da soli questi tre metalli "
                "non si mescolavano mai. Alla [Fusion Shrine](entry://general/fusion_shrine) ogni "
                "coppia voleva la sua ora. L'oro e il verde si sono uniti solo di giorno, col cielo "
                "sereno, l'oro e il viola solo col buio, il verde e il viola solo sotto la "
                "pioggia.\\\n\\\n*Ogni coppia ha la sua ora.*",
}


# Blocchi compatti (SABlocks, 2026-11-28): gemme di Spectrum senza blocco. Tutto COPIATO dal bismuth_block di Spectrum:
# modello cube_all, loot che dà il blocco (survives_explosion), tag minecraft:mineable/pickaxe e beacon_base_blocks
# (nessun needs_*_tool), ricette jar:data/spectrum/recipe/crafting_table/compacting/bismuth_block.json e
# bismuth_crystals_from_bismuth_block.json (gruppo compacting, lucchetto = advancement di raccolta della gemma).
# Colore Ink = quello della gemma in jar:data/spectrum/ink_color_mapping/item/spectrum.json (la Fusion Shrine delle
# leghe li usa: senza colore /spectrum sanity li segnala).
# Nomi come i blocchi di Spectrum («Block of Bismuth» dal Bismuth Crystal: senza la forma della gemma).
# Texture: SEGNAPOSTO (texture_placeholder=True) finché l'utente non approva una proposta di design/texture/proposte/<id>/.
COMPACT_BLOCKS = [
    {"id": "midnight_chip_block", "gem": "spectrum:midnight_chip", "unlock": "spectrum:midgame/collect_midnight_chip",
     "ink": "spectrum:gray", "name_en": "Block of Midnight Chip", "name_it": "Blocco di Midnight Chip"},
    {"id": "stratine_gem_block", "gem": "spectrum:stratine_gem", "unlock": "spectrum:hidden/collect_stratine_gem",
     "ink": "spectrum:red", "name_en": "Block of Stratine Gems", "name_it": "Blocco di gemme di Stratine"},
    {"id": "paltaeria_gem_block", "gem": "spectrum:paltaeria_gem", "unlock": "spectrum:hidden/collect_paltaeria_gem",
     "ink": "spectrum:light_blue", "name_en": "Block of Paltaeria Gems", "name_it": "Blocco di gemme di Paltaeria"},
]


def compact_recipe_paths(b):
    gem = b["gem"].partition(":")[2]
    return f"crafting_table/compacting/{b['id']}", f"crafting_table/compacting/{gem}_from_{b['id']}"


COMPACT_VARIANTS = 4


def gen_compact_blocks(lang):
    for b in COMPACT_BLOCKS:
        bid = f"{MOD}:{b['id']}"
        # 4 texture scelte a caso per blocco, ognuna con rotazione x/y casuale: nel muro non si vede la ripetizione.
        models = [f"{MOD}:block/{b['id']}_{i}" for i in range(1, COMPACT_VARIANTS + 1)]
        write_json(f"assets/{MOD}/blockstates/{b['id']}.json", {"variants": {"": [
            {"model": m, "x": x, "y": y} for m in models for x in (0, 90, 180, 270) for y in (0, 90, 180, 270)]}})
        for m in models:
            write_json(f"assets/{MOD}/models/{m.split(':')[1]}.json",
                       {"parent": "minecraft:block/cube_all", "textures": {"all": m}})
        write_json(f"assets/{MOD}/models/item/{b['id']}.json", {"parent": models[0]})
        write_json(f"data/{MOD}/loot_table/blocks/{b['id']}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "bonus_rolls": 0.0, "entries": [{"type": "minecraft:item", "name": bid}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        to_block, to_gems = compact_recipe_paths(b)
        write_json(f"data/{MOD}/recipe/{to_block}.json", {
            "type": "spectrum:gated_crafting_shaped", "group": "compacting",
            "pattern": ["GGG", "GGG", "GGG"], "key": {"G": {"item": b["gem"]}},
            "result": {"id": bid, "count": 1}, "required_advancement": b["unlock"]})
        write_json(f"data/{MOD}/recipe/{to_gems}.json", {
            "type": "spectrum:gated_crafting_shapeless", "group": "compacting",
            "ingredients": [{"item": bid}],
            "result": {"id": b["gem"], "count": 9}, "required_advancement": b["unlock"]})
        lang["en_us"][f"block.{MOD}.{b['id']}"] = b["name_en"]
        lang["it_it"][f"block.{MOD}.{b['id']}"] = b["name_it"]
    for tag in ("mineable/pickaxe", "beacon_base_blocks"):
        write_json(f"data/minecraft/tags/block/{tag}.json", {"values": [f"{MOD}:{b['id']}" for b in COMPACT_BLOCKS]})


def alloy_recipe_path(alloy):
    return f"fusion_shrine/alloys/{alloy['id']}_ingot"


def gen_scenic_route(lang):
    """Advancement nascosto spectral_ascension:hidden/the_scenic_route, «The Scenic Route» (issue #12): lo dà FloatBlockEntityMixin ai giocatori vicini a un Hoverblock
    nato dai nostri blocchi di gemme. Sta sotto hidden/ (il sanity di Spectrum non vuole il suo gotten_previous) e il
    genitore serve solo a metterlo nella scheda di Spectrum: l'Hoverblock nasce prima che lo si raccolga."""
    write_json(f"data/{MOD}/advancement/{SCENIC_ROUTE_ADV}.json", {
        "parent": "spectrum:lategame/collect_hover_block",
        "display": {"icon": {"id": f"{MOD}:stratine_gem_block"}, "hidden": True,
                    "title": {"translate": f"advancements.{MOD}.the_scenic_route.title"},
                    "description": {"translate": f"advancements.{MOD}.the_scenic_route.description"}},
        "criteria": {"collided": {"trigger": "minecraft:impossible"}}, "requirements": [["collided"]]})
    for code, title, description in (
            ("en_us", "The Scenic Route", "Make a Hoverblock from two blocks of gems instead of floatblocks."),
            ("it_it", "La strada panoramica", "Crea un Hoverblock con due blocchi di gemme invece che con i floatblock.")):
        lang[code][f"advancements.{MOD}.the_scenic_route.title"] = title
        lang[code][f"advancements.{MOD}.the_scenic_route.description"] = description


def gen_alloys(lang):
    """Ricette delle 3 leghe (ALLOYS), voce del libro e advancement nascosto ALLOY_ACTIVE_ADV. La voce si sblocca col
    T8 E con ALLOY_ACTIVE_ADV: dove tutte le nostre ricette sono state tolte resta nascosta (niente ricette mancanti)."""
    pages = [{"type": "modonomicon:text", "title": f"book.{MOD}.guidebook.alloys.name",
              "text": f"book.{MOD}.guidebook.alloys.page0.text"}]
    # Nessun display: invisibile e senza notifica. Criterio "active" = AlloyRecipeGate.CRITERION.
    write_json(f"data/{MOD}/advancement/{ALLOY_ACTIVE_ADV}.json",
               {"criteria": {"active": {"trigger": "minecraft:impossible"}}, "requirements": [["active"]]})
    for a in ALLOYS:
        explain = f"{MOD}.recipe.fusion_shrine.explanation.{a['id']}"
        write_json(f"data/{MOD}/recipe/{alloy_recipe_path(a)}.json", {
            "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "allthemodium"}],
            "type": "spectrum:fusion_shrine",
            "time": ALLOY_TIME,
            "experience": ALLOY_XP,
            "fluid": {"fluid": a["fluid"]},
            "disable_yield_upgrades": True,
            "ingredients": [{"tag": f"c:ingots/{m}", "count": 1} for m in a["metals"]]
                           + [{"item": "allthemodium:piglich_heart", "count": 2},
                              {"item": "spectrum:bismuth_block", "count": 1},
                              {"item": a["gem"][0], "count": a["gem"][1]}]
                           + [{"item": p, "count": 1} for p in a["pure"]],
            "result": {"id": f"allthemodium:{a['id']}_ingot", "count": 1},
            "required_advancement": gate(ALLOY_GATE),
            "world_conditions": a["world"],
            # Come le ricette di Spectrum con world_conditions: la condizione scritta nella ricetta (EMI, libro).
            "description": {"type": "translatable", "translate": explain},
        })
        lang["en_us"][explain] = a["explain_en"]
        lang["it_it"][explain] = a["explain_it"]
        pages.append({"type": "spectrum:fusion_shrine_crafting", "title": f"item.allthemodium.{a['id']}_ingot",
                      "recipe_id": f"{MOD}:{alloy_recipe_path(a)}"})
    e = ALLOY_ENTRY
    for code, sfx in (("en_us", "en"), ("it_it", "it")):
        lang[code][f"book.{MOD}.guidebook.alloys.name"] = e["name_" + sfx]
        lang[code][f"book.{MOD}.guidebook.alloys.page0.text"] = e["page0_" + sfx]
    write_json(f"data/spectrum/modonomicon/books/guidebook/entries/equipment/{MOD}_alloys.json", {
        "name": f"book.{MOD}.guidebook.alloys.name",
        "description": f"book.{MOD}.added_by",
        "condition": {"type": "modonomicon:and", "children": [
            {"type": "modonomicon:advancement", "advancement_id": gate(ALLOY_GATE)},
            {"type": "modonomicon:advancement", "advancement_id": f"{MOD}:{ALLOY_ACTIVE_ADV}"}]},
        "icon": {"item": f"allthemodium:{ALLOYS[0]['id']}_ingot"},
        "category": "spectrum:equipment",
        "hide_while_locked": True,
        "parents": [{"entry": e["parent"]}],
        "background_u_index": 0,
        "background_v_index": 0,
        "x": e["x"],
        "y": e["y"],
        "pages": pages,
    })


def gen_object(obj, lang):
    gen_fusion_recipe(obj)
    gen_rest(obj, lang)


def gotten_with_tick(name, advancement_id):
    """Coppia di criteri in OR per un lucchetto di progressione. revelationary:advancement_gotten scatta solo nel
    momento in cui l'advancement viene assegnato: chi aggiunge l'addon a una partita già avanzata non lo vedrebbe mai.
    Il criterio minecraft:tick con il predicato del giocatore controlla di continuo se l'advancement è già ottenuto
    (formato 1.21.1: player = lista di loot condition entity_properties, type_specific player/advancements).
    Ritorna ({criteri}, [nomi]) da mettere in un'unica riga di requirements (OR)."""
    criteria = {
        name: {"trigger": "revelationary:advancement_gotten",
               "conditions": {"advancement_identifier": advancement_id}},
        "tick_" + name: {"trigger": "minecraft:tick", "conditions": {"player": [{
            "condition": "minecraft:entity_properties", "entity": "this",
            "predicate": {"type_specific": {"type": "minecraft:player",
                                            "advancements": {advancement_id: True}}}}]}},
    }
    return criteria, [name, "tick_" + name]


def gen_tier_unlock(tier_id):
    """unlocks/tiers/<nome del tier> (gate_path): il lucchetto precedente e il primo lingotto del tier. Per il T6 il lucchetto è il
    Pedestal complex di Spectrum; dal T7 è il tier precedente (che lo contiene già: checklist C, T6 -> T7 -> ...).
    Il lingotto (inventory_changed) scatta al primo cambio d'inventario anche a partita avanzata, non serve il tick.
    extra_unlocks (dal T8): altri advancement di Spectrum richiesti in AND (ricerca/04 §5.1: T8 = T7 + glass crest)."""
    tier = TIERS[tier_id]
    if "requires_tier" in tier:
        prev = tier["requires_tier"]
        criteria, built = gotten_with_tick(f"unlocked_{prev}", f"{gate(prev)}")
    else:
        criteria, built = gotten_with_tick("built_complex_pedestal", "spectrum:lategame/build_complex_pedestal_structure")
    requirements = [built]
    for adv in tier.get("extra_unlocks", []):
        c, req = gotten_with_tick("unlocked_" + adv.rpartition("/")[2], adv)  # es. unlocked_glass_crest_tools
        criteria.update(c)
        requirements.append(req)
    # T9: uno qualsiasi dei tre lingotti di lega (una sola riga di requirements = OR, ricerca/04 §5.1).
    ingots = []
    for tag in tier.get("alloys", [tier["ingot"]]):
        ingot = "has_" + tag.rpartition("/")[2] + "_ingot"  # es. has_allthemodium_ingot, has_vibranium_allthemodium_alloy_ingot
        criteria[ingot] = {"trigger": "minecraft:inventory_changed",
                           "conditions": {"items": [{"items": "#" + tag}]}}
        ingots.append(ingot)
    write_json(f"data/{MOD}/advancement/{gate_path(tier_id)}.json",
               {"criteria": criteria, "requirements": requirements + [ingots]})


def object_locks(obj):
    """Lucchetti dell'advancement dell'oggetto, come (nome del criterio, advancement): il tier e lo sblocco di ogni
    oggetto di Spectrum (o del tier precedente) usato come base o fusion_extra. Li usa anche lo scenario sblocchi."""
    locks = [(f"unlocked_{obj['tier']}", gate(obj['tier']))]
    for extra in [obj["base"]] + obj.get("fusion_extras", []):
        if isinstance(extra, str) and extra in EXTRA_UNLOCKS:
            locks.append(("unlocked_" + extra.partition(":")[2], EXTRA_UNLOCKS[extra]))
    return locks + obj.get("extra_locks", [])


def gen_rest(obj, lang):
    tier = TIERS[obj["tier"]]
    iid = item_id(obj)
    # Un advancement per oggetto, usato sia dalla ricetta sia dalla pagina del guidebook (checklist §A).
    # Richiede il tier e lo sblocco di ogni oggetto di Spectrum usato come base o extra (criteri tutti obbligatori).
    criteria, requirements = {}, []
    for name, adv in object_locks(obj):
        c, req = gotten_with_tick(name, adv)
        criteria.update(c)
        requirements.append(req)
    write_json(f"data/{MOD}/advancement/{unlock_path(obj)}.json", {"criteria": criteria, "requirements": requirements})
    if obj["kind"] in SPECIAL_MODELS:
        gen_special_models(obj, iid)
    else:
        gen_models(obj, iid)
    lang["en_us"][f"item.{MOD}.{iid}"] = f"{tier['name_en']} {obj['en']}"
    lang["it_it"][f"item.{MOD}.{iid}"] = f"{obj['it']} {tier['name_it'][IT_GENDER[obj['kind']]]}"
    lang["en_us"][f"book.{MOD}.guidebook.{obj['tier']}_equipment.{iid}.text"] = obj["guide_en"]
    lang["it_it"][f"book.{MOD}.guidebook.{obj['tier']}_equipment.{iid}.text"] = obj["guide_it"]


def make_texture(iid, suffix, source, tier_id):
    """Texture provvisoria ricolorata da una texture di Spectrum. Non sovrascrive mai una texture esistente."""
    tex = os.path.join(RES, f"assets/{MOD}/textures/item/{iid}{suffix}.png")
    if not os.path.exists(tex):
        subprocess.run([sys.executable, "-I", os.path.join(ROOT, "tools", "make_placeholder.py"), JAR,
                        source, tier_id, tex], check=True)


def gen_special_models(obj, iid):
    base, models, textures = SPECIAL_MODELS[obj["kind"]](iid)
    write_json(f"assets/{MOD}/models/item/{iid}.json", base)
    for suffix, model in models.items():
        write_json(f"assets/{MOD}/models/item/{iid}{suffix}.json", model)
    for suffix, source in textures.items():
        make_texture(iid, suffix, source, obj["tier"])


def gen_models(obj, iid):
    model = {"parent": MODEL_PARENT.get(obj["kind"], "minecraft:item/handheld"),
             "textures": {"layer0": f"{MOD}:item/{iid}"}}
    if obj["kind"] in PLACEHOLDER_TEXTURE:
        model["textures"]["layer0"] = f"{MOD}:item/{TIERS[obj['tier']]['prefix']}_{PLACEHOLDER_TEXTURE[obj['kind']]}"
        write_json(f"assets/{MOD}/models/item/{iid}.json", model)
        return
    variants = VARIANTS.get(obj["kind"], [])
    if obj["kind"] in OVERSIZED:
        # Stesso template di Spectrum (posa e scala in mano); l'override vale 1 solo nel rendering in mano.
        model["parent"] = "spectrum:templates_item/handheld_oversized"
        variants = [("_oversized", {"oversized": 1.0})]
    if variants:
        model["overrides"] = [{"predicate": pred, "model": f"{MOD}:item/{iid}{suffix}"} for suffix, pred in variants]
    write_json(f"assets/{MOD}/models/item/{iid}.json", model)
    for suffix, _ in variants:
        parent = "minecraft:item/fishing_rod" if obj["kind"] == "fishing_rod" else model["parent"]
        # Il modello _oversized non ha a sua volta override (come glass_crest_workstaff_oversized.json).
        write_json(f"assets/{MOD}/models/item/{iid}{suffix}.json",
                   {"parent": parent, "textures": {"layer0": f"{MOD}:item/{iid}{suffix}"}})
    # Texture provvisorie ricolorate dalla versione bedrock (o glass crest per gli oversized).
    source = OVERSIZED.get(obj["kind"], obj["base"].partition(":")[2])
    for suffix in [""] + [s for s, _ in variants]:
        make_texture(iid, suffix, source + suffix, obj["tier"])


# Voce-indizio «Idea», SOLO per il T6 (decisione dell'utente 2026-11-23: le Idee di T7, T8 e T9 sono state tolte),
# costruita come quelle di Spectrum (general/*_hint.json: spectrum:hint, parents [],
# hide_while_locked, read_by_default). Visibile dal primo attrezzo di malachite (lategame/create_malachite_tool,
# concesso dalla Fusion Shrine); le pagine si aprono gratis allo sblocco del tier. Costo 8/24 Moonstone Shard come
# le idee Moonstone di Spectrum: arrivati alla malachite il giocatore ha già craftato il Pedestal Moonstone (che
# consuma uno shard) e costruito la struttura complex, quindi li ha di sicuro (checklist §B).
# Titoli: chiavi di Spectrum (small_clue, concise_instructions); in it_it le definiamo noi, Spectrum non ha l'italiano.
HINTS = {
    "t6": {
        "visible_after": "spectrum:lategame/create_malachite_tool",
        "x": 6, "y": 8,
        "cost": [("spectrum:moonstone_shard", 8), ("spectrum:moonstone_shard", 24)],
        "titles": ["book.spectrum.guidebook.ideas.small_clue", "book.spectrum.guidebook.ideas.concise_instructions"],
        "text_en": [
            "Bedrock is the toughest thing I have ever worked with, yet something nags at me: it feels like a beginning, "
            "not an end. Somewhere down in the ancient cities, a golden metal glimmers with more than mere strength.",
            "That golden metal will not be worked on just any bench: it needs an altar worthy of it, and I have a feeling "
            "my best equipment has not had its last word yet.\\\n\\\n*Anything less would only embarrass it.*"],
        "text_it": [
            "La bedrock è la cosa più dura con cui abbia mai lavorato, eppure qualcosa mi tormenta: sembra un inizio, "
            "non una fine. Da qualche parte, giù nelle ancient city, un metallo dorato brilla di qualcosa di più della "
            "semplice forza.",
            "Quel metallo dorato non si lascia lavorare su un banco qualsiasi: ha bisogno di un altare alla sua altezza, "
            "e ho la sensazione che il mio equipaggiamento migliore non abbia ancora detto l'ultima parola.\\\n\\\n"
            "*Qualunque cosa di meno non farebbe altro che metterla in imbarazzo.*"],
    },
}
SPECTRUM_KEYS = {  # chiavi di Spectrum usate dalla nostra Idea: EN identico a Spectrum, IT nostro (Spectrum non l'ha)
    "en_us": {"book.spectrum.guidebook.idea": "An Idea",
              "book.spectrum.guidebook.ideas.small_clue": "An observation",
              "book.spectrum.guidebook.ideas.concise_instructions": "Concise Instructions"},
    "it_it": {"book.spectrum.guidebook.idea": "Un'idea",
              "book.spectrum.guidebook.ideas.small_clue": "Un'osservazione",
              "book.spectrum.guidebook.ideas.concise_instructions": "Istruzioni concise"},
}


def gen_tier_hint(tier_id, lang):
    h = HINTS[tier_id]
    pages = []
    for i in range(2):
        criteria, built = gotten_with_tick(f"unlocked_{tier_id}", gate(tier_id))
        criteria["hint_purchased"] = {"trigger": "minecraft:impossible"}
        write_json(f"data/{MOD}/advancement/triggers/hints/{tier_id}_page{i}.json",
                   {"criteria": criteria, "requirements": [["hint_purchased"] + built]})
        item, count = h["cost"][i]
        # Spectrum (1.12.9 e 1.13.0) legge `amount` (BookHintPage.fromJson); i suoi JSON e il wiki usano `cost`: scriviamo entrambe per compatibilità con la correzione futura.
        pages.append({"type": "spectrum:hint", "title": h["titles"][i],
                      "completion_advancement": f"{MOD}:triggers/hints/{tier_id}_page{i}",
                      "cost": {"item": item, "count": count},
                      "amount": {"item": item, "count": count},
                      "text": f"book.{MOD}.guidebook.{tier_id}_hint.page{i}.text"})
        for code in ("en_us", "it_it"):
            lang[code][f"book.{MOD}.guidebook.{tier_id}_hint.page{i}.text"] = h["text_" + code[:2]][i]
    for code in ("en_us", "it_it"):
        lang[code].update(SPECTRUM_KEYS[code])
        lang[code].pop(f"book.{MOD}.guidebook.{tier_id}_hint.description", None)
    write_json(f"data/spectrum/modonomicon/books/guidebook/entries/general/{MOD}_{tier_id}_hint.json", {
        "name": "book.spectrum.guidebook.idea",
        "description": f"book.{MOD}.added_by",  # le idee di Spectrum mostrano il soggetto; qui vale la regola «added by»
        "category": "spectrum:general",
        "hide_while_locked": True,
        "parents": [],
        "background_u_index": 0,
        "background_v_index": 5,
        "x": h["x"],
        "y": h["y"],
        "icon": "spectrum:textures/gui/guidebook/icons/idea.png",
        "condition": {"type": "modonomicon:advancement", "advancement_id": h["visible_after"]},
        "read_by_default": True,
        "pages": pages,
    })


def gen_tier_entry(tier_id, objs):
    tier = TIERS[tier_id]
    pages = [{"type": "modonomicon:text",
              "title": f"book.{MOD}.guidebook.{tier_id}_equipment.name",
              "text": f"book.{MOD}.guidebook.{tier_id}_equipment.page0.text"}]
    for obj in objs:
        pages.append({"type": "spectrum:fusion_shrine_crafting",
                      "title": f"item.{MOD}.{item_id(obj)}",
                      "recipe_id": f"{MOD}:{recipe_path(obj)}",
                      # Stesso advancement della ricetta: la pagina compare solo quando si può fare (checklist §A).
                      "condition": {"type": "modonomicon:advancement", "advancement_id": f"{MOD}:{unlock_path(obj)}"},
                      "text": f"book.{MOD}.guidebook.{tier_id}_equipment.{item_id(obj)}.text"})
    if tier_id in ARMOR_SET_PAGES and any(category(o) == "armor" for o in objs):
        pages.append({"type": "modonomicon:text",
                      "title": f"book.{MOD}.guidebook.{tier_id}_equipment.armor_set.title",
                      "text": f"book.{MOD}.guidebook.{tier_id}_equipment.armor_set.text"})
    write_json(f"data/spectrum/modonomicon/books/guidebook/entries/equipment/{MOD}_{tier_id}_equipment.json", {
        "name": f"book.{MOD}.guidebook.{tier_id}_equipment.name",
        "description": f"book.{MOD}.added_by",
        # Nascosta finché è bloccata, come le voci di Spectrum (nessuno spoiler, niente tooltip).
        "condition": {"type": "modonomicon:advancement", "advancement_id": gate(tier_id)},
        "icon": {"item": f"{MOD}:{item_id(objs[0])}"},
        "category": "spectrum:equipment",
        "hide_while_locked": True,
        "parents": [{"entry": tier["entry"]["parent"]}],
        "background_u_index": 0,
        "background_v_index": 0,
        "x": tier["entry"]["x"],
        "y": tier["entry"]["y"],
        "pages": pages,
    })


def gen_tags():
    by_tag = {}
    # La mazza di bedrock per prima, con i tag di tutte le mazze.
    for tag in KIND_TAGS["mace"]:
        by_tag.setdefault(tag, []).append(f"{MOD}:{BEDROCK_MACE['id']}")
    for obj in OBJECTS:
        for tag in KIND_TAGS[obj["kind"]]:
            by_tag.setdefault(tag, []).append(f"{MOD}:{item_id(obj)}")
    for tag, items in by_tag.items():
        ns, _, path = tag.partition(":")
        write_json(f"data/{ns}/tags/item/{path}.json", {"values": items})
    # Tag da cui togliere gli oggetti, come fa Spectrum con la bedrock: indistruttibili fuori dal tag della
    # durabilità (niente Unbreaking/Mending); armatura fuori da trimmable_armor (il modello 3D non ha i trim).
    remove = {"minecraft:enchantable/durability": OBJECTS,
              "minecraft:trimmable_armor": [o for o in OBJECTS if o["kind"] in ARMOR_KINDS]}
    for tag, objs in remove.items():
        if objs:
            ns, _, path = tag.partition(":")
            extra = [f"{MOD}:{BEDROCK_MACE['id']}"] if tag == "minecraft:enchantable/durability" else []
            write_json(f"data/{ns}/tags/item/{path}.json",
                       {"values": [], "remove": extra + [f"{MOD}:{item_id(o)}" for o in objs]})


def gen_ink_colors():
    """Colori d'inchiostro (data/<ns>/ink_color_mapping/item/, letti da ColorMappingDataLoader di Spectrum) per
    ingredienti e risultati delle nostre ricette Fusion Shrine: servono agli effetti della macchina."""
    mapping = {}
    for tier_id, fusion in FUSION.items():
        if any(is_fusion(o) and o["tier"] == tier_id for o in OBJECTS):
            for color, items in fusion["ink_colors"].items():
                mapping.setdefault(color, []).extend(i for i in items if i not in mapping.get(color, []))
    # Tutti i nostri oggetti col colore del tier: possono finire in Fusion Shrine ed
    # Enchanter (es. come base del tier successivo) e /spectrum sanity li vuole colorati (checklist §E).
    mapping.setdefault(BEDROCK_MACE["ink"], []).append(f"{MOD}:{BEDROCK_MACE['id']}")
    mapping.setdefault(BEDROCK_MACE["base_ink"][0], []).append(BEDROCK_MACE["base_ink"][1])
    # Piglich Heart (ingrediente delle leghe) arancio come la sua texture (media 199,147,44); senza, /spectrum sanity lo segnala.
    mapping.setdefault("spectrum:orange", []).append("allthemodium:piglich_heart")
    for obj in OBJECTS:
        mapping.setdefault(FUSION_INK[obj["tier"]], []).append(f"{MOD}:{item_id(obj)}")
    for b in COMPACT_BLOCKS:  # ingredienti delle leghe alla Fusion Shrine: colore della gemma
        mapping.setdefault(b["ink"], []).append(f"{MOD}:{b['id']}")
    if mapping:
        write_json(f"data/{MOD}/ink_color_mapping/item/{MOD}.json", mapping)


def drop_stale_lang(lang):
    """Toglie le traduzioni generate per oggetti non più in OBJECTS (i file generati vanno invece cancellati a mano)."""
    ids = {item_id(o) for o in OBJECTS}
    for tier_id, tier in TIERS.items():
        prefixes = (f"item.{MOD}.{tier['prefix']}_", f"book.{MOD}.guidebook.{tier_id}_equipment.{tier['prefix']}_")
        for code in lang:
            for key in [k for k in lang[code] if k.startswith(prefixes)]:
                rest = key[len(next(p for p in prefixes if key.startswith(p))):]
                if f"{tier['prefix']}_{rest.removesuffix('.text')}" not in ids:
                    del lang[code][key]
        # Testi delle Idee dei tier che non ne hanno più una (HINTS: solo T6 dal 2026-11-23).
        if tier_id not in HINTS:
            for code in lang:
                for key in [k for k in lang[code] if k.startswith(f"book.{MOD}.guidebook.{tier_id}_hint.")]:
                    del lang[code][key]
        # Pagina armor_set solo per i tier che la possiedono (T6 e T9).
        if tier_id not in ARMOR_SET_PAGES:
            for code in lang:
                lang[code].pop(f"book.{MOD}.guidebook.{tier_id}_equipment.armor_set.title", None)
                lang[code].pop(f"book.{MOD}.guidebook.{tier_id}_equipment.armor_set.text", None)
    # Vecchie chiavi orfane (es. unbreakable del T6)
    for code in lang:
        lang[code].pop(f"book.{MOD}.guidebook.t6_equipment.unbreakable.title", None)
        lang[code].pop(f"book.{MOD}.guidebook.t6_equipment.unbreakable.text", None)


def gen_armor_texture(tier_id):
    """Texture del modello 3D indossato (stesso layout 128×128 di bedrock_armor.png), provvisoria e ricolorata.
    SAArmorItem.getArmorTexture la cerca in textures/armor/<prefisso>_armor.png. Non sovrascrive mai."""
    tex = os.path.join(RES, f"assets/{MOD}/textures/armor/{TIERS[tier_id]['prefix']}_armor.png")
    if not os.path.exists(tex):
        os.makedirs(os.path.dirname(tex), exist_ok=True)
        subprocess.run([sys.executable, "-I", os.path.join(ROOT, "tools", "make_placeholder.py"), JAR,
                        "assets/spectrum/textures/armor/bedrock_armor.png", tier_id, tex], check=True)


# ---------- Scenario «sblocchi» (src/dev/resources/scenarios/sblocchi.json) ----------
# Concede IN ORDINE gli advancement che servono per vedere in EMI e nel guidebook le ricette di tutti i tier di
# TIERS/OBJECTS: prima la progressione di Spectrum richiesta (SPECTRUM_BASE_UNLOCKS), poi per ogni tier il lucchetto
# del tier, gli sblocchi di Spectrum degli ingredienti di ogni oggetto (object_locks, gli stessi dell'advancement) e
# l'advancement dell'oggetto, infine le pagine dell'Idea (solo T6). Si rigenera da solo: un tier nuovo in TIERS/OBJECTS (T8,
# Alloy) finisce nello scenario senza toccarlo. Non dà oggetti e non cambia la modalità di gioco: si può usare nel
# proprio mondo con /sa scenario run sblocchi.
SCENARIO_DIR = os.path.join(ROOT, "src", "dev", "resources", "scenarios")
# Progressione di Spectrum richiesta da tutti i tier, in ordine. "until" = l'advancement e i suoi antenati.
# Le ultime voci sono gli advancement "mantello Revelationary" degli ingredienti Spectrum (altrimenti mostrati camuffati da oggetti vanilla con nomi illeggibili).
SPECTRUM_BASE_UNLOCKS = [
    ("spectrum:place_pedestal", "Pedestal: sblocco del tipo di ricetta, EMI lo chiede per mostrare le ricette Pedestal"),
    ("spectrum:lategame/build_complex_pedestal_structure", "Pedestal Moonstone: tier complex delle ricette Pedestal"),
    ("spectrum:build_fusion_shrine", "Fusion Shrine: sblocco del tipo di ricetta"),
    ("spectrum:lategame/create_malachite_tool", "primo attrezzo di malachite: rende visibile l'Idea del T6"),
    ("spectrum:milestones/unlock_ink_use", "Ink: area della workstaff, overcharge della balestra, modalità del bident"),
    ("spectrum:midgame/break_decayed_bedrock", "rivela la Bedrock Dust (camuffata da polvere da sparo da Revelationary)"),
    ("spectrum:hidden/collect_shards/amethyst", "rivela la Amethyst Powder (camuffata da colorante)"),
    ("spectrum:hidden/collect_shards/citrine", "rivela la Citrine Powder (camuffata da colorante)"),
    ("spectrum:hidden/collect_shards/topaz", "rivela la Topaz Powder (camuffata da colorante)"),
    ("spectrum:create_onyx_shard", "rivela la Onyx Powder (T7+)"),
    ("spectrum:lategame/collect_moonstone", "rivela la Moonstone Powder (T8+); esplicito per sicurezza"),
    ("spectrum:milestones/unlock_shooting_stars", "rivela la Stardust (T9: camuffata da tintura viola da Revelationary)"),
    # Pure Diamond (T9, attrezzi semplici): nessuna riga, non è camuffato (jar 1.13: SpectrumItems.PURE_DIAMOND è un Item normale,
    # nessun milestones/reveal_*). Lo ottiene chi ha già fuso la workstaff glass crest del T6 (8 Pure Diamond).
]


def gen_unlock_scenario():
    steps, granted = [], set()

    def log(text):
        steps.append({"action": "log", "text": text})

    def grant(adv, why, mode):
        if adv in granted:
            return
        granted.add(adv)
        log(f"concedo {adv} ({mode}): {why}")
        # expect any: se l'advancement c'è già il comando "fallisce" (niente da concedere); il controllo vero è sotto
        steps.append({"action": "command", "expect": "any", "command": f"advancement grant @s {mode} {adv}"})

    log("Sblocchi in ordine fino all'ultimo tier. Nessun oggetto dato, modalità di gioco invariata.")
    for adv, why in SPECTRUM_BASE_UNLOCKS:
        grant(adv, why, "until")
    # Mazza di bedrock (prima del T6, che la usa come base).
    log("== Mazza di bedrock")
    grant(BEDROCK_MACE["unlock"], "ricetta e pagina della mazza di bedrock (attrezzi bedrock di Spectrum)", "until")
    checks = []
    for tier_id, tier in TIERS.items():
        objs = [o for o in OBJECTS if o["tier"] == tier_id]
        if not objs:
            continue
        log(f"== {tier_id.upper()} {tier['name_en']}: {len(objs)} oggetti")
        hint = HINTS.get(tier_id)
        if hint and not hint["visible_after"].startswith(MOD + ":"):
            grant(hint["visible_after"], f"rende visibile l'Idea del {tier_id.upper()}", "until")
        if "requires_tier" in tier:
            grant(gate(tier['requires_tier']), "tier precedente", "only")
        for adv in tier.get("extra_unlocks", []):
            grant(adv, f"lucchetto del {tier_id.upper()}", "until")
        # Il lingotto del tier (inventory_changed) non serve: l'advancement si concede intero, senza dare oggetti.
        grant(gate(tier_id), f"tier {tier['name_en']} (al posto del primo lingotto {tier['ingot']})", "only")
        for obj in objs:
            for _, adv in object_locks(obj)[1:]:
                grant(adv, f"ingrediente di {item_id(obj)}", "only" if adv.startswith(MOD + ":") else "until")
            grant(f"{MOD}:{unlock_path(obj)}", f"ricetta e pagina di {item_id(obj)}", "only")
        if hint:
            for i in range(len(hint["cost"])):
                grant(f"{MOD}:triggers/hints/{tier_id}_page{i}", f"pagina {i} dell'Idea, in chiaro", "only")
        checks.append((tier_id, objs))

    steps.append({"action": "wait", "ticks": 40})  # il libro del client ci mette un po' ad aggiornare le voci
    log("Controllo: advancement, ricette (server e client) e voci del guidebook")
    for adv in sorted(granted):
        steps.append({"action": "assert_advancement", "id": adv})
    mace_entry = f"spectrum:equipment/{MOD}_{BEDROCK_MACE['id']}"
    steps += [{"action": "assert_recipe_unlocked", "recipe": f"{MOD}:{BEDROCK_MACE['recipe']}"},
              {"action": "assert_book_entry", "entry": mace_entry, "unlocked": True},
              {"action": "assert_book_entry", "entry": mace_entry, "page": 1, "unlocked": True}]
    for tier_id, objs in checks:
        entry = f"spectrum:equipment/{MOD}_{tier_id}_equipment"
        steps.append({"action": "assert_book_entry", "entry": entry, "unlocked": True})
        for i, obj in enumerate(objs):
            steps.append({"action": "assert_recipe_unlocked", "recipe": f"{MOD}:{recipe_path(obj)}"})
            steps.append({"action": "assert_book_entry", "entry": entry, "page": i + 1, "unlocked": True})
        if tier_id in HINTS:
            steps.append({"action": "assert_book_entry", "entry": f"spectrum:general/{MOD}_{tier_id}_hint", "unlocked": True})
        # Una ricetta in EMI (bloccata = «You have not discovered this recipe yet») e la voce del libro.
        if objs:
            obj = objs[0]
            steps += [{"action": "open_screen", "screen": "recipes", "recipe": f"{MOD}:{recipe_path(obj)}"},
                      {"action": "wait", "ticks": 5},
                      {"action": "screenshot", "name": f"emi_{tier_id}_{item_id(obj)}"},
                      {"action": "close_screen"}]
        steps += [{"action": "open_screen", "screen": "guidebook", "entry": entry, "page": 0},
                  {"action": "wait", "ticks": 5},
                  {"action": "screenshot", "name": f"libro_{tier_id}"},
                  {"action": "close_screen"}]
    log(f"Fatto: {len(granted)} advancement concessi in ordine")
    scenario = {"description": "Sblocchi in ordine (Spectrum, poi ogni tier e i suoi oggetti) per vedere in EMI e nel "
                               "guidebook tutte le ricette; non dà oggetti né cambia la modalità di gioco",
                "stop_on_fail": False, "steps": steps}
    os.makedirs(SCENARIO_DIR, exist_ok=True)
    with open(os.path.join(SCENARIO_DIR, "sblocchi.json"), "w", encoding="utf-8") as f:
        f.write("// GENERATO da tools/gen_data.py (gen_unlock_scenario): non modificarlo a mano, rilancia il generatore.\n")
        json.dump(scenario, f, indent=2, ensure_ascii=False)
        f.write("\n")


def roman(n):
    """Numero romano (1-3999)."""
    out = ""
    for value, sym in ((1000, "M"), (900, "CM"), (500, "D"), (400, "CD"), (100, "C"), (90, "XC"), (50, "L"),
                       (40, "XL"), (10, "X"), (9, "IX"), (5, "V"), (4, "IV"), (1, "I")):
        while n >= value:
            out += sym
            n -= value
    return out


def drop_stale_recipes():
    """Cancella le ricette JSON che il generatore non scrive più (es. le vecchie Pedestal del T6, passate alla Fusion
    Shrine): niente doppie ricette per lo stesso oggetto. Tutte le ricette della mod sono generate da qui."""
    base = os.path.join(RES, f"data/{MOD}/recipe")
    wanted = {os.path.normpath(os.path.join(base, recipe_path(o) + ".json")) for o in OBJECTS}
    wanted.add(os.path.normpath(os.path.join(base, BEDROCK_MACE["recipe"] + ".json")))
    wanted |= {os.path.normpath(os.path.join(base, alloy_recipe_path(a) + ".json")) for a in ALLOYS}
    wanted |= {os.path.normpath(os.path.join(base, p + ".json")) for b in COMPACT_BLOCKS for p in compact_recipe_paths(b)}
    for dirpath, _, files in os.walk(base, topdown=False):
        for name in files:
            path = os.path.normpath(os.path.join(dirpath, name))
            if name.endswith(".json") and path not in wanted:
                os.remove(path)
                print("Ricetta non più generata, cancellata:", os.path.relpath(path, ROOT))
        if dirpath != base and not os.listdir(dirpath):
            os.rmdir(dirpath)


# Massimo vanilla (max_level del JSON di Minecraft 1.21.1, colonna «max originale» di ricerca/09 A-B) dei 42 incantesimi
# della tabella di SAEnchantCap (stesso elenco: lo controlla il GameTest overenchanting_advancement).
VANILLA_MAX = {
    "sharpness": 5, "smite": 5, "bane_of_arthropods": 5, "sweeping_edge": 3, "fire_aspect": 2, "knockback": 2,
    "looting": 3, "breach": 4, "density": 5, "wind_burst": 3, "efficiency": 5, "fortune": 3, "silk_touch": 1,
    "unbreaking": 3, "mending": 1, "power": 5, "punch": 2, "flame": 1, "infinity": 1, "piercing": 4,
    "quick_charge": 3, "multishot": 1, "impaling": 5, "loyalty": 3, "riptide": 3, "channeling": 1, "protection": 4,
    "fire_protection": 4, "blast_protection": 4, "projectile_protection": 4, "feather_falling": 4, "thorns": 3,
    "respiration": 3, "aqua_affinity": 1, "depth_strider": 3, "frost_walker": 2, "soul_speed": 3, "swift_sneak": 3,
    "luck_of_the_sea": 3, "lure": 3, "binding_curse": 1, "vanishing_curse": 1,
}


def gen_overenchanting_unlock():
    """Override di spectrum:milestones/unlock_overenchanting_with_enchanter (stesso percorso: il nostro pack si carica
    dopo quello di Spectrum, ordering AFTER nel mods.toml). In Spectrum (1.12.9 e 1.13.0) l'unico criterio è
    revelationary:advancement_gotten su spectrum:__wip, che non esiste: overenchanting irraggiungibile (ricerca/03 §1.3).
    Il file di Spectrum non ha display, parent né rewards: non c'è altro da conservare. Nuova condizione (decisione
    utente): avere in inventario, con uno dei 42 incantesimi della tabella ATM10 sopra il massimo vanilla (es.
    Sharpness VI+, Protection V+),
    - un libro (qualsiasi oggetto con minecraft:stored_enchantments): criteri book_*;
    - oppure un oggetto incantato (minecraft:enchantments) che NON è nostro (predicato spectral_ascension:not_ours,
      SAPredicates): criteri item_*. Contano il bottino di Apotheosis e gli oggetti vanilla, di Spectrum (es. lo
      spadone glass crest, Sweeping Edge IV: decisione utente 2026-11-24) e delle altre mod; non i nostri pezzi T6-T9.
    Criteri in OR (una prima riga di requirements), tutti minecraft:inventory_changed: si valutano a ogni cambio
    dell'inventario e al login come prima. Seconda riga di requirements (AND con la prima): aver costruito l'Enchanter,
    cioè l'advancement spectrum:midgame/build_enchanting_structure (scatta su spectrum:completed_multiblock). Senza,
    un libro Sharpness VI trovato prima dell'Enchanter sbloccava subito la voce «Overchanting». Si usa
    gotten_with_tick (advancement_gotten + tick col predicato sull'advancement), che va bene in entrambi gli ordini:
    advancement_gotten scatta solo all'assegnazione, il tick vede anche l'advancement già ottenuto prima del libro.
    Il tetto delle ricette di upgrade è nel mixin EnchantmentUpgradeRecipeMixin."""
    criteria = {}
    for name, vmax in VANILLA_MAX.items():
        criteria[f"book_{name}_above_vanilla"] = {
            "trigger": "minecraft:inventory_changed",
            "conditions": {"items": [{"predicates": {"minecraft:stored_enchantments": [
                {"enchantments": f"minecraft:{name}", "levels": {"min": vmax + 1}}]}}]},
        }
    for name, vmax in VANILLA_MAX.items():
        criteria[f"item_{name}_above_vanilla"] = {
            "trigger": "minecraft:inventory_changed",
            "conditions": {"items": [{"predicates": {
                "minecraft:enchantments": [{"enchantments": f"minecraft:{name}", "levels": {"min": vmax + 1}}],
                f"{MOD}:not_ours": {}}}]},
        }
    enchanting = list(criteria)
    gate, gate_names = gotten_with_tick("built_enchanter", "spectrum:midgame/build_enchanting_structure")
    criteria.update(gate)
    write_json("data/spectrum/advancement/milestones/unlock_overenchanting_with_enchanter.json",
               {"criteria": criteria, "requirements": [enchanting, gate_names]})


# Pagina «Overchanting» del guidebook di Spectrum (entries/enchanting/overchanting.json): l'elenco «vanilla → massimo»
# sta nelle chiavi di lingua page1..page3.text (non nel JSON della voce). I numeri di Spectrum non coincidono con le
# ricette spectrum:enchantment_upgrade (massimo = levels + 1) tagliate al tetto ATM10 (EnchantmentUpgradeRecipeMixin):
# qui sono corretti Exuberance (10 -> 8), Bane of Arthropods (8 -> 5: la ricetta ha 3 livelli, massimo 4,
# sotto il massimo vanilla 5, quindi non si alza) e Thorns (6 -> 5, tetto ATM10). Tutto il resto è copiato da Spectrum 1.13.0
# (in 1.13 la ricetta di Sniping ha un livello in meno: massimo 4, come scrive Spectrum).
# Le chiavi vanno in assets/spectrum/lang/en_us.json (stesso file di Spectrum, il nostro pack si carica dopo): nel
# namespace della mod i namespace sono caricati in ordine alfabetico e «spectrum» vincerebbe. Spectrum non ha it_it (il nostro it_it ha solo page2/3, vedi OVERCHANTING_IT).
OVERCHANTING_PAGES = {
    "book.spectrum.guidebook.overchanting.page1.text": "- Clovers' Favor: 3 \u2192 6\n- Disarming: 2 \u2192 4\n- Exuberance: 5 \u2192 8\n- First Strike: 2 \u2192 5\n- Improved Critical: 2 \u2192 4\n- Inertia: 2 \u2192 5\n- Tight Grip: 2 \u2192 4\n- Trophy Hunter: 3 \u2192 5\n- Sniping: 2 \u2192 4",
    "book.spectrum.guidebook.overchanting.page2.text": "- Bane of Arthrop.: 5 \u2192 5\n- Blast Protection: 4 \u2192 8\n- Depth Strider: 3 \u2192 3\n- Efficiency: 5 \u2192 8\n- Feather Falling: 4 \u2192 6\n- Fire Aspect: 2 \u2192 4\n- Fire Protection: 4 \u2192 8\n- Fortune: 3 \u2192 5\n- Frost Walker: 2 \u2192 4\n- Impaling: 5 \u2192 8\n- Knockback: 2 \u2192 5\n- Looting: 3 \u2192 6\n- Loyalty: 3 \u2192 4",
    "book.spectrum.guidebook.overchanting.page3.text": "- Luck of the Sea: 3 \u2192 5\n- Lure: 3 \u2192 5\n- Piercing: 4 \u2192 8\n- Power: 5 \u2192 8\n- Proj. Protection: 4 \u2192 8\n- Protection: 4 \u2192 8\n- Punch: 2 \u2192 5\n- Quick Charge: 3 \u2192 5\n- Respiration: 3 \u2192 6\n- Riptide: 3 \u2192 4\n- Sharpness: 5 \u2192 8\n- Smite: 5 \u2192 8\n- Soul Speed: 3 \u2192 4\n- Sweeping Edge: 3 \u2192 7\n- Thorns: 3 \u2192 5\n- Unbreaking: 3 \u2192 6",
}


def spectrum_upgrade_caps():
    """Livello massimo delle ricette spectrum:enchantment_upgrade dei vanilla nel jar di Spectrum (levels + 1)."""
    import zipfile
    caps = {}
    with zipfile.ZipFile(JAR) as z:
        for name in z.namelist():
            if name.startswith("data/spectrum/recipe/enchantment_upgrade/minecraft/") and name.endswith(".json"):
                d = json.loads(z.read(name))
                caps[d["enchantment"].split(":")[1]] = len(d["levels"]) + 1
    return caps


# Nomi abbreviati nell'elenco del guidebook -> id dell'incantesimo vanilla.
OVERCHANTING_SHORT_NAMES = {"Bane of Arthrop.": "bane_of_arthropods", "Proj. Protection": "projectile_protection"}


def overchanting_pages():
    """Testi del guidebook: i valori sono quelli CON Apothic (come prima); dove il massimo mostrato senza Apothic è diverso
    si aggiunge fra parentesi (es. «Thorns: 3 -> 5 (6)»), e la prima riga della pagina 1 spiega la parentesi. Massimo mostrato
    = min(tetto della ricetta di Spectrum, tetto nostro della modalità, se c'è). Per i vanilla il valore scritto a mano deve
    coincidere con quello calcolato con Apothic: altrimenti il generatore si ferma."""
    spectrum, atm, plain = spectrum_upgrade_caps(), atm10_max(), plain_caps()
    pages = {}
    for key, text in OVERCHANTING_PAGES.items():
        lines = []
        for line in text.split("\n"):
            m = re.fullmatch("- (.+): (\\d+) \u2192 (\\d+)", line)
            ench = m and OVERCHANTING_SHORT_NAMES.get(m.group(1), m.group(1).lower().replace(" ", "_"))
            if m and ench in VANILLA_MAX:
                # La ricetta non abbassa mai sotto il massimo vanilla (Bane of Arthropods: ricetta 4, massimo 5).
                recipe_cap = max(spectrum[ench], VANILLA_MAX[ench])
                shown = int(m.group(3))
                assert shown == min(recipe_cap, atm[ench]), f"guidebook {line!r}: calcolato {min(recipe_cap, atm[ench])} con Apothic"
                without = min(recipe_cap, plain.get(ench, recipe_cap))
                if without != shown:
                    line += f" ({without})"
            lines.append(line)
        if key.endswith("page1.text"):
            lines.insert(0, "(n): without Apothic Enchanting")
        pages[key] = "\n".join(lines)
    return pages


# Pagine 2 e 3 in italiano (design/traduzioni/it_overenchanting.md, approvate il 2026-12-04): (nome italiano abbreviato,
# nome inglese della riga di OVERCHANTING_PAGES), in ordine alfabetico italiano. I livelli «N → M» NON sono scritti qui:
# si prendono dalla tabella inglese. La page1 (incantesimi di Spectrum) resta inglese: la lingua italiana ricade sull'inglese.
OVERCHANTING_IT = {
    "book.spectrum.guidebook.overchanting.page2.text": [
        ("Affilatezza", "Sharpness"), ("Anatema", "Smite"), ("Aspetto di fuoco", "Fire Aspect"),
        ("Atterr. morbido", "Feather Falling"), ("Carica rapida", "Quick Charge"), ("Contraccolpo", "Knockback"),
        ("Efficienza", "Efficiency"), ("Esca", "Lure"), ("Flagello artrop.", "Bane of Arthrop."),
        ("Fortuna", "Fortune"), ("Fortuna del mare", "Luck of the Sea"), ("Impalamento", "Impaling"),
        ("Impatto", "Punch"), ("Indistruttib.", "Unbreaking")],
    "book.spectrum.guidebook.overchanting.page3.text": [
        ("Lama sferzante", "Sweeping Edge"), ("Lealtà", "Loyalty"), ("Passo anfibio", "Depth Strider"),
        ("Passo gelato", "Frost Walker"), ("Perforazione", "Piercing"), ("Potenza", "Power"),
        ("Protezione", "Protection"), ("Prot. proiettili", "Proj. Protection"), ("Prot. fuoco", "Fire Protection"),
        ("Prot. esplosioni", "Blast Protection"), ("Respirazione", "Respiration"), ("Risacca", "Riptide"),
        ("Saccheggio", "Looting"), ("Spine", "Thorns"), ("Velocità anime", "Soul Speed")],
}


def overchanting_pages_it():
    """Pagine 2 e 3 italiane: stessi livelli della tabella inglese (OVERCHANTING_PAGES), nomi dalla traduzione. Si ferma se
    un incantesimo inglese non ha la riga italiana (o viceversa), o se una riga (senza il «- ») supera i 23 caratteri (proxy del a-capo)."""
    levels = {}
    english = overchanting_pages()  # il testo inglese già finito: i livelli e l'eventuale « (n)» (massimo senza Apothic) passano uguali
    for key in ("book.spectrum.guidebook.overchanting.page2.text", "book.spectrum.guidebook.overchanting.page3.text"):
        for line in english[key].split("\n"):
            m = re.fullmatch("- (.+): (\\d+ \u2192 \\d+(?: \\(\\d+\\))?)", line)
            levels[m.group(1)] = m.group(2)
    mapped = [en for rows in OVERCHANTING_IT.values() for _, en in rows]
    assert sorted(mapped) == sorted(levels) and len(mapped) == 29, \
        f"guidebook it: incantesimi senza riga italiana {sorted(set(levels) - set(mapped))}, in più {sorted(set(mapped) - set(levels))}"
    pages = {}
    for key, rows in OVERCHANTING_IT.items():
        lines = [f"- {it}: {levels[en]}" for it, en in rows]
        assert all(len(l) - 2 <= 23 for l in lines), f"guidebook it: riga oltre 23 caratteri in {key}"
        pages[key] = "\n".join(lines)
    return pages


def gen_overchanting_guidebook():
    write_json("assets/spectrum/lang/en_us.json", overchanting_pages())
    write_json("assets/spectrum/lang/it_it.json", overchanting_pages_it())


# Minerali di Spectrum nella Mining Dimension di Allthemodium (ricerca/12 §3). Quote assolute: la dimensione e' a strati
# (end stone -63..0, netherrack 1..64, deepslate 65..128, stone 129..247). Le configured feature sono quelle di Spectrum.
MINING_DIM_BIOME = "allthemodium:mining"  # id diretto, NON il tag mining_biomes (contiene anche i biomi di The Other)
MINING_DIM_ORES = [
    # ore, count, rarity_filter, tipo di altezza, min, max
    ("shimmerstone_ore", 6, None, "minecraft:uniform", 65, 247),
    ("azurite_ore", 1, 64, "minecraft:trapezoid", 65, 128),
    ("stratine_ore", 6, None, "minecraft:trapezoid", 1, 64),
    ("paltaeria_ore", 2, None, "minecraft:trapezoid", -63, 0),
]


def gen_mining_dim_ores():
    for ore, count, rarity, htype, lo, hi in MINING_DIM_ORES:
        placement = []
        if rarity:
            placement.append({"type": "minecraft:rarity_filter", "chance": rarity})
        placement += [
            {"type": "minecraft:count", "count": count},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range",
             "height": {"type": htype, "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}},
            {"type": "minecraft:biome"},
        ]
        write_json(f"data/{MOD}/worldgen/placed_feature/mining_dim/{ore}.json",
                   {"feature": f"spectrum:{ore}", "placement": placement})
        write_json(f"data/{MOD}/neoforge/biome_modifier/mining_dim/{ore}.json", {
            "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "allthemodium"},
                                    {"type": f"{MOD}:mining_dimension_ores"}],  # SAConfig
            "type": "neoforge:add_features",
            "biomes": MINING_DIM_BIOME,
            "features": f"{MOD}:mining_dim/{ore}",
            "step": "underground_ores",
        })


ABOUT_MORE = {
    "title_en": "Descent", "title_it": "Discesa",
    "text_en": "Gold in the ancient cities, green in the Nether, violet in the End. I carried each one home and watched my Spectrum gear take them in as if it had been waiting all along.<br><br>The last one was different. It did not shine. It *listened*.<br><br>*Some doors only open from the far side of the bedrock.*",
    "text_it": "Oro nelle ancient city, verde nel Nether, viola nell'End. Li ho portati a casa uno a uno e ho visto il mio equipaggiamento di Spectrum accoglierli come se non aspettasse altro.<br><br>L'ultimo era diverso. Non brillava. *Ascoltava*.<br><br>*Alcune porte si aprono solo dal lato più lontano del bedrock.*",
    "tip_en": "*Pro tip: the built-in resource pack \"Eternal Classics\" gives the equipment a different style. Switch it on in the resource packs menu.*",
    "tip_it": "*Consiglio: il resource pack integrato «Eternal Classics» dà all'equipaggiamento un altro stile. Accendilo dal menu dei resource pack.*",
}


ABOUT_TEXT = {
    "text_en": "Spectral Ascension carries Spectrum's equipment into the late game of the [#](bb00bb)Allthemodium[#]() metals: four new tiers, from Trichromatic to Prismatic.<br><br>Perhaps there is a metal out there stronger than bedrock itself, waiting for someone worthy of it.<br><br>This is an **unofficial addon**, made and maintained by its own authors, not by the Spectrum team. Please report its issues to the addon, not to Spectrum.<br><br>Thanks to DaFuqs and the Spectrum team for the permission and for Spectrum itself.",
    "text_it": "Spectral Ascension porta l'equipaggiamento di Spectrum nel late game dei metalli di [#](bb00bb)Allthemodium[#](): quattro nuovi tier, dal tricromatico al prismatico.<br><br>Forse da qualche parte esiste un metallo più forte della bedrock stessa, in attesa di qualcuno che ne sia degno.<br><br>È un **addon non ufficiale**, creato e mantenuto dai suoi autori, non dal team di Spectrum. Segnala i suoi problemi all'addon, non a Spectrum.<br><br>Grazie a DaFuqs e al team di Spectrum per il permesso e per Spectrum stesso.",
}


def gen_about_entry(lang):
    """Voce General «Addon: Spectral Ascension»: pagina 1 (about, ABOUT_TEXT) + pagina 2 (Descent) + pagina 3 (consiglio)."""
    base = f"book.{MOD}.guidebook.{MOD}"
    for code, sfx in (("en_us", "en"), ("it_it", "it")):
        lang[code][f"{base}.about.text"] = ABOUT_TEXT["text_" + sfx].replace("<br>", "\\\n")
        lang[code][f"{base}.more.title"] = ABOUT_MORE["title_" + sfx]
        # `<br>` = a capo del lang di Spectrum: backslash + newline
        lang[code][f"{base}.more.text"] = ABOUT_MORE["text_" + sfx].replace("<br>", "\\\n")
        lang[code][f"{base}.more.tip.text"] = ABOUT_MORE["tip_" + sfx]
    write_json(f"data/spectrum/modonomicon/books/guidebook/entries/general/{MOD}.json", {
        "name": f"{base}.name",
        "description": f"book.{MOD}.added_by",
        "icon": {"item": f"{MOD}:trichromatic_workstaff"},
        "category": "spectrum:general",
        "hide_while_locked": False,
        "background_u_index": 0,
        "background_v_index": 4,
        "x": -13,
        "y": -4,
        "read_by_default": True,
        "pages": [
            {"type": "modonomicon:text", "title": f"{base}.about.title", "text": f"{base}.about.text"},
            {"type": "modonomicon:text", "title": f"{base}.more.title", "text": f"{base}.more.text"},
            {"type": "modonomicon:text", "text": f"{base}.more.tip.text"},
        ],
    })


def main():
    check_levels()
    lang = {}
    for code in ("en_us", "it_it"):
        with open(os.path.join(RES, f"assets/{MOD}/lang/{code}.json"), encoding="utf-8") as f:
            lang[code] = json.load(f)
    drop_stale_lang(lang)
    gen_about_entry(lang)
    gen_bedrock_mace(lang)
    gen_alloys(lang)
    gen_scenic_route(lang)
    gen_compact_blocks(lang)
    for obj in OBJECTS:
        gen_object(obj, lang)
    for tier_id in TIERS:
        objs = [o for o in OBJECTS if o["tier"] == tier_id]
        if objs:
            gen_tier_unlock(tier_id)
            gen_tier_entry(tier_id, objs)
            for code, suffix in (("en_us", "en"), ("it_it", "it")):
                page0 = f"book.{MOD}.guidebook.{tier_id}_equipment.page0.text"
                lang[code][f"book.{MOD}.guidebook.{tier_id}_equipment.name"] = TIERS[tier_id]["entry_name_" + suffix]
                lang[code][page0] = TIERS[tier_id]["page0_" + suffix]
                lang[code].pop(f"book.{MOD}.guidebook.{tier_id}_equipment.locked", None)  # tooltip rimosso
            if tier_id in HINTS:
                gen_tier_hint(tier_id, lang)
            lang["en_us"][f"recipeGroup.spectrum.{MOD}_{tier_id}_tools"] = f"{TIERS[tier_id]['name_en']} Tools"
            lang["it_it"][f"recipeGroup.spectrum.{MOD}_{tier_id}_tools"] = f"Attrezzi {TIERS[tier_id]['name_it']['mp']}"
            if any(category(o) == "armor" for o in objs):
                gen_armor_texture(tier_id)
                lang["en_us"][f"recipeGroup.spectrum.{MOD}_{tier_id}_armor"] = f"{TIERS[tier_id]['name_en']} Armor"
                lang["it_it"][f"recipeGroup.spectrum.{MOD}_{tier_id}_armor"] = f"Armatura {TIERS[tier_id]['name_it']['f']}"
                if tier_id in ARMOR_SET_PAGES:
                    for code, suffix in (("en_us", "en"), ("it_it", "it")):
                        lang[code][f"book.{MOD}.guidebook.{tier_id}_equipment.armor_set.title"] = ARMOR_SET_PAGES[tier_id]["title_" + suffix]
                        lang[code][f"book.{MOD}.guidebook.{tier_id}_equipment.armor_set.text"] = ARMOR_SET_PAGES[tier_id]["text_" + suffix]
    # Tooltip dell'armatura (SAArmorItem.appendHoverText): uguale per tutti i tier, %s = Dike del set.
    # Workstaff (SATools.Workstaff): costo dell'area in White Ink nel tooltip e messaggio quando l'inchiostro manca.
    lang["en_us"][f"item.{MOD}.workstaff.aoe_cost"] = "Area mining costs %s White Ink per block"
    lang["it_it"][f"item.{MOD}.workstaff.aoe_cost"] = "Lo scavo ad area costa %s Ink bianco per blocco"
    lang["en_us"][f"item.{MOD}.workstaff.aoe_free"] = "Area mining is free (no White Ink)"
    lang["it_it"][f"item.{MOD}.workstaff.aoe_free"] = "Lo scavo ad area è gratuito (niente Ink bianco)"
    lang["en_us"][f"item.{MOD}.workstaff.aoe_no_ink"] = "Not enough White Ink for area mining (%s needed)"
    lang["it_it"][f"item.{MOD}.workstaff.aoe_no_ink"] = "Ink bianco insufficiente per lo scavo ad area (ne servono %s)"
    lang["en_us"][f"item.{MOD}.workstaff.aoe_ink_locked"] = "Area mining needs Ink, which you have not unlocked yet (Spectrum: craft the Pigment Pedestal)"
    lang["it_it"][f"item.{MOD}.workstaff.aoe_ink_locked"] = "Lo scavo ad area usa l'Ink, che non hai ancora sbloccato (Spectrum: crea il Pigment Pedestal)"
    # Workstaff T7+ (SATools.Workstaff, WorkstaffOption, SAWorkstaffScreen): stato degli interruttori nel tooltip,
    # messaggi sopra la hotbar delle voci nuove del menu, nomi e tooltip delle voci. Le voci di Spectrum usano le sue
    # chiavi item.spectrum.workstaff.gui.* / message.*. Foundry e Inventory Insertion restano in inglese (come Resonance).
    for code, text in (("en_us", {
            "foundry_paused": "Foundry paused while Silk Touch is selected",
            "foundry_off": "Foundry turned off (Sneak + Use to turn it on)",
            "insertion_off": "Inventory Insertion turned off (Sneak + Use to turn it on)",
            "message.7x7": "Selected 7x7 mining mode",
            "message.9x9": "Selected 9x9 mining mode",
            "message.foundry_on": "Foundry turned on",
            "message.foundry_on_fortune": "Foundry turned on: switched from Silk Touch to Fortune",
            "message.foundry_off": "Foundry turned off",
            "message.silk_touch_foundry_paused": "Switched to Silk Touch: Foundry paused until you switch back",
            "message.insertion_on": "Inventory Insertion turned on",
            "message.insertion_off": "Inventory Insertion turned off"}),
                       ("it_it", {
            "foundry_paused": "Foundry in pausa finché è scelto Tocco di velluto",
            "foundry_off": "Foundry spenta (Accovacciati + Usa per accenderla)",
            "insertion_off": "Inventory Insertion spenta (Accovacciati + Usa per accenderla)",
            "message.7x7": "Modalità di scavo 7x7 selezionata",
            "message.9x9": "Modalità di scavo 9x9 selezionata",
            "message.foundry_on": "Foundry accesa",
            "message.foundry_on_fortune": "Foundry accesa: passata da Tocco di velluto a Fortuna",
            "message.foundry_off": "Foundry spenta",
            "message.silk_touch_foundry_paused": "Passata a Tocco di velluto: Foundry in pausa finché non torni indietro",
            "message.insertion_on": "Inventory Insertion accesa",
            "message.insertion_off": "Inventory Insertion spenta"})):
        for key, value in text.items():
            lang[code][f"item.{MOD}.workstaff.{key}"] = value
    for code, text in (("en_us", {
            "larger_area": "Larger Area",
            "larger_area.tooltip_7x7": "7x7 area",
            "larger_area.tooltip_9x9": "7x7 and 9x9 areas",
            "7x7": "Select 7x7 mining mode",
            "9x9": "Select 9x9 mining mode",
            "drops": "Drops",
            "drops.tooltip_t7": "Foundry",
            "drops.tooltip_t8": "Foundry and Inventory Insertion",
            "enable_foundry": "Enable Foundry",
            "disable_foundry": "Disable Foundry",
            "foundry.tooltip": "Smelts the drops, like a furnace",
            "foundry.tooltip_paused": "Paused while Silk Touch is selected",
            "foundry.tooltip_to_fortune": "Silk Touch is selected: turning Foundry on switches to Fortune",
            "silk_touch.tooltip_pauses_foundry": "Pauses Foundry until you switch back to Fortune or Resonance",
            "enable_insertion": "Enable Inventory Insertion",
            "disable_insertion": "Disable Inventory Insertion",
            "insertion.tooltip": "Drops go straight into your inventory",
            "back": "Back"}),
                       ("it_it", {
            "larger_area": "Area più grande",
            "larger_area.tooltip_7x7": "Area 7x7",
            "larger_area.tooltip_9x9": "Aree 7x7 e 9x9",
            "7x7": "Seleziona la modalità di scavo 7x7",
            "9x9": "Seleziona la modalità di scavo 9x9",
            "drops": "Bottino",
            "drops.tooltip_t7": "Foundry",
            "drops.tooltip_t8": "Foundry e Inventory Insertion",
            "enable_foundry": "Accendi Foundry",
            "disable_foundry": "Spegni Foundry",
            "foundry.tooltip": "Fonde il bottino, come una fornace",
            "foundry.tooltip_paused": "In pausa finché è scelto Tocco di velluto",
            "foundry.tooltip_to_fortune": "È scelto Tocco di velluto: accendere Foundry passa a Fortuna",
            "silk_touch.tooltip_pauses_foundry": "Mette in pausa Foundry finché non torni a Fortuna o Resonance",
            "enable_insertion": "Accendi Inventory Insertion",
            "disable_insertion": "Spegni Inventory Insertion",
            "insertion.tooltip": "Il bottino finisce dritto nell'inventario",
            "back": "Indietro"})):
        for key, value in text.items():
            lang[code][f"gui.{MOD}.workstaff_menu.{key}"] = value
    lang["en_us"][f"item.{MOD}.armor.tooltip.set_dike"] = "Full set: grants %s units of Azure Dike"
    lang["it_it"][f"item.{MOD}.armor.tooltip.set_dike"] = "Set completo: dà %s unità di Azure Dike"
    # Stivali con lo Shieldgrasp Amulet potenziato a Ink (SAArmorSet, componente dike_bonus): %s = Dike in più del set.
    lang["en_us"][f"item.{MOD}.armor.tooltip.dike_bonus"] = "Infused Shieldgrasp Amulet: %s Azure Dike"
    lang["it_it"][f"item.{MOD}.armor.tooltip.dike_bonus"] = "Shieldgrasp Amulet infuso: %s Azure Dike"
    # Effetti degli accessori fusi dopo il T6 (SAArmorPowers): Ashen Circlet nell'elmo T7, Ring of Aerial Grace negli stivali T9.
    lang["en_us"][f"item.{MOD}.armor.tooltip.fire_immune"] = "Full set (Umbral or better): immune to fire and lava"
    lang["it_it"][f"item.{MOD}.armor.tooltip.fire_immune"] = "Set completo (umbrale o superiore): immune a fuoco e lava"
    lang["en_us"][f"item.{MOD}.armor.tooltip.flight"] = "Full Prismatic set: flight, uses %s White Ink per second"
    lang["it_it"][f"item.{MOD}.armor.tooltip.flight"] = "Set prismatico completo: volo, consuma %s Ink bianco al secondo"
    for code in ("en_us", "it_it"):  # tooltip rimosso (protezione a Ink dell'armatura eliminata)
        lang[code].pop(f"item.{MOD}.armor.tooltip.ink_protection", None)
    lang["en_us"][f"item.{MOD}.armor.tooltip.trinkets_disabled"] = \
        "With the full set, Dike trinkets fused into it stop working; other Dike trinkets still add"
    lang["it_it"][f"item.{MOD}.armor.tooltip.trinkets_disabled"] = \
        "Con il set completo, gli accessori Dike fusi nell'armatura non funzionano; gli altri accessori Dike si sommano"
    # Bident (SABident): modalità nel tooltip e nel messaggio sopra la hotbar; "stored" = set dell'altra modalità,
    # "inactive" = incantesimi del set attivo che non si sono potuti applicare (BidentEnchantments). Le righe descrittive delle modalità
    # sono quelle dei bident glass crest di Spectrum (item.spectrum.*_glass_crest_bident.tooltip*).
    for code, text in (("en_us", {"mode": "Mode: %s", "mode.off": "Off", "mode.ferocious": "Ferocious",
                                  "mode.fractal": "Fractal", "switch_hint": "Sneak + Use to open the mode menu",
                                  "stored": "Stored for %s: %s", "inactive": "Inactive in %s: %s"}),
                       ("it_it", {"mode": "Modalità: %s", "mode.off": "Spenta", "mode.ferocious": "Ferocious",
                                  "mode.fractal": "Fractal", "switch_hint": "Accovacciati + Usa per aprire il menu delle modalità",
                                  "stored": "Memorizzati per %s: %s", "inactive": "Non attivi in %s: %s"})):
        for key, value in text.items():
            lang[code][f"item.{MOD}.bident.{key}"] = value
    # Menu del bident (BidentScreen, griglia della workstaff di Spectrum): titolo, tooltip di una riga per voce e
    # "%s (attiva)" sulla modalità attiva. I nomi delle voci sono item.<mod>.bident.mode.*.
    for code, text in (("en_us", {"": "Bident Mode", "active": "%s (active)",
                                  "off": "A plain bident: no abilities, no Ink",
                                  "ferocious": "Riptide even out of water, hurting whatever you touch (White Ink)",
                                  "fractal": "Throws a Mirror Image and stays in your hand (White Ink)"}),
                       ("it_it", {"": "Modalità del bidente", "active": "%s (attiva)",
                                  "off": "Un bidente normale: nessuna abilità, niente Ink",
                                  "ferocious": "Risacca anche fuori dall'acqua, ferendo tutto ciò che tocchi (Ink bianco)",
                                  "fractal": "Lancia un'immagine speculare e resta in mano (Ink bianco)"})):
        for key, value in text.items():
            lang[code][f"gui.{MOD}.bident_menu" + (f".{key}" if key else "")] = value
    # Livelli degli incantesimi oltre il X: vanilla ha le chiavi solo fino a enchantment.level.10, Spectrum non le
    # aggiunge (in ATM10 le definisce Apothic Enchanting, fino a 127). Senza, il tooltip mostra la chiave grezza.
    for n in range(11, 31):
        for code in ("en_us", "it_it"):
            lang[code][f"enchantment.level.{n}"] = roman(n)
    drop_stale_recipes()
    gen_tags()
    gen_ink_colors()
    gen_unlock_scenario()
    gen_overenchanting_unlock()
    gen_overchanting_guidebook()
    gen_mining_dim_ores()
    for code in ("en_us", "it_it"):
        write_json(f"assets/{MOD}/lang/{code}.json", lang[code])
    print(f"Generati {len(OBJECTS) + 1} oggetti: {BEDROCK_MACE['id']}, " + ", ".join(item_id(o) for o in OBJECTS))


if __name__ == "__main__":
    main()
