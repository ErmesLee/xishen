package com.xishen.world;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import com.xishen.entity.ApocalypseBossEntity;
import com.xishen.entity.ApocalypseSpec;
import com.xishen.entity.XishenEntities;
import com.xishen.path.PathCommands;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 灰界与模组根指令：
 *
 * <pre>
 *   /xishen regions                                   列出当前世界灰界全部区域与高空风暴孤岛（id、中心坐标、半径）
 *   /xishen tp &lt;区域id|storm_isle&gt;                   传送到指定区域或高空风暴孤岛的安全落脚高度
 *   /xishen convergence spawn [区域|random] [1-3]     在前方生成一处灰界交汇点
 *   /xishen convergence list                          列出所有活跃灰界交汇点与灰界回程旋涡
 *   /xishen convergence seal                          强制封堵全部活跃灰界交汇点
 *   /xishen convergence return_rift                   在灰界当前位置附近生成一道回程旋涡雏形
 *   /xishen boss spawn &lt;chao|ji|xi|zhuo|wang|si&gt;     在前方召唤指定的灭世灾厄世界级 Boss
 *   /xishen boss list                                 查看六大灭世灾厄原著注词、领地与天敌神道
 *   /xishen path ...                                  神道调试子指令
 * </pre>
 */
public final class GrayRealmCommands {
	private GrayRealmCommands() {
	}

	private static final SuggestionProvider<CommandSourceStack> REGION_SUGGESTIONS = (context, builder) -> {
		GrayRealmLayout layout = layoutOf(context.getSource().getServer().getLevel(GrayRealmTicker.GRAY_REALM));
		if (layout == null) {
			return builder.buildFuture();
		}
		List<String> ids = new ArrayList<>(layout.regions().stream().map(GrayRealmLayout.PlacedRegion::id).toList());
		ids.add("storm_isle");
		return SharedSuggestionProvider.suggest(ids, builder);
	};

	private static final SuggestionProvider<CommandSourceStack> BOSS_SUGGESTIONS = (context, builder) ->
			SharedSuggestionProvider.suggest(Arrays.stream(ApocalypseSpec.ALL).map(s -> s.shortKey).toList(), builder);

