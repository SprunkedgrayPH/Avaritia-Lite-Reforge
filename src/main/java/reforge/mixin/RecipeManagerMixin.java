package reforge.mixin;

import java.util.Map;

import com.google.gson.JsonElement;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reforge.Grind;

@Mixin(RecipeManager.class)
abstract class RecipeManagerMixin {
    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("HEAD"))
    private void leaveOutOtherMode(Map<ResourceLocation, JsonElement> recipes, ResourceManager resources, ProfilerFiller profiler, CallbackInfo info) {
        recipes.values().removeIf(recipe -> !Grind.allows(recipe));
    }
}
