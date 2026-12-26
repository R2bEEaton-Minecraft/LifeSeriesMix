package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.util.SeasonChanger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SeasonChanger.class, remap = false)
public abstract class SeasonChangerMixin {
	@Inject(method = "initializeSeason(Lnet/mat0u5/lifeseries/seasons/season/Seasons;Lnet/mat0u5/lifeseries/seasons/util/SeasonChanger$ChangeSeasonArgs;)V", at = @At("RETURN"))
	private static void lsmix$addExtras(Seasons season, SeasonChanger.ChangeSeasonArgs args, CallbackInfo ci) {
		Mix.onMainSeasonCreated();
	}

	@Inject(method = "changeSeasonTo(Lnet/mat0u5/lifeseries/seasons/season/Seasons;Lnet/mat0u5/lifeseries/seasons/util/SeasonChanger$ChangeSeasonArgs;)Z", at = @At("RETURN"))
	private static void lsmix$giveSecretHealth(Seasons season, SeasonChanger.ChangeSeasonArgs args, CallbackInfoReturnable<Boolean> cir) {
		Mix.refreshSecretHealth();
	}
}
