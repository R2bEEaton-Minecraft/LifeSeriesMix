package cc.spea.lifeseriesmix.hook;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Rewrites how Life Series talks to its one "current season" so that several seasons can be live at once.
 *
 * <p>Life Series keeps a single Season object, and every season overrides hooks on it and usually calls super. This links
 * the live seasons into a chain instead. For each hook foo:
 * <ul>
 *   <li>{@code season.foo(..)} anywhere in Life Series becomes "call foo on the first season in the chain".</li>
 *   <li>Season.foo itself, which is where every {@code super.foo(..)} ends up, becomes "call foo on the next season".</li>
 *   <li>The end of the chain runs the original Season.foo body, once, on the main season.</li>
 * </ul>
 * Each season's own code therefore runs exactly as written, and return values combine the way the overrides intend.
 *
 * <p>{@code currentSeason instanceof WildLife} and casts are answered with the live season of that type.
 * This class only knows names. It must never load a game class, because it runs while those classes are being loaded.
 */
public final class SeasonTransformer {
	static final String PKG = "net/mat0u5/lifeseries/";
	static final String SEASON = PKG + "seasons/season/Season";
	static final String SEASONS = PKG + "seasons/season/Seasons";
	static final String MIX = "cc/spea/lifeseriesmix/Mix";
	public static final String REAL = "lsmix$real$";
	public static final String TOP = "lsmix$top$";

	static final Set<String> SEASON_TYPES = Set.of(
			PKG + "seasons/season/thirdlife/ThirdLife",
			PKG + "seasons/season/lastlife/LastLife",
			PKG + "seasons/season/doublelife/DoubleLife",
			PKG + "seasons/season/limitedlife/LimitedLife",
			PKG + "seasons/season/secretlife/SecretLife",
			PKG + "seasons/season/wildlife/WildLife",
			PKG + "seasons/season/pastlife/PastLife",
			PKG + "seasons/season/nicelife/NiceLife",
			PKG + "seasons/season/aprilfools/reallife/RealLife",
			PKG + "seasons/season/aprilfools/simplelife/SimpleLife");

	private static final String PLAYER = "Lnet/minecraft/server/level/ServerPlayer;";
	private static final String SOURCE = "Lnet/minecraft/world/damagesource/DamageSource;";
	private static final String LEVEL = "Lnet/minecraft/world/level/Level;";
	private static final String ENTITY = "Lnet/minecraft/world/entity/Entity;";
	private static final String SERVER = "Lnet/minecraft/server/MinecraftServer;";
	private static final String RESULT = "Lnet/mat0u5/matlib/events/EventResult;";

