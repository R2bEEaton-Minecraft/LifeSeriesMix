package cc.spea.lifeseriesmix.manager;

import net.mat0u5.lifeseries.seasons.season.limitedlife.LimitedLifeLivesManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Limited Life's timers, shared between Double Life soulmates. */
public class SoulboundTimeLivesManager extends LimitedLifeLivesManager {
	@Override
	public void resetPlayerLife(ServerPlayer player) {
		super.resetPlayerLife(player);
		Soulmates.shareLives(player);
	}

	@Override
	public void receiveLifeFromOtherPlayer(Component playerName, ServerPlayer target, boolean isRevive) {
		super.receiveLifeFromOtherPlayer(playerName, target, isRevive);
		Soulmates.shareLives(target);
	}

	@Override
	public Map<ServerPlayer, Integer> getFinalRandomLives(List<ServerPlayer> players) {
		Map<ServerPlayer, Integer> lives = super.getFinalRandomLives(players);
		if (!Soulmates.livesAreShared()) return lives;

		Set<ServerPlayer> done = new HashSet<>();
		for (ServerPlayer player : players) {
			ServerPlayer soulmate = Soulmates.of(player);
			if (soulmate == null || done.contains(player)) continue;
			if (lives.containsKey(soulmate)) {
				lives.put(soulmate, lives.get(player));
				done.add(soulmate);
			}
			else if (getPlayerLives(soulmate) != null) {
				lives.put(player, getPlayerLives(soulmate));
			}
		}
		return lives;
	}
}
