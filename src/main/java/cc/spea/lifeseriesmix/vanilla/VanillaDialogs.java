package cc.spea.lifeseriesmix.vanilla;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.mat0u5.lifeseries.entity.triviabot.TriviaBot;
import net.mat0u5.lifeseries.entity.triviabot.server.trivia.NiceLifeTriviaHandler;
import net.mat0u5.lifeseries.seasons.season.nicelife.NiceLifeTriviaManager;
import net.mat0u5.lifeseries.seasons.season.nicelife.NiceLifeVotingManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.trivia.TriviaWildcard;
import net.mat0u5.matlib.command.Command;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundClearDialogPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Trivia questions and Nice Life votes as vanilla dialogs, for players who don't have Life Series' own screens. */
public final class VanillaDialogs {
	private static final String COMMAND = "lsmixreply";
	/** What each player has been asked, and whether it can still be answered. */
	private static final Map<UUID, Open> open = new HashMap<>();

	private record Open(boolean vote, BooleanSupplier valid) {}

	private VanillaDialogs() {}

	/**
	 * What the dialog's buttons run. Any player may use it, but only to answer something they were just asked.
	 * Don't hide it with requires(): the player's game would then ask them to confirm every click.
	 */
	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal(COMMAND)
				.then(Commands.literal("trivia").then(Commands.argument("answer", Command.integerArg(0)).executes(context -> {
					ServerPlayer player = context.getSource().getPlayerOrException();
					if (!take(player, false)) return 0;
					// Hands Wild Life's questions on when they aren't from Nice Life. See NiceLifeTriviaManagerMixin.
					NiceLifeTriviaManager.handleAnswer(player, IntegerArgumentType.getInteger(context, "answer"));
					return 1;
				})))
				.then(Commands.literal("vote").then(Commands.argument("player", Command.stringArg()).executes(context -> {
					ServerPlayer player = context.getSource().getPlayerOrException();
					if (!take(player, true)) return 0;
					NiceLifeVotingManager.handleVote(player, StringArgumentType.getString(context, "player"));
					return 1;
				}))));
	}

	private static boolean take(ServerPlayer player, boolean vote) {
		Open asked = open.get(player.getUUID());
		if (asked == null || asked.vote != vote || !asked.valid.getAsBoolean()) return false;
		open.remove(player.getUUID());
		return true;
	}

	public static void trivia(ServerPlayer player, String question, int seconds, List<String> answers) {
		TriviaBot nice = NiceLifeTriviaManager.bots.get(player.getUUID());
		TriviaBot bot = nice != null ? nice : TriviaWildcard.bots.get(player.getUUID());
		if (bot == null) return;

		List<ActionButton> buttons = new ArrayList<>();
		for (int i = 0; i < answers.size(); i++) {
			buttons.add(button(Component.literal(answers.get(i)), "trivia " + i));
		}
		// Nice Life asks players who are in bed. They couldn't click the bot to open it again.
		show(player, Component.literal("Trivia"), List.of(question, "You have " + seconds + " seconds."), buttons, nice == null, 1);
		open.put(player.getUUID(), new Open(false, () -> bot.isAlive() && !bot.submittedAnswer() && bot.triviaHandler.getRemainingTicks() > 0));
	}

	public static void vote(ServerPlayer player, String title, boolean closable, List<String> names) {
		List<ActionButton> buttons = new ArrayList<>();
		for (String name : names) {
			buttons.add(button(Component.literal(name), "vote " + name));
		}
		show(player, Component.literal(title), List.of(), buttons, closable, 2);
		TriviaBot bot = NiceLifeTriviaManager.bots.get(player.getUUID());
		boolean fromBot = NiceLifeTriviaManager.triviaInProgress && bot != null && bot.triviaHandler instanceof NiceLifeTriviaHandler;
		// The bot starts waiting for the vote right after it has asked.
		long asked = player.level().getGameTime();
		open.put(player.getUUID(), new Open(true, () -> !fromBot || player.level().getGameTime() <= asked + 1
				|| ((NiceLifeTriviaHandler) bot.triviaHandler).currentState == NiceLifeTriviaHandler.BotState.VOTING));
	}

	/** Closes dialogs that ran out of time. */
	public static void tick(MinecraftServer server) {
		open.entrySet().removeIf(entry -> {
			if (entry.getValue().valid.getAsBoolean()) return false;
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player != null) player.connection.send(ClientboundClearDialogPacket.INSTANCE);
			return true;
		});
	}

	public static void forget(ServerPlayer player) {
		open.remove(player.getUUID());
	}

	private static ActionButton button(Component label, String reply) {
		return new ActionButton(new CommonButtonData(label, 200), Optional.of(new StaticAction(new ClickEvent.RunCommand("/" + COMMAND + " " + reply))));
	}

	private static void show(ServerPlayer player, Component title, List<String> text, List<ActionButton> buttons, boolean closable, int columns) {
		CommonDialogData common = new CommonDialogData(title, Optional.empty(), closable, false, DialogAction.CLOSE,
				text.stream().<net.minecraft.server.dialog.body.DialogBody>map(line -> new PlainMessage(Component.literal(line), 300)).toList(), List.of());
		player.openDialog(Holder.direct(new MultiActionDialog(common, buttons, Optional.empty(), columns)));
	}
}
