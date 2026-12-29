package com.xishen.entity;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * 禁忌之海原生眷属灾厄 —— 禁忌咒鱼（忌灾眷属）。
 *
 * <p>原著设定：体型极为庞大的深海海洋生物，身披发光古老咒文，喜暗冷深水且视力较差；
 * 静止潜行玩家不易被其察觉，但水中游动与冲刺会从远距引来高速冲撞撕咬，
 * 附带深海寒咒迟滞，对巫、卜两大神道行者存在原著克制压迫。
 */
public class CursedAbyssalFishEntity extends Monster {
	public CursedAbyssalFishEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 16;
		this.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0.0F);
		this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.04F, 0.1F, true);
		this.lookControl = new SmoothSwimmingLookControl(this, 10);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 84.0)
				.add(Attributes.ATTACK_DAMAGE, 12.0)
				.add(Attributes.MOVEMENT_SPEED, 1.05)
				.add(Attributes.ARMOR, 8.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
				.add(Attributes.FOLLOW_RANGE, 22.0);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new WaterBoundPathNavigation(this, level);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, true));
		this.goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 20));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		// 原著「视力较差」：仅当玩家近身 7 格内，或在水中游动/冲刺制造水波时才会从远距锁定
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, target -> {
			if (target == null || !target.isInWater()) {
				return false;
			}
			double distSq = this.distanceToSqr(target);
			if (distSq <= 49.0) {
				return true;
			}
			return target.isSwimming() || target.isSprinting() || target.getDeltaMovement().horizontalDistanceSqr() > 0.015;
		}));
	}

	@Override
	public boolean checkSpawnObstruction(LevelReader level) {
		return level.isUnobstructed(this);
	}

	@Override
	public void baseTick() {
		int air = this.getAirSupply();
		super.baseTick();
		if (this.isAlive() && !this.isInWaterOrBubble()) {
			this.setAirSupply(air - 1);
			if (this.getAirSupply() == -20) {
				this.setAirSupply(0);
				this.hurt(this.damageSources().drown(), 2.0F);
			}
		} else {
			this.setAirSupply(300);
		}
	}

	@Override
	public void travel(Vec3 travelVector) {
		if (this.isEffectiveAi() && this.isInWater()) {
			this.moveRelative(this.getSpeed(), travelVector);
			this.move(MoverType.SELF, this.getDeltaMovement());
			this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
			if (this.getTarget() == null) {
				this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.005, 0.0));
			}
		} else {
			super.travel(travelVector);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide && this.isInWater() && this.random.nextInt(5) == 0) {
			this.level().addParticle(ParticleTypes.GLOW,
					this.getRandomX(1.1), this.getRandomY(), this.getRandomZ(1.1), 0.0, 0.02, 0.0);
		}
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
			living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 80, 1));
			if (living instanceof Player player) {
				var data = PathAttachments.get(player);
				if (data.isChosen(PathType.WU) || data.isChosen(PathType.BU)) {
					// 忌灾眷属对巫、卜神道的原著克制：深海禁忌黑暗压迫
					living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0));
				}
			}
		}
		return hit;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.ELDER_GUARDIAN_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.GUARDIAN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.GUARDIAN_DEATH;
	}

	public static boolean checkAbyssalWaterSpawnRules(EntityType<CursedAbyssalFishEntity> type,
			ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
		return level.getDifficulty() != Difficulty.PEACEFUL
				&& level.getFluidState(pos).is(FluidTags.WATER)
				&& level.getFluidState(pos.below()).is(FluidTags.WATER);
	}
}
