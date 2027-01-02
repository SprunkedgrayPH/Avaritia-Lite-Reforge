package reforge.mixin;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The game's own getter is missing on dedicated servers. */
@Mixin(MobEffect.class)
public interface MobEffectAccessor {
    @Accessor("category")
    MobEffectCategory avaritia$category();
}
