package cc.spea.lifeseriesmix.hook;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Runs {@link SeasonTransformer} on each hooked class, after Life Series' own mixins have been merged into it. */
public class MixPlugin implements IMixinConfigPlugin {
	private static final Logger LOGGER = LoggerFactory.getLogger("life-series-mix");

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
		if (!mixinClassName.contains(".hook.")) return;
		int changes = SeasonTransformer.transform(targetClass);
		LOGGER.debug("Linked {} season checks in {}", changes, targetClassName);
		if (changes == 0) {
			LOGGER.warn("Expected season checks in {} but found none. This Life Series version may not be supported.", targetClassName);
		}
	}

	@Override public void onLoad(String mixinPackage) {}
	@Override public String getRefMapperConfig() { return null; }
	@Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return true; }
	@Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
	@Override public List<String> getMixins() { return null; }
	@Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
