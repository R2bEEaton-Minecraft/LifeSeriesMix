package cc.spea.lifeseriesmix.manager;

import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLife;
import net.mat0u5.lifeseries.seasons.season.limitedlife.LimitedLifeSecretSociety;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** Limited Life's Secret Society, recruiting soulmates together. */
public class SoulboundTimeSecretSociety extends LimitedLifeSecretSociety {
	@Override
	public int addMember(List<ServerPlayer> members, ServerPlayer player) {
		int added = super.addMember(members, player);
		ServerPlayer soulmate = DoubleLife.SOULBOUND_SECRET_SOCIETY.get() ? Soulmates.of(player) : null;
		if (soulmate == null || members.contains(soulmate) || LifeSeries.livesManager.isDead(soulmate)) return added;
		return added + super.addMember(members, soulmate);
	}
}