	/** Every hook that at least one season overrides, as name to descriptor. */
	public static final Map<String, String> HOOKS = Map.ofEntries(
			Map.entry("initialize", "()V"),
			Map.entry("reload", "()V"),
			Map.entry("switchOutOfSeason", "(L" + SEASONS + ";)V"),
			Map.entry("addSessionActions", "()V"),
			Map.entry("sessionStart", "()Z"),
			Map.entry("sessionEnd", "()V"),
			Map.entry("sessionChangeStatus", "(L" + PKG + "seasons/session/SessionStatus;)V"),
			Map.entry("tick", "(" + SERVER + ")V"),
			Map.entry("tickSessionOn", "(" + SERVER + ")V"),
			Map.entry("checkAdvanceTime", "()V"),
			Map.entry("getDefaultLives", "()Ljava/lang/Integer;"),
			Map.entry("assignDefaultLives", "(" + PLAYER + ")V"),
			Map.entry("getPlayersForDistribution", "()Ljava/util/List;"),
			Map.entry("getTeamForPlayer", "(" + PLAYER + ")Ljava/lang/String;"),
			Map.entry("shouldBeInSpectator", "(" + PLAYER + ")Z"),
			Map.entry("modifyKeepInventory", "(" + PLAYER + "Z)Z"),
			Map.entry("isAllowedToAttack", "(" + PLAYER + PLAYER + "Z)Z"),
			Map.entry("onPlayerJoin", "(" + PLAYER + ")V"),
			Map.entry("onPlayerFinishJoining", "(" + PLAYER + "Z)V"),
			Map.entry("onPlayerDisconnect", "(" + PLAYER + ")V"),
			Map.entry("onPlayerRespawn", "(" + PLAYER + ")V"),
			Map.entry("onPlayerDeath", "(" + PLAYER + SOURCE + ")V"),
			Map.entry("onPlayerKilledByPlayer", "(" + PLAYER + PLAYER + ")V"),
			Map.entry("onClaimKill", "(" + PLAYER + PLAYER + ")V"),
			Map.entry("tryKillLifeGain", "(" + PLAYER + PLAYER + ")V"),
			Map.entry("tryClaimKillLifeGain", "(" + PLAYER + PLAYER + ")V"),
			Map.entry("onPlayerDamage", "(" + PLAYER + SOURCE + "F)V"),
			Map.entry("onPrePlayerDamage", "(" + PLAYER + SOURCE + "F)" + RESULT),
			Map.entry("onPlayerHeal", "(" + PLAYER + "F)V"),
			Map.entry("onRightClickEntity", "(" + PLAYER + LEVEL + "Lnet/minecraft/world/InteractionHand;" + ENTITY
					+ "Lnet/minecraft/world/phys/EntityHitResult;)V"),
			Map.entry("onAttackEntity", "(" + PLAYER + LEVEL + ENTITY + ")V"),
			Map.entry("onUpdatedInventory", "(" + PLAYER + "Lnet/minecraft/world/entity/player/Inventory;)V"),
			Map.entry("usernameChanged", "(" + PLAYER + ")V"),
			Map.entry("modifyEntityDrops", "(Lnet/minecraft/world/entity/LivingEntity;" + SOURCE + ")" + RESULT));

	private SeasonTransformer() {}

	/** @return how many places were rewritten. */
	public static int transform(ClassNode node) {
		int changes = 0;
		for (MethodNode method : node.methods) {
			if (method.instructions == null) continue;
			for (AbstractInsnNode insn : method.instructions.toArray()) {
				changes += rewrite(node, method, insn);
			}
		}
		if (node.name.equals(SEASON)) {
			linkChain(node);
		}
		return changes;
	}

