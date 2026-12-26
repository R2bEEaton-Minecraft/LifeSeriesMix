package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import net.mat0u5.lifeseries.seasons.secretsociety.SecretSociety;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SecretSociety.class, remap = false)
public abstract class SecretSocietyMixin {
	@Inject(method = "addSessionActions", at = @At("HEAD"), cancellable = true)
	private void lsmix$waitForChoice(CallbackInfo ci) {
		if (Mix.isSocietyHeld()) ci.cancel();
	}
}
