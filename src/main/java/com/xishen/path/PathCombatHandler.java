package com.xishen.path;

import com.xishen.entity.PuppetEntity;
import com.xishen.item.LockpickItem;
import com.xishen.item.OperaMaskItem;
import com.xishen.item.OperaRobeItem;
import com.xishen.item.XishenItems;
import com.xishen.world.GrayRealmTicker;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 十四神道 × 34 条路径高阶被动与实战战斗总控：
 *
 * <ul>
 *   <li>攻击附带神道特性（破甲真伤、吸血、弱点暴击、背刺断喉、天雷引动、偷取战利品/增益、毒蛊蚀骨等）</li>
 *   <li>受击防御与反制（醒狮/拈星/观星闪避、魔术师切割反击、盲卜因果反噬、巧道反震、偶道 6 阶木偶分伤 50%）</li>
 *   <li>濒死免死替命（嘲戏假死脱壳/灾厄化、血屠嗜血新生/死境涅槃、纸偶师扎纸替命、观星窥天改命）</li>
 *   <li>高频生存被动（开垦者连锁碎矿、稼穑/天司倍产补种、书道/巧道自动缓修装备、通幽/稼穑自愈、蛊巫免毒凋零）</li>
 * </ul>
 */
public final class PathCombatHandler {
	private PathCombatHandler() {
	}

	/** 防止附加真伤/反伤递归触发自身事件 */
	private static final ThreadLocal<Boolean> IN_EXTRA_DAMAGE = ThreadLocal.withInitial(() -> false);
	/** 防止连锁挖矿递归触发方块破坏事件 */
	private static final ThreadLocal<Boolean> IN_VEIN_SMASH = ThreadLocal.withInitial(() -> false);

	/** 免死技能冷却：playerUuid -> 可再次触发的 gameTime */
	private static final Map<UUID, Long> DEATH_DEFY_COOLDOWN = new HashMap<>();
	/** 临时「必暴」标记（如 卜·观星 / 弈·棋魂 / 书·执笔人 主动技触发） */
	private static final Map<UUID, Integer> GUARANTEED_CRITS = new HashMap<>();
	/** 临时「因果反伤护盾」截止 tick */
	private static final Map<UUID, Long> KARMA_SHIELD_UNTIL = new HashMap<>();
	/** 临时「免疫远程投射物」截止 tick（青·漫画家 9 阶等） */
	private static final Map<UUID, Long> PROJECTILE_IMMUNE_UNTIL = new HashMap<>();
	/** 临时「命运庇护」截止 tick（卜·观星 9 阶） */
	private static final Map<UUID, Long> FATE_GUARD_UNTIL = new HashMap<>();
	/** 审判路径连续命中同一目标层数 */
	private static final Map<UUID, ComboTrack> COMBO_TRACKS = new HashMap<>();
	/** 弈·棋魂标记的弱点目标 UUID */
	private static final Map<UUID, UUID> MARKED_WEAKPOINT = new HashMap<>();
	/** 戏·嘲戏 6 阶【渊鬼度】注毒标记 */
	private static final Map<UUID, Integer> YUAN_GUI_STACKS = new HashMap<>();

	private record ComboTrack(UUID targetUuid, int stacks, long lastTick) {
	}

	public static void grantGuaranteedCrits(UUID playerUuid, int charges) {
		GUARANTEED_CRITS.merge(playerUuid, charges, Integer::sum);
	}

	public static void grantKarmaShield(UUID playerUuid, long untilTick) {
		KARMA_SHIELD_UNTIL.put(playerUuid, untilTick);
	}

	public static void grantProjectileImmunity(UUID playerUuid, long untilTick) {
		PROJECTILE_IMMUNE_UNTIL.put(playerUuid, untilTick);
	}

	public static void grantFateGuard(UUID playerUuid, long untilTick) {
		FATE_GUARD_UNTIL.put(playerUuid, untilTick);
	}

	public static void markWeakpoint(UUID playerUuid, UUID targetUuid) {
		MARKED_WEAKPOINT.put(playerUuid, targetUuid);
	}

	public static void forget(UUID uuid) {
		DEATH_DEFY_COOLDOWN.remove(uuid);
		GUARANTEED_CRITS.remove(uuid);
		KARMA_SHIELD_UNTIL.remove(uuid);
		PROJECTILE_IMMUNE_UNTIL.remove(uuid);
		FATE_GUARD_UNTIL.remove(uuid);
		COMBO_TRACKS.remove(uuid);
		MARKED_WEAKPOINT.remove(uuid);
	}

