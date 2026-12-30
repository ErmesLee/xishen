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
import net.minecraft.world.entity.Entity;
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
 *   <li>专属灭世 Boss 血条与 50% 血量「二阶段 · 灭世解放」状态跃迁与十六字原著注词全屏宣告</li>
 *   <li>各自拥有 3 套严格贴合原著的专属灭世神技（红纸风暴/无相伞斩、深海灯笼/禁忌冻潮、叹息龙息/风压真空、
 *       吞光根砸/血肉莲花朝圣、十三至六十瞳剥离凝视、孤岛梦魇对视/思绪雷暴）</li>
 *   <li>遵循原著生态法则：嘲灾与息灾碰面死斗；各灭世受对应天敌神道（嘲→戏、忌→巫/卜、息→巧、浊→力、妄→青/书、思→书/弈）+25% 压制伤害</li>
 *   <li>绝不破坏地形方块（所有雷霆与爆发均为无火无破坏安全结算）</li>
 * </ul>
 */
public class ApocalypseBossEntity extends Monster {
	private final ApocalypseSpec spec;
	private final ServerBossEvent bossEvent;

	private boolean phaseTwo = false;
	private int primaryCooldown = 50;
	private int secondaryCooldown = 110;
	private int summonCooldown = 180;
	private int summonedMinions = 0;

