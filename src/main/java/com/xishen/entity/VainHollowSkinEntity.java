package com.xishen.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.phys.Vec3;

/**
 * 虚妄山脉原生眷属灾厄 —— 虚妄空皮（妄灾眷属）。
 *
 * <p>原著设定：适应极端陡峭山地的无眼球空洞动物皮囊；免疫摔落、高迈步攀崖，
 * 受创后如同空皮随风掀开般瞬步侧闪绕至敌侧偷袭，抓击附带短暂虚妄黑暗。
 */
public class VainHollowSkinEntity extends Monster {
	private int blinkCooldown = 0;

	public VainHollowSkinEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 12;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 58.0)
				.add(Attributes.ATTACK_DAMAGE, 9.0)
				.add(Attributes.MOVEMENT_SPEED, 0.34)
				.add(Attributes.ARMOR, 5.0)
				.add(Attributes.STEP_HEIGHT, 1.5)
				.add(Attributes.SAFE_FALL_DISTANCE, 24.0)
				.add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.0)
				.add(Attributes.FOLLOW_RANGE, 26.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.52F));
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.95));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.blinkCooldown > 0) {
			this.blinkCooldown--;
		}
		if (this.level().isClientSide && this.random.nextInt(9) == 0) {
			this.level().addParticle(ParticleTypes.SMOKE,
					this.getRandomX(0.6), this.getRandomY(), this.getRandomZ(0.6), 0.0, 0.02, 0.0);
		}
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		boolean hurt = super.hurt(source, amount);
		if (hurt && !this.level().isClientSide && this.isAlive()
				&& this.blinkCooldown <= 0
				&& this.getHealth() <= this.getMaxHealth() * 0.70F
				&& source.getEntity() instanceof LivingEntity attacker) {
			// 空皮掀风侧闪绕背
			this.blinkCooldown = 100;
			double angle = (this.random.nextBoolean() ? 1.0 : -1.0) * (Math.PI * 0.65);
			Vec3 offset = attacker.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().yRot((float) angle).scale(4.5);
			double tx = attacker.getX() + offset.x;
			double ty = attacker.getY() + 0.2;
			double tz = attacker.getZ() + offset.z;
			BlockPos dest = BlockPos.containing(tx, ty, tz);
			if (this.level().getBlockState(dest).isAir() && this.level().getBlockState(dest.above()).isAir()) {
				ServerLevel sl = (ServerLevel) this.level();
				sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.9, this.getZ(), 14, 0.4, 0.6, 0.4, 0.08);
				this.teleportTo(tx, ty, tz);
				sl.sendParticles(ParticleTypes.CLOUD, tx, ty + 0.9, tz, 14, 0.4, 0.6, 0.4, 0.08);
				sl.playSound(null, tx, ty, tz, SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 0.9F, 0.7F);
			}
		}
		return hurt;
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0));
		}
		return hit;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.PHANTOM_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.PHANTOM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.PHANTOM_DEATH;
	}

	public static boolean checkGraySpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level,
			MobSpawnType reason, BlockPos pos, RandomSource random) {
		return level.getDifficulty() != Difficulty.PEACEFUL
				&& checkMobSpawnRules(type, level, reason, pos, random);
	}
}
