package cc.spea.lifeseriesmix.mixin.hook;

import org.spongepowered.asm.mixin.Mixin;

/** Empty on purpose. It only marks which classes MixPlugin rewrites. */
@Mixin(targets = {
		"net.mat0u5.lifeseries.command.ClaimKillCommand",
		"net.mat0u5.lifeseries.command.GivelifeCommand",
		"net.mat0u5.lifeseries.command.LivesCommand",
		"net.mat0u5.lifeseries.config.DefaultConfigValues",
		"net.mat0u5.lifeseries.config.SeasonConfig",
		"net.mat0u5.lifeseries.config.modifiable.ModifiableSound",
		"net.mat0u5.lifeseries.config.modifiable.ModifiableText",
		"net.mat0u5.lifeseries.events.Events",
		"net.mat0u5.lifeseries.network.LifeSeriesNetworkHandlerServer",
		"net.mat0u5.lifeseries.seasons.season.Season",
		"net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLifeBoogeymanManager",
		"net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLifeCommands",
		"net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLifeLivesManager",
		"net.mat0u5.lifeseries.seasons.season.doublelife.DoubleLifeSecretSociety",
		"net.mat0u5.lifeseries.seasons.season.limitedlife.LimitedLife",
		"net.mat0u5.lifeseries.seasons.season.nicelife.NiceLife",
		"net.mat0u5.lifeseries.seasons.season.nicelife.NiceLifeCommands",
		"net.mat0u5.lifeseries.seasons.season.secretlife.SecretKeeper",
		"net.mat0u5.lifeseries.seasons.season.secretlife.SecretLife",
		"net.mat0u5.lifeseries.seasons.season.secretlife.SecretLifeCommands",
		"net.mat0u5.lifeseries.seasons.season.wildlife.WildLife",
		"net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.WildcardManager",
		"net.mat0u5.lifeseries.seasons.session.Session",
		"net.mat0u5.lifeseries.seasons.session.SessionTranscript",
		"net.mat0u5.lifeseries.seasons.subin.SubInManager",
		"net.mat0u5.lifeseries.seasons.util.LivesManager",
		"net.mat0u5.lifeseries.seasons.util.SeasonChanger",
		"net.mat0u5.lifeseries.seasons.util.WatcherManager",
		"net.mat0u5.lifeseries.utils.player.PlayerUtils",
		"net.mat0u5.lifeseries.utils.player.ProfileManager"
})
public abstract class LifeSeriesHook {
}
