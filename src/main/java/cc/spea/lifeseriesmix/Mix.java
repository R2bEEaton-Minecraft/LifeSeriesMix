package cc.spea.lifeseriesmix;

import cc.spea.lifeseriesmix.manager.SoulboundTimeBoogeymanManager;
import cc.spea.lifeseriesmix.manager.SoulboundTimeLivesManager;
import cc.spea.lifeseriesmix.manager.SoulboundTimeSecretSociety;
import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.config.SeasonConfig;
import net.mat0u5.lifeseries.network.LifeSeriesNetworkHandlerServer;
import net.mat0u5.lifeseries.seasons.season.Season;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLife;
import net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLifeConfig;
import net.mat0u5.lifeseries.seasons.season.limitedlife.LimitedLifeConfig;
import net.mat0u5.lifeseries.seasons.season.nicelife.NiceLifeConfig;
import net.mat0u5.lifeseries.seasons.season.secretlife.SecretLife;
import net.mat0u5.lifeseries.seasons.season.secretlife.SecretLifeConfig;
import net.mat0u5.lifeseries.seasons.season.wildlife.WildLifeConfig;
import net.mat0u5.lifeseries.seasons.util.SeasonChanger;
import net.mat0u5.matlib.config.entry.ConfigurableValue;
import net.mat0u5.matlib.utils.other.OtherUtils;
import net.mat0u5.matlib.utils.player.PlayerUtils;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The live seasons. The main season is the one Life Series itself runs (/lifeseries setSeries); the others are extras.
 * The methods in the first half are called from code that SeasonTransformer writes into Life Series.
 */
public final class Mix {
	/**
	 * Outermost first. Secret Life can refuse to start a session, so nothing may start before it has agreed.
	 * Limited Life replaces the base handling of deaths without calling super, so nothing may come after it.
	 */
	private static final List<Seasons> ORDER = List.of(
			Seasons.SECRET_LIFE, Seasons.NICE_LIFE, Seasons.WILD_LIFE, Seasons.DOUBLE_LIFE, Seasons.SIMPLE_LIFE,
			Seasons.PAST_LIFE, Seasons.LAST_LIFE, Seasons.THIRD_LIFE, Seasons.REAL_LIFE, Seasons.LIMITED_LIFE);

	/** Settings a season needs in the shared config to feel like itself. Put back when the season is removed. */
	private static final Map<Seasons, Map<String, String>> SHARED_SETTINGS = Map.of(
			Seasons.LAST_LIFE, Map.of("boogeyman", "true", "lives_randomize", "true", "givelife_command_enabled", "true"),
			Seasons.PAST_LIFE, Map.of("boogeyman", "true", "secret_society", "true"),
			Seasons.SECRET_LIFE, Map.of("max_player_health", "60"),
			Seasons.NICE_LIFE, Map.of("only_advance_time_in_session", "true"));

	private static final String SECRET_HEALTH_TAG = "lsmix_secret_health";

	private static List<Season> chain = List.of();
	private static Seasons hidden;
	private static boolean societyHeld;
	private static boolean boogeymanHeld;

	private Mix() {}

	// Called from rewritten Life Series code

	public static Season first(Season season) {
		return chain.contains(season) ? chain.getFirst() : season;
	}

	public static Season next(Season season) {
		int index = chain.indexOf(season);
		return index >= 0 && index + 1 < chain.size() ? chain.get(index + 1) : null;
	}

	public static Season main(Season season) {
		return chain.contains(season) ? LifeSeries.currentSeason : season;
	}

	public static Object as(Object value, Class<?> type) {
		if (!(value instanceof Season season) || type.isInstance(value) || !chain.contains(season)) return value;
		for (Season live : chain) {
			if (type.isInstance(live)) return live;
		}
		return value;
	}

	/** Stands in for {@code actual == wanted} where Life Series compares season ids. */
	public static boolean matches(Object actual, Object wanted) {
		return actual == wanted || wanted instanceof Seasons season && isActive(season);
	}

	public static boolean isMain(Seasons season) {
		return LifeSeries.currentSeason.getSeason() == season;
	}

	public static void reloadStart(Season season) {
		if (!chain.contains(season)) {
			season.reloadStart();
			return;
		}
		for (Season live : chain) {
			live.reloadStart();
			if (live != LifeSeries.currentSeason) {
				SeasonConfig config = configOf(live.getSeason());
				if (config != null) config.reload();
			}
		}
	}

