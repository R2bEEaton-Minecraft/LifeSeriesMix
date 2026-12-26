package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LifeSeries.class, remap = false)
public abstract class LifeSeriesMixin {
	/** A client on someone else's server only knows the one season it was told about. */
	@Inject(method = "isSeason", at = @At("HEAD"), cancellable = true)
	private static void lsmix$isAnyLiveSeason(Seasons season, CallbackInfoReturnable<Boolean> cir) {
		if (LifeSeries.isLogicalSide() && LifeSeries.currentSeason != null) cir.setReturnValue(Mix.isActive(season));
	}
}
