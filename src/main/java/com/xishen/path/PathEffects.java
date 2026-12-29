package com.xishen.path;

import com.xishen.XishenMod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 神道高武等级效果与常驻属性底盘总控：
 *
 * <ul>
 *   <li>每次登录、重生、觉醒、升阶、重置时调用 {@link #applyPassive}，先清空全部旧修饰符再按当前主修路径与阶位（1~9 阶）精确重算</li>
 *   <li>高武压制曲线：1~3 阶初窥超凡、4~6 阶中坚领域、7~9 阶高阶魁首至九阶半神（9 阶满配可达 +30~42 攻击、+40~60 生命、高甲高韧高移速，正面碾压原版怪物与 Boss）</li>
 *   <li>升阶瞬间触发 {@link #onTierUp}：播报本阶觉醒的原著技能名、播放阶位突破特效并回补新增长的生命值</li>
 * </ul>
 */
public final class PathEffects {
	private PathEffects() {
	}

	private static final ResourceLocation MOD_HEALTH = XishenMod.id("path_max_health");
	private static final ResourceLocation MOD_ATTACK = XishenMod.id("path_attack_damage");
	private static final ResourceLocation MOD_ATTACK_SPEED = XishenMod.id("path_attack_speed");
	private static final ResourceLocation MOD_ARMOR = XishenMod.id("path_armor");
	private static final ResourceLocation MOD_TOUGHNESS = XishenMod.id("path_armor_toughness");
	private static final ResourceLocation MOD_SPEED = XishenMod.id("path_move_speed");
	private static final ResourceLocation MOD_SNEAK = XishenMod.id("path_sneak_speed");
	private static final ResourceLocation MOD_KB_RES = XishenMod.id("path_kb_resistance");
	private static final ResourceLocation MOD_ATTACK_KB = XishenMod.id("path_attack_knockback");
	private static final ResourceLocation MOD_SWEEP = XishenMod.id("path_sweeping");
	private static final ResourceLocation MOD_BLOCK_REACH = XishenMod.id("path_block_reach");
	private static final ResourceLocation MOD_ENTITY_REACH = XishenMod.id("path_entity_reach");
	private static final ResourceLocation MOD_MINING = XishenMod.id("path_mining_efficiency");
	private static final ResourceLocation MOD_LUCK = XishenMod.id("path_luck");
	private static final ResourceLocation MOD_SAFE_FALL = XishenMod.id("path_safe_fall");
	private static final ResourceLocation MOD_FALL_MULT = XishenMod.id("path_fall_mult");
	private static final ResourceLocation MOD_JUMP = XishenMod.id("path_jump_strength");
	private static final ResourceLocation MOD_STEP = XishenMod.id("path_step_height");

	/** 升阶/觉醒瞬间调用一次：展示本阶原著具名技能、粒子异象与高武回血 */
	public static void onTierUp(ServerPlayer player, PathType type, int newLevel) {
		PathData data = PathAttachments.get(player);
		PathRoute route = data.chosenRoute();
		if (route == null || route.path() != type) {
			route = PathRoute.defaultFor(type);
		}
		String skillName = route.skillName(newLevel);
		player.sendSystemMessage(Component.translatable("message.xishen.path.skill_unlocked",
				newLevel, skillName, route.zhName()).withStyle(newLevel >= 7 ? ChatFormatting.GOLD : ChatFormatting.AQUA));

		if (newLevel == 4) {
			player.sendSystemMessage(Component.translatable("message.xishen.path.domain_unlocked", skillName)
					.withStyle(ChatFormatting.LIGHT_PURPLE));
		} else if (newLevel == 6) {
			player.sendSystemMessage(Component.translatable("message.xishen.path.ultimate_unlocked", skillName)
					.withStyle(ChatFormatting.GOLD));
		} else if (newLevel == 9) {
			player.sendSystemMessage(Component.translatable("message.xishen.path.demigod_ascended",
					Component.translatable(type.translationKey()), route.zhName())
					.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		}

		if (player.level() instanceof ServerLevel sl) {
			int count = newLevel >= 7 ? 45 : (newLevel >= 4 ? 28 : 16);
			sl.sendParticles(newLevel >= 7 ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT,
					player.getX(), player.getY() + 1.0, player.getZ(), count, 0.7, 1.0, 0.7, 0.12);
			if (newLevel == 4 || newLevel == 9) {
				sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
						player.getX(), player.getY() + 1.2, player.getZ(), 30, 0.6, 0.8, 0.6, 0.25);
			}
		}
		player.playNotifySound(newLevel >= 9 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP,
				SoundSource.PLAYERS, 0.9F, newLevel >= 9 ? 1.0F : 1.15F);
	}

	/**
	 * 重算 1~9 阶高武常驻属性底盘（每次登录、重生、觉醒、升阶、重置调用）。
	 * 始终先移除所有旧修饰符再按当前主修路径与阶位重加，绝不产生叠加 Bug。
	 */
	public static void applyPassive(ServerPlayer player) {
		clearAllModifiers(player);

		PathData data = PathAttachments.get(player);
		if (!data.hasChosenPath()) {
			clampHealth(player);
			return;
		}
		PathRoute route = data.chosenRoute();
		int lv = data.chosenLevel();
		if (route == null || lv <= 0) {
			clampHealth(player);
			return;
		}

		// 高武非线性成长因子（1阶=0.14, 3阶=0.34, 4阶=0.47, 6阶=0.69, 7阶=0.80, 9阶半神=1.20 爆发跃迁）
		double p = powerCurve(lv);

		// 默认通用高武底盘（所有 9 阶半神都具备强横肉身，确保任何路径 7~9 阶都不刮痧）
		double hp = 32.0 * p;
		double atk = 22.0 * p;
		double atkSpd = 0.28 * p;
		double armor = 12.0 * p;
		double tough = 6.0 * p;
		double speed = 0.24 * p;
		double sneak = 0.0;
		double kbRes = 0.45 * p;
		double atkKb = 0.0;
		double sweep = 0.0;
		double blkReach = 0.0;
		double entReach = 0.0;
		double mining = 0.0;
		double luck = 0.0;
		double safeFall = 4.0 * p;
		double fallMult = 0.0;
		double jump = 0.0;
		double step = lv >= 4 ? 0.5 : 0.0;

		switch (route.statProfile()) {
			case AGILE_BURST -> {
				hp = 34.0 * p; atk = 28.0 * p; atkSpd = 0.48 * p; armor = 12.0 * p;
				speed = 0.36 * p; jump = 0.14 * p; safeFall = 10.0 * p;
			}
			case BRUISER_STRIKE -> {
				hp = 46.0 * p; atk = 32.0 * p; atkSpd = 0.35 * p; armor = 16.0 * p;
				tough = 9.0 * p; speed = 0.28 * p; kbRes = 0.75 * p; sweep = 0.5 * p;
			}
			case TANK_IMPACT -> {
				hp = 54.0 * p; atk = 26.0 * p; armor = 20.0 * p; tough = 11.0 * p;
				speed = 0.26 * p; kbRes = 0.90 * p; atkKb = 1.6 * p; jump = 0.18 * p; safeFall = 14.0 * p;
			}
			case TRICKSTER_RANGE -> {
				hp = 32.0 * p; atk = 25.0 * p; atkSpd = 0.42 * p; speed = 0.34 * p;
				entReach = 2.2 * p; blkReach = 2.0 * p; luck = 5.0 * p;
			}
			case WARLORD_ARMOR -> {
				hp = 48.0 * p; atk = 34.0 * p; atkSpd = 0.35 * p; armor = 22.0 * p;
				tough = 12.0 * p; kbRes = 0.85 * p; sweep = 0.65 * p;
			}
			case ASURA_BERSERK -> {
				hp = 42.0 * p; atk = 38.0 * p; atkSpd = 0.62 * p; armor = 14.0 * p;
				tough = 8.0 * p; speed = 0.36 * p; sweep = 0.70 * p; kbRes = 0.70 * p;
			}
			case HUNTER_SPEED -> {
				hp = 36.0 * p; atk = 32.0 * p; atkSpd = 0.52 * p; speed = 0.44 * p;
				entReach = 1.8 * p; jump = 0.14 * p; safeFall = 12.0 * p;
			}
			case PHANTOM_SPEED -> {
				hp = 32.0 * p; atk = 26.0 * p; atkSpd = 0.50 * p; speed = 0.46 * p;
				sneak = 0.45 * p; safeFall = 22.0 * p; fallMult = -0.65 * p; luck = 8.0 * p;
			}
			case NECRO_ROGUE -> {
				hp = 42.0 * p; atk = 28.0 * p; armor = 14.0 * p; speed = 0.34 * p;
				sneak = 0.35 * p; kbRes = 0.60 * p;
			}
			case BLOOD_VANGUARD -> {
				hp = 58.0 * p; atk = 34.0 * p; atkSpd = 0.46 * p; armor = 14.0 * p;
				tough = 8.0 * p; speed = 0.30 * p; kbRes = 0.70 * p;
			}
			case MEDIC_BALANCED -> {
				hp = 46.0 * p; atk = 24.0 * p; atkSpd = 0.44 * p; armor = 15.0 * p;
				tough = 8.0 * p; speed = 0.30 * p; entReach = 1.4 * p;
			}
			case VITAL_GUARDIAN -> {
				hp = 60.0 * p; atk = 22.0 * p; armor = 18.0 * p; tough = 11.0 * p;
				kbRes = 0.80 * p; speed = 0.24 * p;
			}
			case ARTISAN_STRIKE -> {
				hp = 38.0 * p; atk = 28.0 * p; armor = 16.0 * p; tough = 8.0 * p;
				entReach = 2.0 * p; blkReach = 2.5 * p; speed = 0.28 * p;
			}
			case TACTICIAN -> {
				hp = 36.0 * p; atk = 28.0 * p; atkSpd = 0.48 * p; armor = 14.0 * p;
				speed = 0.32 * p; luck = 6.0 * p; entReach = 1.5 * p;
			}
			case GAMBLER_CRIT -> {
				hp = 34.0 * p; atk = 27.0 * p; atkSpd = 0.42 * p; speed = 0.32 * p;
				luck = 10.0 * p;
			}
			case SCHOLAR_SAGE -> {
				hp = 38.0 * p; atk = 24.0 * p; armor = 15.0 * p; tough = 8.0 * p;
				entReach = 2.2 * p; blkReach = 2.0 * p; luck = 6.0 * p;
			}
			case SCHOLAR_MOBILE -> {
				hp = 36.0 * p; atk = 24.0 * p; speed = 0.40 * p; jump = 0.16 * p;
				safeFall = 14.0 * p; entReach = 2.4 * p; blkReach = 2.5 * p;
			}
			case TITAN_MINER -> {
				hp = 54.0 * p; atk = 32.0 * p; armor = 20.0 * p; tough = 11.0 * p;
				kbRes = 0.95 * p; atkKb = 2.0 * p; mining = 36.0 * p; blkReach = 2.0 * p;
				safeFall = 16.0 * p; fallMult = -0.55 * p;
			}
			case TITAN_DESTROYER -> {
				hp = 56.0 * p; atk = 40.0 * p; atkSpd = 0.36 * p; armor = 20.0 * p;
				tough = 12.0 * p; kbRes = 1.00 * p; atkKb = 2.6 * p; mining = 20.0 * p;
				sweep = 0.60 * p; safeFall = 16.0 * p;
			}
			case WEATHER_MAGE -> {
				hp = 38.0 * p; atk = 28.0 * p; speed = 0.36 * p; jump = 0.18 * p;
				safeFall = 18.0 * p; fallMult = -0.60 * p; luck = 9.0 * p; entReach = 1.8 * p;
			}
			case EARTH_GUARDIAN -> {
				hp = 56.0 * p; atk = 24.0 * p; armor = 22.0 * p; tough = 12.0 * p;
				kbRes = 0.95 * p; luck = 10.0 * p; mining = 12.0 * p;
			}
			case CRAFTER_DURABLE -> {
				hp = 48.0 * p; atk = 28.0 * p; armor = 22.0 * p; tough = 12.0 * p;
				blkReach = 4.0 * p; entReach = 1.8 * p; mining = 18.0 * p; kbRes = 0.75 * p;
			}
			case CRAFTER_REACH -> {
				hp = 40.0 * p; atk = 26.0 * p; armor = 18.0 * p; tough = 9.0 * p;
				blkReach = 5.5 * p; entReach = 2.5 * p; mining = 24.0 * p;
			}
			case CONTROLLER_REACH -> {
				hp = 40.0 * p; atk = 24.0 * p; armor = 14.0 * p; speed = 0.30 * p;
				entReach = 3.0 * p; blkReach = 2.5 * p;
			}
			case MYSTIC_CASTER -> {
				hp = 42.0 * p; atk = 26.0 * p; armor = 15.0 * p; tough = 9.0 * p;
				speed = 0.30 * p; entReach = 2.0 * p; luck = 5.0 * p;
			}
			case FORTUNE_ORACLE -> {
				hp = 36.0 * p; atk = 25.0 * p; atkSpd = 0.40 * p; speed = 0.34 * p;
				luck = 12.0 * p; safeFall = 16.0 * p; fallMult = -0.55 * p;
			}
			case ASSASSIN_LETHAL -> {
				hp = 34.0 * p; atk = 36.0 * p; atkSpd = 0.62 * p; speed = 0.46 * p;
				sneak = 0.50 * p; safeFall = 20.0 * p; fallMult = -0.60 * p;
			}
			case ALLURE_CONTROL -> {
				hp = 38.0 * p; atk = 28.0 * p; atkSpd = 0.44 * p; speed = 0.38 * p;
				luck = 7.0 * p; entReach = 1.6 * p;
			}
		}

		// 安全上限夹紧，防止极端数值导致原版客户端视角/物理抽搐
		kbRes = Math.min(1.0, kbRes);
		fallMult = Math.max(-0.85, fallMult);
		sweep = Math.min(1.0, sweep);

		double prevMax = player.getMaxHealth();
		setAdd(player, Attributes.MAX_HEALTH, MOD_HEALTH, Math.round(hp));
		setAdd(player, Attributes.ATTACK_DAMAGE, MOD_ATTACK, round1(atk));
		setAdd(player, Attributes.ATTACK_SPEED, MOD_ATTACK_SPEED, round2(atkSpd));
		setAdd(player, Attributes.ARMOR, MOD_ARMOR, round1(armor));
		setAdd(player, Attributes.ARMOR_TOUGHNESS, MOD_TOUGHNESS, round1(tough));
		setMultBase(player, Attributes.MOVEMENT_SPEED, MOD_SPEED, round2(speed));
		if (sneak > 0.0) {
			setAdd(player, Attributes.SNEAKING_SPEED, MOD_SNEAK, round2(sneak));
		}
		if (kbRes > 0.0) {
			setAdd(player, Attributes.KNOCKBACK_RESISTANCE, MOD_KB_RES, round2(kbRes));
		}
		if (atkKb > 0.0) {
			setAdd(player, Attributes.ATTACK_KNOCKBACK, MOD_ATTACK_KB, round2(atkKb));
		}
		if (sweep > 0.0) {
			setAdd(player, Attributes.SWEEPING_DAMAGE_RATIO, MOD_SWEEP, round2(sweep));
		}
		if (blkReach > 0.0) {
			setAdd(player, Attributes.BLOCK_INTERACTION_RANGE, MOD_BLOCK_REACH, round1(blkReach));
		}
		if (entReach > 0.0) {
			setAdd(player, Attributes.ENTITY_INTERACTION_RANGE, MOD_ENTITY_REACH, round1(entReach));
		}
		if (mining > 0.0) {
			setAdd(player, Attributes.MINING_EFFICIENCY, MOD_MINING, round1(mining));
		}
		if (luck > 0.0) {
			setAdd(player, Attributes.LUCK, MOD_LUCK, round1(luck));
		}
		if (safeFall > 0.0) {
			setAdd(player, Attributes.SAFE_FALL_DISTANCE, MOD_SAFE_FALL, round1(safeFall));
		}
		if (fallMult < 0.0) {
			setAdd(player, Attributes.FALL_DAMAGE_MULTIPLIER, MOD_FALL_MULT, round2(fallMult));
		}
		if (jump > 0.0) {
			setAdd(player, Attributes.JUMP_STRENGTH, MOD_JUMP, round2(jump));
		}
		if (step > 0.0) {
			setAdd(player, Attributes.STEP_HEIGHT, MOD_STEP, step);
		}

		// 若最大生命提高则同步补上增量，若下降则安全夹紧
		double newMax = player.getMaxHealth();
		if (newMax > prevMax) {
			player.setHealth((float) Math.min(newMax, player.getHealth() + (newMax - prevMax)));
		} else {
			clampHealth(player);
		}
	}

	/** 1~9 阶高武压制曲线：1阶 0.14 → 4阶(领域) 0.47 → 7阶(高阶) 0.80 → 9阶(半神) 1.20 */
	public static double powerCurve(int level) {
		return switch (Math.max(1, Math.min(9, level))) {
			case 1 -> 0.14;
			case 2 -> 0.23;
			case 3 -> 0.34;
			case 4 -> 0.47;
			case 5 -> 0.58;
			case 6 -> 0.70;
			case 7 -> 0.84;
			case 8 -> 1.00;
			default -> 1.22; // 9 阶半神跃迁
		};
	}

	private static void clearAllModifiers(ServerPlayer player) {
		remove(player, Attributes.MAX_HEALTH, MOD_HEALTH);
		remove(player, Attributes.ATTACK_DAMAGE, MOD_ATTACK);
		remove(player, Attributes.ATTACK_SPEED, MOD_ATTACK_SPEED);
		remove(player, Attributes.ARMOR, MOD_ARMOR);
		remove(player, Attributes.ARMOR_TOUGHNESS, MOD_TOUGHNESS);
		remove(player, Attributes.MOVEMENT_SPEED, MOD_SPEED);
		remove(player, Attributes.SNEAKING_SPEED, MOD_SNEAK);
		remove(player, Attributes.KNOCKBACK_RESISTANCE, MOD_KB_RES);
		remove(player, Attributes.ATTACK_KNOCKBACK, MOD_ATTACK_KB);
		remove(player, Attributes.SWEEPING_DAMAGE_RATIO, MOD_SWEEP);
		remove(player, Attributes.BLOCK_INTERACTION_RANGE, MOD_BLOCK_REACH);
		remove(player, Attributes.ENTITY_INTERACTION_RANGE, MOD_ENTITY_REACH);
		remove(player, Attributes.MINING_EFFICIENCY, MOD_MINING);
		remove(player, Attributes.LUCK, MOD_LUCK);
		remove(player, Attributes.SAFE_FALL_DISTANCE, MOD_SAFE_FALL);
		remove(player, Attributes.FALL_DAMAGE_MULTIPLIER, MOD_FALL_MULT);
		remove(player, Attributes.JUMP_STRENGTH, MOD_JUMP);
		remove(player, Attributes.STEP_HEIGHT, MOD_STEP);
	}

	private static void remove(ServerPlayer player, Holder<Attribute> attr, ResourceLocation id) {
		AttributeInstance inst = player.getAttribute(attr);
		if (inst != null) {
			inst.removeModifier(id);
		}
	}

	private static void setAdd(ServerPlayer player, Holder<Attribute> attr, ResourceLocation id, double amount) {
		if (Math.abs(amount) < 1e-4) {
			return;
		}
		AttributeInstance inst = player.getAttribute(attr);
		if (inst != null) {
			inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
		}
	}

	private static void setMultBase(ServerPlayer player, Holder<Attribute> attr, ResourceLocation id, double amount) {
		if (Math.abs(amount) < 1e-4) {
			return;
		}
		AttributeInstance inst = player.getAttribute(attr);
		if (inst != null) {
			inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}

	private static void clampHealth(ServerPlayer player) {
		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}

	private static double round1(double v) {
		return Math.round(v * 10.0) / 10.0;
	}

	private static double round2(double v) {
		return Math.round(v * 100.0) / 100.0;
	}
}
