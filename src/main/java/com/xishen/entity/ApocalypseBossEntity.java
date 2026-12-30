package com.xishen.entity;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathData;
import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 六大灭世灾厄世界级 Boss 实体基类（嘲 / 忌 / 息 / 浊 / 妄 / 思）：
 *
 * <ul>
 *   <li>每尊灭世均具备 <b>5 套严格考据自 1922 章原著的招牌灭世技能</b>（4 套轮转战技 + 二阶段灭世终极技），施放时实时同步至自定义灭世 Boss 血条播报</li>
 *   <li>50% 血量触发「二阶段 · 灭世解放」与十六字原著注词全屏宣告</li>
 *   <li>遵循原著生态法则：嘲灾与息灾碰面死斗；对应天敌神道 +25% 压制伤害；思灾物理减伤 35%；妄灾能量剥削反震</li>
 *   <li>绝不破坏地形方块（所有雷霆、风洞、纸爆与毒瘴均为无火无破坏安全结算）</li>
 * </ul>
 */
public class ApocalypseBossEntity extends Monster {
	private final ApocalypseSpec spec;
	private final ServerBossEvent bossEvent;

	private boolean phaseTwo = false;
	private int skillCooldown = 45;
	private int ultimateCooldown = 180;
	private int summonCooldown = 220;
	private int skillCycle = 0;
	private int summonedMinions = 0;

	/** 实时同步在自定义 Boss 血条上的当前施法技能横幅倒计时 */
	private String activeSkillBanner = null;
	private int skillBannerTicks = 0;

	/** 妄灾【能量剥削】反震护盾剩余 tick */
	private int wangPeelBarrierTicks = 0;
	/** 防止妄灾反震递归触发 hurt */
	private static final ThreadLocal<Boolean> IN_REFLECT = ThreadLocal.withInitial(() -> false);

	/** 嘲灾【猩红戏法】延迟引爆的红纸雷坐标与倒计时 */
	private Vec3 pendingCrimsonBombPos = null;
	private int pendingCrimsonBombTicks = 0;

	public ApocalypseBossEntity(EntityType<? extends Monster> type, Level level, ApocalypseSpec spec) {
		super(type, level);
		this.spec = spec;
		this.xpReward = spec.xpReward;
		this.bossEvent = new ServerBossEvent(
				buildBossTitle(null),
				spec.bossBarColor,
				BossEvent.BossBarOverlay.NOTCHED_12);
		this.bossEvent.setDarkenScreen(true);

		if (spec.flying) {
			this.moveControl = new FlyingMoveControl(this, 24, true);
			this.setNoGravity(true);
		}
		if (level != null && !level.isClientSide) {
			this.registerBossGoals();
		}
	}

	private Component buildBossTitle(String castingSkill) {
		String prefix = this.phaseTwo
				? "【灭世解放 · " + this.spec.zhName + "】"
				: "【灭世 · " + this.spec.zhName + "】";
		if (castingSkill != null && !castingSkill.isEmpty()) {
			return Component.literal(prefix + "◆ " + castingSkill);
		}
		return Component.literal(prefix + this.spec.epithetZh);
	}

	private void announceSkillBanner(String skillName) {
		this.activeSkillBanner = skillName;
		this.skillBannerTicks = 65;
		this.bossEvent.setName(buildBossTitle(skillName));
	}

	@Override
	protected final void registerGoals() {
	}

