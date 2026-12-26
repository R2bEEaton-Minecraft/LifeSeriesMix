package cc.spea.lifeseriesmix.vanilla;

import cc.spea.lifeseriesmix.mixin.MobAccessor;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.registries.MobRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundAwardStatsPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.stats.Stat;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * Rewrites packets for players without Life Series. Their game has never heard of its mobs, and a packet that mentions
 * one would disconnect them, so they see a vanilla mob in its place.
 */
public final class VanillaView {
	private VanillaView() {}

	public static EntityType<?> substitute(EntityType<?> type) {
		if (type == MobRegistry.SNAIL) return EntityTypes.ARMADILLO;
		// About the same size, so clicking it works.
		if (type == MobRegistry.TRIVIA_BOT) return EntityTypes.WANDERING_TRADER;
		if (type == MobRegistry.ANGRY_SNOWMAN) return EntityTypes.SNOW_GOLEM;
		return type;
	}

	/**
	 * @param disguised ids of the entities this player has been shown as something else. Updated here.
	 * @return what to send instead, or null to send nothing.
	 */
	@SuppressWarnings("unchecked")
	public static Packet<?> rewrite(Packet<?> packet, boolean hasMod, IntSet disguised) {
		switch (packet) {
			case ClientboundBundlePacket bundle -> {
				List<Packet<? super ClientGamePacketListener>> parts = new ArrayList<>();
				boolean changed = false;
				for (Packet<? super ClientGamePacketListener> part : bundle.subPackets()) {
					Packet<?> rewritten = rewrite(part, hasMod, disguised);
					changed |= rewritten != part;
					if (rewritten != null) parts.add((Packet<? super ClientGamePacketListener>) rewritten);
				}
				return changed ? new ClientboundBundlePacket(parts) : packet;
			}
			case ClientboundAddEntityPacket add -> {
				EntityType<?> shown = hasMod ? add.getType() : substitute(add.getType());
				if (shown == add.getType()) {
					disguised.remove(add.getId());
					return packet;
				}
				disguised.add(add.getId());
				return new ClientboundAddEntityPacket(add.getId(), add.getUUID(), add.getX(), add.getY(), add.getZ(),
						add.getXRot(), add.getYRot(), shown, add.getData(), add.getMovement(), add.getYHeadRot());
			}
			case ClientboundSetEntityDataPacket data when disguised.contains(data.id()) -> {
				// Everything up to here is the same for every mob. After it, the same number means something else.
				int lastShared = MobAccessor.lsmix$flags().id();
				List<SynchedEntityData.DataValue<?>> shared = data.packedItems().stream().filter(value -> value.id() <= lastShared).toList();
				return shared.isEmpty() ? null : new ClientboundSetEntityDataPacket(data.id(), shared);
			}
			case ClientboundRemoveEntitiesPacket remove -> {
				remove.entityIds().forEach(disguised::remove);
				return packet;
			}
			case ClientboundLevelParticlesPacket particles when !hasMod -> {
				Identifier id = BuiltInRegistries.PARTICLE_TYPE.getKey(particles.particle().getType());
				return isLifeSeries(id) ? null : packet;
			}
			case ClientboundAwardStatsPacket award when !hasMod -> {
				Object2IntMap<Stat<?>> known = new Object2IntOpenHashMap<>();
				award.stats().object2IntEntrySet().forEach(entry -> {
					if (!isLifeSeries(entry.getKey())) known.put(entry.getKey(), entry.getIntValue());
				});
				return known.size() == award.stats().size() ? packet : new ClientboundAwardStatsPacket(known);
			}
			default -> {
				return packet;
			}
		}
	}

	private static <T> boolean isLifeSeries(Stat<T> stat) {
		Registry<T> registry = stat.getType().getRegistry();
		return isLifeSeries(registry.getKey(stat.getValue()));
	}

	private static boolean isLifeSeries(Identifier id) {
		return id != null && id.getNamespace().equals(LifeSeries.MOD_ID);
	}
}
