package cc.spea.lifeseriesmix.mixin;

import cc.spea.lifeseriesmix.vanilla.VanillaView;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class EntityMixin {
	/** Names in chat carry the mob's type ("X was slain by Snail"), which players without the mod can't read either. */
	@ModifyReturnValue(method = "createHoverEvent", at = @At("RETURN"))
	private HoverEvent lsmix$vanillaType(HoverEvent event) {
		if (!(event instanceof HoverEvent.ShowEntity(HoverEvent.EntityTooltipInfo info))) return event;
		EntityType<?> shown = VanillaView.substitute(info.type);
		return shown == info.type ? event : new HoverEvent.ShowEntity(new HoverEvent.EntityTooltipInfo(shown, info.uuid, info.name));
	}
}