	/** 供外部安全造成附带神道真伤，绝不递归触发战斗事件 */
	public static void dealExtraPathDamage(ServerPlayer attacker, LivingEntity target, float amount, boolean magic) {
		if (amount <= 0.05F || !target.isAlive() || target == attacker) {
			return;
		}
		boolean prev = IN_EXTRA_DAMAGE.get();
		IN_EXTRA_DAMAGE.set(true);
		try {
			int prevInvul = target.invulnerableTime;
			target.invulnerableTime = 0;
			DamageSource ds = magic
					? attacker.damageSources().indirectMagic(attacker, attacker)
					: attacker.damageSources().playerAttack(attacker);
			target.hurt(ds, amount);
			target.invulnerableTime = Math.min(prevInvul, 4);
		} finally {
			IN_EXTRA_DAMAGE.set(prev);
		}
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(PathCombatHandler::onAllowDamage);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(PathCombatHandler::onAfterDamage);
		ServerLivingEntityEvents.ALLOW_DEATH.register(PathCombatHandler::onAllowDeath);
		ServerLivingEntityEvents.AFTER_DEATH.register(PathCombatHandler::onAfterDeath);
		PlayerBlockBreakEvents.AFTER.register(PathCombatHandler::onBlockBroken);
		ServerTickEvents.END_WORLD_TICK.register(PathCombatHandler::onWorldTick);
	}

	// =========================================================================
	// 1. 受击前判定：闪避、瞬移反击、投射物免疫、因果反噬、命运庇护
	// =========================================================================
	private static boolean onAllowDamage(LivingEntity entity, DamageSource source, float amount) {
		if (IN_EXTRA_DAMAGE.get() || !(entity instanceof ServerPlayer player)) {
			return true;
		}
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return true;
		}

		PathData data = PathAttachments.get(player);
		if (!data.hasChosenPath()) {
			return true;
		}
		PathRoute route = data.chosenRoute();
		int lv = data.chosenLevel();
		if (route == null || lv <= 0) {
			return true;
		}
		long now = player.level().getGameTime();
		ServerLevel sl = player.serverLevel();

