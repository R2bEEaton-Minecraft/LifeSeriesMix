package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.MixConfig;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Seasons.class, remap = false)
public abstract class SeasonsMixin {
	@Inject(method = "requiresClient", at = @At("HEAD"), cancellable = true)
	private void lsmix$allowPlayersWithoutMod(CallbackInfoReturnable<Boolean> cir) {
		if (MixConfig.get().allowPlayersWithoutMod()) cir.setReturnValue(false);
	}
}
