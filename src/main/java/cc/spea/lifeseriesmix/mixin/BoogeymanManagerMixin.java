package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import net.mat0u5.lifeseries.seasons.boogeyman.Boogeyman;
import net.mat0u5.lifeseries.seasons.boogeyman.BoogeymanManager;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.season.pastlife.PastLifeBoogeymanManager;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BoogeymanManager.class, remap = false)
public abstract class BoogeymanManagerMixin {
	/** Past Life announces the curse in its own words. Its manager overrides this method, so it never gets here itself. */
	@Inject(method = "messageBoogeyman", at = @At("HEAD"), cancellable = true)
	private void lsmix$pastLifeMessage(Boogeyman boogeyman, ServerPlayer player, CallbackInfo ci) {
		if (!Mix.isActive(Seasons.PAST_LIFE)) return;
		new PastLifeBoogeymanManager().messageBoogeyman(boogeyman, player);
		ci.cancel();
	}

	@Inject(method = "addSessionActions", at = @At("HEAD"), cancellable = true)
	private void lsmix$waitForChoice(CallbackInfo ci) {
		if (Mix.isBoogeymanHeld()) ci.cancel();
	}
}
