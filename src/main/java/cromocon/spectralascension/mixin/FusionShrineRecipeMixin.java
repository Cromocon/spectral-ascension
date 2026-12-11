package cromocon.spectralascension.mixin;

import cromocon.spectralascension.compat.SAApotheosis;
import cromocon.spectralascension.item.BidentEnchantments;
import cromocon.spectralascension.item.SAArmorItem;
import cromocon.spectralascension.item.SAArmorSet;
import cromocon.spectralascension.item.SABident;
import cromocon.spectralascension.item.SAEnchantCap;
import cromocon.spectralascension.registry.SAComponents;
import cromocon.spectralascension.item.SAInkBootsItem;
import cromocon.spectralascension.item.SATier;
import de.dafuqs.spectrum.api.block.MultiblockCrafter;
import de.dafuqs.spectrum.components.InkStorageComponent;
import de.dafuqs.spectrum.registries.SpectrumDataComponentTypes;
import de.dafuqs.spectrum.items.trinkets.AzureDikeAmuletItem;
import de.dafuqs.spectrum.items.trinkets.RingOfAerialGraceItem;
import de.dafuqs.spectrum.api.recipe.IngredientStack;
import de.dafuqs.spectrum.blocks.fusion_shrine.FusionShrineBlockEntity;
import de.dafuqs.spectrum.recipe.fusion_shrine.FusionShrineRecipe;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import javax.annotation.Nullable;

/**
 * Fusione del bident tricromatico: copy_components di Spectrum copia gli incantesimi solo dal primo ingrediente
 * (il Ferocious), noi vogliamo anche quelli del secondo (il Fractal) nel set Fractal memorizzato.
 * <p>
 * In {@code FusionShrineRecipe.craft} gli ingredienti vengono consumati prima di creare il risultato, quindi:
 * <ol>
 *   <li>all'INIZIO di craft (HEAD) leggiamo gli incantesimi dei due bident dall'inventario della Fusion Shrine;</li>
 *   <li>sulla chiamata a {@code spawnCraftingResultAndXP} sostituiamo lo stack del risultato (@ModifyArg, argomento 2)
 *       con quello rifatto da {@link BidentEnchantments#applyFusion}.</li>
 * </ol>
 * Per le altre ricette non cambia niente: si cattura solo se il risultato della ricetta è un {@link SABident} e il
 * primo ingrediente NON è già un nostro bident, altrimenti il campo resta null e il risultato passa invariato. Il
 * secondo caso è l'upgrade di tier (bident T6 → T7): lì copy_components porta già modalità e set di incantesimi del
 * bident di partenza, e il secondo ingrediente è un blocco di metallo, non un Fractal. Il campo vive solo durante una chiamata a craft
 * (sul thread del server) e viene azzerato subito dopo l'uso.
 * <p>
 * Stesso schema per l'armatura: gli stivali T6/T9 ricevono l'Ink dell'accessorio fuso (SAInkBootsItem); negli upgrade
 * di tier il potenziamento del pezzo di partenza si congela in spectral_ascension:dike_bonus (vedi SAArmorSet).
 * <p>
 * Stivali T6 fusi in un altro pezzo (elmo T7, 2026-12-04): la Shrine li consuma e, alla fine di craft (RETURN), ne esce
 * una copia identica senza Fire Protection, quanti ne sono stati davvero consumati (conteggio letto a HEAD meno quello
 * dopo craft: senza consumo non esce niente, quindi nessun duplicato).
 */
@Mixin(value = FusionShrineRecipe.class, remap = false)
public abstract class FusionShrineRecipeMixin {

    @Shadow
    @Final
    protected ItemStack output;

    @Shadow
    public abstract List<IngredientStack> getIngredientStacks();

    /** Incantesimi [Ferocious, Fractal] letti all'inizio del craft in corso; null se la ricetta non è la nostra. */
    @Unique
    @Nullable
    private ItemEnchantments[] spectral_ascension$bidentInputs;

    @Inject(method = "craft", at = @At("HEAD"))
    private void spectral_ascension$readBidentInputs(Level world, FusionShrineBlockEntity shrine, CallbackInfo ci) {
        spectral_ascension$bidentInputs = null;
        List<IngredientStack> ingredients = getIngredientStacks();
        if (!(output.getItem() instanceof SABident) || ingredients.size() < 2) {
            return;
        }
        // Stessa ricerca di craft: per ogni ingrediente il primo slot che lo soddisfa.
        ItemEnchantments[] found = {ItemEnchantments.EMPTY, ItemEnchantments.EMPTY};
        for (int ingredient = 0; ingredient < 2; ingredient++) {
            for (int slot = 0; slot < shrine.getContainerSize(); slot++) {
                ItemStack stack = shrine.getItem(slot);
                if (ingredients.get(ingredient).test(stack)) {
                    if (ingredient == 0 && stack.getItem() instanceof SABident) {
                        return; // upgrade di tier: basta copy_components (vedi sopra)
                    }
                    found[ingredient] = stack.getTagEnchantments();
                    break;
                }
            }
        }
        spectral_ascension$bidentInputs = found;
    }

    /**
     * Armatura (2026-11-27, rifatto il 2026-12-02 con gli stivali caricabili): letto all'inizio del craft se il risultato è
     * un nostro pezzo. {@code frozenDike} = potenziamento del pezzo di partenza (upgrade di tier: per gli stivali T6 è
     * quello dato dall'Ink, che qui si congela in dike_bonus); {@code accessoryInk} = Ink dello Shieldgrasp Amulet o del
     * Ring of Aerial Grace fra gli ingredienti (null se manca o è vuoto).
     */
    @Unique
    @Nullable
    private Integer spectral_ascension$frozenDike;
    @Unique
    @Nullable
    private InkStorageComponent spectral_ascension$accessoryInk;
    /** Stivali T6 fra gli ingredienti (non primi): lo stack nello slot della Shrine e una copia com'era a HEAD. */
    @Unique
    @Nullable
    private ItemStack spectral_ascension$bootsSlot;
    @Unique
    @Nullable
    private ItemStack spectral_ascension$bootsBefore;

