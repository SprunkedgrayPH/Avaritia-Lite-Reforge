package reforge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;

/** Lets the pet out. A pet that was picked up keeps its size. */
public class PetBlackHoleItem extends Item {
    public PetBlackHoleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer owner) {
            PetBlackHole pet = new PetBlackHole(owner);
            CustomData saved = stack.get(Reforge.PET.get());
            if (saved != null) {
                pet.readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.copyTag()));
            }
            level.addFreshEntity(pet);
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
