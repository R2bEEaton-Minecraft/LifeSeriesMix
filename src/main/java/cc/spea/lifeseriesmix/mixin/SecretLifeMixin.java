package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLife;
import net.mat0u5.lifeseries.seasons.season.secretlife.SecretLife;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Soulmates share Secret Life hearts too. Otherwise the next hit would pull both down to the one with fewer. */
@Mixin(value = SecretLife.class, remap = false)
public abstract class SecretLifeMixin {
	@Shadow
	public abstract double getPlayerHealth(ServerPlayer player);

	@Shadow
	public abstract void setPlayerHealth(ServerPlayer player, double health, boolean command);

	@Inject(method = "setPlayerHealth(Lnet/minecraft/server/level/ServerPlayer;DZ)V", at = @At("TAIL"))
	private void lsmix$shareWithSoulmate(ServerPlayer player, double health, boolean command, CallbackInfo ci) {
		if (player == null || !player.isAlive()) return;
		if (!(Mix.get(Seasons.DOUBLE_LIFE) instanceof DoubleLife doubleLife)) return;
		ServerPlayer soulmate = doubleLife.getSoulmate(player);
		if (soulmate == null || !soulmate.isAlive()) return;
		double shared = getPlayerHealth(player);
		// Equal once it has been copied, which also ends the call for the soulmate.
		if (getPlayerHealth(soulmate) != shared) setPlayerHealth(soulmate, shared, true);
	}
}
