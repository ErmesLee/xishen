package com.xishen.path;

import com.xishen.XishenMod;
import com.xishen.entity.PuppetEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 主动神道技执行引擎（三键体系）：
 * <ul>
 *   <li>槽位 0（{@code R} 键）：<b>神道秘技</b>（1 阶解锁，短冷却 7~10 秒，随 1~9 阶大幅攀升威力）</li>
 *   <li>槽位 1（{@code V} 键）：<b>四阶领域</b>（4 阶解锁，冷却 24~30 秒，9 阶升华半神领域）</li>
 *   <li>槽位 2（{@code G} 键）：<b>高阶权柄</b>（6 阶解锁，冷却 32~40 秒，7~9 阶毁天灭地级高武杀招）</li>
 * </ul>
 */
public final class PathSkillSystem {
	private PathSkillSystem() {
	}

	public static final int SLOT_SECRET = 0;
	public static final int SLOT_DOMAIN = 1;
	public static final int SLOT_ULTIMATE = 2;

	private static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();

	public static void forget(UUID uuid) {
		COOLDOWNS.remove(uuid);
	}

	/** 供外部（如戏·嘲戏 7 阶【红伞纳魂】）缩短所有槽位冷却 */
	public static void reduceCooldowns(ServerPlayer player, long ticks) {
		long[] cds = COOLDOWNS.get(player.getUUID());
		if (cds == null) {
			return;
		}
		long now = player.level().getGameTime();
		for (int i = 0; i < 3; i++) {
			if (cds[i] > now) {
				cds[i] = Math.max(now, cds[i] - ticks);
			}
		}
		syncCooldowns(player);
	}

	/** 向客户端同步当前冷却与活跃领域剩余时间，用于 HUD 精确倒计时 */
	public static void syncCooldowns(ServerPlayer player) {
		long now = player.level().getGameTime();
		long[] cds = COOLDOWNS.getOrDefault(player.getUUID(), new long[3]);
		int c0 = (int) Math.max(0, cds[0] - now);
		int c1 = (int) Math.max(0, cds[1] - now);
		int c2 = (int) Math.max(0, cds[2] - now);
		int dom = PathDomainManager.remainingTicks(player.getUUID());
		PathNetworking.sendSkillSync(player, c0, c1, c2, dom);
	}

	/** 服务端处理玩家按 R/V/G 释放技能请求 */
	public static void tryCast(ServerPlayer player, int slot) {
		if (slot < 0 || slot > 2 || !player.isAlive() || player.isSpectator()) {
			return;
		}
		PathData data = PathAttachments.get(player);
		if (!data.hasChosenPath()) {
			player.displayClientMessage(Component.translatable("message.xishen.skill.unawakened")
					.withStyle(ChatFormatting.GRAY), true);
			return;
		}
		PathRoute route = data.chosenRoute();
		int lv = data.chosenLevel();
		if (route == null || lv <= 0) {
			return;
		}

		int requiredLevel = switch (slot) {
			case SLOT_DOMAIN -> 4;
			case SLOT_ULTIMATE -> 6;
			default -> 1;
		};
		if (lv < requiredLevel) {
			player.displayClientMessage(Component.translatable("message.xishen.skill.locked",
					requiredLevel, route.skillName(requiredLevel)).withStyle(ChatFormatting.RED), true);
			return;
		}

		long now = player.level().getGameTime();
		long[] cds = COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new long[3]);
		if (cds[slot] > now && !player.isCreative()) {
			double secs = (cds[slot] - now) / 20.0;
			player.displayClientMessage(Component.translatable("message.xishen.skill.cooldown",
					String.format("%.1f", secs)).withStyle(ChatFormatting.YELLOW), true);
			syncCooldowns(player);
			return;
		}

		long cdTicks;
		if (slot == SLOT_SECRET) {
			castSecret(player, route, lv);
			cdTicks = lv >= 9 ? 100L : (lv >= 7 ? 130L : 170L); // 8.5s -> 6.5s -> 5s
		} else if (slot == SLOT_DOMAIN) {
			PathDomainManager.deployDomain(player, route, lv);
			cdTicks = lv >= 9 ? 440L : (lv >= 7 ? 520L : 600L); // 30s -> 26s -> 22s
		} else {
			castUltimate(player, route, lv);
			cdTicks = lv >= 9 ? 560L : (lv >= 7 ? 680L : 780L); // 39s -> 34s -> 28s
		}

