package cc.spea.lifeseriesmix.manager;

import cc.spea.lifeseriesmix.Mix;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLife;
import net.minecraft.server.level.ServerPlayer;

public final class Soulmates {
	private Soulmates() {}

	/** Null if Double Life is off, or the player has no soulmate online. */
	static ServerPlayer of(ServerPlayer player) {
		return Mix.get(Seasons.DOUBLE_LIFE) instanceof DoubleLife doubleLife ? doubleLife.getSoulmate(player) : null;
	}

	public static void shareLives(ServerPlayer player) {
		if (Mix.get(Seasons.DOUBLE_LIFE) instanceof DoubleLife doubleLife) doubleLife.syncSoulboundLives(player);
	}

	static boolean livesAreShared() {
		return Mix.get(Seasons.DOUBLE_LIFE) instanceof DoubleLife doubleLife && doubleLife.SOULBOUND_LIVES.get();
	}
}
