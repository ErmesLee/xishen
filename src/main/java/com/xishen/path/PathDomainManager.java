package com.xishen.path;

import com.xishen.XishenMod;
import com.xishen.entity.PuppetEntity;
import com.xishen.world.GrayConvergenceManager;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 四阶「神道领域」（V 键）运行时管理器：
 * <ul>
 *   <li>4 阶初解（半径 9 格，持续 10 秒）→ 7 阶强化（半径 12 格，持续 12 秒）→ 9 阶半神领域（半径 16 格，持续 15 秒，双倍压制）</li>
 *   <li>每 10 tick（0.5 秒）绘制独特原版粒子法阵环与内部异象，并结算领域法则压制</li>
 *   <li>支持全部 34 条原著路径的专属领域机制（如【卡】、【审判庭】、【无间炼狱】、【弥留之国】、【万物绣国】、【天元棋域】、【山岳重压域】、【天象雷域】、【倾城幻域】等）</li>
 * </ul>
 */
public final class PathDomainManager {
	private PathDomainManager() {
	}

	private static final class ActiveDomain {
		final UUID ownerUuid;
		final ResourceKey<Level> dimension;
		final Vec3 center;
		final PathRoute route;
		final int pathLevel;
		final double radius;
		int remainingTicks;

		ActiveDomain(UUID ownerUuid, ResourceKey<Level> dimension, Vec3 center,
				PathRoute route, int pathLevel, double radius, int durationTicks) {
			this.ownerUuid = ownerUuid;
			this.dimension = dimension;
			this.center = center;
			this.route = route;
			this.pathLevel = pathLevel;
			this.radius = radius;
			this.remainingTicks = durationTicks;
		}
	}

	private static final Map<UUID, ActiveDomain> ACTIVE_DOMAINS = new ConcurrentHashMap<>();

	public static void register() {
		ServerTickEvents.END_WORLD_TICK.register(PathDomainManager::onWorldTick);
	}

	public static void forget(UUID uuid) {
		ACTIVE_DOMAINS.remove(uuid);
	}

	public static int remainingTicks(UUID uuid) {
		ActiveDomain d = ACTIVE_DOMAINS.get(uuid);
		return d == null ? 0 : Math.max(0, d.remainingTicks);
	}

	/** 玩家当前是否正展开任意四阶/高阶领域且身处其中 */
	public static boolean isProtectedByOwnDomain(ServerPlayer player) {
		ActiveDomain d = ACTIVE_DOMAINS.get(player.getUUID());
		if (d == null || d.remainingTicks <= 0 || !d.dimension.equals(player.level().dimension())) {
			return false;
		}
		return player.position().distanceToSqr(d.center) <= (d.radius + 3.0) * (d.radius + 3.0);
	}

	/** 玩家是否正身处任意有效【弥留之国】领域中（原著：群体不死特性） */
	public static boolean isInLingeringRealm(ServerPlayer player) {
		for (ActiveDomain d : ACTIVE_DOMAINS.values()) {
			if (d.remainingTicks > 0
					&& d.route.domainStyle() == PathRoute.DomainStyle.LINGERING_REALM
					&& d.dimension.equals(player.level().dimension())
					&& player.position().distanceToSqr(d.center) <= d.radius * d.radius) {
				return true;
			}
		}
		return false;
	}

	/** 展开一条新的四阶/高阶神道领域，返回持续 tick 数 */
	public static int deployDomain(ServerPlayer player, PathRoute route, int lv) {
		double radius = lv >= 9 ? 16.0 : (lv >= 7 ? 12.0 : 9.0);
		int duration = lv >= 9 ? 300 : (lv >= 7 ? 240 : 200); // 10s / 12s / 15s
		ActiveDomain domain = new ActiveDomain(
				player.getUUID(), player.level().dimension(), player.position(),
				route, lv, radius, duration);
		ACTIVE_DOMAINS.put(player.getUUID(), domain);

		ServerLevel sl = player.serverLevel();
		// 展开瞬间的震撼光柱与音效
		spawnRing(sl, domain.center, radius, primaryParticle(route.domainStyle()), 48);
		sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.8, 1.5, 0.8, 0.15);
		sl.playSound(null, player.getX(), player.getY(), player.getZ(),
				lv >= 9 ? SoundEvents.END_PORTAL_SPAWN : SoundEvents.BEACON_ACTIVATE,
				SoundSource.PLAYERS, 0.9F, lv >= 9 ? 1.15F : 1.3F);

