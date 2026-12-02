package cromocon.spectralascension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import cromocon.spectralascension.SAClientConfig;
import de.dafuqs.spectrum.attachment_types.AzureDikeAttachmentType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Sostituisce lo strato dell'Azure Dike di Spectrum (HudRenderers$AzureDikeLayer): stessa posizione e stesse condizioni.
 * Prima riga (unità 1-20) come in Spectrum; oltre 20, le stesse gocce a metà grandezza in due file da 20 unità
 * dentro l'altezza di una riga normale (10 px), un nuovo blocco di due file sopra il precedente ogni 40 unità.
 */
public final class AzureDikeHud implements LayeredDraw.Layer {
    private static final int SMALL_STEP = 8; // passo orizzontale delle gocce piccole, in unità GUI (ognuna sta sopra la sua goccia grande)
    private final LayeredDraw.Layer spectrum;

    public AzureDikeHud(LayeredDraw.Layer spectrum) {
        this.spectrum = spectrum;
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        if (!SAClientConfig.COMPACT_AZURE_DIKE_HUD.get()) {
            spectrum.render(g, delta);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer() || player == null) {
            return;
        }
        AzureDikeAttachmentType dike = player.getData(AzureDikeAttachmentType.ATTACHMENT_TYPE);
        int max = (int) Math.ceil(dike.getMaxCharges());
        if (max <= 0) {
            return;
        }
        int cur = (int) Math.ceil(dike.getCurrentCharges());
        boolean flash = player.getLastDamageSource() != null && ((player.level().getGameTime() >> 2) % 2 == 0);
        ResourceLocation tex = AzureDikeAttachmentType.AZURE_DIKE_BAR_TEXTURE;
        int x0 = g.guiWidth() / 2 - 91;
        int y = g.guiHeight() - mc.gui.leftHeight + (player.getArmorValue() > 0 ? -10 : 0);

        RenderSystem.enableBlend();
        for (int row = 0; row * 20 < max; row++) {
            if (row == 0) {
                drawRow(g, tex, x0, y, 1f, 8, 0, Math.min(max, 20), cur, flash);
            } else {
                drawSmallRow(g, tex, x0, y, row - 1, max, cur, flash);
            }
        }
        RenderSystem.disableBlend();
    }

    /** Una riga di gocce: unità base+1 .. base+n del totale, riempite fino a cur. */
    private static void drawRow(GuiGraphics g, ResourceLocation tex, float x, float y, float scale, int step, int base, int n, int cur, boolean flash) {
        for (int i = 0; i < (n + 1) / 2; i++) {
            int lo = base + 2 * i; // unità già "sotto" questa goccia
            float dx = x + i * step;
            blit(g, tex, dx, y, scale, flash ? 9 : 0);
            if (cur >= lo + 2) {
                blit(g, tex, dx, y, scale, 18);
            } else if (cur == lo + 1) {
                blit(g, tex, dx, y, scale, 27);
            }
        }
    }

    /** File piccole: l'indice small conta da 0 (unità 21-40), una fila ogni 5 px GUI (due file = una riga normale), dal basso. */
    private static void drawSmallRow(GuiGraphics g, ResourceLocation tex, int x0, int y, int small, int max, int cur, boolean flash) {
        double s = Minecraft.getInstance().getWindow().getGuiScale();
        int sizePx = (int) Math.round(4.5 * s);          // mezza goccia in pixel interi dello schermo
        // Passo uniforme di 5 px GUI per fila (due file = una riga normale da 10): stesso spazio fra tutte le file, dal basso.
        int topPx = (int) Math.round((y - 5 * (small + 1)) * s);
        float scale = (float) (sizePx / s / 9.0);
        int base = 20 + 20 * small;
        int n = Math.min(max - base, 20);
        float yy = (float) (topPx / s);
        for (int i = 0; i < (n + 1) / 2; i++) {
            int lo = base + 2 * i;
            float dx = (float) (Math.round((x0 + 2.25 + i * SMALL_STEP) * s) / s);
            blit(g, tex, dx, yy, scale, flash ? 9 : 0);
            if (cur >= lo + 2) {
                blit(g, tex, dx, yy, scale, 18);
            } else if (cur == lo + 1) {
                blit(g, tex, dx, yy, scale, 27);
            }
        }
    }

    private static void blit(GuiGraphics g, ResourceLocation tex, float x, float y, float scale, int u) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        g.blit(tex, 0, 0, u, 9f, 9, 9, 256, 256);
        g.pose().popPose();
    }
}
