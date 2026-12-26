package cc.spea.lifeseriesmix.hook;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs against the real Life Series jar, so moving to another version shows here what it changed. */
class SeasonTransformerTest {
	/** Broadcast to every season instead of chained. See Mix.reloadStart. */
	private static final Set<String> NOT_CHAINED = Set.of("reloadStart()V");

	private static ClassNode read(String name) throws IOException {
		try (InputStream in = SeasonTransformerTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
			ClassNode node = new ClassNode();
			new ClassReader(in).accept(node, 0);
			return node;
		}
	}

	private static Set<String> overridable(ClassNode node) {
		return node.methods.stream()
				.filter(method -> (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC)) == 0)
				.filter(method -> !method.name.startsWith("<"))
				.map(method -> method.name + method.desc)
				.collect(Collectors.toCollection(TreeSet::new));
	}

	@Test
	void everyHookExistsInSeason() throws IOException {
		Set<String> season = overridable(read(SeasonTransformer.SEASON));
		SeasonTransformer.HOOKS.forEach((name, desc) -> assertTrue(season.contains(name + desc), name + desc + " is gone from Season"));
	}

	@Test
	void everyOverrideThatCallsSuperOrReturnsNothingIsHooked() throws IOException {
		ClassNode season = read(SeasonTransformer.SEASON);
		Set<String> concrete = overridable(season);
		Set<String> missing = new TreeSet<>();
		for (String type : SeasonTransformer.SEASON_TYPES) {
			for (String method : overridable(read(type))) {
				int split = method.indexOf('(');
				boolean hooked = method.substring(split).equals(SeasonTransformer.HOOKS.get(method.substring(0, split)));
				boolean event = method.endsWith(")V") || method.endsWith(")Z");
				if (concrete.contains(method) && event && !hooked && !NOT_CHAINED.contains(method)) missing.add(type + "." + method);
			}
		}
		assertEquals(Set.of(), missing);
	}

	@Test
	void rewrittenSeasonIsValidBytecode() throws Exception {
		ClassNode season = read(SeasonTransformer.SEASON);
		assertTrue(SeasonTransformer.transform(season) > 0);
		for (MethodNode method : season.methods) {
			if (method.name.startsWith(SeasonTransformer.TOP) || SeasonTransformer.HOOKS.containsKey(method.name)) {
				method.maxStack = 10;
				method.maxLocals = 12;
				new Analyzer<>(new BasicVerifier()).analyze(season.name, method);
			}
		}
		long originals = season.methods.stream().filter(method -> method.name.startsWith(SeasonTransformer.REAL)).count();
		assertEquals(SeasonTransformer.HOOKS.size(), originals);
	}
}
