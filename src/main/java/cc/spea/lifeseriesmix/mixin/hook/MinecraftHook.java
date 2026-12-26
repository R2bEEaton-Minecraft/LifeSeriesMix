package cc.spea.lifeseriesmix.mixin.hook;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EntityBasedExplosionDamageCalculator;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import org.spongepowered.asm.mixin.Mixin;

/** The Minecraft classes whose Life Series mixins check the season type. */
@Mixin({
		ChunkStatusTasks.class,
		Entity.class,
		EntityBasedExplosionDamageCalculator.class,
		ExplosionDamageCalculator.class,
		FoodData.class,
		ItemStack.class,
		MobCategory.class,
		NaturalSpawner.class,
		Player.class,
		ServerGamePacketListenerImpl.class,
		ServerLevel.class,
		ServerPlayer.class,
		SimpleExplosionDamageCalculator.class
})
public abstract class MinecraftHook {
}
