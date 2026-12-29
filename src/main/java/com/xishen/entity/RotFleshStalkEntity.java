package com.xishen.entity;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathType;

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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * 苦肉浊林原生眷属灾厄 —— 苦肉根株（浊灾眷属）。
 *
 * <p>原著设定：介于动植物之间的畸变血肉花株，扎根林中不轻易移动、生命力极强且依赖汲取养分；
 * 近身 4 格挥击抽血自愈，4~14 格喷吐腐肉毒孢汲取饥饿与生命，对兵神道行者存在原著克制。
 */
public class RotFleshStalkEntity extends Monster {
	private int attackCooldown = 0;

	public RotFleshStalkEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 14;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 76.0)
				.add(Attributes.ATTACK_DAMAGE, 11.0)
				.add(Attributes.MOVEMENT_SPEED, 0.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(Attributes.ARMOR, 8.0)
				.add(Attributes.FOLLOW_RANGE, 16.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 16.0F));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		// 扎根大地，水平不滑动
		Vec3 vel = this.getDeltaMovement();
		this.setDeltaMovement(0.0, vel.y, 0.0);

		if (this.level().isClientSide) {
			if (this.random.nextInt(8) == 0) {
				this.level().addParticle(ParticleTypes.CRIMSON_SPORE,
						this.getRandomX(0.9), this.getY() + 1.4, this.getRandomZ(0.9), 0.0, 0.04, 0.0);
			}
			return;
		}

		// 扎根缓慢汲取大地养分回血
		if (this.isAlive() && this.tickCount % 60 == 0 && this.getHealth() < this.getMaxHealth()) {
			this.heal(1.0F);
		}

		if (this.attackCooldown > 0) {
			this.attackCooldown--;
			return;
		}

		LivingEntity target = this.getTarget();
		if (target == null || !target.isAlive() || !this.hasLineOfSight(target)) {
			return;
		}

		this.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distSq = this.distanceToSqr(target);
		ServerLevel sl = (ServerLevel) this.level();

		if (distSq <= 16.0) {
			// 近身触须重击 + 汲血自愈
			this.attackCooldown = 24;
			boolean isBing = target instanceof Player p && PathAttachments.get(p).isChosen(PathType.BING);
			float dmg = isBing ? 13.5F : 11.0F;
			if (target.hurt(this.damageSources().mobAttack(this), dmg)) {
				this.heal(4.5F);
				target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 1));
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE, target.getX(), target.getY() + 1.0, target.getZ(),
						14, 0.4, 0.5, 0.4, 0.08);
				sl.playSound(null, this.getX(), this.getY(), this.getZ(),
						SoundEvents.SLIME_ATTACK, SoundSource.HOSTILE, 1.0F, 0.65F);
			}
		} else if (distSq <= 210.0) {
			// 远程腐肉毒孢喷射
			this.attackCooldown = 48;
			Vec3 start = this.position().add(0.0, 1.45, 0.0);
			Vec3 end = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
			for (int i = 1; i <= 8; i++) {
				Vec3 pt = start.lerp(end, i / 8.0);
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE, pt.x, pt.y, pt.z, 3, 0.15, 0.15, 0.15, 0.02);
			}
			target.hurt(this.damageSources().indirectMagic(this, this), 6.5F);
			target.addEffect(new MobEffectInstance(MobEffects.POISON, 90, 1));
			target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 120, 1));
			this.heal(2.0F);
			sl.playSound(null, this.getX(), this.getY(), this.getZ(),
					SoundEvents.LLAMA_SPIT, SoundSource.HOSTILE, 1.0F, 0.55F);
		}
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (this.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.CRIMSON_SPORE, this.getX(), this.getY() + 1.0, this.getZ(),
					35, 1.0, 0.8, 1.0, 0.12);
		}
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.SLIME_SQUISH_SMALL;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.WART_BLOCK_HIT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SLIME_DEATH;
	}

	public static boolean checkGraySpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level,
			MobSpawnType reason, BlockPos pos, RandomSource random) {
		return level.getDifficulty() != Difficulty.PEACEFUL
				&& checkMobSpawnRules(type, level, reason, pos, random);
	}
}
