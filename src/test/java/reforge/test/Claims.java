package reforge.test;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Stands in for a land-claim mod. Each test says what is protected, and clears that again. */
final class Claims {
    static Predicate<LivingEntity> safeFromHarm = victim -> false;
    static Predicate<BlockPos> safeFromClicks = pos -> false;
    static BiPredicate<Player, BlockPos> safeFromBreaking = (player, pos) -> false;

    static {
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> target instanceof LivingEntity && safeFromHarm.test(((LivingEntity) target)) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> safeFromClicks.test(hit.getBlockPos()) ? InteractionResult.FAIL : InteractionResult.PASS);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> !safeFromBreaking.test(player, pos));
    }

    private Claims() {
    }

    static void clear() {
        safeFromHarm = victim -> false;
        safeFromClicks = pos -> false;
        safeFromBreaking = (player, pos) -> false;
    }
}
