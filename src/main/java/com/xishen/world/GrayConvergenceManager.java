package com.xishen.world;

import com.xishen.XishenMod;
import com.xishen.block.XishenBlocks;
import com.xishen.entity.ApocalypseBossEntity;
import com.xishen.entity.CalamitySpec;
import com.xishen.entity.GrayCalamityEntity;
import com.xishen.entity.XishenEntities;
import com.xishen.path.PathAttachments;
import com.xishen.path.PathData;
import com.xishen.path.PathDomainManager;
import com.xishen.path.PathProficiency;
import com.xishen.path.PathRoute;
import com.xishen.path.PathType;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 灰界交汇核心驱动引擎（严格考据自《我不是戏神》原著设定）：
 *
 * <ul>
 *   <li><b>天象诱发与自然交汇</b>：原著第 100 章「暴雨、大雪、大雾等异常天象极易引动灰界交汇」；主世界雷雨/降雨/降雪期间交汇间隔大幅缩短，平时亦有低概率自然触发</li>
 *   <li><b>三声灾钟分级预警</b>：原著第 7/650 章「一声小范围、两声中等威胁、三声大范围灾厄入侵」，按附近玩家最高神道阶位平滑分级，不向新手直接刷出八阶毒首</li>
 *   <li><b>灰烬浸染与灰色旋涡交汇点</b>：原著第 113/116/120 章「边缘如灰烬般被浸染的缺口与旋转灰色旋涡」；仅安全转化自然草土石沙，绝不破坏玩家建筑或箱子</li>
 *   <li><b>主世界 ↔ 灰界双向穿越</b>：踏入交汇点中心 1 秒即可跨入对应灰界领地，灰界侧保留配对回程旋涡；若原路愈合，灰界内会周期浮现「旋涡雏形」避免软锁</li>
 *   <li><b>自然愈合 / 击杀削弱 / 镇界封印 / 四阶领域镇压</b>：四种完整玩法闭环，提前封堵交汇点返还经验与神道熟练度</li>
 * </ul>
 */
public final class GrayConvergenceManager {
	private GrayConvergenceManager() {
	}

	public static final int MAX_ACTIVE_BREACHES = 3;
	public static final int MAX_RETURN_VORTEXES = 4;

	public static final List<String> ALL_REGIONS = List.of(
			"ghost_abyss", "forbidden_sea", "sigh_plain", "rot_forest", "vain_range", "gray_fog");

	/** 玩家穿越交汇点冷却（防止刚落地又立刻反弹） */
	private static final Map<UUID, Long> PORTAL_COOLDOWN = new HashMap<>();

	/** 玩家在交汇点中心持续停留蓄力计时（需满 20 tick = 1 秒才完成穿越） */
	private static final Map<UUID, Integer> PORTAL_DWELL = new HashMap<>();

