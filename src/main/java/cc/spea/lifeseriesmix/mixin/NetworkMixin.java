package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import cc.spea.lifeseriesmix.vanilla.VanillaControls;
import cc.spea.lifeseriesmix.vanilla.VanillaDialogs;
import net.mat0u5.lifeseries.network.LifeSeriesNetworkHandlerServer;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.utils.enums.TriviaGuiType;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = LifeSeriesNetworkHandlerServer.class, remap = false)
public abstract class NetworkMixin {
	@Redirect(method = "sendSmallUpdatePacket", at = @At(value = "INVOKE", target = "Lnet/mat0u5/lifeseries/seasons/season/Seasons;getId()Ljava/lang/String;"))
	private static String lsmix$clientSeason(Seasons main) {
		return Mix.clientSeason().getId();
	}

	@Inject(method = "sendTriviaPacket", at = @At("HEAD"), cancellable = true)
	private static void lsmix$triviaDialog(ServerPlayer player, String question, int difficulty, long timestamp, int timeToComplete, List<String> answers, TriviaGuiType guiType, CallbackInfo ci) {
		if (!VanillaControls.lacksMod(player)) return;
		VanillaDialogs.trivia(player, question, timeToComplete, answers);
		ci.cancel();
	}

	@Inject(method = "sendVoteScreenPacket", at = @At("HEAD"), cancellable = true)
	private static void lsmix$voteDialog(ServerPlayer player, String screenName, boolean requiresSleep, boolean closesWithEsc, boolean showTimer, List<String> players, CallbackInfo ci) {
		if (!VanillaControls.lacksMod(player)) return;
		VanillaDialogs.vote(player, screenName, closesWithEsc, players);
		ci.cancel();
	}
}
