package com.xishen.entity;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
 * 叹息旷野原生眷属灾厄 —— 骸骨苍狼（息灾眷属）。
 *
 * <p>原著设定：平原骨架巨兽，适应极端天气、速度快、力量大；接入 {@code #minecraft:undead} 标签可与巫神道镇魂法器联动，
 * 扑咬附带强击退与叹息虚弱，对巧神道行者具备原著克制压迫。
 */
public class SighBoneHoundEntity extends Monster {
	public SighBoneHoundEntity(EntityType<? extends Monster> type, Level level) {
		super(type, level);
		this.xpReward = 11;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, 52.0)
				.add(Attributes.ATTACK_DAMAGE, 10.0)
				.add(Attributes.ATTACK_KNOCKBACK, 1.2)
				.add(Attributes.MOVEMENT_SPEED, 0.39)
				.add(Attributes.ARMOR, 6.0)
				.add(Attributes.FOLLOW_RANGE, 28.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.48F));
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.95));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
		this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 15, true, false,
				e -> GrayCalamityEntity.isRivalFaction(CalamitySpec.Faction.SIGH_PLAIN, e)));
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide && this.random.nextInt(5) == 0) {
			this.level().addParticle(ParticleTypes.ASH,
					this.getRandomX(0.7), this.getRandomY(), this.getRandomZ(0.7), 0.0, 0.03, 0.0);
		}
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
			if (living instanceof Player player && PathAttachments.get(player).isChosen(PathType.QIAO)) {
				// 息灾眷属对巧神道的克制：额外侵蚀虚弱与挖掘迟缓
				living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 80, 1));
			}
		}
		return hit;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.WITHER_SKELETON_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.SKELETON_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SKELETON_DEATH;
	}

	public static boolean checkGraySpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level,
			MobSpawnType reason, BlockPos pos, RandomSource random) {
		return level.getDifficulty() != Difficulty.PEACEFUL
				&& checkMobSpawnRules(type, level, reason, pos, random);
	}
}
