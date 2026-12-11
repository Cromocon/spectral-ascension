package cromocon.spectralascension.client;

import cromocon.spectralascension.SpectralAscension;
import cromocon.spectralascension.item.SATier;
import cromocon.spectralascension.item.SATools;
import cromocon.spectralascension.item.WorkstaffDrops;
import cromocon.spectralascension.item.WorkstaffOption;
import cromocon.spectralascension.menu.WorkstaffMenu;
import de.dafuqs.spectrum.inventories.QuickNavigationGridScreen;
import de.dafuqs.spectrum.items.tools.GlassCrestWorkstaffItem;
import de.dafuqs.spectrum.components.WorkstaffComponent;
import de.dafuqs.spectrum.registries.SpectrumBlocks;
import de.dafuqs.spectrum.registries.SpectrumDataComponentTypes;
import de.dafuqs.spectrum.registries.SpectrumEnchantmentKeys;
import de.dafuqs.spectrum.registries.SpectrumItems;
import de.dafuqs.spectrum.registries.SpectrumSoundEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Menu della workstaff T7+ ({@link WorkstaffMenu}): l'aspetto della griglia "quick navigation" di Spectrum (stesse
 * caselle e testi), ma con le voci sui vertici di un poligono regolare ({@link WorkstaffMenuLayout}: primo vertice in
 * alto, poi in senso orario; 2 voci sinistra/destra) e, nelle sotto-pagine, "Indietro" al centro in una casella piccola.
 * La griglia di Spectrum ha posti fissi (su/destra/giù/sinistra) e metodi di disegno non accessibili: è ridisegnata qui.
 * <pre>
 * principale:  su Area, destra tasto destro on/off, giù proiettili on/off, sinistra Incantesimi; centro (puntino) chiude
 * Area:        tutte le aree del tier sui vertici di un poligono, dall'alto in senso orario: 1x1, 5x5, 7x7, 9x9 (solo Alloy), 3x3
 * Incantesimi: su Silk Touch, destra Resonance, giù "Drop", sinistra Fortune
 *   Drop:        Foundry on/off, Inventory Insertion on/off (solo T8+; senza, Foundry da sola in alto)
 * </pre>
 * Le voci compaiono solo se il tier le permette (lo stesso controllo, {@link WorkstaffOption#allowedFor}, lo rifà il
 * server). Clic su una voce = come {@code WorkstaffScreen.select}: pulsante del menu al server ({@code clickMenuButton}),
 * suono, chiusura. Tasti di movimento: la voce nella direzione premuta ({@link WorkstaffMenuLayout#pick}); Drop/Inventario:
 * il centro; tasto destro: indietro (nella principale chiude). Le voci nuove hanno un tooltip.
 */
public class SAWorkstaffScreen extends AbstractContainerScreen<WorkstaffMenu> {
    private static final String GUI = "gui." + SpectralAscension.MOD_ID + ".workstaff_menu.";
    private static final Component CONTROLS_1 = Component.translatable("gui.spectrum.quick_navigation.controls1");
    private static final Component CONTROLS_2 = Component.translatable("gui.spectrum.quick_navigation.controls2");

    /** Una voce: icona (oggetto) o testo nella casella, etichetta sotto, azione, tooltip (vuoto = nessuno). */
    private record Entry(@Nullable ItemStack icon, @Nullable Component inner, Component label, Runnable action, List<Component> tooltip) {
    }

    /** Una pagina: voci in senso orario dal vertice in alto; main = griglia principale (centro che chiude). */
    private record Page(List<Entry> options, boolean main) {
    }

    private final Deque<Page> pages = new ArrayDeque<>();
    private final Entry back = new Entry(null, Component.literal("\u2190"), Component.translatable(GUI + "back"), this::back, List.of());

    public SAWorkstaffScreen(WorkstaffMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageHeight = 256; // come QuickNavigationGridScreen
        ItemStack stack = inventory.player.getItemInHand(menu.hand());
        SATier tier = stack.getItem() instanceof SATools.Workstaff staff ? staff.tier() : SATier.T7;
        boolean free = stack.getItem() instanceof SATools.Workstaff staff && staff.hasFreeAoE();
        WorkstaffDrops drops = WorkstaffOption.drops(stack);
        boolean silk = WorkstaffOption.has(stack, Enchantments.SILK_TOUCH);

        // --- Area: tutte le aree del tier in una pagina sola, sui vertici di un poligono (1x1, 5x5, 7x7, 9x9 solo Alloy, 3x3:
        // con 4 voci stanno dov'erano nella griglia di Spectrum). Etichette corte («Area 7x7»): quelle di Spectrum («Select 7x7
        // mining mode») con 5 voci non entrano nelle finestre basse (426x240 = GUI 3 su 1280x720).
        int range = stack.getItem() instanceof SATools.Workstaff staff ? staff.getAoERange(stack) : 0;
        List<Entry> areas = new ArrayList<>();
        areas.add(area("1x1", range == 0, "item.spectrum.workstaff.gui.1x1", () -> select(WorkstaffOption.SELECT_1x1)));
        areas.add(area("5x5", range == 2, "item.spectrum.workstaff.gui.5x5", () -> select(WorkstaffOption.SELECT_5x5), cost(free, 2)));
        areas.add(area("7x7", range == 3, GUI + "7x7", () -> select(WorkstaffOption.SELECT_7x7), cost(free, 3)));
        if (WorkstaffOption.SELECT_9x9.allowedFor(tier)) {
            areas.add(area("9x9", range == 4, GUI + "9x9", () -> select(WorkstaffOption.SELECT_9x9), cost(true, 4)));
        }
        areas.add(area("3x3", range == 1, "item.spectrum.workstaff.gui.3x3", () -> select(WorkstaffOption.SELECT_3x3), cost(free, 1)));
        Page rangePage = new Page(areas, false);

        // --- Drop: Foundry (T7+), Inventory Insertion (T8+) ---
        List<Component> foundryTip = new ArrayList<>(List.of(
                Component.translatable("enchantment.spectrum.foundry").withStyle(ChatFormatting.GOLD),
                Component.translatable(GUI + "foundry.tooltip").withStyle(ChatFormatting.GRAY)));
        if (drops.foundry() && silk) {
            foundryTip.add(Component.translatable(GUI + "foundry.tooltip_paused").withStyle(ChatFormatting.YELLOW));
        } else if (!drops.foundry() && silk) {
            foundryTip.add(Component.translatable(GUI + "foundry.tooltip_to_fortune").withStyle(ChatFormatting.YELLOW));
        }
        Component[] foundryLines = foundryTip.toArray(Component[]::new);
        List<Entry> dropEntries = new ArrayList<>();
        dropEntries.add(drops.foundry()
                ? item(Items.BLAST_FURNACE, Component.translatable(GUI + "disable_foundry"), () -> select(WorkstaffOption.FOUNDRY_OFF), foundryLines)
                : item(Items.FURNACE, Component.translatable(GUI + "enable_foundry"), () -> select(WorkstaffOption.FOUNDRY_ON), foundryLines));
        boolean insertionAllowed = WorkstaffOption.INSERTION_ON.allowedFor(tier);
        if (insertionAllowed) {
            Component[] tip = {Component.translatable("enchantment.spectrum.inventory_insertion").withStyle(ChatFormatting.GOLD),
                    Component.translatable(GUI + "insertion.tooltip").withStyle(ChatFormatting.GRAY)};
            dropEntries.add(drops.insertion()
                    ? item(Items.ENDER_CHEST, Component.translatable(GUI + "disable_insertion"), () -> select(WorkstaffOption.INSERTION_OFF), tip)
                    : item(Items.CHEST, Component.translatable(GUI + "enable_insertion"), () -> select(WorkstaffOption.INSERTION_ON), tip));
        }
        Page dropPage = new Page(dropEntries, false);

        // --- Incantesimi: come Spectrum, più i drop. Le voci dicono quale è attiva «(active)», Fortune ricorda il livello ---
        boolean resonance = WorkstaffOption.has(stack, SpectrumEnchantmentKeys.RESONANCE);
        boolean fortune = WorkstaffOption.has(stack, Enchantments.FORTUNE);
        List<Component> silkTip = new ArrayList<>();
        if (silk || drops.foundry()) {
            silkTip.add(choice("item.spectrum.workstaff.gui.silk_touch", silk));
            if (drops.foundry()) {
                silkTip.add(Component.translatable(GUI + (silk ? "foundry.tooltip_paused" : "silk_touch.tooltip_pauses_foundry"))
                        .withStyle(silk ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
            }
        }
        List<Component> fortuneTip = new ArrayList<>();
        if (fortune) {
            fortuneTip.add(choice("item.spectrum.workstaff.gui.fortune", true));
        } else {
            WorkstaffComponent remembered = stack.get(SpectrumDataComponentTypes.WORKSTAFF);
            var level = Minecraft.getInstance().level;
            if (remembered != null && remembered.fortuneLevel() > 0 && level != null) {
                fortuneTip.add(Component.translatable("item.spectrum.workstaff.gui.fortune"));
                fortuneTip.add(Component.translatable(GUI + "remembered", Enchantment.getFullname(
                        level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), remembered.fortuneLevel()))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        List<Component> dropsTip = new ArrayList<>(List.of(Component.translatable(GUI + "drops"),
                Component.translatable(GUI + (insertionAllowed ? "drops.tooltip_t8" : "drops.tooltip_t7")).withStyle(ChatFormatting.GRAY)));
        if (WorkstaffOption.foundryPaused(stack)) {
            dropsTip.add(Component.translatable("item.spectral_ascension.workstaff.foundry_paused").withStyle(ChatFormatting.YELLOW));
        } else if (!drops.foundry()) {
            dropsTip.add(Component.translatable("item.spectral_ascension.workstaff.foundry_off").withStyle(ChatFormatting.DARK_GRAY));
        }
        if (insertionAllowed && !drops.insertion()) {
            dropsTip.add(Component.translatable("item.spectral_ascension.workstaff.insertion_off").withStyle(ChatFormatting.DARK_GRAY));
        }
        Page enchantmentPage = new Page(List.of(
                item(Items.FEATHER, Component.translatable("item.spectrum.workstaff.gui.silk_touch"), () -> select(WorkstaffOption.SELECT_SILK_TOUCH), silkTip.toArray(Component[]::new)),
                item(SpectrumItems.RESONANCE_SHARD.get(), Component.translatable("item.spectrum.workstaff.gui.resonance"), () -> select(WorkstaffOption.SELECT_RESONANCE),
                        resonance ? new Component[]{choice("item.spectrum.workstaff.gui.resonance", true)} : new Component[0]),
                item(Items.RAW_IRON, Component.translatable(GUI + "drops"), () -> open(dropPage), dropsTip.toArray(Component[]::new)),
                item(SpectrumBlocks.FOUR_LEAF_CLOVER.asItem(), Component.translatable("item.spectrum.workstaff.gui.fortune"), () -> select(WorkstaffOption.SELECT_FORTUNE),
                        fortuneTip.toArray(Component[]::new))), false);

        // --- Principale: come la glass crest di Spectrum ---
        boolean canTill = stack.getItem() instanceof SATools.Workstaff staff && staff.canTill(stack);
        pages.push(new Page(List.of(
                item(Items.STONE, Component.translatable("item.spectrum.workstaff.gui.range_group"), () -> open(rangePage)),
                canTill
                        ? item(Items.WOODEN_HOE, Component.translatable("item.spectrum.workstaff.gui.disable_right_click_actions"), () -> select(WorkstaffOption.DISABLE_RIGHT_CLICK_ACTIONS))
                        : item(SpectrumItems.MULTITOOL.get(), Component.translatable("item.spectrum.workstaff.gui.enable_right_click_actions"), () -> select(WorkstaffOption.ENABLE_RIGHT_CLICK_ACTIONS)),
                GlassCrestWorkstaffItem.canShoot(stack)
                        ? item(Items.SPECTRAL_ARROW, Component.translatable("item.spectrum.workstaff.gui.disable_projectiles"), () -> select(WorkstaffOption.DISABLE_PROJECTILES))
                        : item(Items.ARROW, Component.translatable("item.spectrum.workstaff.gui.enable_projectiles"), () -> select(WorkstaffOption.ENABLE_PROJECTILES)),
                item(Items.ENCHANTED_BOOK, Component.translatable("item.spectrum.workstaff.gui.enchantment_group"), () -> open(enchantmentPage))), true));
    }

    private static Entry item(Item item, Component label, Runnable action, Component... tooltip) {
        return new Entry(item.getDefaultInstance(), null, label, action, List.of(tooltip));
    }

    /**
     * Una voce dell'area: la misura nella casella, «Area 7x7» sotto. Tooltip: se è l'area attuale, «Select 7x7 mining mode
     * (active)»; le aree con il costo (tutte tranne 1x1) mostrano sempre il titolo e il costo.
     */
    private static Entry area(String size, boolean current, String titleKey, Runnable action, Component... extra) {
        List<Component> tip = new ArrayList<>();
        if (current || extra.length > 0) {
            tip.add(current ? Component.translatable(GUI + "active", Component.translatable(titleKey)) : Component.translatable(titleKey));
            tip.addAll(List.of(extra));
        }
        return new Entry(null, Component.literal(size), Component.translatable(GUI + "area", size), action, tip);
    }

    /** «Select Silk Touch (active)»: l'etichetta, con la marca se è la scelta attuale. */
    private static Component choice(String key, boolean current) {
        Component label = Component.translatable(key);
        return current ? Component.translatable(GUI + "active", label) : label;
    }

    private static Entry text(String inner, Component label, Runnable action, Component... tooltip) {
        return new Entry(null, Component.literal(inner), label, action, List.of(tooltip));
    }

    /** Riga del costo: "%s White Ink per blocco" (stessa chiave del tooltip dell'oggetto) o "gratuito". */
    private static Component cost(boolean free, int range) {
        return (free ? Component.translatable("item." + SpectralAscension.MOD_ID + ".workstaff.aoe_free")
                : Component.translatable("item." + SpectralAscension.MOD_ID + ".workstaff.aoe_cost", SATools.Workstaff.aoeInkCost(range)))
                .withStyle(ChatFormatting.GRAY);
    }

    /** Come WorkstaffScreen.select: la scelta va al server come pulsante del menu, suono di selezione, il menu si chiude. */
    private static void select(WorkstaffOption option) {
        Minecraft client = Minecraft.getInstance();
        client.gameMode.handleInventoryButtonClick(client.player.containerMenu.containerId, option.ordinal());
        client.level.playSound(null, client.player.blockPosition(), SpectrumSoundEvents.PAINTBRUSH_SELECT, SoundSource.NEUTRAL, 0.6F, 1.0F);
        client.player.closeContainer();
    }

    private void switchSound() {
        minecraft.level.playSound(null, minecraft.player.blockPosition(), SpectrumSoundEvents.PAINTBRUSH_SWITCH, SoundSource.NEUTRAL, 0.5F, 1.0F);
    }

    /** Come QuickNavigationGridScreen.selectGrid. */
    private void open(Page page) {
        switchSound();
        pages.push(page);
    }

    /** Come QuickNavigationGridScreen.back: pagina precedente, o chiude dalla principale. */
    private void back() {
        switchSound();
        if (pages.size() == 1) {
            minecraft.player.closeContainer();
        } else {
            pages.pop();
        }
    }

    /** Il centro: nella principale chiude (come GridEntry.CLOSE di Spectrum), altrove torna indietro. */
    private void center() {
        if (pages.peek().main()) {
            onClose();
        } else {
            back();
        }
    }

    /** Vertici della pagina corrente (relativi al centro) e posizione del testo dei comandi, per questa finestra. */
    private record Layout(int cx, int cy, int[][] v, int controlsY) {
    }

    private Layout layout() {
        Page page = pages.peek();
        int[] labels = page.options().stream().mapToInt(e -> font.width(e.label())).toArray();
        int centerLabel = page.main() ? -1 : font.width(back.label());
        int cx = leftPos + imageWidth / 2, cy = topPos + imageHeight / 2;
        // sotto resta posto per le due righe dei comandi (6 px sotto le etichette: con 3 «Drops» sfiorava la prima riga; y e y + 10, alte 9); se non c'è (finestra bassa, es. 1280×720
        // a GUI 3 = 240 px), le voci stanno almeno nella finestra e i comandi si stringono in fondo
        int[] bounds = {-cx, -cy, width - cx - 1, height - cy - 25};
        int r = WorkstaffMenuLayout.radius(labels, centerLabel, bounds);
        if (r < 0) {
            bounds = new int[]{-cx, -cy, width - cx - 1, height - cy - 1};
            r = WorkstaffMenuLayout.radius(labels, centerLabel, bounds);
        }
        // shortcut: finestra minuscola, nessun raggio va bene: si sovrappone al raggio minimo, come la griglia di Spectrum
        if (r < 0) r = WorkstaffMenuLayout.MIN_RADIUS;
        else r = WorkstaffMenuLayout.breathe(r, labels, centerLabel, bounds); // etichette vicine (es. «Indietro» e «Spegni Inventory Insertion») non quasi attaccate
        int bottom = WorkstaffMenuLayout.bottom(WorkstaffMenuLayout.rects(r, labels, centerLabel));
        int controlsY = Math.min(Math.max(topPos + 228, cy + bottom + 3), height - 19);
        // finestra bassa (1280×720 a GUI 3): sotto le etichette non c'è posto per le due righe, che coprirebbero la più bassa; se sopra le voci ce n'è, vanno lì
        int above = cy + WorkstaffMenuLayout.top(WorkstaffMenuLayout.rects(r, labels, centerLabel)) - 22;
        if (cy + bottom + 3 > height - 19) {
            // fino a 3 px di meno: la riga ha 1-2 px d'aria sopra le lettere; né sopra né sotto c'è posto (finestra minuscola, es. 320×180): niente suggerimenti, meglio che coprire le etichette
            controlsY = above >= -3 ? Math.max(above, 0) : -1;
        }
        return new Layout(cx, cy, WorkstaffMenuLayout.vertices(labels.length, r), controlsY);
    }

    /** Voce sotto il mouse: indice della voce, options.size() = centro, -1 nessuna. */
    private int hovered(Layout l, double mouseX, double mouseY) {
        Page page = pages.peek();
        double x = mouseX - l.cx(), y = mouseY - l.cy();
        int half = WorkstaffMenuLayout.boxSize(l.v().length) / 2;
        for (int i = 0; i < l.v().length; i++) {
            if (Math.abs(x - l.v()[i][0]) <= half && Math.abs(y - l.v()[i][1]) <= half) {
                return i;
            }
        }
        int c = (page.main() ? WorkstaffMenuLayout.DOT : WorkstaffMenuLayout.SMALL) / 2;
        return Math.abs(x) <= c && Math.abs(y) <= c ? l.v().length : -1;
    }

    private void activate(int index) {
        if (index == pages.peek().options().size()) {
            center();
        } else if (index >= 0) {
            pages.peek().options().get(index).action().run();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1) {
            back();
            return true;
        }
        int index = hovered(layout(), mouseX, mouseY);
        if (button == 0 && index >= 0) {
            activate(index);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        Options options = minecraft.options;
        int dx = 0, dy = 0;
        if (options.keyLeft.matches(keyCode, scanCode)) dx = -1;
        else if (options.keyRight.matches(keyCode, scanCode)) dx = 1;
        else if (options.keyUp.matches(keyCode, scanCode)) dy = -1;
        else if (options.keyDown.matches(keyCode, scanCode)) dy = 1;
        else if (options.keyDrop.matches(keyCode, scanCode) || options.keyInventory.matches(keyCode, scanCode)) {
            center();
            return true;
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        activate(WorkstaffMenuLayout.pick(layout().v(), dx, dy));
        return true;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
    }

    /** Niente titolo né "Inventario" (come QuickNavigationGridScreen): il disegno è in render. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    /**
     * Casella di Spectrum (38×38 a (10,0) della texture) disegnata di lato {@code size}: a 38 è la texture com'è; più piccola,
     * i 9 px degli angoli e dei bordi restano interi e si accorcia il tratto di mezzo, così la cornice non si sfoca.
     */
    private static void drawBox(GuiGraphics g, int x, int y, int size) {
        var tex = QuickNavigationGridScreen.BACKGROUND;
        int c = 9, mid = WorkstaffMenuLayout.BOX - 2 * c, inner = size - 2 * c;
        if (inner == mid) {
            g.blit(tex, x, y, 10, 0, size, size);
            return;
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int dx = col == 0 ? 0 : col == 1 ? c : size - c, dw = col == 1 ? inner : c;
                int dy = row == 0 ? 0 : row == 1 ? c : size - c, dh = row == 1 ? inner : c;
                int u = 10 + (col == 0 ? 0 : col == 1 ? c : c + mid), v = row == 0 ? 0 : row == 1 ? c : c + mid;
                int uw = col == 1 ? mid : c, vh = row == 1 ? mid : c;
                g.blit(tex, x + dx, y + dy, dw, dh, u, v, uw, vh, 256, 256);
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Layout l = layout();
        Page page = pages.peek();
        int color = QuickNavigationGridScreen.TEXT_COLOR;
        // stesse coordinate nella texture e stessi scostamenti delle caselle di QuickNavigationGridScreen.GridEntry
        if (page.main()) {
            graphics.blit(QuickNavigationGridScreen.BACKGROUND, l.cx() - 5, l.cy() - 5, 0, 0, 10, 10);
        } else {
            int x = l.cx() - 14, y = l.cy() - 14;
            graphics.blit(QuickNavigationGridScreen.BACKGROUND, x, y, 48, 0, 28, 28);
            graphics.drawCenteredString(font, back.inner(), x + 14, y + 10, color);
            graphics.drawCenteredString(font, back.label(), x + 14, y + 34, color);
        }
        int size = WorkstaffMenuLayout.boxSize(l.v().length);
        for (int i = 0; i < l.v().length; i++) {
            Entry e = page.options().get(i);
            int x = l.cx() + l.v()[i][0] - size / 2, y = l.cy() + l.v()[i][1] - size / 2;
            drawBox(graphics, x, y, size);
            if (e.icon() != null) {
                graphics.renderItem(e.icon(), x + (size - 18) / 2, y + (size - 18) / 2);
            } else {
                graphics.drawCenteredString(font, e.inner(), x + size / 2, y + (size - 8) / 2, color);
            }
            graphics.drawCenteredString(font, e.label(), x + size / 2, y + size + 2, color);
        }
        if (l.controlsY() >= 0) {
            graphics.drawCenteredString(font, CONTROLS_1, l.cx(), l.controlsY(), color);
            graphics.drawCenteredString(font, CONTROLS_2, l.cx(), l.controlsY() + 10, color);
        }

        int hovered = hovered(l, mouseX, mouseY);
        if (hovered >= 0 && hovered < l.v().length && !page.options().get(hovered).tooltip().isEmpty()) {
            graphics.renderComponentTooltip(font, page.options().get(hovered).tooltip(), mouseX, mouseY);
        }
    }
}
