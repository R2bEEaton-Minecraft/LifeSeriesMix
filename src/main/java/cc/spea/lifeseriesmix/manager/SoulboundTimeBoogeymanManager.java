package cc.spea.lifeseriesmix.manager;

import net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLife;
import net.mat0u5.lifeseries.seasons.season.limitedlife.LimitedLifeBoogeymanManager;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Limited Life's Boogeyman, which takes time instead of lives, with both soulmates sharing the curse. */
public class SoulboundTimeBoogeymanManager extends LimitedLifeBoogeymanManager {
	@Override
	public boolean isBoogeymanThatCanBeCured(ServerPlayer player, ServerPlayer victim) {
		ServerPlayer soulmate = soulmateOf(player);
		if (soulmate != null && soulmate == victim) return false;
		return super.isBoogeymanThatCanBeCured(player, victim);
	}

	@Override
	public void addBoogeymanManually(ServerPlayer player) {
		super.addBoogeymanManually(player);
		ServerPlayer soulmate = soulmateOf(player);
		if (soulmate != null) super.addBoogeymanManually(soulmate);
	}

	@Override
	public void removeBoogeymanManually(ServerPlayer player) {
		super.removeBoogeymanManually(player);
		ServerPlayer soulmate = soulmateOf(player);
		if (soulmate != null) super.removeBoogeymanManually(soulmate);
	}

	@Override
	public void cure(ServerPlayer player) {
		super.cure(player);
		ServerPlayer soulmate = soulmateOf(player);
		if (soulmate != null) super.cure(soulmate);
	}

	@Override
	public boolean playerFailBoogeyman(ServerPlayer player, boolean sendMessage) {
		boolean failed = super.playerFailBoogeyman(player, sendMessage);
		Soulmates.shareLives(player);
		return failed;
	}

	@Override
	public void handleBoogeymanLists(List<ServerPlayer> normalPlayers, List<ServerPlayer> boogeyPlayers) {
		List<ServerPlayer> normal = new ArrayList<>(normalPlayers);
		List<ServerPlayer> boogeymen = new ArrayList<>(boogeyPlayers);
		for (ServerPlayer player : boogeyPlayers) {
			ServerPlayer soulmate = soulmateOf(player);
			if (soulmate != null && normal.remove(soulmate)) boogeymen.add(soulmate);
		}
		super.handleBoogeymanLists(normal, boogeymen);
	}

	private static ServerPlayer soulmateOf(ServerPlayer player) {
		return DoubleLife.SOULBOUND_BOOGEYMAN.get() ? Soulmates.of(player) : null;
	}
}
