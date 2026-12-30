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
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * 神道调试指令（{@code /xishen path ...}）：
 *
 * <pre>
 * /xishen path info                                  查看当前主修神道、细分路径、待响应邀请与 14 条熟练度
 * /xishen path routes &lt;神道&gt;                        列出该神道下的全部原著细分路径与稀有度
 * /xishen path prof &lt;神道&gt; &lt;数量&gt;                  给指定神道增加熟练度（满 100 随机抽路径触发神道星邀请）
 * /xishen path invite &lt;神道&gt;                        随机抽取路径并直接触发「神道星邀请」界面
 * /xishen path choose &lt;神道&gt; [路径ID]               直接绑定指定神道（可选精确路径，留空则随机抽取）
 * /xishen path level &lt;1-9&gt;                          将当前主修神道一键设为指定阶位（方便测试各阶高武效果）
 * /xishen path reset                                 全部清零并重算被动效果
 * /xishen path mob grant &lt;目标&gt; &lt;神道&gt; [路径|random] [1-9]   为原版生物赋予指定神道路径与阶位
 * /xishen path mob inspect &lt;目标&gt;                   查看指定生物的神道觉醒详情
 * /xishen path mob clear &lt;目标&gt;                     清除指定生物的神道觉醒与自动头衔
 * /xishen path mob stats                             统计当前维度内各类原版生物的神道觉醒比例
 * </pre>
 */
public final class PathCommands {
	private PathCommands() {
	}

	private static final SuggestionProvider<CommandSourceStack> PATH_SUGGESTIONS = (context, builder) ->
			SharedSuggestionProvider.suggest(Arrays.stream(PathType.ALL).map(PathType::id).toList(), builder);

	private static final SuggestionProvider<CommandSourceStack> ROUTE_SUGGESTIONS = (context, builder) -> {
		try {
			String pathId = StringArgumentType.getString(context, "path");
			PathType pt = PathType.byId(pathId);
			if (pt != null) {
				return SharedSuggestionProvider.suggest(
						PathRoute.routesFor(pt).stream().map(PathRoute::id).toList(), builder);
			}
		} catch (IllegalArgumentException ignored) {
		}
		return SharedSuggestionProvider.suggest(Arrays.stream(PathRoute.ALL).map(PathRoute::id).toList(), builder);
	};

	private static final SuggestionProvider<CommandSourceStack> MOB_ROUTE_SUGGESTIONS = (context, builder) -> {
		List<String> suggestions = new ArrayList<>();
		suggestions.add("random");
		try {
			String pathId = StringArgumentType.getString(context, "path");
			PathType pt = PathType.byId(pathId);
			if (pt != null) {
				for (PathRoute r : PathRoute.routesFor(pt)) {
					suggestions.add(r.id());
				}
				return SharedSuggestionProvider.suggest(suggestions, builder);
			}
		} catch (IllegalArgumentException ignored) {
		}
		for (PathRoute r : PathRoute.ALL) {
			suggestions.add(r.id());
		}
		return SharedSuggestionProvider.suggest(suggestions, builder);
	};