	/** 每个活跃交汇点的近距离事件进度条（64 格内可见） */
	private static final Map<UUID, ServerBossEvent> BREACH_BARS = new HashMap<>();

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(GrayConvergenceManager::onServerTick);
		ServerLivingEntityEvents.AFTER_DEATH.register(GrayConvergenceManager::onEntityDeath);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			PORTAL_COOLDOWN.clear();
			PORTAL_DWELL.clear();
			for (ServerBossEvent bar : BREACH_BARS.values()) {
				bar.removeAllPlayers();
			}
			BREACH_BARS.clear();
		});
	}

	// =========================================================================
	// 1. 公共查询、触发、封堵与联动接口
	// =========================================================================

	public static String regionDisplayZh(String regionId) {
		return switch (regionId) {
			case "ghost_abyss" -> "鬼嘲深渊";
			case "forbidden_sea" -> "禁忌之海";
			case "sigh_plain" -> "叹息旷野";
			case "rot_forest" -> "苦肉浊林";
			case "vain_range" -> "虚妄山脉";
			case "gray_fog" -> "无色灰雾带";
			default -> regionId;
		};
	}

	public static String threatLabelZh(int level, boolean pureRift) {
		if (pureRift) {
			return "单纯交汇";
		}
		return switch (level) {
			case 1 -> "一声灾钟 · 小范围交汇";
			case 2 -> "两声灾钟 · 中等威胁";
			default -> "三声灾钟 · 大范围入侵";
		};
	}

	/** 识别全部 32 种灰界原生灾厄与六大灭世（9 阶）的原著阶位（非灾厄返回 0），供「灾厄探测仪」使用 */
	public static int calamityTierOf(Entity entity) {
		if (entity instanceof ApocalypseBossEntity) {
			return 9;
		}
		if (entity instanceof GrayCalamityEntity calamity) {
			return calamity.spec().tier;
		}
		EntityType<?> type = entity.getType();
		if (type == XishenEntities.ABYSS_SHADOW_BUG) {
			return 1;
		}
		if (type == XishenEntities.SIGH_BONE_HOUND || type == XishenEntities.ROT_FLESH_STALK) {
			return 2;
		}
		if (type == XishenEntities.CURSED_ABYSSAL_FISH
				|| type == XishenEntities.VAIN_HOLLOW_SKIN
				|| type == XishenEntities.GRAY_MIST_WRAITH) {
			return 3;
		}
		return 0;
	}

	/** 在指定主世界坐标附近生成一处新的灰界交汇点 */
	public static GrayConvergenceSavedData.Breach spawnBreachAt(
			ServerLevel overworld, BlockPos rawPos, String requestedRegion, int threatLevel, boolean pureRift) {
		MinecraftServer server = overworld.getServer();
		ServerLevel grayLevel = server.getLevel(GrayRealmTicker.GRAY_REALM);
		if (grayLevel == null) {
			return null;
		}
		GrayConvergenceSavedData data = GrayConvergenceSavedData.get(server);
		// 超出上限时优先淘汰剩余时间最短的一处旧交汇点
		if (data.breaches().size() >= MAX_ACTIVE_BREACHES) {
			GrayConvergenceSavedData.Breach oldest = data.breaches().get(0);
			for (GrayConvergenceSavedData.Breach b : data.breaches()) {
				if (b.remainingTicks < oldest.remainingTicks) {
					oldest = b;
				}
			}
			removeBossBar(oldest.id);
			data.breaches().remove(oldest);
		}

		BlockPos owPos = snapToOverworldSurface(overworld, rawPos);
		String regionId = normalizeRegion(requestedRegion, overworld, owPos);
		int level = Math.max(1, Math.min(3, threatLevel));
		BlockPos grPos = resolveGrayRealmAnchor(grayLevel, regionId, overworld.getRandom());

		int duration = switch (level) {
			case 1 -> 3600; // 3 分钟
			case 2 -> 6000; // 5 分钟
			default -> 9600; // 8 分钟
		};
		int waves = pureRift ? 0 : (level == 1 ? 2 : (level == 2 ? 3 : 4));
		int firstWaveDelay = pureRift ? 0 : 90;

		GrayConvergenceSavedData.Breach breach = new GrayConvergenceSavedData.Breach(
				UUID.randomUUID(),
				owPos,
				grPos,
				regionId,
				level,
				pureRift,
				duration,
				duration,
				100,
				waves,
				firstWaveDelay,
				pureRift ? 1 : level,
				10,
				0);
		data.breaches().add(breach);
		data.setDirty();

		// 初始灰烬浸染边缘（仅转化自然地表，绝不破坏玩家建筑）
		stainOverworldTerrain(overworld, owPos, level == 1 ? 3 : (level == 2 ? 4 : 5), overworld.getRandom());
		breach.terrainStage = 1;

		// 公告与灾钟预警（仅通知 180 格内玩家）
		announceBreachOpened(overworld, breach);
		return breach;
	}

	/** 在灰界侧生成一处临时「灰色旋涡雏形」供玩家逃回主世界 */
	public static GrayConvergenceSavedData.ReturnVortex spawnReturnVortexNear(ServerLevel grayLevel, BlockPos nearPos) {
		MinecraftServer server = grayLevel.getServer();
		GrayConvergenceSavedData data = GrayConvergenceSavedData.get(server);
		if (data.returnVortexes().size() >= MAX_RETURN_VORTEXES) {
			data.returnVortexes().remove(0);
		}
		RandomSource rng = grayLevel.getRandom();
		double angle = rng.nextDouble() * Math.PI * 2.0D;
		double dist = 10.0D + rng.nextDouble() * 14.0D;
		int x = nearPos.getX() + (int) Math.round(Math.cos(angle) * dist);
		int z = nearPos.getZ() + (int) Math.round(Math.sin(angle) * dist);
		grayLevel.getChunk(x >> 4, z >> 4);
		int y = Math.max(66, grayLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
		BlockPos pos = new BlockPos(x, y, z);
		ensureGrayLandingPad(grayLevel, pos);

		GrayConvergenceSavedData.ReturnVortex rv = new GrayConvergenceSavedData.ReturnVortex(
				UUID.randomUUID(), pos, 4800); // 4 分钟
		data.returnVortexes().add(rv);
		data.setDirty();

		for (ServerPlayer player : grayLevel.players()) {
			if (player.blockPosition().distSqr(pos) <= 128.0D * 128.0D) {
				player.sendSystemMessage(Component.translatable("message.xishen.convergence.return_vortex",
						compassDirZh(player.position(), Vec3.atCenterOf(pos)),
						(int) Math.round(Math.sqrt(player.blockPosition().distSqr(pos))))
						.withStyle(ChatFormatting.AQUA));
			}
		}
		return rv;
	}

	/** 「镇界封印」道具调用：对 9 格内最近交汇点削减 50% 稳定度，归零即刻封堵 */
	public static int sealBreachByItem(ServerPlayer player) {
		if (player.level().dimension() != Level.OVERWORLD && player.level().dimension() != GrayRealmTicker.GRAY_REALM) {
			return 0;
		}
		GrayConvergenceSavedData.Breach nearest = findNearestBreach(
				player.server, player.level().dimension(), player.position(), 10.0D);
		if (nearest == null) {
			return 0;
		}
		return weakenBreach(player.server, nearest, 50, player, true);
	}

	/** 四阶/半神领域展开时联动镇压范围内的灰界交汇点（原著：极光君/高阶领域压制灰界交汇） */
	public static void onDomainDeployed(ServerPlayer player, PathRoute route, int lv) {
		double reach = lv >= 9 ? 22.0D : (lv >= 7 ? 17.0D : 13.0D);
		GrayConvergenceSavedData.Breach nearest = findNearestBreach(
				player.server, player.level().dimension(), player.position(), reach);
		if (nearest == null) {
			return;
		}
		int power = 20 + lv * 5;
		int result = weakenBreach(player.server, nearest, power, player, false);
		if (result == 1) {
			player.sendSystemMessage(Component.translatable("message.xishen.convergence.domain_suppress",
					route.skillName(4), nearest.stability).withStyle(ChatFormatting.LIGHT_PURPLE));
		}
	}

	/** 强制封堵全部活跃交汇点（管理指令用） */
	public static int sealAllBreaches(MinecraftServer server) {
		GrayConvergenceSavedData data = GrayConvergenceSavedData.get(server);
		int count = data.breaches().size();
		if (count == 0) {
			return 0;
		}
		List<GrayConvergenceSavedData.Breach> copy = new ArrayList<>(data.breaches());
		for (GrayConvergenceSavedData.Breach b : copy) {
			closeBreach(server, b, true, null);
		}
		data.breaches().clear();
		data.setDirty();
		return count;
	}

	public static GrayConvergenceSavedData.Breach findNearestBreach(
			MinecraftServer server, ResourceKey<Level> dim, Vec3 pos, double maxRange) {
		GrayConvergenceSavedData data = GrayConvergenceSavedData.get(server);
		double bestSq = maxRange > 0 ? maxRange * maxRange : Double.MAX_VALUE;
		GrayConvergenceSavedData.Breach best = null;
		boolean inGray = dim.equals(GrayRealmTicker.GRAY_REALM);
		for (GrayConvergenceSavedData.Breach b : data.breaches()) {
			BlockPos anchor = inGray ? b.grayRealmPos : b.overworldPos;
			double dSq = pos.distanceToSqr(anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D);
			if (dSq < bestSq) {
				bestSq = dSq;
				best = b;
			}
		}
		return best;
	}

	public static GrayConvergenceSavedData.ReturnVortex findNearestReturnVortex(
			MinecraftServer server, Vec3 pos, double maxRange) {
		GrayConvergenceSavedData data = GrayConvergenceSavedData.get(server);
		double bestSq = maxRange > 0 ? maxRange * maxRange : Double.MAX_VALUE;
		GrayConvergenceSavedData.ReturnVortex best = null;
		for (GrayConvergenceSavedData.ReturnVortex rv : data.returnVortexes()) {
			double dSq = pos.distanceToSqr(rv.grayPos.getX() + 0.5D, rv.grayPos.getY() + 1.0D, rv.grayPos.getZ() + 0.5D);
			if (dSq < bestSq) {
				bestSq = dSq;
				best = rv;
			}
		}
		return best;
	}

	public static String compassDirZh(Vec3 from, Vec3 to) {
		double dx = to.x - from.x;
		double dz = to.z - from.z;
		if (dx * dx + dz * dz < 4.0D) {
			return "正脚下";
		}
		double angle = Math.toDegrees(Math.atan2(dz, dx)); // 0=东, 90=南, -90=北, ±180=西
		if (angle >= -22.5 && angle < 22.5) {
			return "正东";
		}
		if (angle >= 22.5 && angle < 67.5) {
			return "东南";
		}
		if (angle >= 67.5 && angle < 112.5) {
			return "正南";
		}
		if (angle >= 112.5 && angle < 157.5) {
			return "西南";
		}
		if (angle >= 157.5 || angle < -157.5) {
			return "正西";
		}
		if (angle >= -157.5 && angle < -112.5) {
			return "西北";
		}
		if (angle >= -112.5 && angle < -67.5) {
			return "正北";
		}
		return "东北";
	}

	// =========================================================================
	// 2. 服务端主循环：自然交汇触发、灾钟、粒子、波次、双向穿越与进度条
	// =========================================================================

	private static void onServerTick(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		ServerLevel grayLevel = server.getLevel(GrayRealmTicker.GRAY_REALM);
		if (grayLevel == null) {
			return;
		}
		long serverTick = overworld.getGameTime();
		GrayConvergenceSavedData data = GrayConvergenceSavedData.get(server);

		// A. 定期判定自然灰界交汇（每 200 tick = 10 秒检查一次）
		if (serverTick % 200L == 0L) {
			tickNaturalOverworldConvergence(overworld, data, serverTick);
			tickGrayRealmReturnVortexes(grayLevel, data, serverTick);
		}

		// B. 驱动所有活跃交汇点
		if (!data.breaches().isEmpty()) {
			Iterator<GrayConvergenceSavedData.Breach> it = data.breaches().iterator();
			while (it.hasNext()) {
				GrayConvergenceSavedData.Breach b = it.next();
				b.remainingTicks--;

				// 1. 灾钟鸣响排期
				if (b.bellsRemaining > 0) {
					b.bellCooldown--;
					if (b.bellCooldown <= 0) {
						ringCalamityBell(overworld, b);
						b.bellsRemaining--;
						b.bellCooldown = 26;
					}
				}

				// 2. 漩涡粒子与局部灰雾特效（每 4 tick）
				if (serverTick % 4L == 0L) {
					spawnBreachVortexParticles(overworld, b.overworldPos, b.regionId, b.threatLevel, false, serverTick);
					spawnBreachVortexParticles(grayLevel, b.grayRealmPos, b.regionId, b.threatLevel, true, serverTick);
				}

				// 3. 灾厄波次刷新
				if (!b.pureRift && b.wavesRemaining > 0) {
					b.nextWaveCooldown--;
					if (b.nextWaveCooldown <= 0) {
						if (hasLoadedPlayerNear(overworld, b.overworldPos, 110.0D)) {
							spawnCalamityWave(overworld, b);
							b.wavesRemaining--;
							b.nextWaveCooldown = b.threatLevel == 3 ? 720 : (b.threatLevel == 2 ? 640 : 540);
							if (b.terrainStage < 2) {
								stainOverworldTerrain(overworld, b.overworldPos, b.threatLevel + 3, overworld.getRandom());
								b.terrainStage = 2;
							}
							data.setDirty();
						} else {
							b.nextWaveCooldown = 100;
						}
					}
				}

				// 4. 每秒结算交汇点周围灰界氛围与近距离 BossBar
				if (serverTick % 20L == 0L) {
					applyLocalConvergenceAura(overworld, b);
					updateBossBar(overworld, grayLevel, b);
				}

				// 5. 自动愈合判定
				if (b.remainingTicks <= 0 || b.stability <= 0) {
					boolean sealed = b.stability <= 0;
					it.remove();
					closeBreach(server, b, sealed, null);
					data.setDirty();
				}
			}
		}

		// C. 驱动灰界侧临时回程旋涡
		if (!data.returnVortexes().isEmpty()) {
			Iterator<GrayConvergenceSavedData.ReturnVortex> rvIt = data.returnVortexes().iterator();
			while (rvIt.hasNext()) {
				GrayConvergenceSavedData.ReturnVortex rv = rvIt.next();
				rv.remainingTicks--;
				if (serverTick % 4L == 0L) {
					spawnBreachVortexParticles(grayLevel, rv.grayPos, "gray_fog", 1, true, serverTick);
				}
				if (rv.remainingTicks <= 0) {
					rvIt.remove();
					data.setDirty();
				}
			}
		}

		// D. 每 5 tick 检查玩家是否在交汇点中心蓄力穿越
		if (serverTick % 5L == 0L) {
			tickPlayerPortalTravel(server, overworld, grayLevel, data, serverTick);
		}
	}

	private static void tickNaturalOverworldConvergence(ServerLevel overworld, GrayConvergenceSavedData data, long now) {
		if (overworld.players().isEmpty() || data.breaches().size() >= MAX_ACTIVE_BREACHES) {
			return;
		}
		if (now < data.nextNaturalCheckTick()) {
			return;
		}
		boolean stormy = overworld.isThundering();
		boolean raining = overworld.isRaining();
		// 天象诱发（原著第 100 章：暴雨大雪大雾极易引动灰界交汇）
		double triggerChance = stormy ? 0.55D : (raining ? 0.30D : (overworld.isNight() ? 0.14D : 0.06D));
		RandomSource rng = overworld.getRandom();
		if (rng.nextDouble() >= triggerChance) {
			data.setNextNaturalCheckTick(now + (raining ? 1200L : 2400L));
			return;
		}

		List<ServerPlayer> candidates = new ArrayList<>();
		for (ServerPlayer p : overworld.players()) {
			if (p.isAlive() && !p.isSpectator()) {
				candidates.add(p);
			}
		}
		if (candidates.isEmpty()) {
			return;
		}
		ServerPlayer chosen = candidates.get(rng.nextInt(candidates.size()));
		BlockPos spot = findSafeOpenSurface(overworld, chosen.blockPosition(), 28, 56);
		if (spot == null) {
			data.setNextNaturalCheckTick(now + 1200L);
			return;
		}

		// 按周围玩家最高神道阶位决定灾钟等级，照顾前期生存体验
		int maxTier = highestPathTierNear(overworld, spot, 128.0D);
		int level;
		boolean pureRift = false;
		if (maxTier <= 2) {
			level = rng.nextDouble() < 0.80D ? 1 : 2;
			pureRift = level == 1 && rng.nextDouble() < 0.25D;
		} else if (maxTier <= 5) {
			double roll = rng.nextDouble();
			level = roll < 0.35D ? 1 : (roll < 0.85D ? 2 : 3);
		} else {
			double roll = rng.nextDouble();
			level = roll < 0.15D ? 1 : (roll < 0.55D ? 2 : 3);
		}

		spawnBreachAt(overworld, spot, "random", level, pureRift);
		// 下一次自然交汇冷却：雨雪 6~10 分钟，晴天 18~28 分钟
		long cd = (raining || stormy)
				? (7200L + rng.nextInt(4800))
				: (21600L + rng.nextInt(12000));
		data.setNextNaturalCheckTick(now + cd);
	}

	private static void tickGrayRealmReturnVortexes(ServerLevel grayLevel, GrayConvergenceSavedData data, long now) {
		if (grayLevel.players().isEmpty() || now < data.nextGrayReturnCheckTick()) {
			return;
		}
		for (ServerPlayer player : grayLevel.players()) {
			if (!player.isAlive() || player.isSpectator()) {
				continue;
			}
			// 若附近 180 格内既无配对交汇点也无回程旋涡，自动在 32~60 格处浮现一道旋涡雏形（防滞留死档）
			boolean hasBreach = findNearestBreach(grayLevel.getServer(), GrayRealmTicker.GRAY_REALM, player.position(), 180.0D) != null;
			boolean hasReturn = findNearestReturnVortex(grayLevel.getServer(), player.position(), 180.0D) != null;
			if (!hasBreach && !hasReturn) {
				spawnReturnVortexNear(grayLevel, player.blockPosition());
				data.setNextGrayReturnCheckTick(now + 3600L);
				return;
			}
		}
		data.setNextGrayReturnCheckTick(now + 1200L);
	}

	// =========================================================================
	// 3. 灾钟音效、粒子旋涡、地表灰化与局部氛围
	// =========================================================================

	private static void announceBreachOpened(ServerLevel overworld, GrayConvergenceSavedData.Breach b) {
		String regionZh = regionDisplayZh(b.regionId);
		String levelZh = threatLabelZh(b.threatLevel, b.pureRift);
		ChatFormatting color = b.threatLevel >= 3 ? ChatFormatting.DARK_RED
				: (b.threatLevel == 2 ? ChatFormatting.GOLD : ChatFormatting.GRAY);

		for (ServerPlayer p : overworld.players()) {
			double dist = Math.sqrt(p.blockPosition().distSqr(b.overworldPos));
			if (dist <= 180.0D) {
				String dir = compassDirZh(p.position(), Vec3.atCenterOf(b.overworldPos));
				p.sendSystemMessage(Component.translatable("message.xishen.convergence.opened",
						levelZh, regionZh, dir, (int) Math.round(dist)).withStyle(color, ChatFormatting.BOLD));
			}
		}
	}

	private static void ringCalamityBell(ServerLevel overworld, GrayConvergenceSavedData.Breach b) {
		for (ServerPlayer p : overworld.players()) {
			if (p.blockPosition().distSqr(b.overworldPos) <= 180.0D * 180.0D) {
				p.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 1.0F, 0.55F);
				p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 1.0F, 0.65F);
			}
		}
	}

	private static void spawnBreachVortexParticles(
			ServerLevel level, BlockPos center, String regionId, int threatLevel, boolean inGrayRealm, long tick) {
		if (!level.hasChunk(center.getX() >> 4, center.getZ() >> 4)) {
			return;
		}
		if (!hasLoadedPlayerNear(level, center, 80.0D)) {
			return;
		}
		double cx = center.getX() + 0.5D;
		double cy = center.getY() + 0.2D;
		double cz = center.getZ() + 0.5D;
		double radius = 1.6D + threatLevel * 0.45D;
		double baseAngle = (tick * 0.14D) % (Math.PI * 2.0D);

		ParticleOptions accent = regionAccentParticle(regionId);
		int arms = 8 + threatLevel * 2;
		for (int i = 0; i < arms; i++) {
			double a = baseAngle + (Math.PI * 2.0D * i) / arms;
			double heightFrac = (double) i / arms;
			double r = radius * (1.0D - heightFrac * 0.45D);
			double px = cx + Math.cos(a) * r;
			double pz = cz + Math.sin(a) * r;
			double py = inGrayRealm
					? (cy + 0.4D + heightFrac * 4.2D)
					: (cy + 0.15D + heightFrac * 3.0D);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, px, py, pz, 1, 0.05, 0.05, 0.05, 0.01);
			if (i % 2 == 0) {
				level.sendParticles(accent, px, py + 0.2D, pz, 1, 0.08, 0.08, 0.08, 0.015);
			}
		}

		// 中心暗色核心 + 灰烬升腾
		level.sendParticles(ParticleTypes.SQUID_INK, cx, cy + 1.2D, cz, 3, 0.35, 0.85, 0.35, 0.02);
		level.sendParticles(ParticleTypes.WHITE_ASH, cx, cy + 1.5D, cz, 6, radius * 0.8D, 1.2D, radius * 0.8D, 0.02);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, cy + 1.0D, cz, 4, 0.45, 0.9D, 0.45, 0.03);
	}

	private static ParticleOptions regionAccentParticle(String regionId) {
		return switch (regionId) {
			case "ghost_abyss" -> ParticleTypes.CRIMSON_SPORE;
			case "forbidden_sea" -> ParticleTypes.SNOWFLAKE;
			case "sigh_plain" -> ParticleTypes.CLOUD;
			case "rot_forest" -> ParticleTypes.SNEEZE;
			case "vain_range" -> ParticleTypes.CAMPFIRE_COSY_SMOKE;
			default -> ParticleTypes.ASH;
		};
	}

	/** 仅安全灰化自然草/土/石/沙砾，绝不改动玩家放置的方块、箱子、床或农田 */
	private static void stainOverworldTerrain(ServerLevel level, BlockPos center, int radius, RandomSource rng) {
		if (!level.hasChunk(center.getX() >> 4, center.getZ() >> 4)) {
			return;
		}
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				double dist = Math.hypot(dx, dz);
				if (dist > radius + 0.3D) {
					continue;
				}
				if (dist > radius * 0.65D && rng.nextDouble() > 0.55D) {
					continue;
				}
				int x = center.getX() + dx;
				int z = center.getZ() + dz;
				int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
				if (Math.abs(topY - center.getY()) > 4) {
					continue;
				}
				BlockPos pos = new BlockPos(x, topY, z);
				if (level.getBlockEntity(pos) != null) {
					continue;
				}
				BlockState bs = level.getBlockState(pos);
				Block replacement = grayReplacementFor(bs.getBlock());
				if (replacement != null) {
					level.setBlock(pos, replacement.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}

	private static Block grayReplacementFor(Block block) {
		if (block == Blocks.GRASS_BLOCK || block == Blocks.MYCELIUM) {
			return XishenBlocks.GRAY_GRASS_BLOCK;
		}
		if (block == Blocks.DIRT || block == Blocks.COARSE_DIRT || block == Blocks.PODZOL || block == Blocks.ROOTED_DIRT) {
			return XishenBlocks.GRAY_DIRT;
		}
		if (block == Blocks.STONE || block == Blocks.ANDESITE || block == Blocks.DIORITE
				|| block == Blocks.GRANITE || block == Blocks.DEEPSLATE) {
			return XishenBlocks.GRAY_STONE;
		}
		if (block == Blocks.GRAVEL || block == Blocks.SAND || block == Blocks.RED_SAND) {
			return XishenBlocks.GRAY_GRAVEL;
		}
		return null;
	}

	private static void applyLocalConvergenceAura(ServerLevel overworld, GrayConvergenceSavedData.Breach b) {
		Holder<MobEffect> erosionHolder = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(XishenMod.GRAY_EROSION);
		double auraRad = 7.0D + b.threatLevel * 2.0D;
		for (ServerPlayer player : overworld.players()) {
			if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
				continue;
			}
			double dSq = player.position().distanceToSqr(
					b.overworldPos.getX() + 0.5D, b.overworldPos.getY() + 1.0D, b.overworldPos.getZ() + 0.5D);
			if (dSq > auraRad * auraRad) {
				continue;
			}
			int lv = PathAttachments.get(player).chosenLevel();
			boolean domainProtected = PathDomainManager.isProtectedByOwnDomain(player);

			// 凡人贴近交汇点承受轻微精神压迫（原著：目睹灰界交汇产生精神恍惚）
			if (lv == 0 && !domainProtected) {
				player.addEffect(new MobEffectInstance(erosionHolder, 50, 0, true, false, true));
				player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 45, 0, true, false, false));
			}
			// 禁忌之海交汇伴随原著极寒海风（4 阶或展开领域免疫）
			if ("forbidden_sea".equals(b.regionId) && lv < 4 && !domainProtected) {
				player.setTicksFrozen(Math.min(player.getTicksRequiredToFreeze() + 30, player.getTicksFrozen() + 14));
			}
		}
	}

	// =========================================================================
	// 4. 灾厄入侵波次与击杀削弱稳定度
	// =========================================================================

	private static void spawnCalamityWave(ServerLevel overworld, GrayConvergenceSavedData.Breach b) {
		RandomSource rng = overworld.getRandom();
		int maxTierNear = highestPathTierNear(overworld, b.overworldPos, 96.0D);
		int count = switch (b.threatLevel) {
			case 1 -> 2 + rng.nextInt(2); // 2~3
			case 2 -> 3 + rng.nextInt(2); // 3~4
			default -> 4 + rng.nextInt(2); // 4~5
		};

		boolean isFinalWave = b.wavesRemaining == 1;
		for (int i = 0; i < count; i++) {
			EntityType<? extends Mob> type = pickWaveMobType(b.regionId, b.threatLevel, isFinalWave && i == 0, maxTierNear, rng);
			if (type == null) {
				continue;
			}
			double angle = rng.nextDouble() * Math.PI * 2.0D;
			double dist = 1.5D + rng.nextDouble() * 3.5D;
			double sx = b.overworldPos.getX() + 0.5D + Math.cos(angle) * dist;
			double sz = b.overworldPos.getZ() + 0.5D + Math.sin(angle) * dist;
			int sy = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(sx), (int) Math.floor(sz));
			if (Math.abs(sy - b.overworldPos.getY()) > 6) {
				sy = b.overworldPos.getY() + 1;
			}

			Mob mob = type.create(overworld);
			if (mob == null) {
				continue;
			}
			mob.moveTo(sx, sy + 0.2D, sz, rng.nextFloat() * 360.0F, 0.0F);
			mob.addTag("xishen_from_breach");
			mob.addTag(b.entityTag());
			overworld.addFreshEntity(mob);
			overworld.sendParticles(ParticleTypes.LARGE_SMOKE, sx, sy + 0.8D, sz, 10, 0.4, 0.5, 0.4, 0.05);
		}
		overworld.playSound(null, b.overworldPos, SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 0.8F, 0.6F);
	}

	private static EntityType<? extends Mob> pickWaveMobType(
			String regionId, int level, boolean eliteSlot, int maxPlayerTier, RandomSource rng) {
		boolean allowApex = eliteSlot && level == 3 && maxPlayerTier >= 6 && rng.nextDouble() < 0.35D;
		return switch (regionId) {
			case "ghost_abyss" -> {
				if (allowApex) {
					CalamitySpec[] lords = {
							CalamitySpec.VENOM_LORD_CENTIPEDE, CalamitySpec.VENOM_LORD_TOAD,
							CalamitySpec.VENOM_LORD_GECKO, CalamitySpec.VENOM_LORD_SCORPION,
							CalamitySpec.VENOM_LORD_SERPENT
					};
					yield XishenEntities.getCalamity(lords[rng.nextInt(lords.length)]);
				}
				if (level == 1) {
					yield rng.nextDouble() < 0.55D
							? XishenEntities.ABYSS_SHADOW_BUG
							: XishenEntities.getCalamity(CalamitySpec.SHADOW_CENTIPEDE);
				}
				if (level == 2) {
					if (eliteSlot) {
						yield rng.nextBoolean()
								? XishenEntities.getCalamity(CalamitySpec.SHADOW_SCORPION)
								: XishenEntities.getCalamity(CalamitySpec.CENTIPEDE_BROODMOTHER);
					}
					yield rng.nextDouble() < 0.65D
							? XishenEntities.getCalamity(CalamitySpec.SHADOW_CENTIPEDE)
							: XishenEntities.ABYSS_SHADOW_BUG;
				}
				if (eliteSlot) {
					yield rng.nextBoolean()
							? XishenEntities.getCalamity(CalamitySpec.SHADOW_PYTHON)
							: XishenEntities.getCalamity(CalamitySpec.SHADOW_TOAD);
				}
				yield rng.nextDouble() < 0.45D
						? XishenEntities.getCalamity(CalamitySpec.SHADOW_SCORPION)
						: XishenEntities.getCalamity(CalamitySpec.SHADOW_CENTIPEDE);
			}
			case "forbidden_sea" -> {
				// 主世界陆地交汇避免刷出纯水生鱼搁浅，优先电光飞鱼/游荡诡影/禁忌咒文巨人
				if (allowApex) {
					yield XishenEntities.getCalamity(CalamitySpec.CURSED_SEA_GIANT);
				}
				if (level == 1) {
					yield XishenEntities.GRAY_MIST_WRAITH;
				}
				yield rng.nextDouble() < 0.70D
						? XishenEntities.getCalamity(CalamitySpec.THUNDER_FLYING_FISH)
						: XishenEntities.GRAY_MIST_WRAITH;
			}
			case "sigh_plain" -> {
				if (allowApex) {
					yield XishenEntities.getCalamity(CalamitySpec.SIGH_BONE_BEHEMOTH);
				}
				if (level == 1) {
					yield XishenEntities.SIGH_BONE_HOUND;
				}
				if (level == 2) {
					if (eliteSlot) {
						yield rng.nextBoolean()
								? XishenEntities.getCalamity(CalamitySpec.BONE_EAGLE)
								: XishenEntities.getCalamity(CalamitySpec.BONE_STEED);
					}
					yield XishenEntities.SIGH_BONE_HOUND;
				}
				if (eliteSlot) {
					yield XishenEntities.getCalamity(CalamitySpec.SIGH_BONE_LION);
				}
				yield rng.nextBoolean()
						? XishenEntities.getCalamity(CalamitySpec.BONE_EAGLE)
						: XishenEntities.getCalamity(CalamitySpec.BONE_STEED);
			}
			case "rot_forest" -> {
				if (allowApex) {
					yield XishenEntities.getCalamity(CalamitySpec.ROT_FLESH_WILLOW);
				}
				if (level == 1) {
					yield rng.nextBoolean()
							? XishenEntities.ROT_FLESH_STALK
							: XishenEntities.getCalamity(CalamitySpec.FLESH_TENDRIL);
				}
				if (eliteSlot || (level == 3 && rng.nextDouble() < 0.5D)) {
					yield XishenEntities.getCalamity(CalamitySpec.ROT_FLESH_PUMPKIN);
				}
				yield XishenEntities.ROT_FLESH_STALK;
			}
			case "vain_range" -> {
				if (allowApex) {
					yield XishenEntities.getCalamity(CalamitySpec.VAIN_STITCHED_BEHEMOTH);
				}
				yield rng.nextBoolean()
						? XishenEntities.VAIN_HOLLOW_SKIN
						: XishenEntities.getCalamity(CalamitySpec.VAIN_WEASEL_SKIN);
			}
			default -> {
				if (level >= 2 && (eliteSlot || rng.nextDouble() < 0.45D)) {
					yield XishenEntities.getCalamity(CalamitySpec.BLACKFIRE_LIZARD);
				}
				yield XishenEntities.GRAY_MIST_WRAITH;
			}
		};
	}

	private static void onEntityDeath(LivingEntity entity, DamageSource source) {
		if (!entity.getTags().contains("xishen_from_breach")) {
			return;
		}
		if (!(entity.level() instanceof ServerLevel sl)) {
			return;
		}
		MinecraftServer server = sl.getServer();
		GrayConvergenceSavedData data = GrayConvergenceSavedData.get(server);
		for (GrayConvergenceSavedData.Breach b : new ArrayList<>(data.breaches())) {
			if (entity.getTags().contains(b.entityTag())) {
				int tier = Math.max(1, calamityTierOf(entity));
				int drain = Math.min(28, 10 + tier * 3);
				ServerPlayer killer = source.getEntity() instanceof ServerPlayer sp ? sp : null;
				weakenBreach(server, b, drain, killer, false);
				break;
			}
		}
	}

	/** 削弱交汇点稳定度；返回 0=无效，1=已削弱，2=已彻底封堵 */
	private static int weakenBreach(
			MinecraftServer server, GrayConvergenceSavedData.Breach b, int amount, ServerPlayer actor, boolean playSealFx) {
		GrayConvergenceSavedData data = GrayConvergenceSavedData.get(server);
		if (!data.breaches().contains(b)) {
			return 0;
		}
		b.stability = Math.max(0, b.stability - amount);
		data.setDirty();

		ServerLevel overworld = server.overworld();
		if (playSealFx) {
			overworld.sendParticles(ParticleTypes.END_ROD,
					b.overworldPos.getX() + 0.5D, b.overworldPos.getY() + 1.4D, b.overworldPos.getZ() + 0.5D,
					28, 1.2, 1.2, 1.2, 0.12);
			overworld.playSound(null, b.overworldPos, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9F, 1.3F);
		}
		if (b.stability <= 0) {
			data.breaches().remove(b);
			data.setDirty();
			closeBreach(server, b, true, actor);
			return 2;
		}
		return 1;
	}

	private static void closeBreach(
			MinecraftServer server, GrayConvergenceSavedData.Breach b, boolean sealedEarly, ServerPlayer primarySealer) {
		removeBossBar(b.id);
		ServerLevel overworld = server.overworld();
		ServerLevel grayLevel = server.getLevel(GrayRealmTicker.GRAY_REALM);

		if (overworld.hasChunk(b.overworldPos.getX() >> 4, b.overworldPos.getZ() >> 4)) {
			overworld.sendParticles(sealedEarly ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.WHITE_ASH,
					b.overworldPos.getX() + 0.5D, b.overworldPos.getY() + 1.5D, b.overworldPos.getZ() + 0.5D,
					42, 1.4, 1.4, 1.4, 0.18);
			overworld.playSound(null, b.overworldPos,
					sealedEarly ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.PORTAL_AMBIENT,
					SoundSource.AMBIENT, 1.0F, sealedEarly ? 1.25F : 0.7F);
		}

		String regionZh = regionDisplayZh(b.regionId);
		if (sealedEarly) {
			int xpReward = 45 * b.threatLevel;
			int profReward = 8 * b.threatLevel;
			Set<UUID> rewarded = new HashSet<>();
			for (ServerPlayer p : overworld.players()) {
				if (p.blockPosition().distSqr(b.overworldPos) <= 48.0D * 48.0D) {
					rewardSealer(p, regionZh, xpReward, profReward);
					rewarded.add(p.getUUID());
				}
			}
			if (primarySealer != null && !rewarded.contains(primarySealer.getUUID())) {
				rewardSealer(primarySealer, regionZh, xpReward, profReward);
			}
		} else {
			for (ServerPlayer p : overworld.players()) {
				if (p.blockPosition().distSqr(b.overworldPos) <= 128.0D * 128.0D) {
					p.sendSystemMessage(Component.translatable("message.xishen.convergence.healed", regionZh)
							.withStyle(ChatFormatting.GRAY));
				}
			}
			if (grayLevel != null) {
				for (ServerPlayer p : grayLevel.players()) {
					if (p.blockPosition().distSqr(b.grayRealmPos) <= 160.0D * 160.0D) {
						p.sendSystemMessage(Component.translatable("message.xishen.convergence.exit_closed", regionZh)
								.withStyle(ChatFormatting.RED));
					}
				}
			}
		}
	}

	private static void rewardSealer(ServerPlayer player, String regionZh, int xp, int prof) {
		player.giveExperiencePoints(xp);
		PathData pd = PathAttachments.get(player);
		PathType targetPath = pd.hasChosenPath() ? pd.chosenPath() : PathType.BING;
		PathProficiency.gain(player, targetPath, prof);
		player.sendSystemMessage(Component.translatable("message.xishen.convergence.sealed",
				regionZh, xp, Component.translatable(targetPath.translationKey()), prof)
				.withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
	}

	// =========================================================================
	// 5. 主世界 ↔ 灰界双向穿越（蓄力 1 秒防误触 + 落地防摔）
	// =========================================================================

	private static void tickPlayerPortalTravel(
			MinecraftServer server, ServerLevel overworld, ServerLevel grayLevel,
			GrayConvergenceSavedData data, long now) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!player.isAlive() || player.isSpectator()) {
				PORTAL_DWELL.remove(player.getUUID());
				continue;
			}
			if (now < PORTAL_COOLDOWN.getOrDefault(player.getUUID(), 0L)) {
				PORTAL_DWELL.remove(player.getUUID());
				continue;
			}

			ResourceKey<Level> dim = player.level().dimension();
			if (dim.equals(Level.OVERWORLD)) {
				GrayConvergenceSavedData.Breach inside = findBreachPlayerStandingIn(data, player, false);
				if (inside != null) {
					int dwell = PORTAL_DWELL.getOrDefault(player.getUUID(), 0) + 5;
					if (dwell >= 20) {
						PORTAL_DWELL.remove(player.getUUID());
						PORTAL_COOLDOWN.put(player.getUUID(), now + 100L);
						teleportToGrayRealm(player, grayLevel, inside);
					} else {
						PORTAL_DWELL.put(player.getUUID(), dwell);
						player.displayClientMessage(Component.translatable("message.xishen.convergence.entering_gray",
								regionDisplayZh(inside.regionId)).withStyle(ChatFormatting.GRAY), true);
					}
				} else {
					PORTAL_DWELL.remove(player.getUUID());
				}
			} else if (dim.equals(GrayRealmTicker.GRAY_REALM)) {
				GrayConvergenceSavedData.Breach inside = findBreachPlayerStandingIn(data, player, true);
				GrayConvergenceSavedData.ReturnVortex insideRv = inside == null ? findReturnVortexPlayerStandingIn(data, player) : null;
				if (inside != null || insideRv != null) {
					int dwell = PORTAL_DWELL.getOrDefault(player.getUUID(), 0) + 5;
					if (dwell >= 20) {
						PORTAL_DWELL.remove(player.getUUID());
						PORTAL_COOLDOWN.put(player.getUUID(), now + 100L);
						BlockPos exitPos = inside != null
								? inside.overworldPos
								: resolveOverworldReturnPos(overworld, player);
						teleportToOverworld(player, overworld, exitPos);
					} else {
						PORTAL_DWELL.put(player.getUUID(), dwell);
						player.displayClientMessage(Component.translatable("message.xishen.convergence.returning_overworld")
								.withStyle(ChatFormatting.AQUA), true);
					}
				} else {
					PORTAL_DWELL.remove(player.getUUID());
				}
			}
		}
	}

	private static GrayConvergenceSavedData.Breach findBreachPlayerStandingIn(
			GrayConvergenceSavedData data, ServerPlayer player, boolean inGray) {
		for (GrayConvergenceSavedData.Breach b : data.breaches()) {
			BlockPos pos = inGray ? b.grayRealmPos : b.overworldPos;
			double dx = player.getX() - (pos.getX() + 0.5D);
			double dz = player.getZ() - (pos.getZ() + 0.5D);
			double dy = Math.abs(player.getY() - pos.getY());
			if (dx * dx + dz * dz <= 2.3D * 2.3D && dy <= 3.5D) {
				return b;
			}
		}
		return null;
	}

	private static GrayConvergenceSavedData.ReturnVortex findReturnVortexPlayerStandingIn(
			GrayConvergenceSavedData data, ServerPlayer player) {
		for (GrayConvergenceSavedData.ReturnVortex rv : data.returnVortexes()) {
			BlockPos pos = rv.grayPos;
			double dx = player.getX() - (pos.getX() + 0.5D);
			double dz = player.getZ() - (pos.getZ() + 0.5D);
			double dy = Math.abs(player.getY() - pos.getY());
			if (dx * dx + dz * dz <= 2.4D * 2.4D && dy <= 3.8D) {
				return rv;
			}
		}
		return null;
	}

	private static void teleportToGrayRealm(ServerPlayer player, ServerLevel grayLevel, GrayConvergenceSavedData.Breach b) {
		grayLevel.getChunk(b.grayRealmPos.getX() >> 4, b.grayRealmPos.getZ() >> 4);
		ensureGrayLandingPad(grayLevel, b.grayRealmPos);
		player.teleportTo(grayLevel,
				b.grayRealmPos.getX() + 0.5D,
				b.grayRealmPos.getY() + 0.6D,
				b.grayRealmPos.getZ() + 0.5D,
				player.getYRot(), player.getXRot());
		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false, false));
		player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, true, false, false));
		player.playNotifySound(SoundEvents.PORTAL_TRAVEL, SoundSource.AMBIENT, 0.7F, 0.75F);
		player.sendSystemMessage(Component.translatable("message.xishen.convergence.arrived_gray",
				regionDisplayZh(b.regionId)).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
	}

	private static void teleportToOverworld(ServerPlayer player, ServerLevel overworld, BlockPos targetPos) {
		BlockPos safe = snapToOverworldSurface(overworld, targetPos);
		player.teleportTo(overworld,
				safe.getX() + 0.5D, safe.getY() + 0.5D, safe.getZ() + 0.5D,
				player.getYRot(), player.getXRot());
		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false, false));
		player.playNotifySound(SoundEvents.PORTAL_TRAVEL, SoundSource.AMBIENT, 0.7F, 1.15F);
		player.sendSystemMessage(Component.translatable("message.xishen.convergence.arrived_overworld")
				.withStyle(ChatFormatting.AQUA));
	}

	private static BlockPos resolveOverworldReturnPos(ServerLevel overworld, ServerPlayer player) {
		BlockPos respawn = player.getRespawnPosition();
		if (respawn != null && player.getRespawnDimension().equals(Level.OVERWORLD)) {
			return respawn;
		}
		return overworld.getSharedSpawnPos();
	}

	// =========================================================================
	// 6. 近距离进度条与安全选址辅助
	// =========================================================================

	private static void updateBossBar(ServerLevel overworld, ServerLevel grayLevel, GrayConvergenceSavedData.Breach b) {
		ServerBossEvent bar = BREACH_BARS.computeIfAbsent(b.id, id -> {
			BossEvent.BossBarColor color = b.threatLevel >= 3 ? BossEvent.BossBarColor.RED
					: (b.threatLevel == 2 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.WHITE);
			return new ServerBossEvent(Component.empty(), color, BossEvent.BossBarOverlay.NOTCHED_10);
		});

		int secs = Math.max(0, b.remainingTicks / 20);
		String timeText = String.format("%02d:%02d", secs / 60, secs % 60);
		bar.setName(Component.literal("灰界交汇 · " + regionDisplayZh(b.regionId)
				+ " [" + threatLabelZh(b.threatLevel, b.pureRift) + "]  稳定 " + b.stability + "%  余 " + timeText));
		bar.setProgress(Math.max(0.0F, Math.min(1.0F, b.stability / 100.0F)));

		Set<ServerPlayer> desired = new HashSet<>();
		for (ServerPlayer p : overworld.players()) {
			if (p.blockPosition().distSqr(b.overworldPos) <= 64.0D * 64.0D) {
				desired.add(p);
			}
		}
		for (ServerPlayer p : grayLevel.players()) {
			if (p.blockPosition().distSqr(b.grayRealmPos) <= 64.0D * 64.0D) {
				desired.add(p);
			}
		}
		for (ServerPlayer existing : new ArrayList<>(bar.getPlayers())) {
			if (!desired.contains(existing)) {
				bar.removePlayer(existing);
			}
		}
		for (ServerPlayer p : desired) {
			if (!bar.getPlayers().contains(p)) {
				bar.addPlayer(p);
			}
		}
	}

	private static void removeBossBar(UUID id) {
		ServerBossEvent bar = BREACH_BARS.remove(id);
		if (bar != null) {
			bar.removeAllPlayers();
		}
	}

	private static String normalizeRegion(String requested, ServerLevel overworld, BlockPos pos) {
		if (requested != null && ALL_REGIONS.contains(requested)) {
			return requested;
		}
		RandomSource rng = overworld.getRandom();
		// 寒带/积雪群系小幅偏向「禁忌之海」（原著极光界域极寒呼应禁忌之海）
		Holder<Biome> biome = overworld.getBiome(pos);
		if (biome.is(BiomeTags.SPAWNS_SNOW_FOXES) && rng.nextDouble() < 0.45D) {
			return "forbidden_sea";
		}
		return ALL_REGIONS.get(rng.nextInt(ALL_REGIONS.size()));
	}

	private static BlockPos resolveGrayRealmAnchor(ServerLevel grayLevel, String regionId, RandomSource rng) {
		GrayRealmLayout layout = null;
		if (grayLevel.getChunkSource().getGenerator().getBiomeSource() instanceof GrayRealmBiomeSource src) {
			layout = src.layout(grayLevel.getChunkSource().randomState().sampler());
		}
		int gx = 0;
		int gz = 0;
		if (layout != null) {
			GrayRealmLayout.PlacedRegion pr = layout.regionById(regionId);
			if (pr != null) {
				double jitter = Math.min(90.0D, pr.radius() * 0.25D);
				double ang = rng.nextDouble() * Math.PI * 2.0D;
				gx = (int) Math.round(pr.centerX() + Math.cos(ang) * jitter);
				gz = (int) Math.round(pr.centerZ() + Math.sin(ang) * jitter);
			} else {
				// 灰雾带：寻找靠近 1100 格半径的非区域位置
				for (int attempt = 0; attempt < 16; attempt++) {
					double ang = rng.nextDouble() * Math.PI * 2.0D;
					double r = 950.0D + rng.nextDouble() * 450.0D;
					int tx = (int) Math.round(Math.cos(ang) * r);
					int tz = (int) Math.round(Math.sin(ang) * r);
					if (layout.sampleRegion(tx, tz).region() == null) {
						gx = tx;
						gz = tz;
						break;
					}
				}
			}
		}
		grayLevel.getChunk(gx >> 4, gz >> 4);
		int gy = grayLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
		if (gy < 65) {
			gy = 66;
		}
		BlockPos pos = new BlockPos(gx, gy, gz);
		ensureGrayLandingPad(grayLevel, pos);
		return pos;
	}

	private static void ensureGrayLandingPad(ServerLevel grayLevel, BlockPos pos) {
		BlockPos below = pos.below();
		BlockState centerBelow = grayLevel.getBlockState(below);
		if (centerBelow.getCollisionShape(grayLevel, below).isEmpty() || !centerBelow.getFluidState().isEmpty()) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					BlockPos pad = below.offset(dx, 0, dz);
					BlockState cur = grayLevel.getBlockState(pad);
					if (cur.getCollisionShape(grayLevel, pad).isEmpty() || !cur.getFluidState().isEmpty()) {
						grayLevel.setBlock(pad, XishenBlocks.GRAY_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
					}
				}
			}
		}
	}

	private static BlockPos snapToOverworldSurface(ServerLevel overworld, BlockPos raw) {
		overworld.getChunk(raw.getX() >> 4, raw.getZ() >> 4);
		int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, raw.getX(), raw.getZ());
		y = Math.max(overworld.getMinBuildHeight() + 4, Math.min(overworld.getMaxBuildHeight() - 6, y));
		return new BlockPos(raw.getX(), y, raw.getZ());
	}

	private static BlockPos findSafeOpenSurface(ServerLevel overworld, BlockPos origin, int minDist, int maxDist) {
		RandomSource rng = overworld.getRandom();
		for (int attempt = 0; attempt < 20; attempt++) {
			double ang = rng.nextDouble() * Math.PI * 2.0D;
			double dist = minDist + rng.nextDouble() * (maxDist - minDist);
			int x = origin.getX() + (int) Math.round(Math.cos(ang) * dist);
			int z = origin.getZ() + (int) Math.round(Math.sin(ang) * dist);
			if (!overworld.hasChunk(x >> 4, z >> 4)) {
				continue;
			}
			int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			BlockPos pos = new BlockPos(x, y, z);
			BlockPos below = pos.below();
			BlockState ground = overworld.getBlockState(below);
			if (ground.getCollisionShape(overworld, below).isEmpty() || !ground.getFluidState().isEmpty()) {
				continue;
			}
			if (!overworld.getFluidState(pos).isEmpty()) {
				continue;
			}
			// 避开有箱子/熔炉/床等方块实体的玩家基地核心
			if (hasBlockEntityNearby(overworld, pos, 5)) {
				continue;
			}
			return pos;
		}
		return null;
	}

	private static boolean hasBlockEntityNearby(ServerLevel level, BlockPos center, int radius) {
		for (int dx = -radius; dx <= radius; dx += 2) {
			for (int dy = -2; dy <= 2; dy += 2) {
				for (int dz = -radius; dz <= radius; dz += 2) {
					if (level.getBlockEntity(center.offset(dx, dy, dz)) != null) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private static boolean hasLoadedPlayerNear(ServerLevel level, BlockPos pos, double radius) {
		double rSq = radius * radius;
		for (ServerPlayer p : level.players()) {
			if (p.blockPosition().distSqr(pos) <= rSq) {
				return true;
			}
		}
		return false;
	}

	private static int highestPathTierNear(ServerLevel level, BlockPos pos, double radius) {
		int max = 0;
		double rSq = radius * radius;
		for (ServerPlayer p : level.players()) {
			if (p.blockPosition().distSqr(pos) <= rSq) {
				int lv = PathAttachments.get(p).chosenLevel();
				if (lv > max) {
					max = lv;
				}
			}
		}
		return max;
	}
}
