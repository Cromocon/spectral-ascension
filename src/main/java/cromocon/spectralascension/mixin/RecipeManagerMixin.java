package cromocon.spectralascension.mixin;

import com.google.gson.JsonElement;
import cromocon.spectralascension.compat.AlloyRecipeGate;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Fine del caricamento delle ricette (avvio e /reload): toglie le nostre ricette delle leghe che un'altra mod sa già fare
 * (AlloyRecipeGate). KubeJS 1.21 (RecipeManagerMixin.customRecipesHead, HEAD di apply) riscrive la mappa JSON prima che
 * vanilla la legga, quindi qui le sue ricette ci sono già.
 */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
    @Shadow
    @Final
    private HolderLookup.Provider registries;

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("TAIL"))
    private void spectral_ascension$gateAlloys(Map<ResourceLocation, JsonElement> json, ResourceManager resources, ProfilerFiller profiler, CallbackInfo ci) {
        RecipeManager self = (RecipeManager) (Object) this;
        var remove = AlloyRecipeGate.toRemove(self.getRecipes(), registries, AlloyRecipeGate.candidates(json));
        if (!remove.isEmpty()) self.replaceRecipes(self.getRecipes().stream().filter(h -> !remove.contains(h.id())).toList());
    }
}
