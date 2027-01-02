package reforge.mixin;

import java.util.ArrayList;
import java.util.function.Consumer;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.datafixers.util.Pair;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reforge.client.ClientSetup;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    /** The list of every shader that is being loaded. */
    @ModifyExpressionValue(method = "reloadShaders", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Lists;newArrayListWithCapacity(I)Ljava/util/ArrayList;", remap = false))
    private ArrayList<Pair<ShaderInstance, Consumer<ShaderInstance>>> addStarfield(ArrayList<Pair<ShaderInstance, Consumer<ShaderInstance>>> shaders, ResourceManager resources) {
        shaders.add(ClientSetup.loadShader(resources));
        return shaders;
    }
}
