package reforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reforge.Reforge;

@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    @ModifyReturnValue(method = "getHoverName", at = @At("RETURN"))
    private Component paintCosmicNamesRed(Component name) {
        return Reforge.isCosmic((ItemStack) (Object) this) ? new TextComponent("").append(name).withStyle(ChatFormatting.RED) : name;
    }
}