	// State

	public static boolean isActive(Seasons season) {
		return season != hidden && get(season) != null;
	}

	public static boolean isExtra(Seasons season) {
		return isActive(season) && !isMain(season);
	}

	public static Season get(Seasons season) {
		for (Season live : chain) {
			if (live.getSeason() == season) return live;
		}
		return null;
	}

	public static List<Seasons> extras() {
		List<Seasons> result = new ArrayList<>();
		for (Season live : chain) {
			if (live != LifeSeries.currentSeason) result.add(live.getSeason());
		}
		return result;
	}

	/** Runs something as if one season were off, for the few spots that ask "Nice Life, or else Wild Life?". */
	public static void without(Seasons season, Runnable action) {
		Seasons before = hidden;
		hidden = season;
		try {
			action.run();
		} finally {
			hidden = before;
		}
	}

	/** While true, queueing a session's actions leaves these out. See PastLifeMixin. */
	public static void holdTwists(boolean society, boolean boogeyman) {
		societyHeld = society;
		boogeymanHeld = boogeyman;
	}

	public static boolean isSocietyHeld() {
		return societyHeld;
	}

	public static boolean isBoogeymanHeld() {
		return boogeymanHeld;
	}

	/** A season's own settings. Null for the seasons that only use the shared ones. */
	public static SeasonConfig configOf(Seasons season) {
		return switch (season) {
			case DOUBLE_LIFE -> DoubleLifeConfig.get();
			case LIMITED_LIFE -> LimitedLifeConfig.get();
			case SECRET_LIFE -> SecretLifeConfig.get();
			case WILD_LIFE -> WildLifeConfig.get();
			case NICE_LIFE -> NiceLifeConfig.get();
			default -> null;
		};
	}

	/** Which season modded clients should draw. They can only show one at a time. */
	public static Seasons clientSeason() {
		Seasons main = LifeSeries.currentSeason.getSeason();
		Seasons chosen = MixConfig.get().clientSeason();
		if (chosen != null && isActive(chosen)) return chosen;
		if (main == Seasons.WILD_LIFE || main == Seasons.NICE_LIFE) return main;
		if (isActive(Seasons.WILD_LIFE)) return Seasons.WILD_LIFE;
		if (isActive(Seasons.NICE_LIFE)) return Seasons.NICE_LIFE;
		return main;
	}

	// Changing the mix

	/** Life Series just created its main season, at startup or through /lifeseries setSeries. */
	public static void onMainSeasonCreated() {
		rebuild(Map.of());
	}

	private static void rebuild(Map<Seasons, Season> keep) {
		Season main = LifeSeries.currentSeason;
		Set<Seasons> wanted = EnumSet.noneOf(Seasons.class);
		if (main.getSeason() != Seasons.UNASSIGNED) {
			wanted.addAll(MixConfig.get().extras());
			// Lives are seconds in Limited Life, so it only works as the main season. See setExtras.
			wanted.remove(Seasons.LIMITED_LIFE);
		}

		List<Season> seasons = new ArrayList<>();
		for (Seasons id : ORDER) {
			if (id == main.getSeason()) {
				seasons.add(main);
			}
			else if (wanted.contains(id)) {
				Season kept = keep.get(id);
				seasons.add(kept != null ? kept : id.getSeasonInstance());
			}
		}
		if (!seasons.contains(main)) seasons.add(main);
		chain = List.copyOf(seasons);

		shareManagers(main);
		shareSettings(main.getSeason());
	}

	/** Every live season works on the same lives, Boogeymen and Secret Society. */
	private static void shareManagers(Season main) {
		Season soulmates = get(Seasons.DOUBLE_LIFE);
		if (soulmates == null || soulmates == main) {
			main.livesManager = main.createLivesManager();
			main.boogeymanManager = main.createBoogeymanManager();
			main.secretSociety = main.createSecretSociety();
		}
		else if (main.getSeason() == Seasons.LIMITED_LIFE) {
			main.livesManager = new SoulboundTimeLivesManager();
			main.boogeymanManager = new SoulboundTimeBoogeymanManager();
			main.secretSociety = new SoulboundTimeSecretSociety();
		}
		else {
			main.livesManager = soulmates.createLivesManager();
			main.boogeymanManager = soulmates.createBoogeymanManager();
			main.secretSociety = soulmates.createSecretSociety();
		}
		for (Season live : chain) {
			live.livesManager = main.livesManager;
			live.boogeymanManager = main.boogeymanManager;
			live.secretSociety = main.secretSociety;
		}
		LifeSeries.livesManager = main.livesManager;
	}