	private static final SuggestionProvider<CommandSourceStack> CONVERGENCE_REGION_SUGGESTIONS = (context, builder) -> {
		List<String> list = new ArrayList<>();
		list.add("random");
		list.addAll(GrayConvergenceManager.ALL_REGIONS);
		return SharedSuggestionProvider.suggest(list, builder);
	};

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("xishen")
				.requires(source -> source.hasPermission(2))
				.then(Commands.literal("regions").executes(GrayRealmCommands::listRegions))
				.then(PathCommands.branch())
				.then(Commands.literal("convergence")
						.then(Commands.literal("spawn")
								.executes(ctx -> spawnConvergence(ctx, "random", 1))
								.then(Commands.argument("region", StringArgumentType.word())
										.suggests(CONVERGENCE_REGION_SUGGESTIONS)
										.executes(ctx -> spawnConvergence(ctx, StringArgumentType.getString(ctx, "region"), 1))
										.then(Commands.argument("level", IntegerArgumentType.integer(1, 3))
												.executes(ctx -> spawnConvergence(ctx,
														StringArgumentType.getString(ctx, "region"),
														IntegerArgumentType.getInteger(ctx, "level"))))))
						.then(Commands.literal("list").executes(GrayRealmCommands::listConvergences))
						.then(Commands.literal("seal").executes(GrayRealmCommands::sealConvergences))
						.then(Commands.literal("return_rift").executes(GrayRealmCommands::spawnReturnRift)))
				.then(Commands.literal("boss")
						.then(Commands.literal("list").executes(GrayRealmCommands::listBosses))
						.then(Commands.literal("spawn")
								.then(Commands.argument("boss", StringArgumentType.word())
										.suggests(BOSS_SUGGESTIONS)
										.executes(GrayRealmCommands::spawnBoss))))
				.then(Commands.literal("tp")
						.then(Commands.argument("region", StringArgumentType.word())
								.suggests(REGION_SUGGESTIONS)
								.executes(GrayRealmCommands::teleport))));
	}

	private static GrayRealmLayout layoutOf(ServerLevel level) {
		if (level != null
				&& level.getChunkSource().getGenerator().getBiomeSource() instanceof GrayRealmBiomeSource source) {
			return source.layout(level.getChunkSource().randomState().sampler());
		}
		return null;
	}

	private static int listRegions(CommandContext<CommandSourceStack> context) {
		GrayRealmLayout layout = layoutOf(context.getSource().getServer().getLevel(GrayRealmTicker.GRAY_REALM));
		if (layout == null) {
			context.getSource().sendFailure(Component.literal("Gray Realm dimension is not available."));
			return 0;
		}
		List<GrayRealmLayout.PlacedRegion> regions = layout.regions();
		context.getSource().sendSuccess(() -> Component.literal("Gray Realm regions (" + regions.size() + "):"), false);
		for (GrayRealmLayout.PlacedRegion region : regions) {
			context.getSource().sendSuccess(() -> Component.literal(String.format(
					"  %s center=(%d,%d) radius=%d",
					region.id(), (int) region.centerX(), (int) region.centerZ(), (int) region.radius())), false);
		}
		GrayRealmLayout.PlacedRegion isle = layout.stormIsle();
		if (isle != null) {
			context.getSource().sendSuccess(() -> Component.literal(String.format(
					"  storm_isle (sky Y=%d) center=(%d,%d) radius=%d",
					GrayRealmLayout.STORM_ISLE_Y, (int) isle.centerX(), (int) isle.centerZ(), (int) isle.radius())), false);
		}
		return regions.size() + (isle != null ? 1 : 0);
	}

	private static int teleport(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		String regionId = StringArgumentType.getString(context, "region");
		ServerLevel level = context.getSource().getServer().getLevel(GrayRealmTicker.GRAY_REALM);
		if (level == null) {
			context.getSource().sendFailure(Component.literal("Gray Realm dimension not found."));
			return 0;
		}
		GrayRealmLayout layout = layoutOf(level);
		if (layout == null) {
			context.getSource().sendFailure(Component.literal("Gray Realm layout is not available."));
			return 0;
		}
		GrayRealmLayout.PlacedRegion region = layout.regionById(regionId);
		if (region == null) {
			context.getSource().sendFailure(Component.literal("No region named " + regionId + ". Use /xishen regions."));
			return 0;
		}

		ServerPlayer player = context.getSource().getPlayerOrException();
		int x = (int) region.centerX();
		int z = (int) region.centerZ();
		level.getChunk(x >> 4, z >> 4);
		int y = "storm_isle".equals(regionId)
				? (GrayRealmLayout.STORM_ISLE_Y + 3)
				: (level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 2);

		player.teleportTo(level, x + 0.5, y, z + 0.5, player.getYRot(), player.getXRot());
		context.getSource().sendSuccess(() -> Component.literal(String.format(
				"Teleported to center of %s at (%d, %d, %d)", region.id(), x, y, z)), false);
		return 1;
	}

	private static int spawnConvergence(CommandContext<CommandSourceStack> context, String region, int level) {
		ServerLevel overworld = context.getSource().getServer().overworld();
		Vec3 pos = context.getSource().getPosition();
		BlockPos spawnPos;
		if (context.getSource().getEntity() instanceof ServerPlayer sp) {
			Vec3 look = sp.getLookAngle();
			double flat = Math.hypot(look.x, look.z);
			double dx = flat > 0.05 ? look.x / flat : 1.0;
			double dz = flat > 0.05 ? look.z / flat : 0.0;
			spawnPos = BlockPos.containing(pos.x + dx * 12.0, pos.y, pos.z + dz * 12.0);
		} else {
			spawnPos = BlockPos.containing(pos.x, pos.y, pos.z);
		}

		GrayConvergenceSavedData.Breach b = GrayConvergenceManager.spawnBreachAt(overworld, spawnPos, region, level, false);
		if (b == null) {
			context.getSource().sendFailure(Component.literal("Failed to spawn Gray Realm convergence (dimension missing)."));
			return 0;
		}
		String msg = String.format(
				"Spawned Gray Convergence [%s] level=%d overworld=(%d,%d,%d) <-> gray_realm=(%d,%d,%d) stability=%d%%",
				b.regionId, b.threatLevel,
				b.overworldPos.getX(), b.overworldPos.getY(), b.overworldPos.getZ(),
				b.grayRealmPos.getX(), b.grayRealmPos.getY(), b.grayRealmPos.getZ(),
				b.stability);
		context.getSource().sendSuccess(() -> Component.literal(msg), false);
		return 1;
	}

	private static int listConvergences(CommandContext<CommandSourceStack> context) {
		GrayConvergenceSavedData data = GrayConvergenceSavedData.get(context.getSource().getServer());
		List<GrayConvergenceSavedData.Breach> breaches = data.breaches();
		List<GrayConvergenceSavedData.ReturnVortex> returns = data.returnVortexes();
		context.getSource().sendSuccess(() -> Component.literal(
				"Active Gray Convergences: " + breaches.size() + " | Gray Return Vortexes: " + returns.size()), false);
		for (GrayConvergenceSavedData.Breach b : breaches) {
			String line = String.format(
					"  [%s] region=%s (%s) lv=%d ow=(%d,%d,%d) gr=(%d,%d,%d) stability=%d%% rem=%ds waves=%d",
					b.id.toString().substring(0, 6), b.regionId, GrayConvergenceManager.regionDisplayZh(b.regionId),
					b.threatLevel,
					b.overworldPos.getX(), b.overworldPos.getY(), b.overworldPos.getZ(),
					b.grayRealmPos.getX(), b.grayRealmPos.getY(), b.grayRealmPos.getZ(),
					b.stability, b.remainingTicks / 20, b.wavesRemaining);
			context.getSource().sendSuccess(() -> Component.literal(line), false);
		}
		for (GrayConvergenceSavedData.ReturnVortex rv : returns) {
			String line = String.format(
					"  [return:%s] gr=(%d,%d,%d) rem=%ds",
					rv.id.toString().substring(0, 6),
					rv.grayPos.getX(), rv.grayPos.getY(), rv.grayPos.getZ(),
					rv.remainingTicks / 20);
			context.getSource().sendSuccess(() -> Component.literal(line), false);
		}
		return breaches.size() + returns.size();
	}

	private static int sealConvergences(CommandContext<CommandSourceStack> context) {
		int sealed = GrayConvergenceManager.sealAllBreaches(context.getSource().getServer());
		context.getSource().sendSuccess(() -> Component.literal("Sealed " + sealed + " active Gray Convergence(s)."), false);
		return sealed;
	}

	private static int spawnReturnRift(CommandContext<CommandSourceStack> context) {
		ServerLevel grayLevel = context.getSource().getServer().getLevel(GrayRealmTicker.GRAY_REALM);
		if (grayLevel == null) {
			context.getSource().sendFailure(Component.literal("Gray Realm dimension not found."));
			return 0;
		}
		BlockPos base = BlockPos.containing(context.getSource().getPosition());
		GrayConvergenceSavedData.ReturnVortex rv = GrayConvergenceManager.spawnReturnVortexNear(grayLevel, base);
		String msg = String.format("Spawned Gray Realm return vortex at (%d, %d, %d) rem=%ds",
				rv.grayPos.getX(), rv.grayPos.getY(), rv.grayPos.getZ(), rv.remainingTicks / 20);
		context.getSource().sendSuccess(() -> Component.literal(msg), false);
		return 1;
	}

	private static int listBosses(CommandContext<CommandSourceStack> context) {
		context.getSource().sendSuccess(() -> Component.literal("Six Apocalyptic Calamities (六大灭世灾厄):"), false);
		for (ApocalypseSpec s : ApocalypseSpec.ALL) {
			String counter = s.counterPathPrimary.zhName()
					+ (s.counterPathSecondary != null ? "/" + s.counterPathSecondary.zhName() : "");
			String line = String.format("  %s (%s) | %s | HP=%.0f | territory=%s | counter=%s神道 | 【%s】",
					s.shortKey, s.id, s.zhName, s.maxHealth, s.territoryId, counter, s.epithetZh);
			context.getSource().sendSuccess(() -> Component.literal(line), false);
		}
		return ApocalypseSpec.ALL.length;
	}

	private static int spawnBoss(CommandContext<CommandSourceStack> context) {
		String key = StringArgumentType.getString(context, "boss");
		ApocalypseSpec spec = ApocalypseSpec.byKey(key);
		if (spec == null) {
			context.getSource().sendFailure(Component.literal("Unknown Apocalyptic Calamity: " + key + " (use chao/ji/xi/zhuo/wang/si)"));
			return 0;
		}
		ServerLevel level = context.getSource().getLevel();
		Vec3 pos = context.getSource().getPosition();
		double sx = pos.x;
		double sy = pos.y + (spec.flying ? 5.0 : 1.0);
		double sz = pos.z;
		if (context.getSource().getEntity() instanceof ServerPlayer sp) {
			Vec3 look = sp.getLookAngle();
			double flat = Math.hypot(look.x, look.z);
			double dx = flat > 0.05 ? look.x / flat : 1.0;
			double dz = flat > 0.05 ? look.z / flat : 0.0;
			sx = pos.x + dx * 16.0;
			sz = pos.z + dz * 16.0;
		}
		ApocalypseBossEntity boss = XishenEntities.getApocalypse(spec).create(level);
		if (boss == null) {
			context.getSource().sendFailure(Component.literal("Failed to instantiate boss: " + spec.id));
			return 0;
		}
		boss.moveTo(sx, sy, sz, 0.0F, 0.0F);
		level.addFreshEntity(boss);
		level.playSound(null, BlockPos.containing(sx, sy, sz), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.3F, 0.6F);
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(boss) <= 128.0D * 128.0D) {
				p.sendSystemMessage(Component.translatable("message.xishen.apocalypse.summoned",
						spec.zhName, spec.epithetZh).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
			}
		}
		String msg = String.format("Summoned Apocalyptic Calamity [%s] (%s) HP=%.0f at (%.1f, %.1f, %.1f)",
				spec.id, spec.zhName, spec.maxHealth, sx, sy, sz);
		context.getSource().sendSuccess(() -> Component.literal(msg), false);
		return 1;
	}
}