		String domainTitle = route.skillName(4);
		String prefix = lv >= 9 ? "【半神领域 · " + domainTitle + "】" : "【四阶领域 · " + domainTitle + "】";
		player.sendSystemMessage(Component.translatable("message.xishen.skill.domain_cast", prefix, (int) radius)
				.withStyle(lv >= 9 ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
		// 四阶及以上领域可镇压并削弱附近的灰界交汇点
		GrayConvergenceManager.onDomainDeployed(player, route, lv);
		return duration;
	}

	private static void onWorldTick(ServerLevel sl) {
		if (ACTIVE_DOMAINS.isEmpty()) {
			return;
		}
		long now = sl.getGameTime();
		Iterator<Map.Entry<UUID, ActiveDomain>> it = ACTIVE_DOMAINS.entrySet().iterator();
		while (it.hasNext()) {
			ActiveDomain d = it.next().getValue();
			if (!d.dimension.equals(sl.dimension())) {
				continue;
			}
			d.remainingTicks--;
			ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(d.ownerUuid);
			if (owner == null || !owner.isAlive() || owner.level() != sl) {
				it.remove();
				continue;
			}

			// 每 10 tick (0.5秒) 渲染粒子法阵并运行领域规则
			if (d.remainingTicks % 10 == 0) {
				tickDomainVisualsAndRules(sl, owner, d, now);
			}

			if (d.remainingTicks <= 0) {
				onDomainExpire(sl, owner, d);
				it.remove();
			}
		}
	}

	private static void tickDomainVisualsAndRules(ServerLevel sl, ServerPlayer owner, ActiveDomain d, long now) {
		ParticleOptions ringParticle = primaryParticle(d.route.domainStyle());
		spawnRing(sl, d.center, d.radius, ringParticle, d.pathLevel >= 9 ? 40 : 28);

		// 弈·棋魂【天元棋域】额外画出 7x7 棋盘网格粒子
		if (d.route.domainStyle() == PathRoute.DomainStyle.TENGEN_BOARD && d.remainingTicks % 20 == 0) {
			double step = (d.radius * 1.4) / 6.0;
			double startX = d.center.x - d.radius * 0.7;
			double startZ = d.center.z - d.radius * 0.7;
			for (int i = 0; i < 7; i += 2) {
				for (int j = 0; j < 7; j += 2) {
					sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, startX + i * step, d.center.y + 0.25, startZ + j * step,
							1, 0, 0, 0, 0);
				}
			}
		}

		// 每 20 tick (1 秒) 结算一次核心伤害/增益规则，避免伤害过频导致卡顿
		if (d.remainingTicks % 20 != 0) {
			return;
		}

		AABB box = new AABB(
				d.center.x - d.radius, d.center.y - 5.0, d.center.z - d.radius,
				d.center.x + d.radius, d.center.y + 8.0, d.center.z + d.radius);
		List<LivingEntity> enemies = sl.getEntitiesOfClass(LivingEntity.class, box,
				e -> e != owner && e.isAlive() && isHostileTarget(owner, e));
		List<LivingEntity> allies = sl.getEntitiesOfClass(LivingEntity.class, box,
				e -> e.isAlive() && (e == owner || e instanceof Player || (e instanceof PuppetEntity p && p.isOwnedBy(owner.getUUID()))));

		int lv = d.pathLevel;
		double scale = PathEffects.powerCurve(lv);
		float tickDmg = (float) (4.0 + 18.0 * scale); // 4阶 ~12.5/秒，9阶半神 ~26/秒！

		// 领域内拥有者通用护体增益
		boolean ownerInside = owner.position().distanceToSqr(d.center) <= d.radius * d.radius + 9.0;
		if (ownerInside) {
			owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 35, lv >= 9 ? 2 : 1, true, false, false));
		}

		switch (d.route.domainStyle()) {
			case OPERA_CUT -> {
				// 【卡】：定格万象，强力定身所有敌人，自己极速爆发
				if (ownerInside) {
					owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 2, true, false, false));
					owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 35, lv >= 8 ? 2 : 1, true, false, false));
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 5));
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 2));
					e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.75F, true);
				}
			}
			case OPERA_STAGE -> {
				// 【刀马戏台】：敌人越多战意越高，强力伤害+吸血
				int crowd = Math.min(8, enemies.size());
				if (ownerInside) {
					owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 35, Math.min(3, 1 + crowd / 3), true, false, false));
				}
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * (0.75F + crowd * 0.08F), false);
				}
				if (!enemies.isEmpty()) {
					owner.heal(Math.min(6.0F, 1.0F + crowd * 0.6F));
				}
			}
			case LION_FORTUNE -> {
				// 【吉凶占】：狮魂震慑虚弱敌人，友军获幸运+抗性+跳跃
				if (ownerInside) {
					owner.addEffect(new MobEffectInstance(MobEffects.LUCK, 40, 2, true, false, false));
					owner.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 1, true, false, false));
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 2));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 1));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.85F, true);
				}
			}
			case MIRROR_HOUSE -> {
				// 【镜屋幻域】：致盲迷惑 + 镜刃高频切割
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.95F, true);
					sl.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY() + 1.0, e.getZ(), 1, 0, 0, 0, 0);
				}
			}
			case JUDGEMENT_COURT -> {
				// 【审判庭】：定罪发光虚弱 + 神圣裁决真伤
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0));
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 2));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.15F, true);
					sl.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 2.2, e.getZ(), 4, 0.1, 0.6, 0.1, 0.02);
				}
			}
			case AVICI_INFERNO -> {
				// 【无间炼狱】：修罗火海重伤灼烧 + 嗜血回复
				for (LivingEntity e : enemies) {
					e.igniteForSeconds(4);
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.30F, true);
					sl.sendParticles(ParticleTypes.FLAME, e.getX(), e.getY() + 1.0, e.getZ(), 8, 0.3, 0.4, 0.3, 0.05);
				}
				if (!enemies.isEmpty()) {
					owner.heal(Math.min(8.0F, enemies.size() * 1.2F));
				}
			}
			case HUNTING_GROUND -> {
				// 【目野猎场】：全敌显形流血减速 + 极速狩猎
				if (ownerInside) {
					owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 2, true, false, false));
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 2));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.05F, false);
				}
			}
			case ZHIGE_DOMAIN -> {
				// 【止戈之域】（八阶檀心）：强行压制域内一切兵刃杀意并开启反震护盾
				if (ownerInside) {
					PathCombatHandler.grantKarmaShield(owner.getUUID(), now + 35L);
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 45, 4));
					e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 45, 3));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 2));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.75F, true);
				}
			}
			case WANYU_DOMAIN -> {
				// 【万御兵域】：切割拆解周遭砖石凝成百吨巨手持续碾压敌群
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
					e.push(0, -0.55, 0);
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.20F, false);
					sl.sendParticles(ParticleTypes.EXPLOSION, e.getX(), e.getY() + 0.6, e.getZ(), 1, 0.2, 0.2, 0.2, 0);
				}
			}
			case AREA_THEFT -> {
				// 【范围盗取】：抽走域内敌怪生命与正面状态
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.90F, true);
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 1));
					for (MobEffectInstance eff : new ArrayList<>(e.getActiveEffects())) {
						if (eff.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
							owner.addEffect(new MobEffectInstance(eff.getEffect(), Math.min(300, eff.getDuration()), eff.getAmplifier()));
							e.removeEffect(eff.getEffect());
							break;
						}
					}
				}
				if (!enemies.isEmpty()) {
					owner.heal(Math.min(7.0F, 1.5F + enemies.size() * 0.9F));
				}
			}
			case CORPSE_DOMAIN -> {
				// 【尸骸法域】：凋零吸骸叠吸收盾
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.WITHER, 45, lv >= 8 ? 2 : 1));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.95F, true);
				}
				if (!enemies.isEmpty()) {
					float cap = 10.0F + lv * 2.0F;
					owner.setAbsorptionAmount(Math.min(cap, owner.getAbsorptionAmount() + 2.0F));
				}
			}
			case BLOOD_THEATER -> {
				// 【血屠手术室】：解构血肉疯狂回血
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.25F, true);
					sl.sendParticles(ParticleTypes.CRIMSON_SPORE, e.getX(), e.getY() + 1.0, e.getZ(), 8, 0.3, 0.4, 0.3, 0.04);
				}
				if (!enemies.isEmpty()) {
					owner.heal(Math.min(10.0F, 2.5F + enemies.size() * 1.4F));
				}
			}
			case NEEDLE_SANCTUARY -> {
				// 【针雨杏林】：银针齐射伤敌 + 治疗友军
				for (LivingEntity ally : allies) {
					ally.heal(2.5F + lv * 0.5F);
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.POISON, 50, 2));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 2));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.95F, true);
				}
			}
			case LINGERING_REALM -> {
				// 【弥留之国】（原著核心机制）：一经开启无法移动且不具备任何杀伤力，但赋予域内全员【群体不死】+ 强力回生与灰界污染净化
				owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 6, true, false, false));
				owner.setDeltaMovement(0.0, Math.min(0.0, owner.getDeltaMovement().y), 0.0);
				for (LivingEntity ally : allies) {
					ally.heal(4.5F + lv * 0.9F);
					ally.removeEffect(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.wrapAsHolder(XishenMod.GRAY_EROSION));
					ally.removeEffect(MobEffects.POISON);
					ally.removeEffect(MobEffects.WITHER);
					ally.removeEffect(MobEffects.BLINDNESS);
					ally.removeEffect(MobEffects.CONFUSION);
					sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, ally.getX(), ally.getY() + 1.0, ally.getZ(), 3, 0.3, 0.4, 0.3, 0.02);
				}
			}
			case EMBROIDERY_KINGDOM -> {
				// 【万物绣国】：彩丝禁锢切割全场
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.10F, true);
					sl.sendParticles(ParticleTypes.CRIMSON_SPORE, e.getX(), e.getY() + 1.0, e.getZ(), 6, 0.4, 0.5, 0.4, 0.04);
				}
			}
			case PANORAMA_FRAME -> {
				// 【万象取景】：灰度定格致盲冻结敌怪
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 45, 0));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 5));
					e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.85F, true);
				}
			}
			case INK_SCROLL_DOMAIN -> {
				// 【绘卷画域】：水墨减速致盲 + 玩家轻身免投射物
				if (ownerInside) {
					PathCombatHandler.grantProjectileImmunity(owner.getUUID(), now + 35L);
					owner.heal(2.0F);
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.90F, true);
				}
			}
			case TENGEN_BOARD -> {
				// 【天元棋域】：标出气尽弱点并减速，收阵时引爆提子斩杀
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 45, 0));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 2));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.85F, true);
				}
				if (!enemies.isEmpty()) {
					PathCombatHandler.markWeakpoint(owner.getUUID(), enemies.get(0).getUUID());
				}
			}
			case CARD_TABLE -> {
				// 【生死牌桌】：随机高额命运打击与护盾暴击
				PathCombatHandler.grantGuaranteedCrits(owner.getUUID(), 1);
				for (LivingEntity e : enemies) {
					float mult = 0.7F + sl.getRandom().nextFloat() * 1.1F;
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * mult, true);
				}
			}
			case PITCHPOT_ARENA -> {
				// 【投壶礼域】：自动降下精准破甲箭矢打击域内敌怪
				int shots = Math.min(lv >= 8 ? 5 : 3, enemies.size());
				for (int i = 0; i < shots; i++) {
					LivingEntity target = enemies.get(i);
					Arrow arrow = new Arrow(sl, owner, new ItemStack(Items.ARROW), null);
					arrow.setPos(target.getX(), target.getY() + 6.5, target.getZ());
					arrow.shoot(0, -1.0, 0, 2.6F, 0.5F);
					arrow.setBaseDamage(4.0 + lv * 1.6);
					arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
					sl.addFreshEntity(arrow);
				}
			}
			case INTERLAYER_DOMAIN -> {
				// 【空间夹层】（原著弈道·躲猫猫）：隐匿自身并随机抽离域内敌怪给予虚空偷袭
				if (ownerInside) {
					owner.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 35, 0, true, false, false));
					owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 2, true, false, false));
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 45, 0));
					if (e instanceof Mob m) {
						m.setTarget(null);
					}
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.95F, true);
				}
			}
			case LAW_POEM_DOMAIN -> {
				// 【律法诗域】：金色文气镇压定身虚弱+清己身负面
				if (ownerInside && lv >= 7) {
					for (MobEffectInstance eff : new ArrayList<>(owner.getActiveEffects())) {
						if (eff.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
							owner.removeEffect(eff.getEffect());
						}
					}
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 3));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.05F, true);
				}
			}
			case LETTER_SPACE -> {
				// 【尺素空间域】：空间拉扯汇聚中心 + 虚空真伤
				for (LivingEntity e : enemies) {
					Vec3 pull = d.center.subtract(e.position()).normalize().scale(0.35);
					e.push(pull.x, 0.1, pull.z);
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.0F, true);
				}
			}
			case MOUNTAIN_PRESSURE -> {
				// 【山岳重压域】：千钧重压无法跳跃 + 持续压伤
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
					e.push(0, -0.6, 0);
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.15F, false);
				}
			}
			case HEAVEN_SLAY_DOMAIN -> {
				// 【伐天战域】：霸体狂战 + 震击雷爆
				if (ownerInside) {
					owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 35, lv >= 8 ? 3 : 2, true, false, false));
				}
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.25F, false);
					sl.sendParticles(ParticleTypes.EXPLOSION, e.getX(), e.getY() + 0.8, e.getZ(), 1, 0, 0, 0, 0);
				}
			}
			case STORM_DOMAIN -> {
				// 【天象雷域】：每轮精准召雷劈击域内最多 3 名敌怪
				int bolts = Math.min(lv >= 8 ? 4 : 2, enemies.size());
				for (int i = 0; i < bolts; i++) {
					LivingEntity target = enemies.get(i);
					LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
					if (bolt != null) {
						bolt.moveTo(target.getX(), target.getY(), target.getZ());
						bolt.setVisualOnly(true);
						sl.addFreshEntity(bolt);
					}
					PathCombatHandler.dealExtraPathDamage(owner, target, tickDmg * 1.45F, true);
				}
			}
			case FERTILE_DOMAIN -> {
				// 【厚土生机域】：催熟作物 + 巨额地脉护盾 + 击退敌怪
				BlockPos cPos = BlockPos.containing(d.center);
				for (int tries = 0; tries < 8; tries++) {
					BlockPos rp = cPos.offset(sl.getRandom().nextInt(13) - 6, sl.getRandom().nextInt(3) - 1, sl.getRandom().nextInt(13) - 6);
					BlockState bs = sl.getBlockState(rp);
					if (bs.getBlock() instanceof CropBlock crop && !crop.isMaxAge(bs)) {
						sl.setBlock(rp, crop.getStateForAge(crop.getMaxAge()), 3);
						sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, rp.getX() + 0.5, rp.getY() + 0.5, rp.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.02);
					}
				}
				if (ownerInside) {
					owner.heal(3.0F + lv * 0.5F);
					owner.setAbsorptionAmount(Math.min(12.0F + lv * 2.0F, owner.getAbsorptionAmount() + 2.0F));
				}
				for (LivingEntity e : enemies) {
					Vec3 out = e.position().subtract(d.center).normalize().scale(0.5);
					e.push(out.x, 0.2, out.z);
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.70F, false);
				}
			}
			case STITCH_WORKSHOP -> {
				// 【缝合工坊域】：丝线锁敌 + 持续修补玩家装备与回血
				if (ownerInside) {
					owner.heal(2.5F + lv * 0.4F);
					repairStack(owner.getMainHandItem(), 4);
					for (ItemStack armor : owner.getArmorSlots()) {
						repairStack(armor, 4);
					}
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.95F, true);
				}
			}
			case MECHANISM_DOMAIN -> {
				// 【百工机关域】：浮空机关自动齐射破甲箭
				int shots = Math.min(lv >= 8 ? 5 : 3, enemies.size());
				for (int i = 0; i < shots; i++) {
					LivingEntity target = enemies.get(i);
					Vec3 origin = d.center.add(0, 3.2, 0);
					Vec3 dir = target.getEyePosition().subtract(origin).normalize();
					Arrow arrow = new Arrow(sl, owner, new ItemStack(Items.ARROW), null);
					arrow.setPos(origin.x, origin.y, origin.z);
					arrow.shoot(dir.x, dir.y, dir.z, 2.8F, 1.0F);
					arrow.setBaseDamage(4.5 + lv * 1.5);
					arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
					sl.addFreshEntity(arrow);
				}
			}
			case PUPPET_THEATER -> {
				// 【傀儡剧场域】：强化域内木偶狂暴并强控敌怪互殴
				for (LivingEntity ally : allies) {
					if (ally instanceof PuppetEntity) {
						ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 45, 2));
						ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 2));
						ally.heal(4.0F);
					}
				}
				provokeInfighting(enemies);
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.85F, true);
				}
			}
			case PAPER_PHANTOM_DOMAIN -> {
				// 【纸人百鬼域】：漫天纸刃割裂 + 轻身极速
				if (ownerInside) {
					owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 2, true, false, false));
				}
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 1.05F, true);
					sl.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 1.0, e.getZ(), 6, 0.4, 0.5, 0.4, 0.08);
				}
			}
			case SPIRIT_ALTAR -> {
				// 【幽冥祭坛域】：魂火焚敌（亡灵双倍）+ 吸收护盾
				for (LivingEntity e : enemies) {
					float mult = e.getType().is(EntityTypeTags.UNDEAD) ? 1.85F : 1.05F;
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * mult, true);
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 1));
					sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + 1.0, e.getZ(), 6, 0.3, 0.5, 0.3, 0.05);
				}
				if (!enemies.isEmpty()) {
					owner.setAbsorptionAmount(Math.min(12.0F + lv * 2.0F, owner.getAbsorptionAmount() + 2.0F));
				}
			}
			case MIASMA_DOMAIN -> {
				// 【万蛊瘴域】：叠剧毒+凋零+汲血
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 2));
					e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 2));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.95F, true);
				}
				if (!enemies.isEmpty()) {
					owner.heal(Math.min(7.0F, 1.5F + enemies.size() * 0.9F));
				}
			}
			case BAGUA_DOMAIN -> {
				// 【八卦窥天域】：32 格显形 + 持续赋必暴
				AABB wide = box.inflate(16.0);
				for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, wide, e -> e != owner && e.isAlive() && e instanceof Enemy)) {
					foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0));
				}
				PathCombatHandler.grantGuaranteedCrits(owner.getUUID(), 1);
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.85F, true);
				}
			}
			case FATE_LINES_DOMAIN -> {
				// 【命线棋局域】：挂因果反伤盾 + 因果重压
				if (ownerInside) {
					PathCombatHandler.grantKarmaShield(owner.getUUID(), now + 35L);
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 2));
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.95F, true);
				}
			}
			case MAOHUA_TIME_GAP -> {
				// 【卯花时刻】（原著娼神道·刺客领域）：撕开时间间隙，极度滞缓冰封域内敌方时间流速！
				if (ownerInside) {
					owner.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 35, 0, true, false, false));
					owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 2, true, false, false));
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 7));
					e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 40, 4));
					e.setDeltaMovement(0.0, Math.min(0.0, e.getDeltaMovement().y * 0.1), 0.0);
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.95F, true);
				}
			}
			case QUNCHANG_FREEZE -> {
				// 【群娼】（原著无形定格领域）：令域内所有敌怪如提线木偶般瞬间彻底僵硬定格并失去反抗能力！
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 7));
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 45, 3));
					e.setDeltaMovement(0.0, Math.min(0.0, e.getDeltaMovement().y), 0.0);
					if (e instanceof Mob mob && mob.getMaxHealth() < 260.0F) {
						mob.setTarget(null);
					}
					PathCombatHandler.dealExtraPathDamage(owner, e, tickDmg * 0.85F, true);
				}
				if (!enemies.isEmpty()) {
					owner.heal(Math.min(6.0F, 1.0F + enemies.size() * 0.7F));
				}
			}
		}
	}

	private static void onDomainExpire(ServerLevel sl, ServerPlayer owner, ActiveDomain d) {
		// 弈·棋魂【天元棋域】收阵瞬间引爆「提子斩杀」
		if (d.route.domainStyle() == PathRoute.DomainStyle.TENGEN_BOARD) {
			AABB box = new AABB(
					d.center.x - d.radius, d.center.y - 5.0, d.center.z - d.radius,
					d.center.x + d.radius, d.center.y + 8.0, d.center.z + d.radius);
			List<LivingEntity> enemies = sl.getEntitiesOfClass(LivingEntity.class, box,
					e -> e != owner && e.isAlive() && isHostileTarget(owner, e));
			float burst = (float) (18.0 + d.pathLevel * 5.0);
			for (LivingEntity e : enemies) {
				PathCombatHandler.dealExtraPathDamage(owner, e, burst, true);
				sl.sendParticles(ParticleTypes.EXPLOSION, e.getX(), e.getY() + 1.0, e.getZ(), 2, 0.3, 0.3, 0.3, 0.0);
			}
			sl.playSound(null, d.center.x, d.center.y, d.center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 1.3F);
		}
	}

	public static void provokeInfighting(List<LivingEntity> enemies) {
		if (enemies.size() < 2) {
			return;
		}
		for (int i = 0; i < enemies.size(); i++) {
			if (enemies.get(i) instanceof Mob mob && mob.getMaxHealth() < 120.0F) {
				LivingEntity other = enemies.get((i + 1) % enemies.size());
				if (other != mob && other.isAlive()) {
					mob.setTarget(other);
				}
			}
		}
	}

	public static boolean isHostileTarget(ServerPlayer owner, LivingEntity candidate) {
		if (candidate instanceof PuppetEntity p && p.isOwnedBy(owner.getUUID())) {
			return false;
		}
		if (candidate instanceof Enemy) {
			return true;
		}
		if (candidate instanceof Mob mob && mob.getTarget() == owner) {
			return true;
		}
		return false;
	}

	private static void spawnRing(ServerLevel sl, Vec3 center, double radius, ParticleOptions particle, int points) {
		for (int i = 0; i < points; i++) {
			double angle = (Math.PI * 2.0 * i) / points;
			double px = center.x + Math.cos(angle) * radius;
			double pz = center.z + Math.sin(angle) * radius;
			sl.sendParticles(particle, px, center.y + 0.25, pz, 1, 0.05, 0.12, 0.05, 0.0);
		}
	}

	private static ParticleOptions primaryParticle(PathRoute.DomainStyle style) {
		return switch (style) {
			case OPERA_CUT, OPERA_STAGE, BLOOD_THEATER, AVICI_INFERNO, EMBROIDERY_KINGDOM -> ParticleTypes.CRIMSON_SPORE;
			case LION_FORTUNE, JUDGEMENT_COURT, LAW_POEM_DOMAIN, BAGUA_DOMAIN, ZHIGE_DOMAIN -> ParticleTypes.END_ROD;
			case LINGERING_REALM, FERTILE_DOMAIN, NEEDLE_SANCTUARY -> ParticleTypes.HAPPY_VILLAGER;
			case SPIRIT_ALTAR, CORPSE_DOMAIN -> ParticleTypes.SOUL_FIRE_FLAME;
			case STORM_DOMAIN, HEAVEN_SLAY_DOMAIN -> ParticleTypes.ELECTRIC_SPARK;
			case INK_SCROLL_DOMAIN, MAOHUA_TIME_GAP, INTERLAYER_DOMAIN -> ParticleTypes.SQUID_INK;
			case QUNCHANG_FREEZE -> ParticleTypes.HEART;
			case MIASMA_DOMAIN -> ParticleTypes.WARPED_SPORE;
			case WANYU_DOMAIN -> ParticleTypes.CRIT;
			default -> ParticleTypes.ENCHANT;
		};
	}

	private static void repairStack(ItemStack stack, int amount) {
		if (!stack.isEmpty() && stack.isDamageableItem() && stack.getDamageValue() > 0) {
			stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
		}
	}
}