	public ApocalypseBossEntity(EntityType<? extends Monster> type, Level level, ApocalypseSpec spec) {
		super(type, level);
		this.spec = spec;
		this.xpReward = spec.xpReward;
		this.bossEvent = new ServerBossEvent(
				Component.literal("【灭世 · " + spec.zhName + "】" + spec.epithetZh),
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
	// 每 Tick 主循环：血条同步、二阶段跃迁、威压粒子与三套灭世神技
	// =========================================================================

	@Override
	public void aiStep() {
		super.aiStep();
		if (!(this.level() instanceof ServerLevel sl) || !this.isAlive()) {
			return;
		}

		// 1. 同步灭世 Boss 血条与二阶段切换
		float ratio = Math.max(0.0F, Math.min(1.0F, this.getHealth() / this.getMaxHealth()));
		this.bossEvent.setProgress(ratio);
		if (!this.phaseTwo && ratio <= 0.50F) {
			enterPhaseTwo(sl);
		}

		// 2. 常驻灭世灵气与飞行高度维持
		if (this.tickCount % 5 == 0) {
			spawnAmbientAura(sl);
		}
		if (this.spec.flying && this.getTarget() != null) {
			maintainFlightAltitude(this.getTarget());
		}

		LivingEntity target = this.getTarget();
		if (target == null || !target.isAlive() || this.distanceToSqr(target) > 56.0D * 56.0D) {
			return;
		}

		if (this.primaryCooldown > 0) {
			this.primaryCooldown--;
		}
		if (this.secondaryCooldown > 0) {
			this.secondaryCooldown--;
		}
		if (this.summonCooldown > 0) {
			this.summonCooldown--;
		}

		// 3. 施放灭世主技 / 次技 / 眷属呼唤
		if (this.primaryCooldown <= 0) {
			castPrimaryAbility(sl, target);
			this.primaryCooldown = this.phaseTwo ? 85 : 120;
		} else if (this.secondaryCooldown <= 0) {
			castSecondaryAbility(sl, target);
			this.secondaryCooldown = this.phaseTwo ? 140 : 195;
		} else if (this.phaseTwo && this.summonCooldown <= 0 && this.summonedMinions < 6) {
			summonDomainMinions(sl, target);
			this.summonCooldown = 260;
		}
	}

	private void enterPhaseTwo(ServerLevel sl) {
		this.phaseTwo = true;
		this.bossEvent.setName(Component.literal("【灭世解放 · " + this.spec.zhName + "】" + this.spec.epithetZh)
				.withStyle(ChatFormatting.BOLD));
		sl.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.4F, 0.65F);
		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 2, 0.5, 0.5, 0.5, 0.0);
		spawnRing(sl, position(), 10.0D, ambientParticle(), 48);

		for (ServerPlayer sp : sl.players()) {
			if (sp.distanceToSqr(this) <= 96.0D * 96.0D) {
				sp.sendSystemMessage(Component.translatable("message.xishen.apocalypse.phase2",
						this.spec.zhName, this.spec.epithetZh).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
			}
		}
		// 震开贴身敌手（绝不破坏方块）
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
	// 六大灭世专属主技 & 次技
	// =========================================================================

	private void castPrimaryAbility(ServerLevel sl, LivingEntity target) {
		float scale = this.phaseTwo ? 1.30F : 1.0F;
		switch (this.spec) {
			case CHAO -> {
				// 【红纸暴风】：猩红纸片风暴撕裂并牵引周围敌人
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
			case JI -> {
				// 【深海灯笼凝视】：诡异青蓝灯笼引发精神混乱 + 禁忌封锁
				sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 2.2, getZ(), 36, 2.5, 1.5, 2.5, 0.08);
				sl.playSound(null, blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.1F, 0.7F);
				for (LivingEntity foe : nearbyFoes(sl, 18.0D)) {
					foe.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
					foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
					foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
					dealApocDamage(foe, 12.0F * scale, true);
				}
			}
			case XI -> {
				// 【叹息龙息】：幽蓝化无色的穿透尘埃龙息光束，轰飞直线上的所有目标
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
			case ZHUO -> {
				// 【血肉莲花朝圣】：强行牵引周围敌人朝血肉浊佛靠近并绽放剧毒凋零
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
			case WANG -> {
				// 【多瞳剥离凝视】：十三瞳/六十瞳齐睁，逐层剥离目标正面药水增益并造成剥皮真伤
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
			case SI -> {
				// 【思绪雷暴】：在敌方头顶引落无火视觉思绪惊雷与精神震荡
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
					strikes++;
					if (strikes >= 4) {
						break;
					}
				}
			}
		}
	}

	private void castSecondaryAbility(ServerLevel sl, LivingEntity target) {
		float scale = this.phaseTwo ? 1.25F : 1.0F;
		switch (this.spec) {
			case CHAO -> {
				// 【无相伞瞬斩】：瞬移至目标身后，纸伞轻旋爆发高额斩击并汲血
				Vec3 behind = target.position().subtract(target.getLookAngle().normalize().scale(2.2D));
				this.teleportTo(behind.x, target.getY() + 0.2D, behind.z);
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE, getX(), getY() + 1.5, getZ(), 32, 0.8, 1.0, 0.8, 0.1);
				sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.6F);
				dealApocDamage(target, 16.0F * scale, false);
				this.heal(25.0F * scale);
			}
			case JI -> {
				// 【禁忌极寒冻潮】：席卷 16 格的冻海寒潮与咒文镇压
				spawnRing(sl, position(), 14.0D, ParticleTypes.SNOWFLAKE, 60);
				sl.playSound(null, blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 1.3F, 0.6F);
				for (LivingEntity foe : nearbyFoes(sl, 16.0D)) {
					foe.setTicksFrozen(Math.min(foe.getTicksRequiredToFreeze() + 100, foe.getTicksFrozen() + 100));
					foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
					dealApocDamage(foe, 13.0F * scale, true);
				}
			}
			case XI -> {
				// 【苍白骨翼飓风】：风压真空抽空周身空气，击飞并滞缓敌人
				spawnRing(sl, position(), 13.0D, ParticleTypes.WHITE_ASH, 56);
				sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.4F, 0.65F);
				for (LivingEntity foe : nearbyFoes(sl, 14.0D)) {
					Vec3 blast = foe.position().subtract(position()).normalize().scale(1.35D);
					foe.push(blast.x, 0.65D, blast.z);
					foe.setAirSupply(Math.max(0, foe.getAirSupply() - 120));
					dealApocDamage(foe, 12.5F * scale, false);
				}
			}
			case ZHUO -> {
				// 【吞光根茎重砸 + 浊佛自愈】：吞噬周围光线并震地回春
				sl.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.0, getZ(), 3, 2.0, 0.5, 2.0, 0.0);
				sl.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.1F, 0.6F);
				this.heal(this.phaseTwo ? 55.0F : 35.0F);
				for (LivingEntity foe : nearbyFoes(sl, 12.0D)) {
					foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0));
					foe.push(0.0, 0.55D, 0.0);
					dealApocDamage(foe, 15.0F * scale, false);
				}
			}
			case WANG -> {
				// 【画皮虚影瞬闪】：无重力鬼魅跃迁贴脸撕咬
				double ang = this.random.nextDouble() * Math.PI * 2.0D;
				double tx = target.getX() + Math.cos(ang) * 3.0D;
				double tz = target.getZ() + Math.sin(ang) * 3.0D;
				this.teleportTo(tx, target.getY() + 0.3D, tz);
				this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 2));
				sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1.4, getZ(), 24, 0.7, 1.0, 0.7, 0.08);
				sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.3F);
				dealApocDamage(target, 14.5F * scale, false);
			}
			case SI -> {
				// 【孤岛梦魇风暴】：抬升并重摔周围所有目标，同时短时强化自身精神护盾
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
		}
	}

	private void summonDomainMinions(ServerLevel sl, LivingEntity target) {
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
