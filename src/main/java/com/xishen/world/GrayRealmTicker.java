package com.xishen.world;

import com.xishen.XishenMod;
import com.xishen.item.OperaRobeItem;
import com.xishen.path.PathAttachments;
import com.xishen.path.PathData;
import com.xishen.path.PathDomainManager;
import com.xishen.path.PathRoute;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.List;

/**
 * 灰界环境规则驱动（对照《我不是戏神》1922 章原著校准）：
 * <ul>
 *   <li><b>灰界精神污染</b>：凡人与低阶行者身处灰界会承受灰界污染（领地内轻度精神压迫不扣血，深入无色荒原后逐步侵蚀生机）</li>
 *   <li><b>人类气息招怪</b>：凡人及 1~5 阶行者若未展开四阶领域护体，在灰界中散发的人类气息会吸引周围灾厄主动围攻</li>
 *   <li><b>禁忌之海极寒冻潮</b>：低阶踏入禁忌之海会持续积蓄极寒冰冻，四阶领域或高阶神道可抵御寒潮</li>
 *   <li><b>神道抗性梯度</b>：1~3 阶减免 1 级污染、4~5 阶减免 2 级且免迷失失明（展开四阶领域期间全免常规污染与寒潮）、6~8 阶神道规则护体全免常规污染与气息招怪、9 阶半神削弱边界无色深渊侵蚀</li>
 * </ul>
 */
public final class GrayRealmTicker {
	private GrayRealmTicker() {
	}

	public static final ResourceKey<Level> GRAY_REALM = ResourceKey.create(Registries.DIMENSION, XishenMod.id("gray_realm"));

	/** 灰界豁免：32 种灰界原生生物加入此标签后不吃普通灰界污染（边界除外） */
	public static final TagKey<EntityType<?>> GRAY_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, XishenMod.id("gray_realm_immune"));

	/** 实体记分板标签：拥有此标签后豁免普通灰界污染 */
	public static final String IMMUNE_SCOREBOARD_TAG = "xishen_gray_immune";

	public static final ResourceKey<Biome> REGION_BIOME = ResourceKey.create(Registries.BIOME, XishenMod.id("forbidden_sea"));
	public static final ResourceKey<Biome> FOG_BIOME = ResourceKey.create(Registries.BIOME, XishenMod.id("gray_fog"));
	public static final ResourceKey<Biome> EDGE_BIOME = ResourceKey.create(Registries.BIOME, XishenMod.id("gray_fog_edge"));

	public static final int REFRESH_DURATION = 60;

	public static boolean isImmune(LivingEntity entity) {
		if (entity.getType().is(GRAY_IMMUNE) || entity.getTags().contains(IMMUNE_SCOREBOARD_TAG)) {
			return true;
		}
		if (entity instanceof Player player) {
			return PathAttachments.get(player).chosenLevel() >= 6;
		}
		return PathAttachments.getMobPath(entity).tier() >= 6;
	}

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

	public static boolean resistsFogBlindness(int chosenLevel) {
		return chosenLevel >= 4;
	}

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
		long gameTime = level.getGameTime();
		if (gameTime % 20L != 0L) {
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
			if (living instanceof Player player && (player.isCreative() || player.isSpectator())) {
				continue;
			}
			double x = living.getX();
			double z = living.getZ();
			Holder<Biome> biome = level.getBiome(living.blockPosition());

			int chosenLevel = 0;
			PathRoute chosenRoute = null;
			boolean domainProtected = false;
			if (living instanceof Player player) {
				PathData data = PathAttachments.get(player);
				chosenLevel = data.chosenLevel();
				chosenRoute = data.chosenRoute();
				if (player instanceof ServerPlayer sp) {
					domainProtected = PathDomainManager.isProtectedByOwnDomain(sp);
				}
			}

			// 巫神道·祭司 8 阶【逆污化盾】：在灰界中每 5 秒将灰界污染反转为临时吸收护盾
			if (living instanceof ServerPlayer sp && chosenRoute == PathRoute.WU_JISI && chosenLevel >= 8
					&& gameTime % 100L == 0L) {
				float maxShield = chosenLevel >= 9 ? 16.0F : 10.0F;
				if (sp.getAbsorptionAmount() < maxShield) {
					sp.setAbsorptionAmount(Math.min(maxShield, sp.getAbsorptionAmount() + 2.0F));
				}
			}

			// ① 无色深渊边界（超出 3000 格）：强制侵蚀与黑暗（九阶半神削减 2 级并免失明）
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

			// ② 禁忌之海极寒冻潮：低阶（<4阶）且未开领域护体时承受极寒冻霜（水中翻倍）
			if (living instanceof ServerPlayer sp && biome.is(REGION_BIOME) && chosenLevel < 4 && !domainProtected) {
				int addFreeze = sp.isInWater() ? 42 : 24;
				sp.setTicksFrozen(Math.min(180, sp.getTicksFrozen() + addFreeze));
				if (gameTime % 40L == 0L) {
					level.sendParticles(ParticleTypes.SNOWFLAKE, sp.getX(), sp.getY() + 1.2, sp.getZ(),
							6, 0.8, 0.6, 0.8, 0.02);
				}
			}

			// 陈伶彩蛋：极低概率抽中【扭曲戏神道】且身披戏袍时，在无色灰界保留猩红色彩并威慑震退游荡灾厄气息锁定
			boolean crimsonEasterEgg = living instanceof ServerPlayer sp
					&& chosenRoute == PathRoute.XI_NIUQU
					&& OperaRobeItem.isWearing(sp);
			if (crimsonEasterEgg && gameTime % 40L == 0L) {
				level.sendParticles(ParticleTypes.CRIMSON_SPORE, living.getX(), living.getY() + 1.0, living.getZ(),
						5, 0.4, 0.6, 0.4, 0.02);
			}

			// ③ 原著「人类气息吸引灾厄围攻」：6 阶以下且未身处自身领域护体（且未触发扭曲戏神道戏袍彩蛋）时，每 3 秒吸引周围游荡灰界灾厄锁定
			if (living instanceof ServerPlayer sp && chosenLevel < 6 && !domainProtected && !crimsonEasterEgg && gameTime % 60L == 0L) {
				double attractRadius = chosenLevel == 0 ? 34.0 : 22.0;
				List<Monster> nearbyMobs = level.getEntitiesOfClass(Monster.class,
						sp.getBoundingBox().inflate(attractRadius),
						m -> m.isAlive() && m.getTarget() == null && m.getType().is(GRAY_IMMUNE));
				int alerted = 0;
				for (Monster mob : nearbyMobs) {
					if (mob.distanceToSqr(sp) <= 324.0 || mob.hasLineOfSight(sp)) {
						mob.setTarget(sp);
						alerted++;
						if (alerted >= 4) {
							break;
						}
					}
				}
			}

			// ④ 灰界原生生物 / 6~9 阶神道规则护体 / 自身四阶领域内：完全豁免常规灰界污染
			if (isImmune(living) || domainProtected) {
				continue;
			}

			// ⑤ 常规灰界污染结算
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
