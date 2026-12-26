package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import net.mat0u5.lifeseries.entity.triviabot.TriviaBot;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.season.nicelife.NiceLifeTriviaManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.trivia.TriviaWildcard;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

@Mixin(value = NiceLifeTriviaManager.class, remap = false)
public abstract class NiceLifeTriviaManagerMixin {
	@Shadow public static Map<UUID, TriviaBot> bots;

	/** Answers always come here when Nice Life is on, even for Wild Life's bots. */
	@Inject(method = "handleAnswer", at = @At("HEAD"), cancellable = true)
	private static void lsmix$passOnWildLifeAnswers(ServerPlayer player, int answer, CallbackInfo ci) {
		if (bots.containsKey(player.getUUID()) || !Mix.isActive(Seasons.WILD_LIFE)) return;
		TriviaWildcard.handleAnswer(player, answer);
		ci.cancel();
	}
}
