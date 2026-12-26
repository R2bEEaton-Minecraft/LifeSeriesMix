package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.mat0u5.lifeseries.entity.triviabot.TriviaBot;
import net.mat0u5.lifeseries.entity.triviabot.server.TriviaBotServerData;
import net.mat0u5.lifeseries.entity.triviabot.server.trivia.NiceLifeTriviaHandler;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = TriviaBotServerData.class, remap = false)
public abstract class TriviaBotServerDataMixin {
	@Shadow private TriviaBot bot;

	/** Each bot asks which season is on to decide whether it still belongs. Only show it its own. */
	@WrapMethod(method = "tick")
	private void lsmix$tickForOwnSeason(Operation<Void> original) {
		Seasons other = bot.triviaHandler instanceof NiceLifeTriviaHandler ? Seasons.WILD_LIFE : Seasons.NICE_LIFE;
		Mix.without(other, original::call);
	}
}