	private static void shareSettings(Seasons main) {
		Map<String, String> wanted = new HashMap<>();
		for (Seasons extra : extras()) {
			wanted.putAll(SHARED_SETTINGS.getOrDefault(extra, Map.of()));
		}
		Map<String, MixConfig.Borrowed> borrowed = MixConfig.get().borrowed(main);

		wanted.forEach((key, value) -> {
			ConfigurableValue<?> setting = LifeSeries.seasonConfig.getValue(key);
			if (setting == null || borrowed.containsKey(key) || setting.getAsString().equals(value)) return;
			borrowed.put(key, new MixConfig.Borrowed(setting.getAsString(), value));
			write(setting, key, value);
		});
		borrowed.entrySet().removeIf(entry -> {
			if (wanted.containsKey(entry.getKey())) return false;
			ConfigurableValue<?> setting = LifeSeries.seasonConfig.getValue(entry.getKey());
			// Leave it alone if an admin has changed it since.
			if (setting != null && setting.getAsString().equals(entry.getValue().set())) {
				write(setting, entry.getKey(), entry.getValue().was());
			}
			return true;
		});
		MixConfig.get().save();
	}

	private static void write(ConfigurableValue<?> setting, String key, String value) {
		LifeSeries.seasonConfig.setProperty(key, value);
		setting.reload();
	}

	/** Must not be called while a session is running. Returns true if the main season had to change. */
	public static boolean setExtras(Set<Seasons> wanted) {
		MixConfig config = MixConfig.get();
		Set<Seasons> extras = EnumSet.noneOf(Seasons.class);
		extras.addAll(wanted);

		if (extras.remove(Seasons.LIMITED_LIFE) && !isMain(Seasons.LIMITED_LIFE)) {
			extras.add(LifeSeries.currentSeason.getSeason());
			config.setExtras(extras);
			SeasonChanger.changeSeasonTo(Seasons.LIMITED_LIFE);
			return true;
		}

		extras.remove(LifeSeries.currentSeason.getSeason());
		config.setExtras(extras);

		Season main = LifeSeries.currentSeason;
		main.boogeymanManager.resetBoogeymen();
		main.secretSociety.forceEndSociety();

		Map<Seasons, Season> before = new HashMap<>();
		for (Season live : chain) before.put(live.getSeason(), live);
		rebuild(before);
		for (Season old : before.values()) {
			if (!chain.contains(old)) old.switchOutOfSeason(main.getSeason());
		}

		first(main).initialize();
		if (get(Seasons.DOUBLE_LIFE) instanceof DoubleLife doubleLife) doubleLife.loadSoulmates();
		// Not OtherUtils.reloadServer(): that skips the reload when there were a few in the last seconds.
		OtherUtils.executeCommand("reload");
		LifeSeriesNetworkHandlerServer.sendUpdatePackets();
		for (ServerPlayer player : PlayerUtils.getAllPlayers()) {
			first(main).onPlayerJoin(player);
			first(main).onPlayerFinishJoining(player, false);
		}
		refreshSecretHealth();
		return false;
	}

	public static void refreshSecretHealth() {
		PlayerUtils.getAllPlayers().forEach(Mix::refreshSecretHealth);
	}

	/**
	 * Secret Life only hands out its hearts together with a player's first lives. Players who already had lives when it was
	 * added need them too, once, including the ones who were offline at the time.
	 */
	public static void refreshSecretHealth(ServerPlayer player) {
		if (get(Seasons.SECRET_LIFE) instanceof SecretLife secretLife) {
			if (player.addTag(SECRET_HEALTH_TAG) && !isMain(Seasons.SECRET_LIFE)) {
				secretLife.setPlayerHealth(player, SecretLife.MAX_HEALTH.get(), true);
			}
		}
		else {
			player.removeTag(SECRET_HEALTH_TAG);
		}
	}
}
