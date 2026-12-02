package cromocon.spectralascension;

import com.mojang.serialization.MapCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * File config/spectral_ascension-common.toml. COMMON e non SERVER: la config SERVER si carica solo all'avvio del server,
 * DOPO i datapack del mondo (biome modifier e ricette), quindi i punti 1 e 3 la leggerebbero prima che esista. COMMON si
 * carica alla costruzione delle mod, vale per tutto il gioco e, per semplicità, tiene anche le altre due opzioni.
 */
public final class SAConfig {
    public enum AlloyRecipes { AUTO, ALWAYS, NEVER }

    public static final ModConfigSpec.BooleanValue MINING_DIMENSION_ORES;
    public static final ModConfigSpec.BooleanValue COLORFUL_SHOOTING_STARS;
    public static final ModConfigSpec.EnumValue<AlloyRecipes> ALLOY_RECIPES;
    public static final ModConfigSpec.BooleanValue WORKSTAFF_ULTIMINE;
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MINING_DIMENSION_ORES = b.comment(
                        "Generate shimmerstone, azurite, stratine and paltaeria ores in Allthemodium's Mining Dimension.",
                        "Applies to newly generated chunks after a restart. Default: true")
                .define("mining_dimension_ores", true);
        COLORFUL_SHOOTING_STARS = b.comment(
                        "Make Colorful and Gemstone shooting stars more common (35% each, 10% for the other types).",
                        "false = Spectrum's original weights. The number of falling stars does not change. Default: true")
                .define("colorful_shooting_stars", true);
        ALLOY_RECIPES = b.comment(
                        "Fusion Shrine recipes for Allthemodium's alloy ingots (the guidebook entry follows them).",
                        "AUTO = only for alloys that no other recipe makes, ALWAYS = always, NEVER = never.",
                        "Applied when datapacks load (world load or /reload). Default: AUTO")
                .defineEnum("alloy_recipes", AlloyRecipes.AUTO);
        WORKSTAFF_ULTIMINE = b.comment(
                        "With FTB Ultimine: a workstaff's mining area counts toward Ultimine's block limit (area first, then Ultimine).",
                        "false = the two work independently, as if this integration did not exist. Default: true")
                .define("workstaff_ultimine", true);
        SPEC = b.build();
    }

    /** {@code {"type": "spectral_ascension:mining_dimension_ores"}}: condizione dei biome modifier della Mining Dimension. */
    public record MiningDimensionOres() implements ICondition {
        public static final MapCodec<MiningDimensionOres> CODEC = MapCodec.unit(new MiningDimensionOres());

        @Override
        public boolean test(IContext context) {
            return MINING_DIMENSION_ORES.get();
        }

        @Override
        public MapCodec<? extends ICondition> codec() {
            return CODEC;
        }
    }

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, SpectralAscension.MOD_ID);

    static {
        CONDITIONS.register("mining_dimension_ores", () -> MiningDimensionOres.CODEC);
    }

    private SAConfig() {
    }

    public static void register(IEventBus modBus) {
        CONDITIONS.register(modBus);
    }
}
