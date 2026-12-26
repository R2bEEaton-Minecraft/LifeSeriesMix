package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.Mix;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.trivia.TriviaWildcard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = TriviaWildcard.class, remap = false)
public abstract class TriviaWildcardMixin {
	/** A new bot becomes Santa whenever Nice Life is on. This one is Wild Life's. */
	@WrapMethod(method = "spawnBotFor(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;)V")
	private static void lsmix$spawnWildLifeBot(ServerPlayer player, BlockPos pos, Operation<Void> original) {
		Mix.without(Seasons.NICE_LIFE, () -> original.call(player, pos));
	}
}
