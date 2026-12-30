package com.xishen.entity;

import com.xishen.item.OperaMaskItem;
import com.xishen.item.OperaRobeItem;
import com.xishen.path.PathAttachments;
import com.xishen.path.PathData;
import com.xishen.path.PathRoute;
import com.xishen.path.PathType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 鬼嘲深渊原生眷属灾厄 —— 鬼嘲影虫（嘲灾眷属）。
 *
 * <p>原著设定：多属地下/深渊虫类，喜阴暗群居、生命力极强，外形为仅有双眼与裂嘴呈猩红空洞的漆黑暗影；
 * 受击呼唤同伴围攻，扑击附带短暂鬼嘲致盲干扰，对戏神道行者存在原著宿命克制压迫。
 */
public class AbyssShadowBugEntity extends Monster {
	public AbyssShadowBugEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 9;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 44.0)
				.add(Attributes.ATTACK_DAMAGE, 7.0)
				.add(Attributes.MOVEMENT_SPEED, 0.34)
				.add(Attributes.ARMOR, 4.0)
				.add(Attributes.FOLLOW_RANGE, 24.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.42F));
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, candidate -> {
			if (!(candidate instanceof Player player)) {
				return false;
			}
			if ((OperaRobeItem.isWearing(player) || OperaMaskItem.isWearing(player))
					&& PathAttachments.get(player).chosenRoute() == PathRoute.XI_NIUQU) {
				return false;
			}
			return true;
		}));
		this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 15, true, false,
				e -> GrayCalamityEntity.isRivalFaction(CalamitySpec.Faction.GHOST_ABYSS, e)));
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide) {
			if (this.random.nextInt(7) == 0) {
				this.level().addParticle(ParticleTypes.CRIMSON_SPORE,
						this.getRandomX(0.6), this.getRandomY(), this.getRandomZ(0.6), 0.0, 0.02, 0.0);
			}
			return;
		}
		// 生命力极强：阴暗环境中缓慢自愈
		if (this.isAlive() && this.tickCount % 80 == 0 && this.getHealth() < this.getMaxHealth()) {
			this.heal(1.0F);
		}
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
			if (living instanceof Player player) {
				PathData data = PathAttachments.get(player);
				if (data.isChosen(PathType.XI) && data.chosenRoute() != PathRoute.XI_NIUQU) {
					// 嘲灾眷属对戏神道的宿命压迫：额外轻微精神震颤（扭曲戏神道豁免）
					living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0));
				}
			}
			if (this.level() instanceof ServerLevel sl) {
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE,
						living.getX(), living.getY() + 1.0, living.getZ(), 10, 0.3, 0.4, 0.3, 0.05);
			}
		}
		return hit;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.SPIDER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.SILVERFISH_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.VEX_DEATH;
	}

	public static boolean checkGraySpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level,
			MobSpawnType reason, BlockPos pos, RandomSource random) {
		return level.getDifficulty() != Difficulty.PEACEFUL
				&& checkMobSpawnRules(type, level, reason, pos, random);
	}
}
