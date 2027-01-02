package reforge;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Lets the pet out. A pet that was picked up keeps its size. */
public class PetBlackHoleItem extends Item {
    static final String PET = "Pet";

    public PetBlackHoleItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayerEntity) {
            ServerPlayerEntity owner = (ServerPlayerEntity) player;
            PetBlackHole pet = new PetBlackHole(owner);
            CompoundNBT saved = stack.getTagElement(PET);
            if (saved != null) {
                pet.readAdditionalSaveData(saved);
            }
            level.addFreshEntity(pet);
            stack.shrink(1);
        }
        return new ActionResult<>(ActionResultType.SUCCESS, stack);
    }
}
