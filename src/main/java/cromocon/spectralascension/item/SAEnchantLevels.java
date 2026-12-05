package cromocon.spectralascension.item;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.fml.ModList;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Livelli dell'incantesimo PRINCIPALE di ogni oggetto dei tier e tetti che ne derivano. Due modalità, scelte alla
 * registrazione degli oggetti con {@link #apothic()} (ricerca/03):
 * <ul>
 *   <li><b>Con Apothic Enchanting</b> (ATM10): come prima. Tabella fissa {@code ATM10_MAX} di {@link SAEnchantCap};
 *       principale = tetto - 2 / - 1 / tetto / + 2 (T6, T7, T8, T9). Tetto su tutti i 42 incantesimi della tabella;</li>
 *   <li><b>Senza Apothic</b>: il T6 parte dal livello che l'incantesimo ha sul pezzo di Spectrum da cui si fa (bedrock o
 *       glass crest, {@link #PLAIN_BASE}) + 1; T7 = T6 + 1, T8 = T7 + 1, T9 = T8 + 2. Tetto di un incantesimo principale =
 *       il livello T8 più alto fra i nostri oggetti che lo hanno come principale ({@link #plainCaps()}); gli altri
 *       incantesimi non hanno tetto nostro (regole di Spectrum).</li>
 * </ul>
 * Gli incantesimi secondari (Quick Charge, Lure, Sniping, Foundry, Inventory Insertion, Inexorable) non dipendono dalla
 * modalità. {@code tools/gen_data.py} (SPECTRUM_BASE_LEVELS) ha la stessa tabella di base: lo controlla
 * {@code tools/validate.py}; il GameTest {@code enchant_base_levels_match_spectrum} la confronta con gli oggetti veri di Spectrum.
 */
public final class SAEnchantLevels {
    private SAEnchantLevels() {
    }

    /**
     * Livello di partenza «senza Apothic», per «oggetto/incantesimo»: livello sul pezzo di Spectrum da cui si fa l'oggetto
     * T6 (verificato sul jar di Spectrum 1.13.0, ricerca/09), oppure il massimo vanilla se quel pezzo non ha l'incantesimo
     * (workstaff glass crest: Efficiency V; stivali T7+: Feather Falling IV, che gli stivali bedrock non hanno). Il mace parte
     * dalla nostra mazza di bedrock (Wind Burst IV).
     */
    private static final Map<String, Integer> PLAIN_BASE = Map.ofEntries(
            Map.entry("workstaff/fortune", 4), Map.entry("workstaff/efficiency", 5),
            Map.entry("axe/efficiency", 6), Map.entry("shovel/efficiency", 6), Map.entry("shears/efficiency", 6),
            Map.entry("hoe/fortune", 4), Map.entry("sword/sharpness", 6), Map.entry("bow/power", 6),
            Map.entry("fishing_rod/luck_of_the_sea", 4), Map.entry("mace/wind_burst", 4),
            Map.entry("ultra_greatsword/sweeping_edge", 4), Map.entry("crossbow/piercing", 5),
            Map.entry("bident/impaling", 6), Map.entry("helmet/projectile_protection", 5),
            Map.entry("chestplate/protection", 5), Map.entry("leggings/blast_protection", 5),
            Map.entry("boots/fire_protection", 5), Map.entry("boots/feather_falling", 4));

    /** Scarto dal livello base del T6, T7, T8, T9 senza Apothic: +1, +2, +3, +5. */
    private static final int[] PLAIN_STEP = {1, 2, 3, 5};
    /** Scarto dal tetto ATM10 del T6, T7, T8, T9 con Apothic: -2, -1, 0, +2. */
    private static final int[] APOTHIC_STEP = {-2, -1, 0, 2};

    private static Map<String, Integer> plainCaps;

    /** Cache di {@link #apothic()}: null finché la lista delle mod non esiste. */
    private static Boolean apothic;

    /** Apothic Enchanting è caricato? (letto una volta dalla lista delle mod; prima che esista vale falso, senza cache). */
    public static boolean apothic() {
        Boolean cached = apothic;
        if (cached != null) return cached;
        ModList list = ModList.get();
        if (list == null) return false;
        return apothic = list.isLoaded("apothic_enchanting");
    }

    private static int step(SATier tier) {
        return switch (tier) {
            case T6 -> 0;
            case T7 -> 1;
            case T8 -> 2;
            case ALLOY -> 3;
        };
    }

    /** Livello dell'incantesimo principale di {@code kind} ("axe", "boots"...) nel tier, nella modalità attiva. */
    public static int main(SATier tier, String kind, ResourceKey<Enchantment> enchantment) {
        return main(apothic(), tier, kind, enchantment.location().getPath());
    }

    /** Come {@link #main(SATier, String, ResourceKey)}, nella modalità data (i test controllano entrambe). */
    public static int main(boolean apothic, SATier tier, String kind, String enchantment) {
        if (apothic) {
            OptionalInt cap = SAEnchantCap.atm10Max(enchantment);
            if (cap.isEmpty()) throw new IllegalArgumentException("incantesimo principale fuori tabella ATM10: " + enchantment);
            return cap.getAsInt() + APOTHIC_STEP[step(tier)];
        }
        Integer base = PLAIN_BASE.get(kind + "/" + enchantment);
        if (base == null) throw new IllegalArgumentException("incantesimo principale sconosciuto: " + kind + "/" + enchantment);
        return base + PLAIN_STEP[step(tier)];
    }

    /** Livello di base «senza Apothic» di un incantesimo principale (per i test); vuoto se non è principale di {@code kind}. */
    public static OptionalInt plainBase(String kind, String enchantment) {
        Integer base = PLAIN_BASE.get(kind + "/" + enchantment);
        return base == null ? OptionalInt.empty() : OptionalInt.of(base);
    }

    /** Le chiavi «oggetto/incantesimo» della tabella di base (per i test). */
    public static java.util.Set<String> plainKeys() {
        return PLAIN_BASE.keySet();
    }

    /**
     * Tetti senza Apothic: per ogni incantesimo principale, il livello T8 più alto fra i nostri oggetti che lo hanno
     * come principale (es. Efficiency: workstaff 8, ascia, pala e cesoie 9, quindi 9).
     * <p>
     * G1: gli stivali T6 hanno Fire Protection principale, i T7+ Feather Falling (SAItems.armorPiece). Le due chiavi
     * {@code boots/...} stanno qui insieme: Fire Protection serve solo al T6 e il suo tetto senza Apothic resta quello
     * della scala T8 (8); Feather Falling parte da IV e vale 7 al T8.
     */
    public static synchronized Map<String, Integer> plainCaps() {
        if (plainCaps == null) {
            Map<String, Integer> caps = new HashMap<>();
            for (String key : PLAIN_BASE.keySet()) {
                String kind = key.substring(0, key.indexOf('/'));
                String enchantment = key.substring(key.indexOf('/') + 1);
                caps.merge(enchantment, main(false, SATier.T8, kind, enchantment), Math::max);
            }
            plainCaps = Map.copyOf(caps);
        }
        return plainCaps;
    }
}
