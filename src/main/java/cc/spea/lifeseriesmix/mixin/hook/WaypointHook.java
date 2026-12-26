package cc.spea.lifeseriesmix.mixin.hook;

import net.minecraft.world.waypoints.WaypointTransmitter;
import org.spongepowered.asm.mixin.Mixin;

/** Same as MinecraftHook, but an interface can only be targeted by an interface. */
@Mixin(WaypointTransmitter.class)
public interface WaypointHook {
}
