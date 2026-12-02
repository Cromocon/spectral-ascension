package cromocon.spectralascension;

import net.neoforged.neoforge.common.ModConfigSpec;

/** File config/spectral_ascension-client.toml: opzioni che contano solo sul client (HUD). */
public final class SAClientConfig {
    public static final ModConfigSpec.BooleanValue COMPACT_AZURE_DIKE_HUD;
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        COMPACT_AZURE_DIKE_HUD = b.comment(
                        "Azure Dike HUD: the first 20 points are drawn like Spectrum does; above 20, half-size drops in two rows",
                        "(20 points per row) replace Spectrum's capsules and ghost drops. false = Spectrum's original HUD. Default: true")
                .define("compact_azure_dike_hud", true);
        SPEC = b.build();
    }

    private SAClientConfig() {
    }
}
