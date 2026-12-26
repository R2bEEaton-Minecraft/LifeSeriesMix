package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.manager.Soulmates;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.mat0u5.lifeseries.seasons.season.limitedlife.LimitedLife;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Objects;

/**
 * Limited Life hands the Boogeyman's cure reward to the killer alone. With Double Life's soulbound lives, the next hit
 * would then drop both soulmates to the lower time and the reward would vanish, so the killer's new time is shared.
 */
@Mixin(value = LimitedLife.class, remap = false)
public abstract class LimitedLifeMixin {
	@WrapMethod(method = "onPlayerKilledByPlayer")
	private void lsmix$shareKillReward(ServerPlayer victim, ServerPlayer killer, Operation<Void> original) {
		Integer before = ((IPlayer) killer).ls$getLives();
		original.call(victim, killer);
		shareIfChanged(killer, before);
	}

	@WrapMethod(method = "onClaimKill")
	private void lsmix$shareClaimReward(ServerPlayer killer, ServerPlayer victim, Operation<Void> original) {
		Integer before = ((IPlayer) killer).ls$getLives();
		original.call(killer, victim);
		shareIfChanged(killer, before);
	}

	private static void shareIfChanged(ServerPlayer killer, Integer before) {
		if (!Objects.equals(before, ((IPlayer) killer).ls$getLives())) Soulmates.shareLives(killer);
	}
}