		// 投射物免疫（青·漫画家 9 阶 / 领域）
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			Long until = PROJECTILE_IMMUNE_UNTIL.get(player.getUUID());
			if (until != null && now <= until) {
				sl.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.0, player.getZ(), 8, 0.3, 0.5, 0.3, 0.05);
				return false;
			}
		}

		// 蛊巫 2 阶【百毒不侵】：完全免疫中毒与凋零伤害
		if (route.passiveTrait() == PathRoute.PassiveTrait.POISON_IMMUNE_LEECH && lv >= 2
				&& (source == player.damageSources().magic() || source == player.damageSources().wither())) {
			return false;
		}

		// 闪避类被动（醒狮、拈星、观星、魔术师）
		double dodgeChance = 0.0;
		switch (route.passiveTrait()) {
			case LION_DODGE -> dodgeChance = lv >= 3 ? (0.10 + lv * 0.03) : 0.0;
			case SHADOW_EVADE -> dodgeChance = (player.isCrouching() ? 0.14 : 0.08) + lv * 0.035;
			case FORESIGHT_DODGE -> dodgeChance = lv >= 3 ? (0.14 + lv * 0.035) : 0.0;
			case BLINK_COUNTER -> dodgeChance = lv >= 3 ? (0.12 + lv * 0.03) : 0.0;
			case WEAKPOINT_MARK -> dodgeChance = lv >= 6 ? (0.10 + (lv - 5) * 0.04) : 0.0;
			default -> {}
		}
		// 卜·观星 9 阶命运庇护期间闪避大幅提升
		Long fateGuard = FATE_GUARD_UNTIL.get(player.getUUID());
		if (fateGuard != null && now <= fateGuard) {
			dodgeChance = Math.max(dodgeChance, 0.65);
		}
		dodgeChance = Math.min(0.68, dodgeChance);

		if (dodgeChance > 0.0 && amount > 0.5F && !source.is(DamageTypeTags.BYPASSES_ARMOR)
				&& player.getRandom().nextDouble() < dodgeChance) {
			sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.4, 0.5, 0.4, 0.08);
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.5F);
			player.displayClientMessage(Component.translatable("message.xishen.combat.dodged", route.skillName(Math.min(lv, 3)))
					.withStyle(ChatFormatting.AQUA), true);

			// 魔术师「移花接木」/ 醒狮「鼓点反震」：闪避后顺势反击攻击者
			if (source.getEntity() instanceof LivingEntity attacker && attacker != player && attacker.isAlive()) {
				if (route.passiveTrait() == PathRoute.PassiveTrait.BLINK_COUNTER
						|| route.passiveTrait() == PathRoute.PassiveTrait.LION_DODGE) {
					float counter = (float) (4.0 + lv * 2.4);
					dealExtraPathDamage(player, attacker, counter, true);
					Vec3 push = attacker.position().subtract(player.position()).normalize().scale(0.8);
					attacker.push(push.x, 0.35, push.z);
				}
			}
			return false;
		}

		// 因果反噬护盾 / 盲卜 3 阶被动反伤（不免疫伤害，但在 ALLOW_DAMAGE 中触发部分减伤+反噬）
		Long karmaUntil = KARMA_SHIELD_UNTIL.get(player.getUUID());
		boolean activeKarma = karmaUntil != null && now <= karmaUntil;
		if ((activeKarma || (route.passiveTrait() == PathRoute.PassiveTrait.KARMA_COUNTER && lv >= 3))
				&& source.getEntity() instanceof LivingEntity attacker && attacker != player && attacker.isAlive()) {
			float reflectRatio = activeKarma ? (0.85F + lv * 0.12F) : (0.25F + lv * 0.08F);
			dealExtraPathDamage(player, attacker, Math.min(80.0F, amount * reflectRatio), true);
			sl.sendParticles(ParticleTypes.ENCHANTED_HIT, attacker.getX(), attacker.getY() + 1.0, attacker.getZ(), 12, 0.4, 0.5, 0.4, 0.1);
			if (activeKarma) {
				// 主动因果盾期间同时大幅减伤（通过回血抵消 60% 伤害）
				player.heal(amount * 0.55F);
			}
		}

		// 偶·提线师 6 阶【替身丝傀】：附近有自己的提线木偶时，木偶替主人分摊 50% 伤害
		if (route.passiveTrait() == PathRoute.PassiveTrait.PUPPET_MASTER && lv >= 6 && amount >= 2.0F) {
			List<PuppetEntity> puppets = sl.getEntitiesOfClass(PuppetEntity.class,
					player.getBoundingBox().inflate(18.0), p -> p.isAlive() && p.isOwnedBy(player.getUUID()) && p.getHealth() > 2.0F);
			if (!puppets.isEmpty()) {
				PuppetEntity guard = puppets.get(0);
				float shared = amount * 0.5F;
				boolean prev = IN_EXTRA_DAMAGE.get();
				IN_EXTRA_DAMAGE.set(true);
				try {
					guard.hurt(source, shared);
				} finally {
					IN_EXTRA_DAMAGE.set(prev);
				}
				player.heal(shared * 0.9F);
				sl.sendParticles(ParticleTypes.END_ROD, guard.getX(), guard.getY() + 1.1, guard.getZ(), 8, 0.3, 0.4, 0.3, 0.04);
			}
		}

		// 巧道 6 阶机关护甲反震
		if (route.passiveTrait() == PathRoute.PassiveTrait.CRAFT_REPAIR_THORNS && lv >= 6
				&& source.getEntity() instanceof LivingEntity attacker && attacker != player && attacker.isAlive()) {
			dealExtraPathDamage(player, attacker, (float) (3.0 + lv * 1.5), false);
		}

		return true;
	}

	// =========================================================================
	// 2. 伤害结算后：触发全部进攻类神道特效（高武压制核心输出！）
	// =========================================================================
	private static void onAfterDamage(LivingEntity target, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
		if (IN_EXTRA_DAMAGE.get() || !target.isAlive() || damageTaken <= 0.1F) {
			return;
		}
		Entity direct = source.getEntity();
		if (!(direct instanceof ServerPlayer player) || target == player) {
			return;
		}
		PathData data = PathAttachments.get(player);
		if (!data.hasChosenPath()) {
			return;
		}
		PathRoute route = data.chosenRoute();
		int lv = data.chosenLevel();
		if (route == null || lv <= 0) {
			return;
		}

		ServerLevel sl = player.serverLevel();
		long now = sl.getGameTime();
		float extraTrueDamage = 0.0F;
		float healAmount = 0.0F;
		boolean isRanged = source.getDirectEntity() instanceof AbstractArrow || source.is(DamageTypeTags.IS_PROJECTILE);

		// 消耗「必暴」充能（观星 / 棋魂）
		Integer crits = GUARANTEED_CRITS.get(player.getUUID());
		if (crits != null && crits > 0) {
			if (crits <= 1) {
				GUARANTEED_CRITS.remove(player.getUUID());
			} else {
				GUARANTEED_CRITS.put(player.getUUID(), crits - 1);
			}
			extraTrueDamage += (float) (damageTaken * (0.65 + lv * 0.12));
			sl.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
					16, 0.4, 0.4, 0.4, 0.25);
		}

		switch (route.passiveTrait()) {
			case AUDIENCE_FURY -> {
				// 京武 / 古今戏心：周围每有 1 个生物（最多算 8 个）增伤 + 入戏爆发（穿戏面/戏袍进一步加成）
				int watchers = Math.min(8, sl.getEntitiesOfClass(LivingEntity.class,
						player.getBoundingBox().inflate(14.0), e -> e != player && e.isAlive()).size());
				extraTrueDamage += (float) (watchers * (0.8 + lv * 0.45));
				if (OperaMaskItem.isWearing(player)) {
					extraTrueDamage += (float) (lv * 1.1);
				}
				if (OperaRobeItem.isWearing(player)) {
					extraTrueDamage += (float) (lv * 0.9);
				}
			}
			case DEATH_DEFY_AUDIENCE -> {
				// 扭曲戏神道 6 阶【渊鬼度】：持续向敌怪注入渊鬼剧毒层数，伤得越深死时吞魂爆发越狠
				if (lv >= 6) {
					int stacks = YUAN_GUI_STACKS.merge(target.getUUID(), 1, (a, b) -> Math.min(10, a + b));
					extraTrueDamage += (float) (stacks * (0.8 + (lv - 5) * 0.55));
					target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, Math.min(3, lv - 5)));
					sl.sendParticles(ParticleTypes.CRIMSON_SPORE, target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.3, 0.4, 0.3, 0.05);
				} else if (lv >= 2 && (OperaMaskItem.isWearing(player) || OperaRobeItem.isWearing(player))) {
					extraTrueDamage += (float) (lv * 1.1);
				}
			}
			case ARMOR_SHRED -> {
				// 审判：连续命中同一目标叠加宗罪破甲真伤
				ComboTrack prev = COMBO_TRACKS.get(player.getUUID());
				int stacks = (prev != null && prev.targetUuid().equals(target.getUUID()) && now - prev.lastTick() <= 100L)
						? Math.min(8, prev.stacks() + 1) : 1;
				COMBO_TRACKS.put(player.getUUID(), new ComboTrack(target.getUUID(), stacks, now));
				extraTrueDamage += (float) (stacks * (0.9 + lv * 0.55));
				if (stacks >= 3 && lv >= 5) {
					target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
				}
			}
			case BLOOD_LIFESTEAL -> {
				// 修罗：高额吸血 + 残血暴怒增伤 + 3 阶扼雷破甲
				float missingRatio = 1.0F - (player.getHealth() / Math.max(1.0F, player.getMaxHealth()));
				extraTrueDamage += (float) (damageTaken * (0.15 + missingRatio * (0.35 + lv * 0.08)));
				healAmount += (float) (damageTaken * (0.14 + lv * 0.025));
				if (lv >= 3 && player.getRandom().nextFloat() < 0.25F) {
					sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.3, 0.5, 0.3, 0.1);
					extraTrueDamage += (float) (lv * 1.6);
				}
			}
			case MARK_EXECUTE -> {
				// 天狼：猎瞳标记发光 + 对半血以下敌怪超高斩杀真伤
				if (lv >= 3) {
					target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
				}
				if (target.getHealth() <= target.getMaxHealth() * 0.45F) {
					extraTrueDamage += (float) (damageTaken * (0.25 + lv * 0.09));
					sl.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0, target.getZ(), 2, 0.2, 0.2, 0.2, 0.0);
				}
			}
			case LOOT_AND_STEAL -> {
				// 借月：顺走经验与生命，5 阶【切割盗取】附带高额切割真伤并盗取目标正面增益
				if (lv >= 5) {
					extraTrueDamage += (float) (lv * 1.8);
					for (MobEffectInstance eff : new ArrayList<>(target.getActiveEffects())) {
						if (eff.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
							player.addEffect(new MobEffectInstance(eff.getEffect(), Math.min(400, eff.getDuration()), eff.getAmplifier()));
							target.removeEffect(eff.getEffect());
							break;
						}
					}
				}
				if (lv >= 6) {
					healAmount += (float) (1.5 + lv * 0.35); // 心蟒噬心
				}
			}
			case DEATH_DEFY_REBIRTH -> {
				// 医·血屠：血肉解构真伤 + 嗜血回血
				extraTrueDamage += (float) (1.5 + lv * 1.4);
				healAmount += (float) (damageTaken * (0.12 + lv * 0.02));
			}
			case VENOM_AND_HEAL -> {
				// 医·针语：封脉缓慢 + 毒针蚀骨
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, Math.min(3, lv / 2)));
				if (lv >= 3) {
					target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, Math.min(3, lv / 2)));
					extraTrueDamage += (float) (lv * 1.1);
				}
				healAmount += 1.0F + lv * 0.25F;
			}
			case SILK_BLEED -> {
				// 青·绣主：彩丝缚魂减速 + 伏魔血图真伤
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, Math.min(3, lv / 2)));
				extraTrueDamage += (float) (1.5 + lv * 1.3);
			}
			case FREEZE_CRIT -> {
				// 青·摄影师：对处于减速/致盲中的目标必出高额爆伤
				if (target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || target.hasEffect(MobEffects.BLINDNESS)) {
					extraTrueDamage += (float) (damageTaken * (0.35 + lv * 0.09));
					sl.sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + 1.0, target.getZ(), 1, 0, 0, 0, 0);
				}
			}
			case WEAKPOINT_MARK -> {
				// 弈·棋魂：击中标记弱点触发气尽暴击
				UUID marked = MARKED_WEAKPOINT.get(player.getUUID());
				if (marked != null && marked.equals(target.getUUID())) {
					extraTrueDamage += (float) (damageTaken * (0.45 + lv * 0.11));
					MARKED_WEAKPOINT.remove(player.getUUID());
					player.playNotifySound(SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 0.9F, 1.6F);
					sl.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 18, 0.4, 0.4, 0.4, 0.2);
				}
			}
			case GAMBLE_CRIT -> {
				// 弈·生死牌：每次攻击命运翻牌（最高 2.5 倍暴击或高额回血）
				float roll = player.getRandom().nextFloat();
				if (roll < 0.35F + lv * 0.03F) {
					extraTrueDamage += (float) (damageTaken * (0.55 + lv * 0.12));
					sl.sendParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY() + 1.0, target.getZ(), 14, 0.3, 0.4, 0.3, 0.2);
				} else if (roll > 0.78F) {
					healAmount += (float) (2.5 + lv * 0.7);
				}
			}
			case RANGED_PRECISION -> {
				// 弈·投壶：远程投射物伤害巨幅翻倍，近战也享急所加伤
				if (isRanged) {
					extraTrueDamage += (float) (damageTaken * (0.50 + lv * 0.14));
					sl.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 14, 0.3, 0.3, 0.3, 0.2);
				} else {
					extraTrueDamage += (float) (lv * 0.9);
				}
			}
			case UNSTOPPABLE_FORCE -> {
				// 力·伐天：破甲真伤 + 暴力击飞
				extraTrueDamage += (float) (2.5 + lv * 2.2);
				if (lv >= 5) {
					Vec3 dir = target.position().subtract(player.position()).normalize();
					target.push(dir.x * (0.5 + lv * 0.08), 0.25 + lv * 0.03, dir.z * (0.5 + lv * 0.08));
				}
			}
			case HARVEST_AND_STORM -> {
				// 黄·天司：攻击概率引落天雷（高阶频率飙升）
				if (lv >= 2 && player.getRandom().nextFloat() < (0.14F + lv * 0.035F)) {
					LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
					if (bolt != null) {
						bolt.moveTo(target.getX(), target.getY(), target.getZ());
						bolt.setVisualOnly(true);
						sl.addFreshEntity(bolt);
					}
					extraTrueDamage += (float) (6.0 + lv * 2.8);
				}
			}
			case NIGHT_GRAY_BOOST -> {
				// 巫·祭司：夜间或灰界高额增伤 + 亡灵双倍魂火伤
				boolean nightOrGray = sl.dimension().equals(GrayRealmTicker.GRAY_REALM) || sl.isNight();
				if (nightOrGray) {
					extraTrueDamage += (float) (damageTaken * (0.25 + lv * 0.06));
				}
				if (target.getType().is(EntityTypeTags.UNDEAD)) {
					extraTrueDamage += (float) (4.0 + lv * 2.4);
					target.igniteForSeconds(4);
					sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.3, 0.4, 0.3, 0.06);
				}
			}
			case POISON_IMMUNE_LEECH -> {
				// 巫·蛊巫：攻击叠剧毒与凋零并血蛊反哺回血
				target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, Math.min(3, lv / 2)));
				if (lv >= 4) {
					target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, Math.min(3, (lv - 2) / 2)));
				}
				extraTrueDamage += (float) (1.2 + lv * 1.1);
				healAmount += (float) (damageTaken * (0.10 + lv * 0.02));
			}
			case BACKSTAB_LETHAL -> {
				// 娼·刺客：背后或潜行攻击触发毁灭性断喉倍伤
				boolean behind = LockpickItem.isBehindTarget(player, target);
				if (behind || player.isCrouching()) {
					double mult = behind ? (0.65 + lv * 0.16) : (0.35 + lv * 0.09);
					extraTrueDamage += (float) (damageTaken * mult);
					sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.3, 0.4, 0.3, 0.15);
				}
			}
			case CHARM_LEECH -> {
				// 娼·群娼：攻击虚弱/失明/未注视自己的敌人暴击吸血
				boolean vulnerable = target.hasEffect(MobEffects.WEAKNESS)
						|| target.hasEffect(MobEffects.BLINDNESS)
						|| (target instanceof Mob m && m.getTarget() != player);
				if (vulnerable) {
					extraTrueDamage += (float) (damageTaken * (0.40 + lv * 0.11));
					healAmount += (float) (damageTaken * (0.18 + lv * 0.025));
					sl.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + 1.2, target.getZ(), 5, 0.3, 0.3, 0.3, 0.05);
				}
			}
			default -> {}
		}

		if (extraTrueDamage > 0.25F) {
			dealExtraPathDamage(player, target, extraTrueDamage, true);
		}
		if (healAmount > 0.25F) {
			player.heal(Math.min(14.0F, healAmount));
		}
	}

	// =========================================================================
	// 3. 濒死免死替命判定（弥留之国群体不死 + 扭曲戏神道、血屠、纸偶师、先知）
	// =========================================================================
	private static boolean onAllowDeath(LivingEntity entity, DamageSource source, float damageAmount) {
		if (!(entity instanceof ServerPlayer player)) {
			return true;
		}
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return true;
		}
		// 优先判定原著医神道【弥留之国】群体不死特性：只要身处任意弥留之国领域中，强制滞魂保命！
		if (PathDomainManager.isInLingeringRealm(player)) {
			player.setHealth(Math.max(6.0F, player.getMaxHealth() * 0.65F));
			player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 8.0F));
			player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 2));
			player.clearFire();
			ServerLevel sl = player.serverLevel();
			sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 32, 0.7, 0.8, 0.7, 0.1);
			sl.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.4F);
			player.sendSystemMessage(Component.translatable("message.xishen.combat.death_defy", "弥留之国 · 群体不死")
					.withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
			return false;
		}
		PathData data = PathAttachments.get(player);
		if (!data.hasChosenPath()) {
			return true;
		}
		PathRoute route = data.chosenRoute();
		int lv = data.chosenLevel();
		if (route == null || lv < 3) {
			return true;
		}

		long now = player.level().getGameTime();
		Long cdUntil = DEATH_DEFY_COOLDOWN.get(player.getUUID());
		if (cdUntil != null && now < cdUntil) {
			return true;
		}

		boolean canTrigger = false;
		String skillLabel = "";
		long cooldownTicks = 2400L; // 默认 120 秒，高阶缩短

		switch (route.passiveTrait()) {
			case DEATH_DEFY_AUDIENCE -> {
				// 扭曲戏神道：3 阶戴戏面/穿戏袍且周围≥1观众，或 5 阶【灾厄戏台】红纸替身免死！
				int audience = player.level().getEntitiesOfClass(LivingEntity.class,
						player.getBoundingBox().inflate(14.0), e -> e != player && e.isAlive()).size();
				if (lv >= 5 || ((OperaMaskItem.isWearing(player) || OperaRobeItem.isWearing(player)) && audience >= 1)) {
					canTrigger = true;
					skillLabel = lv >= 5 ? route.skillName(5) : route.skillName(3);
					cooldownTicks = lv >= 9 ? 900L : (lv >= 7 ? 1400L : 2000L);
				}
			}
			case DEATH_DEFY_REBIRTH -> {
				// 医·血屠：3 阶【嗜血新生】/ 8 阶【死境涅槃】
				canTrigger = true;
				skillLabel = lv >= 8 ? route.skillName(8) : route.skillName(3);
				cooldownTicks = lv >= 8 ? 1000L : 1800L;
			}
			case DEATH_DEFY_PAPER -> {
				// 偶·纸偶师：5 阶【纸身化伤】/ 8 阶【扎纸替命】
				if (lv >= 5) {
					canTrigger = true;
					skillLabel = lv >= 8 ? route.skillName(8) : route.skillName(5);
					cooldownTicks = lv >= 8 ? 1100L : 2000L;
				}
			}
			case FORESIGHT_DODGE -> {
				// 卜·观星：6 阶【窥天改命】
				if (lv >= 6) {
					canTrigger = true;
					skillLabel = route.skillName(6);
					cooldownTicks = lv >= 9 ? 1200L : 2400L;
				}
			}
			default -> {}
		}

		if (!canTrigger) {
			return true;
		}

		DEATH_DEFY_COOLDOWN.put(player.getUUID(), now + cooldownTicks);
		float restore = player.getMaxHealth() * (lv >= 8 ? 0.75F : 0.45F);
		player.setHealth(Math.max(4.0F, restore));
		player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 6.0F + lv * 1.5F));
		player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 2));
		player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 2));
		player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
		player.clearFire();

		ServerLevel sl = player.serverLevel();
		sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 45, 0.6, 0.8, 0.6, 0.35);
		sl.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
		player.sendSystemMessage(Component.translatable("message.xishen.combat.death_defy", skillLabel)
				.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		return false;
	}

	// =========================================================================
	// 4. 击杀联动：盗尸窃骸、渊鬼度纳魂爆发、兵道百战回血、借月顺物
	// =========================================================================
	private static void onAfterDeath(LivingEntity entity, DamageSource source) {
		YUAN_GUI_STACKS.remove(entity.getUUID());
		if (!(source.getEntity() instanceof ServerPlayer player) || entity == player) {
			return;
		}
		PathData data = PathAttachments.get(player);
		if (!data.hasChosenPath()) {
			return;
		}
		PathRoute route = data.chosenRoute();
		int lv = data.chosenLevel();
		if (route == null || lv <= 0) {
			return;
		}

		// 兵神道（全路径）6 阶击杀回复生命与饱食度
		if (route.path() == PathType.BING && lv >= 6) {
			player.heal(3.0F + lv * 0.8F);
			player.getFoodData().eat(2, 0.4F);
		}
		// 盗·盗尸：击杀生物吸取吸收盾与力量爆发
		if (route.passiveTrait() == PathRoute.PassiveTrait.KILL_SIPHON) {
			float cap = 6.0F + lv * 2.0F;
			player.setAbsorptionAmount(Math.min(cap, player.getAbsorptionAmount() + 2.0F + lv * 0.5F));
			player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, Math.min(2, lv / 3)));
		}
		// 扭曲戏神道 7 阶【红伞吞魂】：击杀任意敌怪吞魂回血并缩短冷却
		if (route == PathRoute.XI_NIUQU && lv >= 7) {
			player.heal(4.0F + lv * 0.8F);
			PathSkillSystem.reduceCooldowns(player, 40L);
		}
		// 盗·借月：击杀敌怪额外爆出经验
		if (route.passiveTrait() == PathRoute.PassiveTrait.LOOT_AND_STEAL && lv >= 2) {
			player.giveExperiencePoints(4 + lv * 2);
		}
		// 书神道 6 阶【文心通明】：击杀怪物额外给经验
		if (route.path() == PathType.SHU && lv >= 6) {
			player.giveExperiencePoints(6 + lv * 2);
		}
	}

	// =========================================================================
	// 5. 方块破坏联动：力·开垦者连锁碎矿 + 黄神道双倍收割自动补种
	// =========================================================================
	private static void onBlockBroken(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player,
			BlockPos pos, BlockState state, net.minecraft.world.level.block.entity.BlockEntity be) {
		if (level.isClientSide || !(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) {
			return;
		}
		PathData data = PathAttachments.get(sp);
		if (!data.hasChosenPath()) {
			return;
		}
		PathRoute route = data.chosenRoute();
		int lv = data.chosenLevel();
		if (route == null || lv <= 0) {
			return;
		}

		// 黄神道（3 阶起）：成熟作物双倍产出 + 自动补种幼苗！
		if (route.path() == PathType.HUANG && lv >= 3 && state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
			List<ItemStack> extra = Block.getDrops(state, sl, pos, be, sp, sp.getMainHandItem());
			int mult = lv >= 7 ? 2 : 1;
			for (int i = 0; i < mult; i++) {
				for (ItemStack drop : extra) {
					Block.popResource(sl, pos, drop.copy());
				}
			}
			// 自动补种 0 龄幼苗
			sl.setBlock(pos, crop.getStateForAge(0), Block.UPDATE_ALL);
			sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.02);
		}

		// 力·开垦者（2 阶【碎岩连震】）：潜行或非潜行挖掘矿石时连锁震碎相邻同类矿石（随阶最多 4~12 块）
		if (route.passiveTrait() == PathRoute.PassiveTrait.VEIN_SMASH_IRONBODY && lv >= 2 && !IN_VEIN_SMASH.get()) {
			boolean isOre = state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES)
					|| state.is(BlockTags.COPPER_ORES) || state.is(BlockTags.GOLD_ORES)
					|| state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES)
					|| state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES)
					|| state.is(Blocks.NETHER_QUARTZ_ORE) || state.is(Blocks.ANCIENT_DEBRIS);
			if (isOre) {
				IN_VEIN_SMASH.set(true);
				try {
					int limit = Math.min(12, 2 + lv);
					Block targetBlock = state.getBlock();
					int broken = 0;
					for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
						if (broken >= limit) {
							break;
						}
						if (near.equals(pos)) {
							continue;
						}
						BlockState ns = sl.getBlockState(near);
						if (ns.is(targetBlock)) {
							BlockPos copy = near.immutable();
							sl.destroyBlock(copy, true, sp);
							broken++;
						}
					}
					if (broken > 0) {
						sl.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0.1);
					}
				} finally {
					IN_VEIN_SMASH.set(false);
				}
			}
		}
	}

	// =========================================================================
	// 6. 每秒常驻被动 Tick：自愈、自修耐久、弱点标记、农田厚土、危机预警
	// =========================================================================
	private static void onWorldTick(ServerLevel sl) {
		long now = sl.getGameTime();
		if (now % 20L != 0L) {
			return;
		}
		for (ServerPlayer player : sl.players()) {
			if (!player.isAlive() || player.isSpectator()) {
				continue;
			}
			PathData data = PathAttachments.get(player);
			if (!data.hasChosenPath()) {
				continue;
			}
			PathRoute route = data.chosenRoute();
			int lv = data.chosenLevel();
			if (route == null || lv <= 0) {
				continue;
			}

			// 1) 医·通幽 / 医·针语：自然生机自愈 + 缩短负面状态
			if (route.passiveTrait() == PathRoute.PassiveTrait.AURA_REGEN && now % 40L == 0L) {
				if (player.getHealth() < player.getMaxHealth()) {
					player.heal(0.6F + lv * 0.35F);
				}
			}

			// 2) 黄·稼穑：站在泥土/草方块/农田上持续回血与饱食维持
			if (route.passiveTrait() == PathRoute.PassiveTrait.EARTH_FORTITUDE && lv >= 2 && now % 40L == 0L) {
				BlockState below = sl.getBlockState(player.blockPosition().below());
				if (below.is(BlockTags.DIRT) || below.is(Blocks.FARMLAND)) {
					if (player.getHealth() < player.getMaxHealth()) {
						player.heal(0.8F + lv * 0.3F);
					}
					if (lv >= 4 && player.getFoodData().getFoodLevel() < 20) {
						player.getFoodData().eat(1, 0.3F);
					}
				}
			}

			// 3) 书神道 6 阶 / 巧神道 6 阶：每 5 秒缓慢自修手持与穿戴装备耐久
			if ((route.passiveTrait() == PathRoute.PassiveTrait.XP_AND_MENDING
					|| route.passiveTrait() == PathRoute.PassiveTrait.CRAFT_REPAIR_THORNS)
					&& lv >= 6 && now % 100L == 0L) {
				int repair = lv >= 9 ? 4 : 2;
				mendStack(player.getMainHandItem(), repair);
				for (ItemStack armor : player.getArmorSlots()) {
					mendStack(armor, repair);
				}
			}

			// 4) 青·漫画家：持有绘成画卷时获得轻身缓降与灵动加速
			if (route.passiveTrait() == PathRoute.PassiveTrait.PAINTING_BLESSING
					&& (player.getMainHandItem().is(XishenItems.FINISHED_PAINTING)
					|| player.getOffhandItem().is(XishenItems.FINISHED_PAINTING))) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 50, 0, true, false, false));
			}

			// 5) 弈·棋魂 3 阶【气尽弱点】：每 4 秒自动锁定半径 14 格内最近敌怪为弱点并发光
			if (route.passiveTrait() == PathRoute.PassiveTrait.WEAKPOINT_MARK && lv >= 3 && now % 80L == 0L) {
				List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class,
						player.getBoundingBox().inflate(14.0), e -> e.isAlive() && e instanceof Enemy);
				if (!foes.isEmpty()) {
					LivingEntity picked = foes.get(player.getRandom().nextInt(foes.size()));
					MARKED_WEAKPOINT.put(player.getUUID(), picked.getUUID());
					picked.addEffect(new MobEffectInstance(MobEffects.GLOWING, 90, 0, true, false, false));
				}
			}

			// 6) 巫·蛊巫 2 阶：主动清除残留中毒与凋零
			if (route.passiveTrait() == PathRoute.PassiveTrait.POISON_IMMUNE_LEECH && lv >= 2) {
				player.removeEffect(MobEffects.POISON);
				player.removeEffect(MobEffects.WITHER);
			}

			// 7) 卜·观星 / 盲卜：每 5 秒微光感知 16 格内逼近的敌怪
			if ((route.passiveTrait() == PathRoute.PassiveTrait.FORESIGHT_DODGE
					|| route.passiveTrait() == PathRoute.PassiveTrait.KARMA_COUNTER)
					&& lv >= 2 && now % 100L == 0L) {
				AABB box = player.getBoundingBox().inflate(14.0 + lv * 2.0);
				for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e instanceof Enemy)) {
					foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0, true, false, false));
				}
			}
		}
	}

	private static void mendStack(ItemStack stack, int amount) {
		if (!stack.isEmpty() && stack.isDamageableItem() && stack.getDamageValue() > 0) {
			stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
		}
	}
}
