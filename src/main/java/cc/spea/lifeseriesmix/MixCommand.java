package cc.spea.lifeseriesmix;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.config.DefaultConfigValues;
import net.mat0u5.lifeseries.config.SeasonConfig;
import net.mat0u5.lifeseries.network.LifeSeriesNetworkHandlerServer;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.util.SeasonChanger;
import net.mat0u5.matlib.command.Command;
import net.mat0u5.matlib.config.entry.ConfigurableValue;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.Permissions;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class MixCommand {
	private static final List<Seasons> WITH_CONFIG = List.of(Seasons.DOUBLE_LIFE, Seasons.LIMITED_LIFE,
			Seasons.SECRET_LIFE, Seasons.WILD_LIFE, Seasons.NICE_LIFE);
	private static Set<String> sharedKeys;

	private MixCommand() {}

	/** Argument types and suggestions come from MatLib, because Minecraft 26.4 has its own in place of Brigadier's. */
	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(literal("lsmix")
				// From 26.4 on, Minecraft refuses to start with any other kind of check here.
				.requires(new PermissionProviderCheck<>(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
				.executes(MixCommand::list)
				.then(literal("list").executes(MixCommand::list))
				.then(literal("enable").then(argument("season", Command.stringArg()).suggests(Command.suggestList(MixCommand::canEnable))
						.executes(context -> change(context, true))))
				.then(literal("disable").then(argument("season", Command.stringArg()).suggests(Command.suggestList(MixCommand::canDisable))
						.executes(context -> change(context, false))))
				.then(literal("config").then(argument("season", Command.stringArg())
						.suggests(Command.suggestList(WITH_CONFIG.stream().map(Seasons::getId).toList()))
						.then(argument("key", Command.stringArg()).suggests(Command.suggestCustom(MixCommand::suggestKeys))
								.executes(MixCommand::configGet)
								.then(argument("value", Command.greedyStringArg()).executes(MixCommand::configSet)))))
				.then(literal("visuals").then(argument("season", Command.stringArg())
						.suggests(Command.suggestList(List.of("auto", "wildlife", "nicelife", "limitedlife")))
						.executes(MixCommand::visuals)))
				.then(literal("players-without-mod")
						.then(literal("allow").executes(context -> playersWithoutMod(context, true)))
						.then(literal("block").executes(context -> playersWithoutMod(context, false)))));
	}

	private static List<String> canEnable() {
		List<String> ids = new ArrayList<>(List.of("all"));
		Seasons.getSeasons().stream().filter(season -> !Mix.isActive(season)).map(Seasons::getId).forEach(ids::add);
		return ids;
	}

	private static List<String> canDisable() {
		List<String> ids = new ArrayList<>(List.of("all"));
		Mix.extras().stream().map(Seasons::getId).forEach(ids::add);
		return ids;
	}

	/** MatLib only passes the builder on, so the season is read back from what was typed: "lsmix config season key". */
	private static CompletableFuture<Suggestions> suggestKeys(SuggestionsBuilder builder) {
		String[] typed = builder.getInput().substring(0, builder.getStart()).trim().split(" ");
		SeasonConfig config = Mix.configOf(Seasons.getSeasonFromStringName(typed[typed.length - 1]));
		if (config != null) {
			ownKeys(config).stream().filter(key -> key.startsWith(builder.getRemainingLowerCase())).forEach(builder::suggest);
		}
		return builder.buildFuture();
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		List<Seasons> extras = Mix.extras();
		say(context, "Main season: " + LifeSeries.currentSeason.getSeason().getName());
		say(context, "Mixed in: " + (extras.isEmpty() ? "nothing yet. Try /lsmix enable <season>"
				: extras.stream().map(Seasons::getName).collect(Collectors.joining(", "))));
		return extras.size();
	}

	private static int change(CommandContext<CommandSourceStack> context, boolean enable) {
		if (LifeSeries.modDisabled()) return fail(context, "Life Series is disabled. Run /lifeseries enable first.");
		if (Mix.isMain(Seasons.UNASSIGNED)) return fail(context, "Pick a main season first with /lifeseries setSeries <season>.");
		if (!LifeSeries.currentSession.statusNotStarted() && !LifeSeries.currentSession.statusFinished()) {
			return fail(context, "End the session first. Seasons set things up when a session starts, so they can't be swapped halfway.");
		}

		String id = StringArgumentType.getString(context, "season");
		Set<Seasons> wanted = EnumSet.noneOf(Seasons.class);
		wanted.addAll(Mix.extras());
		if (id.equals("all")) {
			if (enable) {
				// Limited Life changes the main season and resets lives. That should only happen when it is asked for by name.
				Seasons.getSeasons().stream().filter(s -> !s.isSpecial() && s != Seasons.LIMITED_LIFE).forEach(wanted::add);
			}
			else {
				wanted.clear();
			}
		}
		else {
			Seasons season = Seasons.getSeasonFromStringName(id);
			if (season == Seasons.UNASSIGNED) return fail(context, "There is no season called '" + id + "'.");
			if (Mix.isMain(season)) {
				return fail(context, season.getName() + " is the main season" + (enable ? " already." : ". Change it with /lifeseries setSeries <season>."));
			}
			if (enable ? !wanted.add(season) : !wanted.remove(season)) {
				return fail(context, season.getName() + (enable ? " is already mixed in." : " isn't mixed in."));
			}
		}

		if (Mix.setExtras(wanted)) {
			say(context, "Limited Life counts lives as time, so it is now the main season and everyone's lives were reset.");
		}
		list(context);
		return 1;
	}

	private static int configGet(CommandContext<CommandSourceStack> context) {
		ConfigurableValue<?> value = valueArgument(context);
		if (value == null) return fail(context, "That season has no setting with that name.");
		say(context, value.getKey() + " = " + value.getAsString());
		if (!value.getDescription().isEmpty()) say(context, value.getDescription());
		return 1;
	}

	private static int configSet(CommandContext<CommandSourceStack> context) {
		ConfigurableValue<?> value = valueArgument(context);
		if (value == null) return fail(context, "That season has no setting with that name.");
		String text = StringArgumentType.getString(context, "value");
		try {
			value.setFromString(text.equals("\"\"") ? "" : text);
		} catch (Exception e) {
			return fail(context, "'" + text + "' isn't a valid value for " + value.getKey() + ".");
		}
		SeasonChanger.reloadConfig();
		say(context, value.getKey() + " = " + value.getAsString());
		return 1;
	}

	private static int visuals(CommandContext<CommandSourceStack> context) {
		String id = StringArgumentType.getString(context, "season");
		Seasons season = id.equals("auto") ? null : Seasons.getSeasonFromStringName(id);
		if (season != null && !Mix.isActive(season)) return fail(context, "That season isn't active.");
		MixConfig.get().setClientSeason(season);
		LifeSeriesNetworkHandlerServer.sendUpdatePackets();
		say(context, "Players with the Life Series mod now see the visuals of " + Mix.clientSeason().getName() + ".");
		return 1;
	}

	private static int playersWithoutMod(CommandContext<CommandSourceStack> context, boolean allow) {
		MixConfig.get().setAllowPlayersWithoutMod(allow);
		say(context, allow
				? "Players without the Life Series mod can join, even when Wild Life or Nice Life is the main season."
				: "Players without the Life Series mod are kicked when Wild Life or Nice Life is the main season, as Life Series normally does.");
		return 1;
	}

	private static SeasonConfig configArgument(CommandContext<CommandSourceStack> context) {
		return Mix.configOf(Seasons.getSeasonFromStringName(StringArgumentType.getString(context, "season")));
	}

	private static ConfigurableValue<?> valueArgument(CommandContext<CommandSourceStack> context) {
		SeasonConfig config = configArgument(context);
		String key = StringArgumentType.getString(context, "key");
		return config == null || sharedKeys().contains(key) ? null : config.getValue(key);
	}

	private static List<String> ownKeys(SeasonConfig config) {
		return config.getConfigurableValues().stream().map(ConfigurableValue::getKey).filter(key -> !sharedKeys().contains(key)).sorted().toList();
	}

	/** Every season file also has the shared settings, but Life Series only reads those from the main season's file. */
	private static Set<String> sharedKeys() {
		if (sharedKeys == null) {
			sharedKeys = new HashSet<>();
			for (Field field : DefaultConfigValues.class.getDeclaredFields()) {
				if (field.getType() != ConfigurableValue.class) continue;
				try {
					sharedKeys.add(((ConfigurableValue<?>) field.get(LifeSeries.seasonConfig)).getKey());
				} catch (IllegalAccessException e) {
					throw new IllegalStateException(e);
				}
			}
		}
		return sharedKeys;
	}

	private static void say(CommandContext<CommandSourceStack> context, String text) {
		context.getSource().sendSuccess(() -> Component.literal(text), false);
	}

	private static int fail(CommandContext<CommandSourceStack> context, String text) {
		context.getSource().sendFailure(Component.literal(text));
		return 0;
	}
}
