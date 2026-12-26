package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.mat0u5.lifeseries.seasons.season.Season;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.season.pastlife.PastLife;
import net.mat0u5.lifeseries.utils.other.TaskScheduler;
import net.mat0u5.matlib.utils.other.Time;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = PastLife.class, remap = false)
public abstract class PastLifeMixin extends Season {
	@Shadow
	public abstract void requestSessionAction();

	/**
	 * Past Life queues nothing until an admin picks the Boogeyman or the Society. The other seasons still need the rest,
	 * such as rolling lives, so here only the twists wait.
	 */
	@WrapMethod(method = "addSessionActions")
	private void lsmix$onlyHoldTwists(Operation<Void> original) {
		boolean choosing = boogeymanManager.BOOGEYMAN_ENABLED.get() && secretSociety.SOCIETY_ENABLED.get();
		if (!choosing || Mix.extras().isEmpty()) {
			original.call();
			return;
		}
		TaskScheduler.scheduleTask(Time.seconds(1), this::requestSessionAction);
		// These have a Boogeyman every session. Then it's only the Society that is left to pick.
		boolean boogeymanAnyway = Mix.isActive(Seasons.LAST_LIFE) || Mix.isActive(Seasons.LIMITED_LIFE);
		Mix.holdTwists(true, !boogeymanAnyway);
		try {
			super.addSessionActions();
		} finally {
			Mix.holdTwists(false, false);
		}
	}
}
