package com.xishen.entity;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathType;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 苦肉浊林扎根植物灾厄（二阶血肉藤蔓、八阶血肉柳树）：扎根难移、鞭挞吸血、幽绿致幻瘴气与残血钻地回血。 */
public class RootedCalamityEntity extends GrayCalamityEntity {
	private boolean burrowedOnce = false;

	public RootedCalamityEntity(EntityType<? extends Monster> type, Level level, CalamitySpec spec) {
		super(type, level, spec);
	}

	@Override
	protected void registerCalamityGoals() {
		this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, (float) this.spec.followRange));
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
		Vec3 vel = this.getDeltaMovement();
		this.setDeltaMovement(0.0, vel.y, 0.0);
		if (!this.level().isClientSide && this.isAlive() && this.tickCount % 60 == 0
				&& this.getHealth() < this.getMaxHealth()) {
			this.heal(this.spec.tier >= 8 ? 3.5F : 1.0F);
		}
	}

	@Override
	protected void tickSpecialSkill(ServerLevel sl, LivingEntity target) {
		this.getLookControl().setLookAt(target, 30.0F, 30.0F);
		double distSq = this.distanceToSqr(target);

		if (this.spec.combatKit == CalamitySpec.CombatKit.TENDRIL_SNARE) {
			if (distSq <= 25.0) {
				this.specialCooldown = 30;
				drawParticleBeam(sl, this.getEyePosition(), target.getEyePosition(), ParticleTypes.CRIMSON_SPORE, 6);
				target.hurt(this.damageSources().mobAttack(this), 6.5F);
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 3));
				target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 1));
				this.heal(2.5F);
			}
			return;
		}

		// 八阶血肉柳树（原著第 1592 章）：满天血肉柳枝远距狂舞抽打 + 幽绿致幻瘴气 + 残血钻地硬抗回血
		if (!this.burrowedOnce && this.getHealth() < this.getMaxHealth() * 0.35F) {
			this.burrowedOnce = true;
			this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 2));
			this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 3));
			sl.sendParticles(ParticleTypes.WARPED_SPORE, this.getX(), this.getY() + 1.5, this.getZ(), 50, 3.0, 2.0, 3.0, 0.12);
			sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WART_BLOCK_BREAK, SoundSource.HOSTILE, 1.4F, 0.5F);
		}

		this.specialCooldown = 44;
		if (distSq <= 256.0) {
			boolean isBing = target instanceof Player p && PathAttachments.get(p).isChosen(PathType.BING);
			float whipDmg = isBing ? 20.0F : 16.0F;
			drawParticleBeam(sl, this.position().add(0, 2.8, 0), target.getEyePosition(), ParticleTypes.CRIMSON_SPORE, 12);
			target.hurt(this.damageSources().mobAttack(this), whipDmg);
			this.heal(6.0F);
			sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SLIME_ATTACK, SoundSource.HOSTILE, 1.3F, 0.5F);
		}
		// 释放 12 格幽绿致幻瘴气
		for (LivingEntity e : nearbyTargets(sl, 12.0)) {
			e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
			e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 2));
			e.addEffect(new MobEffectInstance(MobEffects.HUNGER, 140, 2));
		}
		sl.sendParticles(ParticleTypes.WARPED_SPORE, this.getX(), this.getY() + 2.2, this.getZ(), 36, 4.5, 1.5, 4.5, 0.06);
	}
}
