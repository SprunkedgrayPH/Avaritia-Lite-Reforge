package reforge;

import net.minecraft.item.Item;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Thrown like an ender pearl, but opens a black hole where it lands. */
public class EndestPearlItem extends Item {
    public EndestPearlItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.x, player.y, player.z, SoundEvents.ENDER_PEARL_THROW, SoundCategory.PLAYERS, 0.5F, 0.4F);
        if (!level.isClientSide) {
            EndestPearl pearl = new EndestPearl(level, player);
            pearl.setItem(stack);
            pearl.shootFromRotation(player, player.xRot, player.yRot, 0.0F, 1.5F, 1.0F);
            level.addFreshEntity(pearl);
        }
        if (!player.abilities.instabuild) {
            stack.shrink(1);
        }
        return new ActionResult<>(ActionResultType.SUCCESS, stack);
    }
}