		cds[slot] = player.isCreative() ? now + 20L : now + cdTicks;
		syncCooldowns(player);
	}

	// =========================================================================
	// R 键：【神道秘技】（1 阶解锁，34 条路径各有专属手感与高武爆发）
	// =========================================================================
	private static void castSecret(ServerPlayer player, PathRoute route, int lv) {
		ServerLevel sl = player.serverLevel();
		double p = PathEffects.powerCurve(lv);
		float dmg = (float) (8.0 + 34.0 * p); // 1阶 ~12.8，4阶 ~24，9阶半神 ~49.5 真伤！
		long now = sl.getGameTime();
		String skillName = route.skillName(Math.min(lv, 3));

		List<LivingEntity> nearEnemies = findEnemies(sl, player, 8.0 + lv * 0.6);
		LivingEntity aimTarget = findAimTarget(sl, player, 18.0 + lv * 1.5);

		switch (route.secretStyle()) {
			case SCARLET_TRICK -> {
				// 【猩红戏法】：与目标诡谲换位或斩出猩红纸刃并眩晕
				if (aimTarget != null) {
					Vec3 oldP = player.position();
					Vec3 oldT = aimTarget.position();
					player.teleportTo(oldT.x, oldT.y, oldT.z);
					aimTarget.teleportTo(oldP.x, oldP.y, oldP.z);
					PathCombatHandler.dealExtraPathDamage(player, aimTarget, dmg * 1.25F, true);
					aimTarget.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
					aimTarget.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4));
				}
				for (LivingEntity e : nearEnemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 0.85F, true);
				}
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 28, 1.5, 0.8, 1.5, 0.1);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.4F);
			}
			case MARTIAL_POSE -> {
				// 【真我演绎】：京武长枪横扫重斩 + 力量爆发
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, lv >= 7 ? 2 : 1));
				for (LivingEntity e : nearEnemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.15F, false);
					Vec3 push = e.position().subtract(player.position()).normalize().scale(1.1);
					e.push(push.x, 0.4, push.z);
				}
				sl.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 1.2, player.getZ(), 10, 2.2, 0.4, 2.2, 0.0);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.85F);
			}
			case LION_ROAR -> {
				// 【鼓点震煞】：醒狮怒吼震飞敌群并净化自身负面
				clearHarmful(player, 2);
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
				for (LivingEntity e : nearEnemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg, true);
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
					Vec3 push = e.position().subtract(player.position()).normalize().scale(1.5);
					e.push(push.x, 0.55, push.z);
				}
				sl.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.1, player.getZ(), 2, 0.5, 0.2, 0.5, 0.0);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.9F, 1.1F);
			}
			case CUTTING_TRICK -> {
				// 【切割戏法】：沿视线斩出穿透空间线切穿沿途所有敌怪
				castLineBeam(sl, player, 18.0 + lv, dmg * 1.25F, ParticleTypes.SWEEP_ATTACK, true);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.2F, 0.6F);
			}
			case ARMORY_STRIKE -> {
				// 【铁衣 / 械主】：叠高额铁衣护盾 + 兵器冲击
				player.setAbsorptionAmount(Math.min(14.0F + lv * 2.5F, player.getAbsorptionAmount() + 6.0F + lv * 1.2F));
				for (LivingEntity e : nearEnemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.1F, false);
				}
				sl.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0, player.getZ(), 25, 1.5, 0.8, 1.5, 0.2);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6F, 1.4F);
			}
			case THUNDER_FINGER -> {
				// 【扼雷指】：破甲雷指洞穿直线目标并落雷
				castLineBeam(sl, player, 16.0 + lv, dmg * 1.35F, ParticleTypes.ELECTRIC_SPARK, true);
				if (aimTarget != null) {
					spawnVisualLightning(sl, aimTarget.position());
				}
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.6F, 1.5F);
			}
			case RAZOR_WIRE -> {
				// 【锋丝】：前方隐形锋丝割裂并把猎物拉回身前
				for (LivingEntity e : nearEnemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.15F, false);
					e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
					Vec3 pull = player.position().subtract(e.position()).normalize().scale(0.9);
					e.push(pull.x, 0.25, pull.z);
				}
				sl.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0, player.getZ(), 24, 2.0, 0.5, 2.0, 0.15);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.9F, 1.6F);
			}
			case ZHIGE_DISARM -> {
				// 【息兵 / 镇武】（兵道·止戈）：强行震退周围兵刃杀意并开启短暂反震盾
				PathCombatHandler.grantKarmaShield(player.getUUID(), now + 100L);
				for (LivingEntity e : nearEnemies) {
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 3));
					e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 120, 3));
					Vec3 push = e.position().subtract(player.position()).normalize().scale(1.4);
					e.push(push.x, 0.35, push.z);
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 0.95F, true);
				}
				sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.1, player.getZ(), 28, 2.0, 0.6, 2.0, 0.08);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.8F, 1.3F);
			}
			case WANYU_CRUSH -> {
				// 【御物 / 砖石解构】（兵道·万御）：凝成巨石巨手凌空拍落重创敌群
				for (LivingEntity e : nearEnemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.30F, false);
					e.push(0.0, -0.8, 0.0);
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
				}
				sl.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.8, player.getZ(), 5, 2.4, 0.3, 2.4, 0.0);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 0.9F);
			}
			case STEAL_LIGHT -> {
				// 【盗光】：瞬间夺走周遭光线致盲敌怪、自身隐身加速并顺走增益
				player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
				player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 2));
				for (LivingEntity e : nearEnemies) {
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
					if (e instanceof Mob m) {
						m.setTarget(null);
					}
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 0.90F, true);
				}
				sl.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.0, player.getZ(), 30, 1.8, 0.8, 1.8, 0.1);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.9F, 1.3F);
			}
			case STAR_SNATCH -> {
				// 【摘星手】：星光拉扯并重伤+回血
				if (aimTarget != null) {
					Vec3 pull = player.position().subtract(aimTarget.position()).normalize().scale(1.6);
					aimTarget.push(pull.x, 0.35, pull.z);
					PathCombatHandler.dealExtraPathDamage(player, aimTarget, dmg * 1.25F, true);
					player.heal(4.0F + lv * 0.8F);
				} else {
					for (LivingEntity e : nearEnemies) {
						PathCombatHandler.dealExtraPathDamage(player, e, dmg * 0.90F, true);
					}
				}
				sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 20, 1.2, 0.8, 1.2, 0.12);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.5F);
			}
			case SOUL_HARVEST -> {
				// 【敛骸】：收割周遭生机转化为吸收盾
				for (LivingEntity e : nearEnemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg, true);
					e.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
				}
				if (!nearEnemies.isEmpty()) {
					player.setAbsorptionAmount(Math.min(16.0F + lv * 2.0F, player.getAbsorptionAmount() + 4.0F + nearEnemies.size() * 2.0F));
				}
				sl.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1.0, player.getZ(), 24, 1.5, 0.6, 1.5, 0.08);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.9F);
			}
			case FLESH_DISSECT -> {
				// 【血肉解构】：高额真伤+大幅吸血
				float healed = 0.0F;
				for (LivingEntity e : nearEnemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.25F, true);
					healed += 3.0F + lv * 0.7F;
				}
				if (healed > 0) {
					player.heal(Math.min(18.0F, healed));
				}
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 32, 1.6, 0.7, 1.6, 0.08);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 0.7F);
			}
			case SILVER_NEEDLES -> {
				// 【银针渡穴】：前方直线穿透银针封脉毒伤 + 自身回血
				castLineBeam(sl, player, 16.0 + lv, dmg * 1.15F, ParticleTypes.CRIT, true);
				if (aimTarget != null) {
					aimTarget.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
					aimTarget.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 2));
				}
				player.heal(4.0F + lv);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.8F);
			}
			case LIFE_MEND -> {
				// 【净秽驱瘟】：大额自愈 + 清除普通灰蚀/负面 + 震退亡灵
				player.heal(8.0F + lv * 2.5F);
				clearHarmful(player, 99);
				player.removeEffect(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(XishenMod.GRAY_EROSION));
				for (LivingEntity e : nearEnemies) {
					if (e.getType().is(EntityTypeTags.UNDEAD)) {
						PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.5F, true);
					}
					Vec3 push = e.position().subtract(player.position()).normalize().scale(1.1);
					e.push(push.x, 0.35, push.z);
				}
				sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 26, 1.2, 0.8, 1.2, 0.05);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9F, 1.4F);
			}
			case SILK_BIND -> {
				// 【彩丝缚魂】：绣丝束缚周遭敌人并割伤
				for (LivingEntity e : nearEnemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.05F, true);
				}
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.1, player.getZ(), 28, 1.8, 0.6, 1.8, 0.06);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1.0F, 1.5F);
			}
			case FLASH_FREEZE -> {
				// 【留影定格】：闪光定帧致盲并彻底定身敌怪
				for (LivingEntity e : nearEnemies) {
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 6));
					e.setDeltaMovement(Vec3.ZERO);
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 0.95F, true);
				}
				sl.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.5, player.getZ(), 2, 0, 0, 0, 0);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.2F, 1.7F);
			}
			case INK_SLASH -> {
				// 【分镜瞬移 · 墨线斩击】：朝视线突进瞬步并斩伤路径敌怪
				blinkForward(sl, player, 9.0 + lv * 0.6);
				for (LivingEntity e : findEnemies(sl, player, 6.5)) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.2F, true);
				}
				sl.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.0, player.getZ(), 24, 1.0, 0.6, 1.0, 0.1);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.3F);
			}
			case ATARI_STRIKE -> {
				// 【落子先手】：标定弱点 + 赋予 2 次必暴 + 破防一击
				PathCombatHandler.grantGuaranteedCrits(player.getUUID(), 2);
				LivingEntity t = aimTarget != null ? aimTarget : (nearEnemies.isEmpty() ? null : nearEnemies.get(0));
				if (t != null) {
					PathCombatHandler.markWeakpoint(player.getUUID(), t.getUUID());
					t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
					PathCombatHandler.dealExtraPathDamage(player, t, dmg * 1.25F, true);
				}
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.0F, 1.6F);
			}
			case FATE_CARD -> {
				// 【发牌定运】：随机四花色（红桃回满盾/黑桃雷暴/方块反伤盾/梅花连斩）
				int suit = sl.getRandom().nextInt(4);
				if (suit == 0) {
					player.heal(10.0F + lv * 2.0F);
					player.displayClientMessage(Component.literal("♥ 红桃牌：生机回涌！").withStyle(ChatFormatting.RED), true);
				} else if (suit == 1) {
					for (LivingEntity e : nearEnemies) {
						spawnVisualLightning(sl, e.position());
						PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.45F, true);
					}
					player.displayClientMessage(Component.literal("♠ 黑桃牌：绝杀天雷！").withStyle(ChatFormatting.DARK_PURPLE), true);
				} else if (suit == 2) {
					player.setAbsorptionAmount(Math.min(20.0F + lv * 2.0F, player.getAbsorptionAmount() + 10.0F + lv * 1.5F));
					player.displayClientMessage(Component.literal("♦ 方块牌：厚筹金盾！").withStyle(ChatFormatting.GOLD), true);
				} else {
					PathCombatHandler.grantGuaranteedCrits(player.getUUID(), 3);
					for (LivingEntity e : nearEnemies) {
						PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.15F, true);
					}
					player.displayClientMessage(Component.literal("♣ 梅花牌：连击必暴！").withStyle(ChatFormatting.AQUA), true);
				}
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.1F, 1.4F);
			}
			case PIERCING_DART -> {
				// 【连珠投矢】：瞬间扇形射出 3 支高伤穿透神箭
				Vec3 look = player.getLookAngle();
				for (int i = -1; i <= 1; i++) {
					Vec3 dir = look.yRot((float) Math.toRadians(i * 6.0));
					Arrow arrow = new Arrow(sl, player, new ItemStack(Items.ARROW), null);
					arrow.shoot(dir.x, dir.y, dir.z, 3.2F, 0.2F);
					arrow.setBaseDamage(4.0 + dmg * 0.45);
					arrow.setCritArrow(true);
					arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
					sl.addFreshEntity(arrow);
				}
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.3F);
			}
			case HIDE_INTERLAYER -> {
				// 【夹层闪烁】（弈道·躲猫猫）：钻入空间夹层瞬步隐身并清敌方仇恨，贴脸奇袭目标
				blinkForward(sl, player, 10.0 + lv * 0.7);
				player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 90, 0));
				player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 90, 2));
				for (LivingEntity e : findEnemies(sl, player, 6.0)) {
					if (e instanceof Mob m) {
						m.setTarget(null);
					}
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.15F, true);
				}
				sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 32, 0.8, 0.8, 0.8, 0.25);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.5F);
			}
			case SEAL_CHARACTER -> {
				// 【封字】：落笔「定」字石化前方敌怪并造文气真伤
				for (LivingEntity e : nearEnemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 6));
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
					e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
					e.setDeltaMovement(Vec3.ZERO);
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.10F, true);
				}
				sl.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5, player.getZ(), 36, 1.6, 0.8, 1.6, 0.2);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.1F);
			}
			case LETTER_BLINK -> {
				// 【信笺瞬移】：化作墨笺朝视线折跃 12 格并震伤落点敌怪
				blinkForward(sl, player, 12.0 + lv * 0.8);
				for (LivingEntity e : findEnemies(sl, player, 6.5)) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.10F, true);
					e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
				}
				sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.8, 0.8, 0.8, 0.12);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.2F);
			}
			case QUAKE_SLAM -> {
				// 【巨力开山】：重踏环形地震波掀飞所有敌怪
				for (LivingEntity e : nearEnemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.25F, false);
					Vec3 push = e.position().subtract(player.position()).normalize().scale(1.6);
					e.push(push.x, 0.75, push.z);
				}
				sl.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.3, player.getZ(), 6, 2.5, 0.2, 2.5, 0.0);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 0.8F);
			}
			case DRAGON_PUNCH -> {
				// 【绞龙巨力】：向前冲刺并轰出破甲冲击重拳
				Vec3 dash = player.getLookAngle().scale(1.3);
				player.push(dash.x, 0.25, dash.z);
				player.hurtMarked = true;
				for (LivingEntity e : nearEnemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.45F, true);
					Vec3 push = e.position().subtract(player.position()).normalize().scale(1.8);
					e.push(push.x, 0.65, push.z);
				}
				sl.sendParticles(ParticleTypes.SONIC_BOOM, player.getX() + dash.x * 1.5, player.getY() + 1.2, player.getZ() + dash.z * 1.5, 1, 0, 0, 0, 0);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.7F, 1.3F);
			}
			case SKY_LIGHTNING -> {
				// 【雷云引电】：召唤天雷劈击周遭最多 4 名敌怪
				int hits = Math.min(2 + lv / 2, nearEnemies.size());
				for (int i = 0; i < hits; i++) {
					LivingEntity e = nearEnemies.get(i);
					spawnVisualLightning(sl, e.position());
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.35F, true);
				}
				if (hits == 0 && aimTarget != null) {
					spawnVisualLightning(sl, aimTarget.position());
					PathCombatHandler.dealExtraPathDamage(player, aimTarget, dmg * 1.35F, true);
				}
			}
			case EARTH_BLOOM -> {
				// 【沃土丰收】：催熟周围 8 格作物 + 厚土护盾 + 回满饱食度
				BlockPos center = player.blockPosition();
				for (BlockPos bp : BlockPos.betweenClosed(center.offset(-8, -2, -8), center.offset(8, 2, 8))) {
					BlockState bs = sl.getBlockState(bp);
					if (bs.getBlock() instanceof CropBlock crop && !crop.isMaxAge(bs)) {
						sl.setBlock(bp, crop.getStateForAge(crop.getMaxAge()), 3);
					}
				}
				player.getFoodData().eat(10, 1.0F);
				player.heal(6.0F + lv * 1.5F);
				player.setAbsorptionAmount(Math.min(16.0F + lv * 2.0F, player.getAbsorptionAmount() + 6.0F + lv));
				for (LivingEntity e : nearEnemies) {
					Vec3 push = e.position().subtract(player.position()).normalize().scale(1.3);
					e.push(push.x, 0.45, push.z);
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 0.75F, false);
				}
				sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 32, 3.0, 0.8, 3.0, 0.05);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
			}
			case STITCH_BIND -> {
				// 【丝线缝伤】：缝合自身回血 + 锁敌
				player.heal(6.0F + lv * 1.8F);
				for (LivingEntity e : nearEnemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 4));
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 1.0F, true);
				}
				sl.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0, player.getZ(), 20, 1.2, 0.6, 1.2, 0.1);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.2F);
			}
			case AUTO_TURRET_BOLT -> {
				// 【自动机弩】：向周遭最多 5 名敌怪同时自动射出追踪机关弩箭
				int shots = Math.min(3 + lv / 2, nearEnemies.size());
				for (int i = 0; i < shots; i++) {
					LivingEntity target = nearEnemies.get(i);
					Vec3 dir = target.getEyePosition().subtract(player.getEyePosition()).normalize();
					Arrow arrow = new Arrow(sl, player, new ItemStack(Items.ARROW), null);
					arrow.shoot(dir.x, dir.y, dir.z, 3.0F, 0.5F);
					arrow.setBaseDamage(4.0 + dmg * 0.45);
					arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
					sl.addFreshEntity(arrow);
				}
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.5F);
			}
			case STRING_CONTROL -> {
				// 【灵丝控魂】：强控周围敌怪内讧，并召回附近木偶冲向敌群
				PathDomainManager.provokeInfighting(nearEnemies);
				for (LivingEntity e : nearEnemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 2));
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 0.90F, true);
				}
				List<PuppetEntity> puppets = sl.getEntitiesOfClass(PuppetEntity.class,
						player.getBoundingBox().inflate(24.0), pu -> pu.isAlive() && pu.isOwnedBy(player.getUUID()));
				for (PuppetEntity pu : puppets) {
					pu.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, Math.min(3, lv / 2)));
					pu.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 140, 2));
					if (!nearEnemies.isEmpty()) {
						pu.setTarget(nearEnemies.get(0));
					}
				}
				sl.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2, player.getZ(), 24, 1.5, 0.6, 1.5, 0.1);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1.0F, 1.4F);
			}
			case PAPER_BLADES -> {
				// 【纸兵袭敌】：漫天纸刃切割直线+周围敌怪
				castLineBeam(sl, player, 16.0 + lv, dmg * 1.15F, ParticleTypes.CLOUD, true);
				player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 2));
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2F, 1.6F);
			}
			case SOUL_FIRE_BELL -> {
				// 【魂火镇煞】：灵魂烈焰冲击波（亡灵双倍）
				for (LivingEntity e : nearEnemies) {
					float mult = e.getType().is(EntityTypeTags.UNDEAD) ? 1.85F : 1.10F;
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * mult, true);
					e.igniteForSeconds(5);
				}
				sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 36, 2.2, 0.6, 2.2, 0.1);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, 1.3F);
			}
			case CURSE_SWARM -> {
				// 【噬心毒雾】：剧毒凋零毒雾并吸血
				for (LivingEntity e : nearEnemies) {
					e.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 2));
					e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 0.95F, true);
				}
				if (!nearEnemies.isEmpty()) {
					player.heal(Math.min(10.0F, 2.5F + nearEnemies.size() * 1.4F));
				}
				sl.sendParticles(ParticleTypes.WARPED_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 32, 2.0, 0.8, 2.0, 0.08);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1.0F, 0.8F);
			}
			case STAR_REVEAL -> {
				// 【矿脉真灵】：32 格全敌发光显形 + 3 次必暴 + 报最近珍矿
				PathCombatHandler.grantGuaranteedCrits(player.getUUID(), 3);
				for (LivingEntity foe : findEnemies(sl, player, 32.0)) {
					foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
				}
				BlockPos ore = findNearestRareOre(sl, player.blockPosition(), 14);
				if (ore != null) {
					String oreName = sl.getBlockState(ore).getBlock().getName().getString();
					player.displayClientMessage(Component.literal("【星象真灵】最近珍矿：" + oreName + " (" + ore.getX() + ", " + ore.getY() + ", " + ore.getZ() + ")")
							.withStyle(ChatFormatting.AQUA), true);
				}
				sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.5, player.getZ(), 24, 1.0, 0.8, 1.0, 0.1);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.6F);
			}
			case KARMA_REFLECT -> {
				// 【因果反噬】：开启 6 秒强效因果反伤护盾并震退敌怪
				PathCombatHandler.grantKarmaShield(player.getUUID(), now + 120L);
				for (LivingEntity e : nearEnemies) {
					Vec3 push = e.position().subtract(player.position()).normalize().scale(1.1);
					e.push(push.x, 0.3, push.z);
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 0.75F, true);
				}
				sl.sendParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getY() + 1.0, player.getZ(), 28, 1.2, 0.8, 1.2, 0.15);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 1.3F);
			}
			case SHADOW_STEP -> {
				// 【影袭瞬步】：瞬间闪现至视线目标背后造成巨额背刺断喉真伤
				LivingEntity target = aimTarget != null ? aimTarget : (nearEnemies.isEmpty() ? null : nearEnemies.get(0));
				if (target != null) {
					Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.8));
					player.teleportTo(behind.x, target.getY(), behind.z);
					PathCombatHandler.dealExtraPathDamage(player, target, dmg * 1.55F, true);
					sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY() + 1.0, target.getZ(), 16, 0.4, 0.4, 0.4, 0.2);
				} else {
					blinkForward(sl, player, 10.0);
				}
				player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0));
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.6F);
			}
			case CRIMSON_CHARM -> {
				// 【卯花时刻】：绯红迷雾令周围敌怪即刻内讧互残并易伤
				PathDomainManager.provokeInfighting(nearEnemies);
				for (LivingEntity e : nearEnemies) {
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 2));
					PathCombatHandler.dealExtraPathDamage(player, e, dmg * 0.90F, true);
				}
				sl.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 18, 2.0, 0.6, 2.0, 0.05);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
			}
		}

		player.displayClientMessage(Component.translatable("message.xishen.skill.secret_cast", skillName)
				.withStyle(ChatFormatting.AQUA), true);
	}

	// =========================================================================
	// G 键：【高阶权柄】（6 阶解锁，7~9 阶毁天灭地级高武大招，横扫 Boss！）
	// =========================================================================
	private static void castUltimate(ServerPlayer player, PathRoute route, int lv) {
		ServerLevel sl = player.serverLevel();
		double p = PathEffects.powerCurve(lv);
		float ultDmg = (float) (32.0 + 78.0 * p); // 6阶 ~86，9阶半神 ~127 真伤杀招！
		double radius = lv >= 9 ? 18.0 : (lv >= 7 ? 15.0 : 12.0);
		List<LivingEntity> enemies = findEnemies(sl, player, radius);
		LivingEntity aimTarget = findAimTarget(sl, player, 26.0);
		long now = sl.getGameTime();
		String skillName = route.skillName(lv >= 8 ? 8 : (lv >= 7 ? 7 : 6));

		switch (route.ultimateStyle()) {
			case SOUL_UMBRELLA -> {
				// 【红伞纳魂】：展开血红伞域，汲取大范围所有敌怪巨量生命转化为满血+巨盾
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 0.95F, true);
					sl.sendParticles(ParticleTypes.SOUL, e.getX(), e.getY() + 1.0, e.getZ(), 14, 0.4, 0.6, 0.4, 0.1);
				}
				player.setHealth(player.getMaxHealth());
				player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 16.0F + lv * 2.0F));
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 2.5, player.getZ(), 60, 3.0, 0.5, 3.0, 0.12);
			}
			case OPERA_FINALE -> {
				// 【枪挑千军】：三道毁灭性京武气浪冲锋横扫
				blinkForward(sl, player, 10.0);
				for (LivingEntity e : findEnemies(sl, player, radius)) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.15F, false);
					Vec3 push = e.position().subtract(player.position()).normalize().scale(2.0);
					e.push(push.x, 0.7, push.z);
				}
				sl.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 1.2, player.getZ(), 24, 4.0, 0.6, 4.0, 0.0);
			}
			case GOLDEN_LION -> {
				// 【金狮踏岳】：超级霸体 + 毁灭震岳冲击清空敌群
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 2));
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 3));
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.05F, true);
					e.push(0, 1.0, 0);
				}
				sl.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.0, player.getZ(), 5, 2.0, 0.4, 2.0, 0.0);
			}
			case GRAND_ILLUSION -> {
				// 【众生戏】：全屏混乱互殴 + 幻象引爆
				PathDomainManager.provokeInfighting(enemies);
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 140, 0));
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg, true);
				}
				sl.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.2, player.getZ(), 70, 4.0, 1.5, 4.0, 0.4);
			}
			case EYE_OF_VERDICT -> {
				// 【裁决之眼】（原著还原：重现案发现场破隐洞悉弱点 + 宗罪锁链定身精准裁决）
				List<LivingEntity> wideFoes = findEnemies(sl, player, 36.0);
				wideFoes.sort(Comparator.comparingDouble(LivingEntity::getHealth).reversed());
				for (LivingEntity e : wideFoes) {
					e.removeEffect(MobEffects.INVISIBILITY);
					e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
				}
				PathCombatHandler.grantGuaranteedCrits(player.getUUID(), 5);
				if (!wideFoes.isEmpty()) {
					PathCombatHandler.markWeakpoint(player.getUUID(), wideFoes.get(0).getUUID());
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 5));
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 3));
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.05F, true);
					sl.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 1.5, e.getZ(), 16, 0.3, 1.0, 0.3, 0.04);
				}
			}
			case ZHIGE_DECREE -> {
				// 【天下止戈】（八阶檀心）：震撼全场强行平息兵戈、剥除增益并重度虚弱反震
				PathCombatHandler.grantKarmaShield(player.getUUID(), now + 200L);
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 2));
				for (LivingEntity e : enemies) {
					for (MobEffectInstance eff : new ArrayList<>(e.getActiveEffects())) {
						if (eff.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
							e.removeEffect(eff.getEffect());
						}
					}
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 4));
					e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 4));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 4));
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.15F, true);
				}
				sl.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.2, player.getZ(), 4, 2.0, 0.4, 2.0, 0.0);
			}
			case SELFLESS_SWORD -> {
				// 【无我剑】：九道修罗剑气风暴无视护甲横扫 Boss 与群怪
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.35F, true);
					sl.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY() + 1.0, e.getZ(), 4, 0.5, 0.4, 0.5, 0.0);
				}
				if (aimTarget != null && !enemies.contains(aimTarget)) {
					PathCombatHandler.dealExtraPathDamage(player, aimTarget, ultDmg * 1.45F, true);
				}
				player.heal(16.0F);
				sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 70, 4.0, 0.8, 4.0, 0.15);
			}
			case WOLF_DEVOUR -> {
				// 【天狼噬月】：连续闪袭范围内所有强敌
				for (int i = 0; i < Math.min(6, enemies.size()); i++) {
					LivingEntity e = enemies.get(i);
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.25F, true);
					e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
					sl.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + 1.0, e.getZ(), 18, 0.4, 0.4, 0.4, 0.25);
				}
				player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 3));
			}
			case YESTERDAY_REVOLVER -> {
				// 【昨日左轮】（原著李莱德/白银之王八阶技）：转动轮盘无序交换「昨日过往」——把自身负面与伤势甩给目标，夺取敌方增益并重置状态！
				LivingEntity swapTarget = aimTarget != null ? aimTarget : (enemies.isEmpty() ? null : enemies.get(0));
				float missingHp = Math.max(0.0F, player.getMaxHealth() - player.getHealth());
				if (swapTarget != null && swapTarget.isAlive()) {
					// 将自身所有有害状态转移给目标，并夺取目标全部正面增益
					for (MobEffectInstance eff : new ArrayList<>(player.getActiveEffects())) {
						if (eff.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
							swapTarget.addEffect(new MobEffectInstance(eff.getEffect(), Math.max(120, eff.getDuration()), eff.getAmplifier()));
							player.removeEffect(eff.getEffect());
						}
					}
					for (MobEffectInstance eff : new ArrayList<>(swapTarget.getActiveEffects())) {
						if (eff.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
							player.addEffect(new MobEffectInstance(eff.getEffect(), Math.min(400, eff.getDuration()), eff.getAmplifier()));
							swapTarget.removeEffect(eff.getEffect());
						}
					}
					PathCombatHandler.dealExtraPathDamage(player, swapTarget, ultDmg * 1.10F + missingHp * 1.5F, true);
					swapTarget.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0));
					swapTarget.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 3));
					sl.sendParticles(ParticleTypes.SONIC_BOOM, swapTarget.getX(), swapTarget.getY() + 1.0, swapTarget.getZ(), 2, 0.2, 0.2, 0.2, 0.0);
				}
				player.setHealth(player.getMaxHealth());
				player.getFoodData().eat(20, 1.0F);
				clearHarmful(player, 99);
				long[] cds = COOLDOWNS.computeIfAbsent(player.getUUID(), k -> new long[3]);
				cds[SLOT_SECRET] = 0L;
				cds[SLOT_DOMAIN] = 0L;
				sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.2, player.getZ(), 45, 0.8, 0.8, 0.8, 0.3);
			}
			case STARFALL_THEFT -> {
				// 【星坠窃影】：星辉轰击敌群并强夺巨额经验与吸收盾
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg, true);
					sl.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 2.0, e.getZ(), 15, 0.4, 1.5, 0.4, 0.1);
				}
				player.giveExperiencePoints(25 + lv * 8);
				player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 14.0F + lv * 2.0F));
			}
			case UNDEAD_LEGION -> {
				// 【盗灵夺魄】：强行抽干周遭敌怪生机回满血+厚盾
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.1F, true);
					e.addEffect(new MobEffectInstance(MobEffects.WITHER, 140, 3));
				}
				player.setHealth(player.getMaxHealth());
				player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 16.0F + lv * 2.0F));
			}
			case BLOOD_REBIRTH -> {
				// 【暴血狂屠】：满血+超额血盾+血肉震爆
				player.setHealth(player.getMaxHealth());
				player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 20.0F + lv * 2.5F));
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 3));
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.15F, true);
				}
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 70, 4.0, 1.0, 4.0, 0.15);
			}
			case THIRTEEN_NEEDLES -> {
				// 【鬼门十三针】：十三道致命金针齐射 + 自身满血净化
				player.setHealth(player.getMaxHealth());
				clearHarmful(player, 99);
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 5));
					e.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 3));
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.05F, true);
				}
			}
			case LIFE_REVERSAL -> {
				// 【逆转生死】（原著弥留医道救世大招：纯治疗净秽，不伤活物，仅温柔推开逼近危及病患的敌手）
				for (ServerPlayer ally : sl.getEntitiesOfClass(ServerPlayer.class, player.getBoundingBox().inflate(radius))) {
					ally.setHealth(ally.getMaxHealth());
					ally.setAbsorptionAmount(Math.max(ally.getAbsorptionAmount(), 20.0F + lv * 2.5F));
					clearHarmful(ally, 99);
					ally.removeEffect(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(XishenMod.GRAY_EROSION));
					sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, ally.getX(), ally.getY() + 1.1, ally.getZ(), 32, 0.6, 0.8, 0.6, 0.25);
				}
				for (LivingEntity e : enemies) {
					Vec3 out = e.position().subtract(player.position()).normalize().scale(1.6);
					e.push(out.x, 0.45, out.z);
				}
			}
			case BLOOD_PAINTING -> {
				// 【伏魔血图】（原著青神道·绣主六阶技：人体绣图锁死精神力令敌方持续跌落阶位！）
				for (LivingEntity e : enemies) {
					for (MobEffectInstance eff : new ArrayList<>(e.getActiveEffects())) {
						if (eff.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
							e.removeEffect(eff.getEffect());
						}
					}
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 4));
					e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 4));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 180, 5));
					e.addEffect(new MobEffectInstance(MobEffects.WITHER, 160, 2));
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.15F, true);
				}
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 80, 5.0, 0.5, 5.0, 0.1);
			}
			case TIME_FILM -> {
				// 【时光胶片】：回溯满血并彻底定格全屏敌怪 5 秒
				player.setHealth(player.getMaxHealth());
				clearHarmful(player, 99);
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 7));
					e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
					e.setDeltaMovement(Vec3.ZERO);
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 0.90F, true);
				}
				sl.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 2.0, player.getZ(), 3, 1.0, 0.5, 1.0, 0);
			}
			case INK_LANDSCAPE -> {
				// 【泼墨山河】：水墨巨浪击飞重创 + 10 秒免远程投射物
				PathCombatHandler.grantProjectileImmunity(player.getUUID(), now + 200L);
				castLineBeam(sl, player, 22.0, ultDmg * 1.15F, ParticleTypes.SQUID_INK, true);
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 0.85F, true);
				}
			}
			case DRAGON_CAPTURE -> {
				// 【大龙屠尽】：巨型提子斩杀，对半血以下目标双倍终结！
				for (LivingEntity e : enemies) {
					float mult = (e.getHealth() <= e.getMaxHealth() * 0.5F) ? 1.75F : 1.05F;
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * mult, true);
				}
				sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 1.0, player.getZ(), 2, 2.0, 0.5, 2.0, 0.0);
			}
			case ROYAL_FLUSH -> {
				// 【绝杀同花】：五张天牌齐爆（雷+火+真伤+满血+必暴）
				player.heal(16.0F);
				PathCombatHandler.grantGuaranteedCrits(player.getUUID(), 5);
				for (LivingEntity e : enemies) {
					spawnVisualLightning(sl, e.position());
					e.igniteForSeconds(6);
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.25F, true);
				}
			}
			case ARROW_RAIN -> {
				// 【箭雨落壶】：目标上空降下 24 支破甲神箭轰炸
				Vec3 center = aimTarget != null ? aimTarget.position() : player.position().add(player.getLookAngle().scale(8.0));
				for (int i = 0; i < 24; i++) {
					double ox = (sl.getRandom().nextDouble() - 0.5) * 10.0;
					double oz = (sl.getRandom().nextDouble() - 0.5) * 10.0;
					Arrow arrow = new Arrow(sl, player, new ItemStack(Items.ARROW), null);
					arrow.setPos(center.x + ox, center.y + 10.0 + sl.getRandom().nextDouble() * 4.0, center.z + oz);
					arrow.shoot(0, -1.0, 0, 3.0F, 2.0F);
					arrow.setBaseDamage(8.0 + lv * 2.5);
					arrow.setCritArrow(true);
					arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
					sl.addFreshEntity(arrow);
				}
			}
			case DECREE_WORD -> {
				// 【言出法随】：清负面 + 全屏石化定身 + 文气天罚真伤
				clearHarmful(player, 99);
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 6));
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 3));
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.15F, true);
				}
				sl.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5, player.getZ(), 80, 4.0, 2.0, 4.0, 0.3);
			}
			case CAUSAL_POST -> {
				// 【万里追魂信】：锁定 26 格内最远强敌直接空间追魂斩杀并瞬移贴脸
				LivingEntity target = aimTarget != null ? aimTarget : (enemies.isEmpty() ? null : enemies.get(enemies.size() - 1));
				if (target != null) {
					player.teleportTo(target.getX(), target.getY(), target.getZ());
					PathCombatHandler.dealExtraPathDamage(player, target, ultDmg * 1.65F, true);
					sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.2, target.getZ(), 40, 0.6, 1.2, 0.6, 0.2);
				}
			}
			case SHATTER_PEAK -> {
				// 【崩山裂地】：泰山压顶环形震爆
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.30F, false);
					Vec3 push = e.position().subtract(player.position()).normalize().scale(2.4);
					e.push(push.x, 1.1, push.z);
				}
				sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 0.5, player.getZ(), 4, 3.0, 0.3, 3.0, 0.0);
			}
			case FORCE_BREAK_ALL -> {
				// 【力破万法】：10 秒半神霸体 + 粉碎 Boss 终极冲击
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 3));
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 4));
				player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 20.0F + lv * 2.0F));
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.45F, true);
				}
				sl.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.0, player.getZ(), 6, 2.5, 0.5, 2.5, 0.0);
			}
			case NINE_HEAVEN_THUNDER -> {
				// 【九霄神雷】：召唤 9 道灭世神雷轰击敌群
				for (int i = 0; i < 9; i++) {
					if (enemies.isEmpty()) {
						Vec3 p0 = player.position().add(player.getLookAngle().scale(6.0 + i));
						spawnVisualLightning(sl, p0);
					} else {
						LivingEntity t = enemies.get(i % enemies.size());
						if (t.isAlive()) {
							spawnVisualLightning(sl, t.position());
							PathCombatHandler.dealExtraPathDamage(player, t, ultDmg * 0.42F, true);
						}
					}
				}
			}
			case EARTH_BLESSING -> {
				// 【山川赐福】：满血满饱食+巨盾+幸运爆发+震退全敌
				player.setHealth(player.getMaxHealth());
				player.getFoodData().eat(20, 1.0F);
				player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 24.0F + lv * 2.0F));
				player.addEffect(new MobEffectInstance(MobEffects.LUCK, 600, 4));
				for (LivingEntity e : enemies) {
					Vec3 out = e.position().subtract(player.position()).normalize().scale(2.2);
					e.push(out.x, 0.8, out.z);
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 0.85F, false);
				}
			}
			case RECONSTRUCT_BODY -> {
				// 【躯壳重构】：瞬间修满全身耐久 + 满血巨盾 + 震爆敌怪
				player.setHealth(player.getMaxHealth());
				player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 16.0F + lv * 2.0F));
				fullRepair(player.getMainHandItem());
				fullRepair(player.getOffhandItem());
				for (ItemStack armor : player.getArmorSlots()) {
					fullRepair(armor);
				}
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg, true);
				}
			}
			case TRIPLE_TURRET_BARRAGE -> {
				// 【天工炮阵】：三联机关炮阵瞬间齐射 18 发追踪破甲弩箭
				for (int i = 0; i < 18; i++) {
					LivingEntity target = enemies.isEmpty() ? aimTarget : enemies.get(i % enemies.size());
					Vec3 origin = player.getEyePosition().add((i % 3 - 1) * 1.4, 1.2, 0);
					Vec3 dir = target != null
							? target.getEyePosition().subtract(origin).normalize()
							: player.getLookAngle();
					Arrow arrow = new Arrow(sl, player, new ItemStack(Items.ARROW), null);
					arrow.setPos(origin.x, origin.y, origin.z);
					arrow.shoot(dir.x, dir.y, dir.z, 3.2F, 1.5F);
					arrow.setBaseDamage(7.0 + lv * 2.2);
					arrow.setCritArrow(true);
					arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
					sl.addFreshEntity(arrow);
				}
			}
			case HUNDRED_PUPPETS -> {
				// 【百戏提线】：将所有随身木偶瞬移召到战场并狂暴强化，同时灵丝绞杀全屏敌怪
				List<PuppetEntity> puppets = sl.getEntitiesOfClass(PuppetEntity.class,
						player.getBoundingBox().inflate(48.0), pu -> pu.isAlive() && pu.isOwnedBy(player.getUUID()));
				for (PuppetEntity pu : puppets) {
					pu.teleportTo(player.getX() + sl.getRandom().nextDouble() * 3 - 1.5, player.getY(), player.getZ() + sl.getRandom().nextDouble() * 3 - 1.5);
					pu.setHealth(pu.getMaxHealth());
					pu.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 3));
					pu.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 240, 2));
					if (!enemies.isEmpty()) {
						pu.setTarget(enemies.get(0));
					}
				}
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.15F, true);
				}
			}
			case PAPER_SUBSTITUTE -> {
				// 【万纸蔽天】：全屏纸刃风暴 + 长效金盾
				player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 20.0F + lv * 2.0F));
				for (LivingEntity e : enemies) {
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.10F, true);
				}
				sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.5, player.getZ(), 80, 4.5, 1.5, 4.5, 0.15);
			}
			case HEAVEN_RITUAL -> {
				// 【祭天请神】：幽冥魂火雷暴席卷全场 + 吸收护盾
				for (LivingEntity e : enemies) {
					spawnVisualLightning(sl, e.position());
					float mult = e.getType().is(EntityTypeTags.UNDEAD) ? 1.8F : 1.15F;
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * mult, true);
				}
				player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 18.0F + lv * 2.0F));
				sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 70, 4.5, 1.2, 4.5, 0.15);
			}
			case PLAGUE_DETONATE -> {
				// 【灭世蛊潮】：引爆所有负面状态造成成吨真伤与满血吸血
				for (LivingEntity e : enemies) {
					int debuffs = Math.max(1, e.getActiveEffects().size());
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * (0.95F + debuffs * 0.25F), true);
					e.addEffect(new MobEffectInstance(MobEffects.WITHER, 140, 3));
				}
				player.heal(20.0F);
			}
			case FATE_REWRITE -> {
				// 【逆天改运】：10 秒命运庇护（超高闪避+6发必暴+反转敌方增益）
				PathCombatHandler.grantFateGuard(player.getUUID(), now + 200L);
				PathCombatHandler.grantGuaranteedCrits(player.getUUID(), 6);
				for (LivingEntity e : enemies) {
					for (MobEffectInstance eff : new ArrayList<>(e.getActiveEffects())) {
						if (eff.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
							e.removeEffect(eff.getEffect());
						}
					}
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 3));
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 0.85F, true);
				}
			}
			case DESTINY_JUDGEMENT -> {
				// 【命运终判】：对范围内血量最高的 Boss/强敌降下巨额因果终判真伤
				LivingEntity boss = enemies.stream().max(Comparator.comparingDouble(LivingEntity::getHealth)).orElse(aimTarget);
				if (boss != null) {
					spawnVisualLightning(sl, boss.position());
					PathCombatHandler.dealExtraPathDamage(player, boss, ultDmg * 1.85F, true);
					sl.sendParticles(ParticleTypes.END_ROD, boss.getX(), boss.getY() + 1.5, boss.getZ(), 45, 0.6, 1.5, 0.6, 0.2);
				}
				for (LivingEntity e : enemies) {
					if (e != boss) {
						PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 0.70F, true);
					}
				}
			}
			case SILENT_EXECUTION -> {
				// 【影王绝命】：瞬隐连续背刺斩杀最多 5 名敌人
				player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 120, 0));
				int count = Math.min(5, enemies.size());
				for (int i = 0; i < count; i++) {
					LivingEntity e = enemies.get(i);
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.40F, true);
					sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, e.getX(), e.getY() + 1.0, e.getZ(), 14, 0.4, 0.4, 0.4, 0.2);
				}
			}
			case ALL_BESOTTED -> {
				// 【众生沉沦】：全屏魅惑互殴 + 深度易伤 + 抽取巨量生命回满
				PathDomainManager.provokeInfighting(enemies);
				for (LivingEntity e : enemies) {
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 3));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 4));
					PathCombatHandler.dealExtraPathDamage(player, e, ultDmg * 1.05F, true);
				}
				player.setHealth(player.getMaxHealth());
				sl.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.4, player.getZ(), 35, 4.0, 1.2, 4.0, 0.1);
			}
		}

		sl.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.6F, 1.45F);
		player.sendSystemMessage(Component.translatable("message.xishen.skill.ultimate_cast", skillName)
				.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
	}

	// =========================================================================
	// 辅助方法
	// =========================================================================
	private static List<LivingEntity> findEnemies(ServerLevel sl, ServerPlayer player, double radius) {
		return sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
				e -> e != player && e.isAlive() && PathDomainManager.isHostileTarget(player, e));
	}

	private static LivingEntity findAimTarget(ServerLevel sl, ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 end = eye.add(look.scale(range));
		AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.5);
		LivingEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, search,
				ent -> ent != player && ent.isAlive() && PathDomainManager.isHostileTarget(player, ent))) {
			var hit = e.getBoundingBox().inflate(1.2).clip(eye, end);
			if (hit.isPresent()) {
				double d = eye.distanceToSqr(hit.get());
				if (d < bestDist) {
					bestDist = d;
					best = e;
				}
			}
		}
		return best;
	}

	private static void castLineBeam(ServerLevel sl, ServerPlayer player, double range, float dmg,
			net.minecraft.core.particles.ParticleOptions particle, boolean magic) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		for (double d = 1.5; d <= range; d += 1.2) {
			Vec3 pt = eye.add(look.scale(d));
			sl.sendParticles(particle, pt.x, pt.y, pt.z, 2, 0.15, 0.15, 0.15, 0.02);
		}
		AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.8);
		Vec3 end = eye.add(look.scale(range));
		for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
				ent -> ent != player && ent.isAlive() && PathDomainManager.isHostileTarget(player, ent))) {
			if (e.getBoundingBox().inflate(1.2).clip(eye, end).isPresent()) {
				PathCombatHandler.dealExtraPathDamage(player, e, dmg, magic);
			}
		}
	}

	private static void blinkForward(ServerLevel sl, ServerPlayer player, double maxDist) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(maxDist));
		BlockHitResult hit = sl.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 dest = (hit.getType() == HitResult.Type.BLOCK)
				? hit.getLocation().subtract(player.getLookAngle().scale(0.8))
				: end;
		player.teleportTo(dest.x, dest.y, dest.z);
		player.fallDistance = 0.0F;
	}

	private static void spawnVisualLightning(ServerLevel sl, Vec3 pos) {
		LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
		if (bolt != null) {
			bolt.moveTo(pos.x, pos.y, pos.z);
			bolt.setVisualOnly(true);
			sl.addFreshEntity(bolt);
		}
	}

	private static void clearHarmful(LivingEntity entity, int maxCount) {
		int removed = 0;
		for (MobEffectInstance eff : new ArrayList<>(entity.getActiveEffects())) {
			if (eff.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
				entity.removeEffect(eff.getEffect());
				removed++;
				if (removed >= maxCount) {
					break;
				}
			}
		}
	}

	private static void fullRepair(ItemStack stack) {
		if (!stack.isEmpty() && stack.isDamageableItem() && stack.getDamageValue() > 0) {
			stack.setDamageValue(0);
		}
	}

	private static BlockPos findNearestRareOre(ServerLevel sl, BlockPos center, int radius) {
		BlockPos best = null;
		double bestSq = Double.MAX_VALUE;
		for (BlockPos p : BlockPos.betweenClosed(center.offset(-radius, -8, -radius), center.offset(radius, 8, radius))) {
			BlockState s = sl.getBlockState(p);
			if (s.is(BlockTags.DIAMOND_ORES) || s.is(BlockTags.EMERALD_ORES) || s.is(BlockTags.GOLD_ORES)) {
				double dSq = p.distSqr(center);
				if (dSq < bestSq) {
					bestSq = dSq;
					best = p.immutable();
				}
			}
		}
		return best;
	}
}
