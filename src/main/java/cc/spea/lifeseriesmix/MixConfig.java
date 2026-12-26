package cc.spea.lifeseriesmix;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.mat0u5.lifeseries.seasons.season.Seasons;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** config/life-series-mix.json */
public final class MixConfig {
	/** A shared setting changed for an extra season, and what it was before. */
	public record Borrowed(String was, String set) {}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("life-series-mix.json");
	private static MixConfig instance;

	private List<String> extraSeasons = new ArrayList<>();
	private String clientSeason = "auto";
	private boolean allowPlayersWithoutMod = false;
	private Map<String, Map<String, Borrowed>> borrowedSettings = new HashMap<>();

	public static MixConfig get() {
		if (instance == null) instance = load();
		return instance;
	}

	private static MixConfig load() {
		if (!Files.exists(PATH)) return new MixConfig();
		try {
			MixConfig config = GSON.fromJson(Files.readString(PATH), MixConfig.class);
			if (config == null) return new MixConfig();
			if (config.extraSeasons == null) config.extraSeasons = new ArrayList<>();
			if (config.borrowedSettings == null) config.borrowedSettings = new HashMap<>();
			return config;
		} catch (Exception e) {
			LifeSeriesMix.LOGGER.error("Could not read {}. No extra seasons are active.", PATH, e);
			return new MixConfig();
		}
	}

	public void save() {
		try {
			Files.createDirectories(PATH.getParent());
			Files.writeString(PATH, GSON.toJson(this));
		} catch (IOException e) {
			LifeSeriesMix.LOGGER.error("Could not save {}", PATH, e);
		}
	}

	public Set<Seasons> extras() {
		Set<Seasons> result = EnumSet.noneOf(Seasons.class);
		for (String id : extraSeasons) {
			Seasons season = Seasons.getSeasonFromStringName(id);
			if (season != Seasons.UNASSIGNED) result.add(season);
		}
		return result;
	}

	public void setExtras(Collection<Seasons> extras) {
		extraSeasons = new ArrayList<>(extras.stream().map(Seasons::getId).toList());
		save();
	}

	/** Null means automatic. */
	public Seasons clientSeason() {
		Seasons season = Seasons.getSeasonFromStringName(clientSeason == null ? "" : clientSeason);
		return season == Seasons.UNASSIGNED ? null : season;
	}

	public void setClientSeason(Seasons season) {
		clientSeason = season == null ? "auto" : season.getId();
		save();
	}

	public boolean allowPlayersWithoutMod() {
		return allowPlayersWithoutMod;
	}

	public void setAllowPlayersWithoutMod(boolean allow) {
		allowPlayersWithoutMod = allow;
		save();
	}

	public Map<String, Borrowed> borrowed(Seasons main) {
		return borrowedSettings.computeIfAbsent(main.getId(), id -> new HashMap<>());
	}
}