	private void registerBossGoals() {
		if (!this.spec.flying) {
			this.goalSelector.addGoal(0, new FloatGoal(this));
		}
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true));
		if (this.spec.flying) {
			this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
		} else {
			this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
		}
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		// 原著宿敌：嘲灾与息灾一见面便不死不休
		if (this.spec == ApocalypseSpec.CHAO) {
			this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
					this, ApocalypseBossEntity.class, true, e -> e instanceof ApocalypseBossEntity b && b.spec() == ApocalypseSpec.XI));
		} else if (this.spec == ApocalypseSpec.XI) {
			this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
					this, ApocalypseBossEntity.class, true, e -> e instanceof ApocalypseBossEntity b && b.spec() == ApocalypseSpec.CHAO));
		}
		this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		if (this.spec != null && this.spec.flying) {
			FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
			nav.setCanOpenDoors(false);
			nav.setCanFloat(true);
			nav.setCanPassDoors(true);
			return nav;
		}
		return super.createNavigation(level);
	}

	public ApocalypseSpec spec() {
		return this.spec;
	}

	public boolean isPhaseTwo() {
		return this.phaseTwo || this.getHealth() <= this.getMaxHealth() * 0.5F;
	}

	public static AttributeSupplier.Builder createAttributes(ApocalypseSpec spec) {
		AttributeSupplier.Builder b = Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, spec.maxHealth)
				.add(Attributes.ATTACK_DAMAGE, spec.attackDamage)
				.add(Attributes.MOVEMENT_SPEED, spec.moveSpeed)
				.add(Attributes.ARMOR, spec.armor)
				.add(Attributes.ARMOR_TOUGHNESS, spec.toughness)
				.add(Attributes.KNOCKBACK_RESISTANCE, spec.knockbackRes)
				.add(Attributes.FOLLOW_RANGE, spec.followRange)
				.add(Attributes.ATTACK_KNOCKBACK, 2.2D)
				.add(Attributes.STEP_HEIGHT, spec == ApocalypseSpec.WANG ? 2.5D : 1.5D);
		if (spec.flying) {
			b.add(Attributes.FLYING_SPEED, spec.moveSpeed * 1.65D);
		}
		return b;
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

	@Override
	protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
	}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		if (source.is(DamageTypeTags.IS_FALL)
				|| source.is(DamageTypeTags.IS_DROWNING)
				|| source.is(DamageTypeTags.IS_FIRE)
				|| source.is(DamageTypeTags.IS_FREEZING)
				|| source.is(DamageTypeTags.IS_LIGHTNING)) {
			return true;
		}
		return super.isInvulnerableTo(source);
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		this.bossEvent.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bossEvent.removePlayer(player);
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		float adjusted = amount;
		// 天敌神道压制 +25% 伤害
		if (source.getEntity() instanceof ServerPlayer sp) {
			PathData pd = PathAttachments.get(sp);
			if (pd.hasChosenPath() && this.spec.isCounteredBy(pd.chosenPath())) {
				adjusted *= 1.25F;
			}
		}
		// 思灾无物理肉身（原著第 1100/1414 章）：纯物理普攻减伤 35%，法术/神道真伤全额有效
		if (this.spec == ApocalypseSpec.SI && !source.is(DamageTypeTags.BYPASSES_ARMOR)
				&& !source.is(DamageTypeTags.WITCH_RESISTANT_TO)) {
			adjusted *= 0.65F;
		}
		// 妄灾【能量剥削】开启期间：额外剥离 35% 来袭能量并将 28% 反震给攻击者
		if (this.spec == ApocalypseSpec.WANG && this.wangPeelBarrierTicks > 0 && !IN_REFLECT.get()) {
			adjusted *= 0.65F;
			if (source.getEntity() instanceof LivingEntity attacker && attacker != this && attacker.isAlive()) {
				IN_REFLECT.set(true);
				try {
					dealApocDamage(attacker, Math.min(14.0F, amount * 0.28F), true);
					if (this.level() instanceof ServerLevel sl) {
						sl.sendParticles(ParticleTypes.WITCH, attacker.getX(), attacker.getY() + 1.2, attacker.getZ(), 10, 0.4, 0.5, 0.4, 0.08);
					}
				} finally {
					IN_REFLECT.set(false);
				}
			}
		}
		// 单次伤害封顶保护（防止异常溢出秒杀灭世，仍允许 9 阶半神高频爆发压制）
		if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			adjusted = Math.min(adjusted, this.getMaxHealth() * 0.14F);
		}
		return super.hurt(source, adjusted);
	}

	@Override
	public void die(DamageSource damageSource) {
		super.die(damageSource);
		this.bossEvent.removeAllPlayers();
		if (this.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + getBbHeight() * 0.6, getZ(),
					70, 2.2, 2.2, 2.2, 0.3);
			sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 1.2F, 0.75F);
			for (ServerPlayer sp : sl.players()) {
				if (sp.distanceToSqr(this) <= 128.0D * 128.0D) {
					sp.sendSystemMessage(Component.translatable("message.xishen.apocalypse.defeated",
							this.spec.zhName, this.spec.epithetZh).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
					PathData pd = PathAttachments.get(sp);
					PathType gainPath = pd.hasChosenPath() ? pd.chosenPath()
							: (this.spec.counterPathPrimary != null ? this.spec.counterPathPrimary : PathType.BING);
					PathProficiency.gain(sp, gainPath, 60);
				}
			}
		}
	}

	@Override
	public void remove(RemovalReason reason) {
		super.remove(reason);
		this.bossEvent.removeAllPlayers();
	}

	// =========================================================================
	// 每 Tick 主循环：血条同步、二阶段跃迁、延迟爆破、护盾与 5 技能轮转
	// =========================================================================

	@Override
	public void aiStep() {
		super.aiStep();
		if (!(this.level() instanceof ServerLevel sl) || !this.isAlive()) {
			return;
		}

		// 1. 同步灭世 Boss 血条与技能横幅恢复
		float ratio = Math.max(0.0F, Math.min(1.0F, this.getHealth() / this.getMaxHealth()));
		this.bossEvent.setProgress(ratio);
		if (!this.phaseTwo && ratio <= 0.50F) {
			enterPhaseTwo(sl);
		}
		if (this.skillBannerTicks > 0) {
			this.skillBannerTicks--;
			if (this.skillBannerTicks == 0) {
				this.activeSkillBanner = null;
				this.bossEvent.setName(buildBossTitle(null));
			}
		}
		if (this.wangPeelBarrierTicks > 0) {
			this.wangPeelBarrierTicks--;
			if (this.tickCount % 4 == 0) {
				spawnRing(sl, position().add(0, 1.4, 0), 2.8D, ParticleTypes.WITCH, 14);
			}
		}
		// 嘲灾延迟红纸雷引爆
		if (this.pendingCrimsonBombTicks > 0 && this.pendingCrimsonBombPos != null) {
			this.pendingCrimsonBombTicks--;
			if (this.pendingCrimsonBombTicks % 4 == 0) {
				spawnRing(sl, this.pendingCrimsonBombPos, 4.5D, ParticleTypes.CRIMSON_SPORE, 18);
			}
			if (this.pendingCrimsonBombTicks == 0) {
				Vec3 bp = this.pendingCrimsonBombPos;
				this.pendingCrimsonBombPos = null;
				sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, bp.x, bp.y + 1.0, bp.z, 1, 0, 0, 0, 0);
				sl.sendParticles(ParticleTypes.FLAME, bp.x, bp.y + 1.0, bp.z, 36, 2.2, 1.2, 2.2, 0.16);
				sl.playSound(null, BlockPos.containing(bp), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 0.8F);
				AABB box = new AABB(bp.x - 5.5, bp.y - 2.0, bp.z - 5.5, bp.x + 5.5, bp.y + 4.0, bp.z + 5.5);
				for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, box, this::isFoe)) {
					dealApocDamage(foe, this.phaseTwo ? 18.0F : 14.0F, true);
					foe.push(0.0, 0.55D, 0.0);
				}
			}
		}

		// 2. 常驻灭世灵气与飞行高度维持
		if (this.tickCount % 5 == 0) {
			spawnAmbientAura(sl);
		}
		if (this.spec.flying && this.getTarget() != null) {
			maintainFlightAltitude(this.getTarget());
		}

		LivingEntity target = this.getTarget();
		if (target == null || !target.isAlive() || this.distanceToSqr(target) > 58.0D * 58.0D) {
			return;
		}

		if (this.skillCooldown > 0) {
			this.skillCooldown--;
		}
		if (this.ultimateCooldown > 0) {
			this.ultimateCooldown--;
		}
		if (this.summonCooldown > 0) {
			this.summonCooldown--;
		}

		// 3. 二阶段优先施放灭世终极技，否则按 4 战技轮转施放
		if (this.phaseTwo && this.ultimateCooldown <= 0) {
			castPhaseTwoUltimate(sl, target);
			this.ultimateCooldown = 280;
			this.skillCooldown = 80;
		} else if (this.skillCooldown <= 0) {
			castRotatingSkill(sl, target, this.skillCycle % 4);
			this.skillCycle++;
			this.skillCooldown = this.phaseTwo ? 75 : 105;
		} else if (this.phaseTwo && this.summonCooldown <= 0 && this.summonedMinions < 6) {
			summonDomainMinions(sl, target);
			this.summonCooldown = 260;
		}
	}

	private void enterPhaseTwo(ServerLevel sl) {
		this.phaseTwo = true;
		this.ultimateCooldown = 40;
		this.bossEvent.setName(buildBossTitle(this.activeSkillBanner));
		sl.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.4F, 0.65F);
		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 2, 0.5, 0.5, 0.5, 0.0);
		spawnRing(sl, position(), 10.0D, ambientParticle(), 48);

		for (ServerPlayer sp : sl.players()) {
			if (sp.distanceToSqr(this) <= 96.0D * 96.0D) {
				sp.sendSystemMessage(Component.translatable("message.xishen.apocalypse.phase2",
						this.spec.zhName, this.spec.epithetZh).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
			}
		}
		for (LivingEntity foe : nearbyFoes(sl, 10.0D)) {
			Vec3 push = foe.position().subtract(position()).normalize().scale(1.25D);
			foe.push(push.x, 0.55D, push.z);
			dealApocDamage(foe, 10.0F, true);
		}
	}

	private void maintainFlightAltitude(LivingEntity target) {
		double desiredY = target.getY() + (this.spec == ApocalypseSpec.XI ? 6.5D : 4.2D);
		double dy = desiredY - this.getY();
		Vec3 vel = this.getDeltaMovement();
		double vy = Math.max(-0.22D, Math.min(0.28D, dy * 0.06D));
		this.setDeltaMovement(vel.x, vy, vel.z);
	}

	private void spawnAmbientAura(ServerLevel sl) {
		ParticleOptions p = ambientParticle();
		int count = this.phaseTwo ? 8 : 4;
		sl.sendParticles(p, getX(), getY() + getBbHeight() * 0.55, getZ(),
				count, getBbWidth() * 0.65, getBbHeight() * 0.45, getBbWidth() * 0.65, 0.04);
		if (this.spec == ApocalypseSpec.SI) {
			spawnRing(sl, position().add(0, 1.4, 0), 3.0D, ParticleTypes.LARGE_SMOKE, 10);
		}
	}

	private ParticleOptions ambientParticle() {
		return switch (this.spec) {
			case CHAO -> ParticleTypes.CRIMSON_SPORE;
			case JI -> ParticleTypes.SOUL_FIRE_FLAME;
			case XI -> ParticleTypes.CLOUD;
			case ZHUO -> ParticleTypes.SNEEZE;
			case WANG -> ParticleTypes.WITCH;
			case SI -> ParticleTypes.LARGE_SMOKE;
		};
	}

	// =========================================================================
	// 六大灭世 × 4 套常规战技（共 24 招）
	// =========================================================================

	private void castRotatingSkill(ServerLevel sl, LivingEntity target, int slot) {
		float scale = this.phaseTwo ? 1.28F : 1.0F;
		switch (this.spec) {
			case CHAO -> {
				switch (slot) {
					case 0 -> {
						announceSkillBanner("红纸暴风");
						spawnRing(sl, position(), 9.0D, ParticleTypes.CRIMSON_SPORE, 44);
						sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.8, getZ(), 28, 2.2, 1.4, 2.2, 0.14);
						sl.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2F, 0.6F);
						for (LivingEntity foe : nearbyFoes(sl, 10.5D)) {
							Vec3 pull = position().subtract(foe.position()).normalize().scale(0.55D);
							foe.push(pull.x, 0.25D, pull.z);
							dealApocDamage(foe, 14.0F * scale, true);
							foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
						}
					}
					case 1 -> {
						announceSkillBanner("无相伞瞬斩");
						Vec3 behind = target.position().subtract(target.getLookAngle().normalize().scale(2.2D));
						this.teleportTo(behind.x, target.getY() + 0.2D, behind.z);
						sl.sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + 1.5, getZ(), 32, 0.8, 1.0, 0.8, 0.1);
						sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.6F);
						dealApocDamage(target, 16.0F * scale, false);
						this.heal(25.0F * scale);
					}
					case 2 -> {
						// 原著第 117/718 章：猩红戏法虚实换位 + 原地滞留红纸雷
						announceSkillBanner("猩红戏法 · 虚实换位");
						Vec3 myOld = this.position();
						Vec3 targetOld = target.position();
						this.pendingCrimsonBombPos = myOld;
						this.pendingCrimsonBombTicks = 24;
						this.teleportTo(targetOld.x, targetOld.y + 0.2D, targetOld.z);
						target.teleportTo(myOld.x, myOld.y + 0.2D, myOld.z);
						target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 70, 0));
						sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.2F, 1.4F);
					}
					default -> {
						// 原著第 972/1579 章：无数猩红观众眼瞳自虚无睁开凝视压迫
						announceSkillBanner("观众凝视 · 戏谑威压");
						spawnRing(sl, target.position().add(0, 2.2, 0), 5.0D, ParticleTypes.CRIMSON_SPORE, 32);
						sl.sendParticles(ParticleTypes.SOUL, target.getX(), target.getY() + 2.0, target.getZ(), 18, 2.2, 0.8, 2.2, 0.04);
						sl.playSound(null, blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.9F, 0.55F);
						for (LivingEntity foe : nearbyFoes(sl, 16.0D)) {
							foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
							foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
							dealApocDamage(foe, 12.5F * scale, true);
						}
					}
				}
			}
			case JI -> {
				switch (slot) {
					case 0 -> {
						announceSkillBanner("深海灯笼凝视");
						sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 2.2, getZ(), 36, 2.5, 1.5, 2.5, 0.08);
						sl.playSound(null, blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.1F, 0.7F);
						for (LivingEntity foe : nearbyFoes(sl, 18.0D)) {
							foe.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
							foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
							foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
							dealApocDamage(foe, 12.0F * scale, true);
						}
					}
					case 1 -> {
						announceSkillBanner("禁忌极寒冻潮");
						spawnRing(sl, position(), 14.0D, ParticleTypes.SNOWFLAKE, 60);
						sl.playSound(null, blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 1.3F, 0.6F);
						for (LivingEntity foe : nearbyFoes(sl, 16.0D)) {
							foe.setTicksFrozen(Math.min(foe.getTicksRequiredToFreeze() + 100, foe.getTicksFrozen() + 100));
							foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
							dealApocDamage(foe, 13.0F * scale, true);
						}
					}
					case 2 -> {
						// 原著第 735 章：忌灾吞噬神祭之地，所过之处仪式失灵并鲸吞护盾
						announceSkillBanner("神祭吞噬 · 禁绝通神");
						spawnRing(sl, position(), 11.0D, ParticleTypes.SQUID_INK, 40);
						sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.0F, 0.6F);
						for (LivingEntity foe : nearbyFoes(sl, 16.0D)) {
							Vec3 pull = position().subtract(foe.position()).normalize().scale(1.05D);
							foe.push(pull.x, 0.25D, pull.z);
							int stripped = stripBeneficialEffects(foe, 2);
							foe.setAbsorptionAmount(0.0F);
							dealApocDamage(foe, (11.5F + stripped * 3.0F) * scale, true);
							this.heal(16.0F + stripped * 8.0F);
						}
					}
					default -> {
						// 原著第 735/837 章：深渊青蓝咒文锁柱禁锢
						announceSkillBanner("深渊咒文锁链");
						sl.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.1F, 0.5F);
						int chained = 0;
						for (LivingEntity foe : nearbyFoes(sl, 20.0D)) {
							for (double y = 0.0; y <= 3.5; y += 0.5) {
								sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, foe.getX(), foe.getY() + y, foe.getZ(), 4, 0.4, 0.1, 0.4, 0.01);
							}
							foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 5));
							foe.setDeltaMovement(0.0, Math.min(0.0, foe.getDeltaMovement().y), 0.0);
							dealApocDamage(foe, 14.0F * scale, true);
							if (++chained >= 4) {
								break;
							}
						}
					}
				}
			}
			case XI -> {
				switch (slot) {
					case 0 -> {
						announceSkillBanner("叹息龙息");
						Vec3 start = getEyePosition();
						Vec3 dir = target.getEyePosition().subtract(start).normalize();
						sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.3F, 0.75F);
						for (double d = 1.5; d <= 22.0; d += 1.2) {
							Vec3 pt = start.add(dir.scale(d));
							sl.sendParticles(d < 8.0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.WHITE_ASH,
									pt.x, pt.y, pt.z, 6, 0.55, 0.55, 0.55, 0.04);
							AABB hitBox = new AABB(pt.x - 1.8, pt.y - 1.8, pt.z - 1.8, pt.x + 1.8, pt.y + 1.8, pt.z + 1.8);
							for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, hitBox, this::isFoe)) {
								dealApocDamage(foe, 15.0F * scale, true);
								foe.push(dir.x * 1.15D, 0.35D, dir.z * 1.15D);
								foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 2));
							}
						}
					}
					case 1 -> {
						announceSkillBanner("苍白骨翼飓风");
						spawnRing(sl, position(), 13.0D, ParticleTypes.WHITE_ASH, 56);
						sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.4F, 0.65F);
						for (LivingEntity foe : nearbyFoes(sl, 14.0D)) {
							Vec3 blast = foe.position().subtract(position()).normalize().scale(1.35D);
							foe.push(blast.x, 0.65D, blast.z);
							foe.setAirSupply(Math.max(0, foe.getAirSupply() - 120));
							dealApocDamage(foe, 12.5F * scale, false);
						}
					}
					case 2 -> {
						// 高空扇形齐射 7 支苍白枯骨穿风矢
						announceSkillBanner("文明哀鸣 · 枯骨齐射");
						Vec3 origin = getEyePosition();
						Vec3 baseDir = target.getEyePosition().subtract(origin).normalize();
						sl.playSound(null, blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.HOSTILE, 1.2F, 0.55F);
						for (int i = -3; i <= 3; i++) {
							double yaw = i * 0.11D;
							double cos = Math.cos(yaw);
							double sin = Math.sin(yaw);
							double dx = baseDir.x * cos - baseDir.z * sin;
							double dz = baseDir.x * sin + baseDir.z * cos;
							Arrow arrow = new Arrow(sl, this, new ItemStack(Items.ARROW), null);
							arrow.setPos(origin.x, origin.y, origin.z);
							arrow.shoot(dx, baseDir.y, dz, 2.7F, 1.2F);
							arrow.setBaseDamage(6.5D * scale);
							arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
							sl.addFreshEntity(arrow);
						}
						sl.sendParticles(ParticleTypes.WHITE_ASH, origin.x, origin.y, origin.z, 24, 1.5, 0.8, 1.5, 0.08);
					}
					default -> {
						// 原著第 708/710 章：悲凉叹息之风强行镇压滞空、抽离速度
						announceSkillBanner("寂灭叹息 · 风压沉降");
						sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.0F, 0.55F);
						spawnRing(sl, position(), 18.0D, ParticleTypes.CLOUD, 52);
						for (LivingEntity foe : nearbyFoes(sl, 20.0D)) {
							foe.push(0.0, -1.2D, 0.0);
							foe.removeEffect(MobEffects.MOVEMENT_SPEED);
							foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 3));
							dealApocDamage(foe, 13.0F * scale, true);
						}
					}
				}
			}
			case ZHUO -> {
				switch (slot) {
					case 0 -> {
						announceSkillBanner("血肉莲花朝圣");
						spawnRing(sl, position(), 12.0D, ParticleTypes.SNEEZE, 48);
						sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 3.0, getZ(), 36, 4.0, 2.0, 4.0, 0.05);
						sl.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.0F, 0.55F);
						for (LivingEntity foe : nearbyFoes(sl, 15.0D)) {
							Vec3 pull = position().subtract(foe.position()).normalize().scale(0.95D);
							foe.push(pull.x, 0.2D, pull.z);
							foe.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 2));
							foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
							dealApocDamage(foe, 11.5F * scale, true);
						}
					}
					case 1 -> {
						announceSkillBanner("吞光根茎重砸");
						sl.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.0, getZ(), 3, 2.0, 0.5, 2.0, 0.0);
						sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.1F, 0.6F);
						this.heal(this.phaseTwo ? 55.0F : 35.0F);
						for (LivingEntity foe : nearbyFoes(sl, 12.0D)) {
							foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
							foe.push(0.0, 0.55D, 0.0);
							dealApocDamage(foe, 15.0F * scale, false);
						}
					}
					case 2 -> {
						// 原著第 1221/1222 章：地底穿刺毒根如闪电破土掀飞敌手
						announceSkillBanner("穿地毒根突刺");
						sl.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.0F, 0.55F);
						for (LivingEntity foe : nearbyFoes(sl, 18.0D)) {
							for (double y = 0.0; y <= 4.0; y += 0.5) {
								sl.sendParticles(ParticleTypes.CRIMSON_SPORE, foe.getX(), foe.getY() + y, foe.getZ(), 5, 0.35, 0.1, 0.35, 0.04);
							}
							foe.push(0.0, 0.85D, 0.0);
							dealApocDamage(foe, 14.5F * scale, false);
						}
					}
					default -> {
						// 原著第 1396/1442 章：肉瘤爆裂残留剧毒瘴气池
						announceSkillBanner("肉瘤毒瘴爆裂");
						sl.playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.3F, 0.5F);
						for (int i = 0; i < 3; i++) {
							double ang = this.random.nextDouble() * Math.PI * 2.0D;
							double dist = 4.0D + this.random.nextDouble() * 5.0D;
							double cx = target.getX() + Math.cos(ang) * (i == 0 ? 0.0D : dist * 0.5D);
							double cz = target.getZ() + Math.sin(ang) * (i == 0 ? 0.0D : dist * 0.5D);
							AreaEffectCloud cloud = new AreaEffectCloud(sl, cx, target.getY() + 0.2D, cz);
							cloud.setOwner(this);
							cloud.setRadius(4.2F);
							cloud.setRadiusPerTick(-0.015F);
							cloud.setDuration(120);
							cloud.setWaitTime(10);
							cloud.setParticle(ParticleTypes.SNEEZE);
							cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
							cloud.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
							sl.addFreshEntity(cloud);
						}
					}
				}
			}
			case WANG -> {
				switch (slot) {
					case 0 -> {
						announceSkillBanner(this.phaseTwo ? "六十瞳剥离凝视" : "十三瞳剥离凝视");
						int peelCount = this.phaseTwo ? 3 : 1;
						sl.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 1.2, target.getZ(), 28, 0.8, 1.0, 0.8, 0.12);
						sl.playSound(null, blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.HOSTILE, 1.2F, 0.65F);
						for (LivingEntity foe : nearbyFoes(sl, 16.0D)) {
							int stripped = stripBeneficialEffects(foe, peelCount);
							float dmg = (11.0F + stripped * 3.5F) * scale;
							dealApocDamage(foe, dmg, true);
							foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
						}
					}
					case 1 -> {
						announceSkillBanner("画皮虚影瞬闪");
						double ang = this.random.nextDouble() * Math.PI * 2.0D;
						double tx = target.getX() + Math.cos(ang) * 3.0D;
						double tz = target.getZ() + Math.sin(ang) * 3.0D;
						this.teleportTo(tx, target.getY() + 0.3D, tz);
						this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 2));
						sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.4, getZ(), 24, 0.7, 1.0, 0.7, 0.08);
						sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.3F);
						dealApocDamage(target, 14.5F * scale, false);
					}
					case 2 -> {
						// 原著第 1450 章：用目光一层层剥离来袭能量并反震
						announceSkillBanner("能量剥削 · 护体消融");
						this.wangPeelBarrierTicks = 85;
						this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 85, 1));
						spawnRing(sl, position().add(0, 1.4, 0), 4.0D, ParticleTypes.WITCH, 32);
						sl.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.0F, 1.5F);
					}
					default -> {
						// 原著第 1450 章：非人百兽叠音嘶吼 + 匍匐狂扑
						announceSkillBanner("伪人嘶吼 · 百兽叠音");
						sl.playSound(null, blockPosition(), SoundEvents.GHAST_SCREAM, SoundSource.HOSTILE, 1.2F, 0.65F);
						sl.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.9F, 1.35F);
						Vec3 rush = target.position().subtract(position()).normalize().scale(1.25D);
						this.push(rush.x, 0.35D, rush.z);
						for (LivingEntity foe : nearbyFoes(sl, 15.0D)) {
							foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 65, 0));
							foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 90, 1));
							dealApocDamage(foe, 13.0F * scale, true);
						}
					}
				}
			}
			case SI -> {
				switch (slot) {
					case 0 -> {
						announceSkillBanner("思绪雷暴");
						sl.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.0F, 0.75F);
						int strikes = 0;
						for (LivingEntity foe : nearbyFoes(sl, 22.0D)) {
							LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
							if (bolt != null) {
								bolt.moveTo(foe.getX(), foe.getY(), foe.getZ());
								bolt.setVisualOnly(true);
								sl.addFreshEntity(bolt);
							}
							dealApocDamage(foe, 13.5F * scale, true);
							foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
							foe.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 90, 0));
							if (++strikes >= 4) {
								break;
							}
						}
					}
					case 1 -> {
						announceSkillBanner("孤岛梦魇风暴");
						spawnRing(sl, position(), 14.0D, ParticleTypes.LARGE_SMOKE, 52);
						this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));
						sl.playSound(null, blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.1F, 0.55F);
						for (LivingEntity foe : nearbyFoes(sl, 16.0D)) {
							foe.push(0.0, 0.75D, 0.0);
							foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
							foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
							dealApocDamage(foe, 11.5F * scale, true);
						}
					}
					case 2 -> {
						// 原著第 1097/1222 章：风暴孤岛寒风扫过令思维与行动瞬间停滞
						announceSkillBanner("思维停滞 · 孤岛寒风");
						spawnRing(sl, position(), 18.0D, ParticleTypes.SNOWFLAKE, 56);
						sl.playSound(null, blockPosition(), SoundEvents.BREEZE_IDLE_AIR, SoundSource.HOSTILE, 1.4F, 0.45F);
						for (LivingEntity foe : nearbyFoes(sl, 20.0D)) {
							foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 6));
							foe.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 75, 4));
							foe.setDeltaMovement(0.0, Math.min(0.0, foe.getDeltaMovement().y), 0.0);
							dealApocDamage(foe, 12.0F * scale, true);
						}
					}
					default -> {
						// 原著第 1139 章：如一闪而过的思绪连续三段残影瞬移折跃
						announceSkillBanner("梦魇牵引 · 思绪闪现");
						for (int i = 0; i < 3; i++) {
							double ang = (Math.PI * 2.0D * i) / 3.0D + this.random.nextDouble();
							double px = target.getX() + Math.cos(ang) * 4.5D;
							double pz = target.getZ() + Math.sin(ang) * 4.5D;
							sl.sendParticles(ParticleTypes.LARGE_SMOKE, px, target.getY() + 1.5, pz, 16, 0.5, 0.8, 0.5, 0.05);
							sl.sendParticles(ParticleTypes.END_ROD, px, target.getY() + 1.8, pz, 8, 0.3, 0.5, 0.3, 0.04);
						}
						this.teleportTo(target.getX(), target.getY() + 4.8D, target.getZ());
						this.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 45, 0, true, false, false));
						sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.1F, 0.7F);
						dealApocDamage(target, 15.0F * scale, true);
					}
				}
			}
		}
	}

	// =========================================================================
	// 六大灭世二阶段终极灭世技（共 6 招）
	// =========================================================================

	private void castPhaseTwoUltimate(ServerLevel sl, LivingEntity target) {
		switch (this.spec) {
			case CHAO -> {
				// 原著第 718 章颠倒文字现实篡改：「！诛共地天，灾嘲」
				announceSkillBanner("「卡」· 现实重写");
				for (ServerPlayer sp : sl.players()) {
					if (sp.distanceToSqr(this) <= 80.0D * 80.0D) {
						sp.sendSystemMessage(Component.literal("「！诛共地天，灾嘲」")
								.withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
					}
				}
				this.removeAllEffects();
				this.heal(75.0F);
				spawnRing(sl, position(), 14.0D, ParticleTypes.CRIMSON_SPORE, 64);
				spawnRing(sl, position(), 8.0D, ParticleTypes.FLAME, 40);
				sl.playSound(null, blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.4F, 0.55F);
				for (LivingEntity foe : nearbyFoes(sl, 16.0D)) {
					foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 5));
					dealApocDamage(foe, 20.0F, true);
				}
				summonDomainMinions(sl, target);
			}
			case JI -> {
				// 原著第 742/972 章：永夜溟海三叠寒潮
				announceSkillBanner("永夜溟海海啸");
				for (int r = 6; r <= 18; r += 6) {
					spawnRing(sl, position(), r, ParticleTypes.SOUL_FIRE_FLAME, 32 + r);
					spawnRing(sl, position(), r, ParticleTypes.SNOWFLAKE, 32 + r);
				}
				sl.playSound(null, blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.5F, 0.5F);
				for (LivingEntity foe : nearbyFoes(sl, 20.0D)) {
					Vec3 blast = foe.position().subtract(position()).normalize().scale(1.35D);
					foe.push(blast.x, 0.65D, blast.z);
					foe.setTicksFrozen(Math.min(foe.getTicksRequiredToFreeze() + 140, foe.getTicksFrozen() + 140));
					dealApocDamage(foe, 19.0F, true);
				}
				summonDomainMinions(sl, target);
			}
			case XI -> {
				// 原著第 719 章：撕裂天穹的维度风洞
				announceSkillBanner("维度风洞");
				Vec3 c = target.position();
				for (double y = 0.0; y <= 14.0; y += 1.4) {
					spawnRing(sl, c.add(0, y, 0), 3.0D + y * 0.28D, ParticleTypes.WHITE_ASH, 20);
				}
				sl.playSound(null, BlockPos.containing(c), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.5F, 0.55F);
				for (LivingEntity foe : nearbyFoes(sl, 22.0D)) {
					Vec3 vortex = c.subtract(foe.position()).normalize().scale(1.2D);
					foe.push(vortex.x, 0.85D, vortex.z);
					dealApocDamage(foe, 21.0F, true);
				}
				summonDomainMinions(sl, target);
			}
			case ZHUO -> {
				// 原著第 1438/1448 章：血肉浊佛圣光普渡 + 莲海汲命
				announceSkillBanner("血肉佛光 · 莲海普渡");
				spawnRing(sl, position().add(0, 3.0, 0), 15.0D, ParticleTypes.END_ROD, 56);
				spawnRing(sl, position(), 15.0D, ParticleTypes.SNEEZE, 56);
				this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
				this.heal(90.0F);
				sl.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.4F, 0.5F);
				for (LivingEntity foe : nearbyFoes(sl, 18.0D)) {
					Vec3 pull = position().subtract(foe.position()).normalize().scale(1.1D);
					foe.push(pull.x, 0.25D, pull.z);
					foe.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 2));
					foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
					dealApocDamage(foe, 18.5F, true);
				}
				summonDomainMinions(sl, target);
			}
			case WANG -> {
				// 原著第 1450/1452 章：六十瞳全开遮天画皮
				announceSkillBanner("六十瞳全开 · 天穹画皮");
				spawnRing(sl, position().add(0, 6.0, 0), 16.0D, ParticleTypes.WITCH, 64);
				spawnRing(sl, position().add(0, 6.0, 0), 10.0D, ParticleTypes.END_ROD, 40);
				this.wangPeelBarrierTicks = 80;
				sl.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.2F, 1.15F);
				for (LivingEntity foe : nearbyFoes(sl, 20.0D)) {
					int stripped = stripBeneficialEffects(foe, 4);
					foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
					dealApocDamage(foe, 17.0F + stripped * 4.0F, true);
				}
				summonDomainMinions(sl, target);
			}
			case SI -> {
				// 原著第 1396 章：灭世连线 · 孤岛降临三环雷暴
				announceSkillBanner("灭世连线 · 孤岛降临");
				for (int r = 6; r <= 18; r += 6) {
					spawnRing(sl, position(), r, ParticleTypes.LARGE_SMOKE, 28 + r);
					spawnRing(sl, position().add(0, 2.5, 0), r, ParticleTypes.END_ROD, 20 + r);
				}
				sl.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.4F, 0.55F);
				for (LivingEntity foe : nearbyFoes(sl, 22.0D)) {
					LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
					if (bolt != null) {
						bolt.moveTo(foe.getX(), foe.getY(), foe.getZ());
						bolt.setVisualOnly(true);
						sl.addFreshEntity(bolt);
					}
					Vec3 pull = position().subtract(foe.position()).normalize().scale(0.85D);
					foe.push(pull.x, 0.65D, pull.z);
					foe.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
					dealApocDamage(foe, 19.0F, true);
				}
				summonDomainMinions(sl, target);
			}
		}
	}

	private void summonDomainMinions(ServerLevel sl, LivingEntity target) {
		if (this.summonedMinions >= 6) {
			return;
		}
		EntityType<? extends Mob> minionType = switch (this.spec) {
			case CHAO -> XishenEntities.getCalamity(CalamitySpec.SHADOW_CENTIPEDE);
			case JI -> XishenEntities.getCalamity(CalamitySpec.THUNDER_FLYING_FISH);
			case XI -> XishenEntities.getCalamity(CalamitySpec.BONE_EAGLE);
			case ZHUO -> XishenEntities.ROT_FLESH_STALK;
			case WANG -> XishenEntities.VAIN_HOLLOW_SKIN;
			case SI -> XishenEntities.GRAY_MIST_WRAITH;
		};
		if (minionType == null) {
			return;
		}
		for (int i = 0; i < 2; i++) {
			Mob m = minionType.create(sl);
			if (m == null) {
				continue;
			}
			double ang = this.random.nextDouble() * Math.PI * 2.0D;
			m.moveTo(getX() + Math.cos(ang) * 4.0D, getY() + 0.5D, getZ() + Math.sin(ang) * 4.0D, getYRot(), 0.0F);
			m.setTarget(target);
			sl.addFreshEntity(m);
			this.summonedMinions++;
		}
		sl.playSound(null, blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.1F, 0.65F);
	}

	private List<LivingEntity> nearbyFoes(ServerLevel sl, double radius) {
		AABB box = getBoundingBox().inflate(radius, radius * 0.6D, radius);
		return sl.getEntitiesOfClass(LivingEntity.class, box, this::isFoe);
	}

	private boolean isFoe(LivingEntity e) {
		if (e == this || !e.isAlive()) {
			return false;
		}
		if (e instanceof Player p) {
			return !p.isCreative() && !p.isSpectator();
		}
		if (e instanceof ApocalypseBossEntity other) {
			return (this.spec == ApocalypseSpec.CHAO && other.spec == ApocalypseSpec.XI)
					|| (this.spec == ApocalypseSpec.XI && other.spec == ApocalypseSpec.CHAO);
		}
		return e == this.getTarget();
	}

	private void dealApocDamage(LivingEntity target, float amount, boolean magic) {
		if (amount <= 0.1F || !target.isAlive() || target == this) {
			return;
		}
		DamageSource ds = magic
				? this.damageSources().indirectMagic(this, this)
				: this.damageSources().mobAttack(this);
		target.hurt(ds, amount);
	}

	private static int stripBeneficialEffects(LivingEntity target, int maxStrip) {
		List<MobEffectInstance> beneficial = new ArrayList<>();
		for (MobEffectInstance inst : target.getActiveEffects()) {
			if (inst.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
				beneficial.add(inst);
			}
		}
		int removed = 0;
		for (MobEffectInstance inst : beneficial) {
			if (removed >= maxStrip) {
				break;
			}
			target.removeEffect(inst.getEffect());
			removed++;
		}
		return removed;
	}

	private static void spawnRing(ServerLevel sl, Vec3 center, double radius, ParticleOptions particle, int points) {
		for (int i = 0; i < points; i++) {
			double a = (Math.PI * 2.0D * i) / points;
			sl.sendParticles(particle,
					center.x + Math.cos(a) * radius, center.y + 0.4D, center.z + Math.sin(a) * radius,
					1, 0.08, 0.12, 0.08, 0.02);
		}
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return switch (this.spec) {
			case CHAO -> SoundEvents.WITHER_AMBIENT;
			case JI -> SoundEvents.ELDER_GUARDIAN_AMBIENT;
			case XI -> SoundEvents.ENDER_DRAGON_AMBIENT;
			case ZHUO -> SoundEvents.WARDEN_AMBIENT;
			case WANG -> SoundEvents.PHANTOM_AMBIENT;
			case SI -> SoundEvents.BREEZE_IDLE_AIR;
		};
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.WITHER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.WITHER_DEATH;
	}
}
