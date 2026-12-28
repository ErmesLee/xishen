package com.xishen.world;

import com.xishen.XishenMod;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * 灰界环境侵蚀驱动：每秒扫描灰界内的活物并按地带施加对应效果。
 *
 * <pre>
 *   区域内（禁忌之海 / 鬼嘲深渊等）   普通灰蚀 0 级
 *   常规灰雾带                        普通灰蚀 1~3 级 + 失明（豁免有效）
 *   边界（超出 WORLD_RADIUS）         「灰蚀：边界」0~4 级 + 失明 + 黑暗（无视一切豁免）
 * </pre>
 *
 * <pre>
 * ============================ 扩展效果插入点 ============================
 *   位置 A：拿到 biome 之后、任何分支之前     → 灰界全部活物（含免疫与边界）
 *   位置 B：边界分支内部、continue 之前       → 仅超出地图半径的活物
 *   位置 C：isImmune(...) 判断之后            → 未被豁免的活物
 *   位置 D：普通灰蚀旁边                      → 区域 + 灰雾带且未被豁免的活物
 * ========================================================================
 * </pre>
 */
public final class GrayRealmTicker {
	private GrayRealmTicker() {
	}

	public static final ResourceKey<Level> GRAY_REALM = ResourceKey.create(Registries.DIMENSION, XishenMod.id("gray_realm"));

	/** 灰界豁免：实体类型加入此标签后不吃普通灰蚀（边界仍强制侵蚀） */
	public static final TagKey<EntityType<?>> GRAY_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, XishenMod.id("gray_realm_immune"));

	/** 实体记分板标签：拥有此标签后豁免普通灰蚀（边界除外） */
	public static final String IMMUNE_SCOREBOARD_TAG = "xishen_gray_immune";

	/** 灰界群系键常量 */
	public static final ResourceKey<Biome> REGION_BIOME = ResourceKey.create(Registries.BIOME, XishenMod.id("forbidden_sea"));
	public static final ResourceKey<Biome> FOG_BIOME = ResourceKey.create(Registries.BIOME, XishenMod.id("gray_fog"));
	public static final ResourceKey<Biome> EDGE_BIOME = ResourceKey.create(Registries.BIOME, XishenMod.id("gray_fog_edge"));

	/** 每次刷新持续时间（60 tick = 3 秒，离开灰界后自然消散） */
	public static final int REFRESH_DURATION = 60;

	/** 该实体是否免疫普通灰蚀 */
	public static boolean isImmune(LivingEntity entity) {
		return entity.getType().is(GRAY_IMMUNE) || entity.getTags().contains(IMMUNE_SCOREBOARD_TAG);
	}

	public static void init() {
		ServerTickEvents.END_WORLD_TICK.register(GrayRealmTicker::onWorldTick);
	}

	private static GrayRealmLayout layoutOf(ServerLevel level) {
		if (level.getChunkSource().getGenerator().getBiomeSource() instanceof GrayRealmBiomeSource source) {
			return source.layout(level.getChunkSource().randomState().sampler());
		}
		return null;
	}

	private static void onWorldTick(ServerLevel level) {
		if (!level.dimension().equals(GRAY_REALM)) {
			return;
		}
		if (level.getGameTime() % 20L != 0L) {
			return;
		}
		GrayRealmLayout worldLayout = layoutOf(level);
		if (worldLayout == null) {
			return;
		}

		for (Entity entity : level.getAllEntities()) {
			if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
				continue;
			}
			// 创造 / 旁观模式玩家豁免全部灰界环境效果
			if (living instanceof Player player && (player.isCreative() || player.isSpectator())) {
				continue;
			}
			double x = living.getX();
			double z = living.getZ();
			Holder<Biome> biome = level.getBiome(living.blockPosition());

			// ========================= 位置 A =========================
			// 所有灰界活物（含免疫、含边界）都会经过这里。
			// =========================================================

			// ① 边界灰雾带：无视豁免，强制挂「灰蚀：边界」+ 黑暗 + 失明
			double fromCenter = GrayRealmLayout.distanceFromCenter(x, z);
			if (fromCenter > GrayRealmRegions.WORLD_RADIUS) {
				int edgeLevel = (int) Math.min(4, (fromCenter - GrayRealmRegions.WORLD_RADIUS) / GrayRealmRegions.EDGE_LEVEL_STEP);
				living.addEffect(new MobEffectInstance(
						BuiltInRegistries.MOB_EFFECT.wrapAsHolder(XishenMod.GRAY_EROSION_EDGE),
						REFRESH_DURATION, edgeLevel, true, false, true));
				living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, REFRESH_DURATION, 0, true, false, true));
				living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, REFRESH_DURATION, 0, true, false, true));
				// ===================== 位置 B =========================
				// 仅超出地图半径的活物会经过这里。
				// ======================================================
				continue;
			}

			// ② 灰界原生生物 / 神道领域：豁免普通灰蚀
			// ===================== 位置 C =============================
			if (isImmune(living)) {
				continue;
			}

			// ③ 区域 / 常规灰雾带：普通灰蚀
			// ===================== 位置 D =============================
			int erosion = worldLayout.erosionLevel(x, z);
			living.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(XishenMod.GRAY_EROSION),
					REFRESH_DURATION, erosion, true, false, true));

			if (erosion > 0 || biome.is(FOG_BIOME)) {
				living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, REFRESH_DURATION, 0, true, false, true));
			}
		}
	}
}
