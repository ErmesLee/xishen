package com.xishen.world;

import com.xishen.XishenMod;
import com.xishen.path.PathAttachments;
import com.xishen.path.PathData;
import com.xishen.path.PathRoute;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * 灰界环境侵蚀驱动：每秒扫描灰界内的活物并按地带与神道阶位施加对应效果。
 *
 * <p>严格贴合《我不是戏神》原著灰界规则对抗设定：
 * <pre>
 *   0 阶（凡人）            完整承受灰蚀（区域 0 级、常规灰雾 1~3 级 + 失明；边界 0~4 级 + 黑暗 + 失明）
 *   1~3 阶（初阶超凡）      灰蚀等级 -1（五大实体区域 0 级基础灰蚀豁免；常规灰雾仍侵蚀并失明）
 *   4~5 阶（四阶觉醒领域）  灰蚀等级 -2，豁免常规灰雾失明（可在常规灰雾穿梭作战，深雾仍慢蚀）
 *   6~8 阶（高阶魁首级）    神道规则护体，完全豁免常规灰蚀与灰雾失明（边界灰雾依旧强制侵蚀）
 *   9 阶（半神/神道自证）   常规灰蚀全豁免；踏入边界灰雾时强行压低 2 级边界侵蚀并免除失明（仍受边界黑暗与高阶压制）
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

	/** 该实体是否免疫普通灰蚀（含 6~9 阶高阶神道规则护体） */
	public static boolean isImmune(LivingEntity entity) {
		if (entity.getType().is(GRAY_IMMUNE) || entity.getTags().contains(IMMUNE_SCOREBOARD_TAG)) {
			return true;
		}
		if (entity instanceof Player player) {
			return PathAttachments.get(player).chosenLevel() >= 6;
		}
		return false;
	}

	/** 计算玩家在灰界中对普通灰蚀的等级减免（0阶=0，1-3阶=1，4-5阶=2，6-9阶=完全免疫） */
	public static int erosionReductionForLevel(int chosenLevel) {
		if (chosenLevel >= 6) {
			return 99;
		}
		if (chosenLevel >= 4) {
			return 2;
		}
		if (chosenLevel >= 1) {
			return 1;
		}
		return 0;
	}

	/** 玩家是否豁免常规灰雾失明（4 阶觉醒领域起豁免） */
	public static boolean resistsFogBlindness(int chosenLevel) {
		return chosenLevel >= 4;
	}

	/** 九阶半神对边界灰雾的侵蚀压制（削减 2 级但绝不完全豁免） */
	public static int effectiveEdgeErosionLevel(int rawEdgeLevel, int chosenLevel) {
		if (chosenLevel >= 9) {
			return Math.max(0, rawEdgeLevel - 2);
		}
		return rawEdgeLevel;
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

			int chosenLevel = 0;
			PathRoute chosenRoute = null;
			if (living instanceof Player player) {
				PathData data = PathAttachments.get(player);
				chosenLevel = data.chosenLevel();
				chosenRoute = data.chosenRoute();
			}

			// 巫神道·祭司 8 阶【逆蚀化盾】：在灰界中每 5 秒将灰界侵蚀反转为临时吸收护盾
			if (living instanceof ServerPlayer sp && chosenRoute == PathRoute.WU_JISI && chosenLevel >= 8
					&& level.getGameTime() % 100L == 0L) {
				float maxShield = chosenLevel >= 9 ? 16.0F : 10.0F;
				if (sp.getAbsorptionAmount() < maxShield) {
					sp.setAbsorptionAmount(Math.min(maxShield, sp.getAbsorptionAmount() + 2.0F));
				}
			}

			// ① 边界灰雾带：无视常规豁免，强制挂「灰蚀：边界」+ 黑暗（九阶半神可削减 2 级并免失明）
			double fromCenter = GrayRealmLayout.distanceFromCenter(x, z);
			if (fromCenter > GrayRealmRegions.WORLD_RADIUS) {
				int rawEdge = (int) Math.min(4, (fromCenter - GrayRealmRegions.WORLD_RADIUS) / GrayRealmRegions.EDGE_LEVEL_STEP);
				int edgeLevel = effectiveEdgeErosionLevel(rawEdge, chosenLevel);
				living.addEffect(new MobEffectInstance(
						BuiltInRegistries.MOB_EFFECT.wrapAsHolder(XishenMod.GRAY_EROSION_EDGE),
						REFRESH_DURATION, edgeLevel, true, false, true));
				living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, REFRESH_DURATION, 0, true, false, true));
				if (chosenLevel < 9) {
					living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, REFRESH_DURATION, 0, true, false, true));
				}
				continue;
			}

			// ② 灰界原生生物 / 6~9 阶神道规则护体：完全豁免常规灰蚀
			if (isImmune(living)) {
				continue;
			}

			// ③ 区域 / 常规灰雾带：按神道阶位结算灰蚀抗性
			int rawErosion = worldLayout.erosionLevel(x, z);
			int effectiveErosion = rawErosion - erosionReductionForLevel(chosenLevel);
			if (effectiveErosion >= 0) {
				living.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(XishenMod.GRAY_EROSION),
						REFRESH_DURATION, effectiveErosion, true, false, true));
			}

			if ((rawErosion > 0 || biome.is(FOG_BIOME)) && !resistsFogBlindness(chosenLevel)) {
				living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, REFRESH_DURATION, 0, true, false, true));
			}
		}
	}
}