    @Inject(method = "craft", at = @At("HEAD"))
    private void spectral_ascension$readArmorInputs(Level world, FusionShrineBlockEntity shrine, CallbackInfo ci) {
        spectral_ascension$frozenDike = null;
        spectral_ascension$accessoryInk = null;
        spectral_ascension$bootsSlot = null;
        spectral_ascension$bootsBefore = null;
        if (!(output.getItem() instanceof SAArmorItem)) {
            return;
        }
        List<IngredientStack> ingredients = getIngredientStacks();
        for (int ingredient = 0; ingredient < ingredients.size(); ingredient++) {
            for (int slot = 0; slot < shrine.getContainerSize(); slot++) {
                ItemStack stack = shrine.getItem(slot);
                if (!ingredients.get(ingredient).test(stack)) continue;
                if (ingredient == 0 && stack.getItem() instanceof SAArmorItem) spectral_ascension$frozenDike = SAArmorSet.bonus(stack);
                if (stack.getItem() instanceof AzureDikeAmuletItem || stack.getItem() instanceof RingOfAerialGraceItem) {
                    spectral_ascension$accessoryInk = stack.get(SpectrumDataComponentTypes.INK_STORAGE);
                }
                // Primo ingrediente escluso: è l'upgrade T6 -> T7 degli stivali stessi, non va restituito.
                if (ingredient > 0 && stack.getItem() instanceof SAArmorItem boots && boots.tier() == SATier.T6
                        && boots.getType() == ArmorItem.Type.BOOTS) {
                    spectral_ascension$bootsSlot = stack;
                    spectral_ascension$bootsBefore = stack.copy();
                }
                break;
            }
        }
    }

    @Inject(method = "craft", at = @At("RETURN"))
    private void spectral_ascension$returnBoots(Level world, FusionShrineBlockEntity shrine, CallbackInfo ci) {
        ItemStack slot = spectral_ascension$bootsSlot;
        ItemStack boots = spectral_ascension$bootsBefore;
        spectral_ascension$bootsSlot = null;
        spectral_ascension$bootsBefore = null;
        if (slot == null || boots == null) return;
        int consumed = boots.getCount() - slot.getCount();
        if (consumed <= 0) return;
        // La Fire Protection sparisce (l'Ashen Circlet nell'elmo la rende ridondante, non passa all'elmo); tutto il resto (Ink, dike_bonus, gemme, nome) torna com'era.
        EnchantmentHelper.updateEnchantments(boots, e -> e.removeIf(h -> h.is(Enchantments.FIRE_PROTECTION)));
        MultiblockCrafter.spawnItemStackAsEntitySplitViaMaxCount(world, shrine.getBlockPos().above(2), boots, consumed, MultiblockCrafter.RECIPE_STACK_VELOCITY);
    }

    @ModifyArg(method = "craft", index = 2, at = @At(value = "INVOKE",
            target = "Lde/dafuqs/spectrum/recipe/fusion_shrine/FusionShrineRecipe;spawnCraftingResultAndXP(Lnet/minecraft/world/level/Level;Lde/dafuqs/spectrum/blocks/fusion_shrine/FusionShrineBlockEntity;Lnet/minecraft/world/item/ItemStack;I)V"))
    private ItemStack spectral_ascension$fuseBidentSets(Level world, FusionShrineBlockEntity shrine, ItemStack result, int count) {
        // Slot di Apotheosis: almeno quelli del tier nuovo (gemme e slot extra arrivano già da copy_components).
        if (SAEnchantCap.isOurs(result)) SAApotheosis.keepTierSockets(result);
        if (result.getItem() instanceof SAArmorItem) {
            Integer frozenDike = spectral_ascension$frozenDike;
            InkStorageComponent accessoryInk = spectral_ascension$accessoryInk;
            spectral_ascension$frozenDike = null;
            spectral_ascension$accessoryInk = null;
            // La riserva di Ink non passa da un tier all'altro (copy_components la copierebbe): ogni tier ha la sua.
            result.remove(SpectrumDataComponentTypes.INK_STORAGE);
            if (frozenDike != null) {
                // Pezzo vuoto = minimo già contato: nessun componente (lo stack resta uguale a quello di /give).
                if (frozenDike > 0) result.set(SAComponents.DIKE_BONUS.get(), frozenDike);
                else result.remove(SAComponents.DIKE_BONUS.get());
            }
            // Stivali T6 e T9: partono dall'Ink che aveva l'accessorio fuso.
            if (accessoryInk != null && result.getItem() instanceof SAInkBootsItem) {
                result.set(SpectrumDataComponentTypes.INK_STORAGE, accessoryInk);
            }
            return result;
        }
        ItemEnchantments[] inputs = spectral_ascension$bidentInputs;
        spectral_ascension$bidentInputs = null;
        if (inputs == null || !(result.getItem() instanceof SABident)) {
            return result;
        }
        // Regola di Spectrum: i conflitti valgono se il proprietario (l'ultimo che ha usato la Shrine) ha l'advancement.
        boolean allowConflicts = SABident.canApplyConflicting(shrine.getOwnerIfOnline(world));
        return BidentEnchantments.applyFusion(result, inputs[0], inputs[1], world.registryAccess(), allowConflicts);
    }
}