	public static LiteralArgumentBuilder<CommandSourceStack> branch() {
		return Commands.literal("path")
				.then(Commands.literal("info").executes(PathCommands::info))
				.then(Commands.literal("routes")
						.then(Commands.argument("path", StringArgumentType.word())
								.suggests(PATH_SUGGESTIONS)
								.executes(PathCommands::listRoutes)))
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
								.executes(ctx -> choosePath(ctx, null))
								.then(Commands.argument("route", StringArgumentType.word())
										.suggests(ROUTE_SUGGESTIONS)
										.executes(ctx -> choosePath(ctx, StringArgumentType.getString(ctx, "route"))))))
				.then(Commands.literal("level")
						.then(Commands.argument("lv", IntegerArgumentType.integer(1, PathType.MAX_LEVEL))
								.executes(PathCommands::setLevel)))
				.then(Commands.literal("reset").executes(PathCommands::reset))
				.then(Commands.literal("mob")
						.then(Commands.literal("grant")
								.then(Commands.argument("targets", EntityArgument.entities())
										.then(Commands.argument("path", StringArgumentType.word())
												.suggests(PATH_SUGGESTIONS)
												.executes(ctx -> grantMobPath(ctx, "random", 0))
												.then(Commands.argument("route", StringArgumentType.word())
														.suggests(MOB_ROUTE_SUGGESTIONS)
														.executes(ctx -> grantMobPath(ctx, StringArgumentType.getString(ctx, "route"), 0))
														.then(Commands.argument("tier", IntegerArgumentType.integer(1, MobPathData.MAX_TIER))
																.executes(ctx -> grantMobPath(ctx,
																		StringArgumentType.getString(ctx, "route"),
																		IntegerArgumentType.getInteger(ctx, "tier"))))))))
						.then(Commands.literal("inspect")
								.then(Commands.argument("target", EntityArgument.entity())
										.executes(PathCommands::inspectMobPath)))
						.then(Commands.literal("clear")
								.then(Commands.argument("targets", EntityArgument.entities())
										.executes(PathCommands::clearMobPath)))
						.then(Commands.literal("stats")
								.executes(PathCommands::mobPathStats)));
	}

	private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		PathData data = PathAttachments.get(player);
		String chosen = data.hasChosenPath()
				? data.chosenPath().id() + "/" + (data.chosenRoute() != null ? data.chosenRoute().zhName() : "?") + "(Lv" + data.chosenLevel() + ")"
				: "none";
		String pending = data.pendingInvite() != null
				? data.pendingInvite().id() + "/" + (data.pendingRoute() != null ? data.pendingRoute().zhName() : "?")
				: "none";
		StringBuilder sb = new StringBuilder("Paths (chosen=" + chosen + ", pendingInvite=" + pending + "):");
		for (PathType type : PathType.ALL) {
			sb.append(' ').append(type.id()).append('=').append(data.proficiency(type));
			if (data.isChosen(type)) {
				sb.append("*Lv").append(data.level(type));
			}
		}
		String message = sb.toString();
		context.getSource().sendSuccess(() -> Component.literal(message), false);
		return data.chosenLevel();
	}

	private static int listRoutes(CommandContext<CommandSourceStack> context) {
		String id = StringArgumentType.getString(context, "path");
		PathType type = PathType.byId(id);
		if (type == null) {
			context.getSource().sendFailure(Component.literal("Unknown path: " + id));
			return 0;
		}
		List<PathRoute> routes = PathRoute.routesFor(type);
		StringBuilder sb = new StringBuilder(type.zhName() + "神道路径（共 " + routes.size() + " 条）：");
		for (PathRoute r : routes) {
			sb.append("\n - ").append(r.id()).append(" [").append(r.zhName())
					.append(r.isRare() ? " ★稀有" : "").append("] 4阶域:【").append(r.skillName(4))
					.append("】 7/8阶:【").append(r.skillName(7)).append("/").append(r.skillName(8)).append("】");
		}
		String out = sb.toString();
		context.getSource().sendSuccess(() -> Component.literal(out), false);
		return routes.size();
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
		PathRoute rolled = PathRoute.rollFor(type, player.getRandom(), data.lastDeclinedRoute());
		PathData updated = data.withProficiency(type, PathType.ACTIVATION_PROFICIENCY).withPendingInvite(type, rolled);
		PathAttachments.set(player, updated);
		PathFeedback.onInviteReceived(player, type, rolled);
		PathNetworking.sendOpenInvite(player, type, rolled);
		context.getSource().sendSuccess(() -> Component.literal(
				"Sent Path Star invitation: " + id + " -> " + rolled.zhName() + (rolled.isRare() ? " [RARE]" : "")), false);
		return 1;
	}

	private static int choosePath(CommandContext<CommandSourceStack> context, String routeId) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String id = StringArgumentType.getString(context, "path");
		PathType type = PathType.byId(id);
		if (type == null) {
			context.getSource().sendFailure(Component.literal("Unknown path: " + id));
			return 0;
		}
		PathRoute route;
		if (routeId != null && !routeId.isEmpty()) {
			route = PathRoute.byId(routeId);
			if (route == null || route.path() != type) {
				context.getSource().sendFailure(Component.literal("Unknown route '" + routeId + "' for path " + id));
				return 0;
			}
		} else {
			route = PathRoute.rollFor(type, player.getRandom(), null);
		}
		PathData updated = PathAttachments.get(player).withChosenPath(type, route);
		PathAttachments.set(player, updated);
		PathFeedback.onAwakened(player, type, updated.level(type));
		context.getSource().sendSuccess(() -> Component.literal(
				"Main path set to " + type.zhName() + "神道 · " + route.zhName() + " (Lv" + updated.level(type) + ")"), false);
		return 1;
	}

	private static int setLevel(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		int targetLv = IntegerArgumentType.getInteger(context, "lv");
		PathData data = PathAttachments.get(player);
		if (!data.hasChosenPath()) {
			context.getSource().sendFailure(Component.literal("No main path chosen yet. Use /xishen path choose <path> first."));
			return 0;
		}
		PathType chosen = data.chosenPath();
		int before = data.proficiency(chosen);
		int targetProf = targetLv * PathType.PROFICIENCY_PER_LEVEL;
		PathData updated = data.withProficiency(chosen, targetProf);
		PathAttachments.set(player, updated);
		PathFeedback.onChosenProficiencyChanged(player, chosen, before, targetProf);
		PathEffects.applyPassive(player);
		PathSkillSystem.syncCooldowns(player);
		context.getSource().sendSuccess(() -> Component.literal(
				"Set " + chosen.zhName() + "神道 · " + updated.chosenRoute().zhName() + " to Lv" + targetLv), false);
		return targetLv;
	}

	private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		PathAttachments.set(player, PathData.empty());
		PathEffects.applyPassive(player);
		PathDomainManager.forget(player.getUUID());
		PathSkillSystem.forget(player.getUUID());
		PathSkillSystem.syncCooldowns(player);
		context.getSource().sendSuccess(() -> Component.literal("Paths reset"), false);
		return 1;
	}

	private static int grantMobPath(CommandContext<CommandSourceStack> context, String routeArg, int explicitTier)
			throws CommandSyntaxException {
		Collection<? extends Entity> targets = EntityArgument.getEntities(context, "targets");
		String pathId = StringArgumentType.getString(context, "path");
		PathType path = PathType.byId(pathId);
		if (path == null) {
			context.getSource().sendFailure(Component.literal("Unknown path: " + pathId));
			return 0;
		}
		PathRoute fixedRoute = null;
		if (routeArg != null && !routeArg.isEmpty() && !"random".equalsIgnoreCase(routeArg)) {
			fixedRoute = PathRoute.byId(routeArg);
			if (fixedRoute == null || fixedRoute.path() != path) {
				context.getSource().sendFailure(Component.literal("Unknown route '" + routeArg + "' for path " + pathId));
				return 0;
			}
		}

		int affected = 0;
		int skipped = 0;
		String lastSummary = "";
		for (Entity entity : targets) {
			if (!(entity instanceof Mob mob) || !MobPathSystem.isEligible(mob)) {
				skipped++;
				continue;
			}
			PathRoute route = fixedRoute != null ? fixedRoute : MobPathSystem.rollWorldRoute(path, mob.getRandom());
			int tier = explicitTier > 0 ? explicitTier
					: (MobPathSystem.categoryOf(mob) == MobPathSystem.Category.ENFORCER
							? MobPathSystem.rollEnforcerTier(mob.getRandom())
							: MobPathSystem.rollRandomTier(mob.getRandom()));
			MobPathSystem.grantPath(mob, route, tier);
			lastSummary = path.zhName() + "神道·" + route.zhName() + " " + PathAttachments.getMobPath(mob).tierLabelZh();
			affected++;
		}
		if (affected == 0) {
			context.getSource().sendFailure(Component.literal(
					"No eligible humanoid mobs matched (skipped " + skipped + "; only vanilla humanoids like villagers/zombies/skeletons/illagers/witches/piglins/endermen/iron golems can awaken Paths)."));
			return 0;
		}
		int finalAffected = affected;
		String summary = lastSummary;
		context.getSource().sendSuccess(() -> Component.literal(
				"Granted mob path to " + finalAffected + " mob(s)"
						+ (finalAffected == 1 ? " -> " + summary : " (" + path.zhName() + "神道)")), false);
		return affected;
	}

	private static int inspectMobPath(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Entity target = EntityArgument.getEntity(context, "target");
		MobPathSystem.Category category = MobPathSystem.categoryOf(target);
		if (!(target instanceof Mob mob)) {
			context.getSource().sendSuccess(() -> Component.literal(
					target.getType().getDescription().getString() + " -> not a Mob (category=" + category.labelZh() + ")"), false);
			return 0;
		}
		MobPathData data = PathAttachments.getMobPath(mob);
		boolean checked = mob.getTags().contains(MobPathSystem.TAG_CHECKED);
		if (!data.isAwakened() || data.route() == null) {
			String msg = mob.getType().getDescription().getString()
					+ " [category=" + category.labelZh()
					+ ", chance=" + Math.round(category.chance() * 100.0D) + "%"
					+ ", checked=" + checked
					+ ", status=未觉醒]";
			context.getSource().sendSuccess(() -> Component.literal(msg), false);
			return 0;
		}
		PathRoute route = data.route();
		String msg = mob.getName().getString()
				+ " | category=" + category.labelZh()
				+ " | path=" + route.path().id() + "/" + route.id()
				+ " (" + route.path().zhName() + "·" + route.zhName() + " " + data.tierLabelZh() + ")"
				+ " | HP=" + Math.round(mob.getHealth()) + "/" + Math.round(mob.getMaxHealth())
				+ " | skill=【" + route.skillName(data.tier()) + "】";
		context.getSource().sendSuccess(() -> Component.literal(msg), false);
		return data.tier();
	}

	private static int clearMobPath(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Collection<? extends Entity> targets = EntityArgument.getEntities(context, "targets");
		int cleared = 0;
		for (Entity entity : targets) {
			if (entity instanceof Mob mob && PathAttachments.hasMobPath(mob)) {
				MobPathSystem.clearPath(mob);
				cleared++;
			}
		}
		int finalCleared = cleared;
		context.getSource().sendSuccess(() -> Component.literal("Cleared mob path from " + finalCleared + " mob(s)"), false);
		return cleared;
	}

	private static int mobPathStats(CommandContext<CommandSourceStack> context) {
		ServerLevel level = context.getSource().getLevel();
		int eTotal = 0, eAwakened = 0;
		int vTotal = 0, vAwakened = 0;
		int mTotal = 0, mAwakened = 0;
		for (Entity entity : level.getAllEntities()) {
			if (!(entity instanceof Mob mob) || !mob.isAlive()) {
				continue;
			}
			MobPathSystem.Category cat = MobPathSystem.categoryOf(mob);
			boolean aw = PathAttachments.hasMobPath(mob);
			switch (cat) {
				case ENFORCER -> {
					eTotal++;
					if (aw) {
						eAwakened++;
					}
				}
				case VILLAGER -> {
					vTotal++;
					if (aw) {
						vAwakened++;
					}
				}
				case MONSTER -> {
					mTotal++;
					if (aw) {
						mAwakened++;
					}
				}
				case INELIGIBLE -> {
				}
			}
		}
		String msg = String.format(
				"MobPath stats in %s -> Enforcers(IronGolem): %d/%d (target 85%%, T4-8), Villagers: %d/%d (target 28%%), HumanoidMonsters: %d/%d (target 12%%)",
				level.dimension().location(), eAwakened, eTotal, vAwakened, vTotal, mAwakened, mTotal);
		context.getSource().sendSuccess(() -> Component.literal(msg), false);
		return eAwakened + vAwakened + mAwakened;
	}
}