	private static int rewrite(ClassNode node, MethodNode method, AbstractInsnNode insn) {
		if (insn instanceof TypeInsnNode type
				&& (insn.getOpcode() == Opcodes.INSTANCEOF || insn.getOpcode() == Opcodes.CHECKCAST)
				&& SEASON_TYPES.contains(type.desc)) {
			InsnList list = new InsnList();
			list.add(new LdcInsnNode(Type.getObjectType(type.desc)));
			list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MIX, "as", "(Ljava/lang/Object;Ljava/lang/Class;)Ljava/lang/Object;", false));
			method.instructions.insertBefore(insn, list);
			return 1;
		}
		if (insn instanceof MethodInsnNode call) {
			if (call.getOpcode() == Opcodes.INVOKEVIRTUAL && isSeasonType(call.owner)) {
				if (call.name.equals("reloadStart") && call.desc.equals("()V")) {
					// Neither override calls super, so a chain would stop at the first one.
					method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, MIX, "reloadStart", "(L" + SEASON + ";)V", false));
					return 1;
				}
				if (call.desc.equals(HOOKS.get(call.name))) {
					method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, SEASON, TOP + call.name, withSeason(call.desc), false));
					return 1;
				}
			}
			// The kill and life gain rules per team belong to the main season, whose config file stores them.
			if (call.getOpcode() == Opcodes.INVOKESTATIC && call.name.equals("isSeason") && call.owner.equals(PKG + "LifeSeries")
					&& (method.name.equals("defaultTeamCanKill") || method.name.equals("defaultTeamGainLife"))) {
				call.owner = MIX;
				call.name = "isMain";
				return 1;
			}
		}
		if (insn instanceof InvokeDynamicInsnNode dynamic) {
			int changes = 0;
			for (int i = 0; i < dynamic.bsmArgs.length; i++) {
				if (dynamic.bsmArgs[i] instanceof Handle handle && handle.getTag() == Opcodes.H_INVOKEVIRTUAL
						&& isSeasonType(handle.getOwner()) && handle.getDesc().equals(HOOKS.get(handle.getName()))) {
					dynamic.bsmArgs[i] = new Handle(Opcodes.H_INVOKESTATIC, SEASON, TOP + handle.getName(), withSeason(handle.getDesc()), false);
					changes++;
				}
			}
			return changes;
		}
		if (insn instanceof JumpInsnNode jump && comparesSeasonIds(node, method)
				&& (jump.getOpcode() == Opcodes.IF_ACMPEQ || jump.getOpcode() == Opcodes.IF_ACMPNE)) {
			method.instructions.insertBefore(jump, new MethodInsnNode(Opcodes.INVOKESTATIC, MIX, "matches",
					"(Ljava/lang/Object;Ljava/lang/Object;)Z", false));
			jump.setOpcode(jump.getOpcode() == Opcodes.IF_ACMPEQ ? Opcodes.IFNE : Opcodes.IFEQ);
			return 1;
		}
		return 0;
	}

	/** Places that compare getSeason() with a season id directly instead of going through isSeason. */
	private static boolean comparesSeasonIds(ClassNode node, MethodNode method) {
		return node.name.equals(SEASON) && method.name.equals("postReload")
				|| node.name.equals(PKG + "config/modifiable/ModifiableText") && method.name.equals("registerAllTexts")
				|| node.name.equals(PKG + "config/modifiable/ModifiableSound") && method.name.equals("registerAllSounds");
	}

	private static void linkChain(ClassNode season) {
		List<MethodNode> added = new ArrayList<>();
		for (MethodNode method : season.methods) {
			if (!method.desc.equals(HOOKS.get(method.name)) || (method.access & Opcodes.ACC_STATIC) != 0) continue;
			String hook = method.name;
			added.add(stub(hook, method.desc, method.access));
			added.add(top(hook, method.desc));
			method.name = REAL + hook;
			method.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL;
		}
		season.methods.addAll(added);
	}

	/** foo(..) { Season next = Mix.next(this); return next != null ? next.foo(..) : Mix.main(this).real$foo(..); } */
	private static MethodNode stub(String hook, String desc, int access) {
		MethodNode method = new MethodNode(access, hook, desc, null, null);
		InsnList code = method.instructions;
		LabelNode end = new LabelNode();
		Type result = Type.getReturnType(desc);

		code.add(new VarInsnNode(Opcodes.ALOAD, 0));
		code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MIX, "next", "(L" + SEASON + ";)L" + SEASON + ";", false));
		code.add(new InsnNode(Opcodes.DUP));
		code.add(new JumpInsnNode(Opcodes.IFNULL, end));
		loadArguments(code, desc, 1);
		code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, SEASON, hook, desc, false));
		code.add(new InsnNode(result.getOpcode(Opcodes.IRETURN)));

		code.add(end);
		code.add(new InsnNode(Opcodes.POP));
		code.add(new VarInsnNode(Opcodes.ALOAD, 0));
		code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MIX, "main", "(L" + SEASON + ";)L" + SEASON + ";", false));
		loadArguments(code, desc, 1);
		code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, SEASON, REAL + hook, desc, false));
		code.add(new InsnNode(result.getOpcode(Opcodes.IRETURN)));
		return method;
	}

	/** static top$foo(Season season, ..) { return Mix.first(season).foo(..); } */
	private static MethodNode top(String hook, String desc) {
		MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, TOP + hook, withSeason(desc), null, null);
		InsnList code = method.instructions;
		code.add(new VarInsnNode(Opcodes.ALOAD, 0));
		code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MIX, "first", "(L" + SEASON + ";)L" + SEASON + ";", false));
		loadArguments(code, desc, 1);
		code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, SEASON, hook, desc, false));
		code.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
		return method;
	}

	private static void loadArguments(InsnList code, String desc, int slot) {
		for (Type argument : Type.getArgumentTypes(desc)) {
			code.add(new VarInsnNode(argument.getOpcode(Opcodes.ILOAD), slot));
			slot += argument.getSize();
		}
	}

	private static boolean isSeasonType(String owner) {
		return owner.equals(SEASON) || SEASON_TYPES.contains(owner);
	}

	private static String withSeason(String desc) {
		return "(L" + SEASON + ";" + desc.substring(1);
	}
}
