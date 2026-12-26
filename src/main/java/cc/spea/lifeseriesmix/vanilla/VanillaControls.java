package cc.spea.lifeseriesmix.vanilla;

import cc.spea.lifeseriesmix.Mix;
import net.mat0u5.lifeseries.network.LifeSeriesNetworkHandlerServer;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.WildcardManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcards;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.SizeShifting;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.SuperpowersWildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower.TripleJump;
import net.mat0u5.matlib.utils.player.PlayerUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Wild Life's keys, for players whose game doesn't have them. */
public final class VanillaControls {
	private static final Map<UUID, Integer> airJumps = new HashMap<>();
	private static final Set<UUID> toldAboutKey = new HashSet<>();

	private VanillaControls() {}

	public static boolean lacksMod(ServerPlayer player) {
		return !LifeSeriesNetworkHandlerServer.wasHandshakeSuccessful(player);
	}

	public static void tick() {
		if (!Mix.isActive(Seasons.WILD_LIFE)) return;
		boolean sizeShifting = WildcardManager.isActiveWildcard(Wildcards.SIZE_SHIFTING);
		for (ServerPlayer player : PlayerUtils.getAllPlayers()) {
			if (!lacksMod(player)) continue;
			if (player.onGround()) airJumps.remove(player.getUUID());
			if (sizeShifting && player.getLastClientInput().jump()) SizeShifting.onHoldingJump(player);
			explainKey(player);
		}
	}

	public static void forget(ServerPlayer player) {
		airJumps.remove(player.getUUID());
		toldAboutKey.remove(player.getUUID());
	}

	/** Sneak and swap hands. Returns true if that was used up as the superpower key. */
	public static boolean swapHands(ServerPlayer player) {
		if (!player.isShiftKeyDown() || !Mix.isActive(Seasons.WILD_LIFE) || !lacksMod(player)) return false;
		if (!SuperpowersWildcard.hasPower(player)) return false;
		SuperpowersWildcard.pressedSuperpowerKey(player);
		return true;
	}

	private static void explainKey(ServerPlayer player) {
		if (!SuperpowersWildcard.hasPower(player)) {
			toldAboutKey.remove(player.getUUID());
		}
		else if (toldAboutKey.add(player.getUUID())) {
			player.sendSystemMessage(Component.literal("Sneak and press ").append(Component.keybind("key.swapOffhand"))
					.append(" to use your superpower.").withStyle(ChatFormatting.GRAY));
		}
	}

	/** Runs for each press, not each tick, so quick taps count. */
	public static void pressedJump(ServerPlayer player) {
		if (player.onGround() || !lacksMod(player) || !Mix.isActive(Seasons.WILD_LIFE)) return;
		if (!SuperpowersWildcard.hasActivatedPower(player, Superpowers.TRIPLE_JUMP)) return;
		if (!(SuperpowersWildcard.getSuperpowerInstance(player) instanceof TripleJump power)) return;
		UUID id = player.getUUID();
		int used = airJumps.getOrDefault(id, 0);
		if (used + 1 >= TripleJump.JUMP_COUNT.get()) return;
		airJumps.put(id, used + 1);
		power.isInAir = true;

		Vec3 moving = player.getKnownMovement();
		player.setDeltaMovement(moving.x, player.getJumpBoostPower() + 0.42, moving.z);
		player.connection.send(new ClientboundSetEntityMotionPacket(player));
		// By name, because the type of the constant in SoundEvents differs between Minecraft versions.
		BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.withDefaultNamespace("entity.wind_charge.wind_burst"))
				.ifPresent(sound -> player.level().playSound(null, player, sound, SoundSource.PLAYERS, 0.25f, 1f));
	}
}
