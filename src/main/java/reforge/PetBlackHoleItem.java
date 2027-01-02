package reforge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Lets the pet out. A pet that was picked up keeps its size. */
public class PetBlackHoleItem extends Item {
    static final String PET = "Pet";

    public PetBlackHoleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer) {
            ServerPlayer owner = (ServerPlayer) player;
            PetBlackHole pet = new PetBlackHole(owner);
            CompoundTag saved = stack.getTagElement(PET);
            if (saved != null) {
                pet.readAdditionalSaveData(saved);
            }
            level.addFreshEntity(pet);
            stack.shrink(1);
        }
        return new InteractionResultHolder<>(InteractionResult.SUCCESS, stack);
    }
}
