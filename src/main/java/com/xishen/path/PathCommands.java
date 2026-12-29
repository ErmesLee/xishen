package com.xishen.path;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/**
 * 神道调试指令（{@code /xishen path ...}）：
 *
 * <pre>
 * /xishen path info                  查看当前主修神道、待响应邀请与 14 条熟练度
 * /xishen path prof &lt;神道&gt; &lt;数量&gt;  给指定神道增加熟练度（满 100 时触发神道星邀请）
 * /xishen path invite &lt;神道&gt;        直接触发指定神道的「神道星邀请」界面（未觉醒时可用）
 * /xishen path choose &lt;神道&gt;        直接绑定指定神道为唯一主修神道
 * /xishen path reset                 全部清零并重算被动效果
 * </pre>
 */
public final class PathCommands {
	private PathCommands() {
	}

	private static final SuggestionProvider<CommandSourceStack> PATH_SUGGESTIONS = (context, builder) ->
			SharedSuggestionProvider.suggest(Arrays.stream(PathType.ALL).map(PathType::id).toList(), builder);

	public static LiteralArgumentBuilder<CommandSourceStack> branch() {
		return Commands.literal("path")
				.then(Commands.literal("info").executes(PathCommands::info))
				.then(Commands.literal("prof")
						.then(Commands.argument("path", StringArgumentType.word())
								.suggests(PATH_SUGGESTIONS)
								.then(Commands.argument("n", IntegerArgumentType.integer(1, PathType.MAX_PROFICIENCY))
										.executes(PathCommands::addProficiency))))
				.then(Commands.literal("invite")
						.then(Commands.argument("path", StringArgumentType.word())
								.suggests(PATH_SUGGESTIONS)
								.executes(PathCommands::triggerInvite)))
				.then(Commands.literal("choose")
						.then(Commands.argument("path", StringArgumentType.word())
								.suggests(PATH_SUGGESTIONS)
								.executes(PathCommands::choosePath)))
				.then(Commands.literal("reset").executes(PathCommands::reset));
	}

	private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		PathData data = PathAttachments.get(player);
		String chosen = data.hasChosenPath() ? data.chosenPath().id() + "(Lv" + data.level(data.chosenPath()) + ")" : "none";
		String pending = data.pendingInvite() != null ? data.pendingInvite().id() : "none";
		StringBuilder sb = new StringBuilder("Paths (chosen=" + chosen + ", pendingInvite=" + pending + "):");
		for (PathType type : PathType.ALL) {
			sb.append(' ').append(type.id()).append('=').append(data.proficiency(type));
			if (data.isChosen(type)) {
				sb.append("*Lv").append(data.level(type));
			}
		}
		String message = sb.toString();
		context.getSource().sendSuccess(() -> Component.literal(message), false);
		return data.hasChosenPath() ? data.level(data.chosenPath()) : 0;
	}

	private static int addProficiency(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String id = StringArgumentType.getString(context, "path");
		int amount = IntegerArgumentType.getInteger(context, "n");
		PathType type = PathType.byId(id);
		if (type == null) {
			context.getSource().sendFailure(Component.literal("Unknown path: " + id));
			return 0;
		}
		int old = PathAttachments.get(player).proficiency(type);
		PathProficiency.gain(player, type, amount);
		PathData updated = PathAttachments.get(player);
		int now = updated.proficiency(type);
		context.getSource().sendSuccess(() -> Component.literal(
				"Path " + id + " proficiency: " + old + " -> " + now
						+ (updated.isChosen(type) ? " (Main Lv" + updated.level(type) + ")" : "")), false);
		return now;
	}

	private static int triggerInvite(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String id = StringArgumentType.getString(context, "path");
		PathType type = PathType.byId(id);
		if (type == null) {
			context.getSource().sendFailure(Component.literal("Unknown path: " + id));
			return 0;
		}
		PathData data = PathAttachments.get(player);
		if (data.hasChosenPath()) {
			context.getSource().sendFailure(Component.literal(
					"Already bound to main path " + data.chosenPath().id() + ". Use /xishen path reset first."));
			return 0;
		}
		PathData updated = data.withProficiency(type, PathType.ACTIVATION_PROFICIENCY).withPendingInvite(type);
		PathAttachments.set(player, updated);
		PathFeedback.onInviteReceived(player, type);
		PathNetworking.sendOpenInvite(player, type);
		context.getSource().sendSuccess(() -> Component.literal("Sent Path Star invitation for " + id), false);
		return 1;
	}

	private static int choosePath(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String id = StringArgumentType.getString(context, "path");
		PathType type = PathType.byId(id);
		if (type == null) {
			context.getSource().sendFailure(Component.literal("Unknown path: " + id));
			return 0;
		}
		PathData updated = PathAttachments.get(player).withChosenPath(type);
		PathAttachments.set(player, updated);
		PathFeedback.onAwakened(player, type, updated.level(type));
		context.getSource().sendSuccess(() -> Component.literal(
				"Main path set to " + id + " (Lv" + updated.level(type) + ")"), false);
		return 1;
	}

	private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		PathAttachments.set(player, PathData.empty());
		PathEffects.applyPassive(player);
		context.getSource().sendSuccess(() -> Component.literal("Paths reset"), false);
		return 1;
	}
}
