package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeLivesManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.SuperpowersWildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower.AstralProjection;
import net.mat0u5.lifeseries.seasons.util.LivesManager;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LivesManager.class, remap = false)
public abstract class LivesManagerMixin {
	/** Wild Life's own lives manager does this. The shared one belongs to another season when Wild Life is mixed in. */
	@Inject(method = "onPlayerLivesChanged", at = @At("RETURN"))
	private void lsmix$updateAstralProjection(ServerPlayer player, CallbackInfo ci) {
		if ((Object) this instanceof WildLifeLivesManager || !Mix.isActive(Seasons.WILD_LIFE)) return;
		if (SuperpowersWildcard.hasActivatedPower(player, Superpowers.ASTRAL_PROJECTION)
				&& SuperpowersWildcard.getSuperpowerInstance(player) instanceof AstralProjection power) {
			power.onChangeLives();
		}
	}
}
