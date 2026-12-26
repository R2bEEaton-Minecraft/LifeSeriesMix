package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.vanilla.VanillaControls;
import cc.spea.lifeseriesmix.vanilla.VanillaView;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.netty.channel.ChannelFutureListener;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.ints.IntSets;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class PacketMixin {
	@Unique
	private final IntSet lsmix$disguised = IntSets.synchronize(new IntOpenHashSet());

	@WrapMethod(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V")
	private void lsmix$rewriteForVanilla(Packet<?> packet, ChannelFutureListener listener, Operation<Void> original) {
		if ((Object) this instanceof ServerGamePacketListenerImpl game) {
			packet = VanillaView.rewrite(packet, !VanillaControls.lacksMod(game.player), lsmix$disguised);
			if (packet == null) return;
		}
		original.call(packet, listener);
	}
}
