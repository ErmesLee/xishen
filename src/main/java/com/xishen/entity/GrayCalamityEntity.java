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
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 灰界原著 1~8 阶灾厄通用基类：
 * <ul>
 *   <li>统一驱动 26 套原著战斗机制（五大毒首特技、咒文鳝鱼火球、骨鹰骨刺箭雨、血肉柳树瘴气钻地、画皮兽剥离凝视、黑火巨蜥软刺反伤等）</li>
 *   <li>原著生态法则：鬼嘲深渊与叹息旷野灾厄天生死敌、碰面互殴；保留原著实锤的领地天敌克制（嘲→戏、忌→巫/卜、息→巧、浊→力）</li>
 *   <li>无特殊 Boss 血条（专属 Boss 血条保留给未来的六大灭世灾厄）</li>
 * </ul>
 */
public abstract class GrayCalamityEntity extends Monster {
	protected final CalamitySpec spec;
	protected int specialCooldown = 40;
	protected int summonCount = 0;

	protected GrayCalamityEntity(EntityType<? extends Monster> type, Level level, CalamitySpec spec) {
		super(type, level);
		this.spec = spec;
		this.xpReward = spec.xpReward;
		if (level != null && !level.isClientSide) {
			this.registerCalamityGoals();
		}
	}

	/** 屏蔽父类构造期内提前触发的 registerGoals，待 spec 赋值完毕后由 registerCalamityGoals 统一注册。 */
	@Override
	protected final void registerGoals() {
	}

	protected abstract void registerCalamityGoals();

	public CalamitySpec spec() {
		return this.spec;
	}

	public static AttributeSupplier.Builder createAttributes(CalamitySpec spec) {
		AttributeSupplier.Builder b = Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, spec.maxHealth)
				.add(Attributes.ATTACK_DAMAGE, spec.attackDamage)
				.add(Attributes.MOVEMENT_SPEED, spec.moveSpeed)
				.add(Attributes.ARMOR, spec.armor)
				.add(Attributes.KNOCKBACK_RESISTANCE, spec.knockbackRes)
				.add(Attributes.FOLLOW_RANGE, spec.followRange);
		if (spec.tier >= 7) {
			b.add(Attributes.ARMOR_TOUGHNESS, spec.tier == 8 ? 8.0 : 4.0);
			b.add(Attributes.ATTACK_KNOCKBACK, 1.4);
		}
		if (spec.faction == CalamitySpec.Faction.VAIN_RANGE) {
			b.add(Attributes.STEP_HEIGHT, 1.5);
			b.add(Attributes.SAFE_FALL_DISTANCE, 24.0);
			b.add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.0);
		}
		if (spec.moveKind == CalamitySpec.MoveKind.FLYING) {
			b.add(Attributes.FLYING_SPEED, spec.moveSpeed);
		}
		return b;
	}

	/** 玩家是否对本灾厄构成合法主动追击目标（极低概率彩蛋【扭曲戏神道】披戏袍/戴戏面威慑 1~5 阶鬼嘲深渊灾厄） */
	protected boolean shouldTargetPlayer(LivingEntity candidate) {
		if (!(candidate instanceof Player player)) {
			return false;
		}
		if (this.spec.faction == CalamitySpec.Faction.GHOST_ABYSS
				&& this.spec.tier <= 5
				&& (OperaRobeItem.isWearing(player) || OperaMaskItem.isWearing(player))) {
			PathData data = PathAttachments.get(player);
			if (data.chosenRoute() == PathRoute.XI_NIUQU) {
				return false;
			}
		}
		return true;
	}

	/** 原著死敌判定：鬼嘲深渊 vs 叹息旷野 */
	public static boolean isRivalFaction(CalamitySpec.Faction self, LivingEntity other) {
		if (self == CalamitySpec.Faction.GHOST_ABYSS) {
			return other instanceof SighBoneHoundEntity
					|| (other instanceof GrayCalamityEntity g && g.spec.faction == CalamitySpec.Faction.SIGH_PLAIN);
		}
		if (self == CalamitySpec.Faction.SIGH_PLAIN) {
			return other instanceof AbyssShadowBugEntity
					|| (other instanceof GrayCalamityEntity g && g.spec.faction == CalamitySpec.Faction.GHOST_ABYSS);
		}
		return false;
	}

	@Override
	public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
		if (this.spec.faction == CalamitySpec.Faction.VAIN_RANGE || this.spec.moveKind == CalamitySpec.MoveKind.FLYING) {
			return false;
		}
		return super.causeFallDamage(fallDistance, multiplier, source);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide) {
			spawnAmbientParticles();
			return;
		}

		// 鬼嘲深渊高生命力缓慢自愈；壁虎毒首脱战/满血岩石拟态隐身
		if (this.spec.faction == CalamitySpec.Faction.GHOST_ABYSS && this.tickCount % 80 == 0
				&& this.isAlive() && this.getHealth() < this.getMaxHealth()) {
			this.heal(this.spec.tier >= 8 ? 3.0F : 1.0F);
		}
		if (this.spec.combatKit == CalamitySpec.CombatKit.LORD_GECKO_AMBUSH && this.tickCount % 30 == 0) {
			if (this.getTarget() == null || this.distanceToSqr(this.getTarget()) > 100.0) {
				this.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 45, 0, true, false, false));
			}
		}

		if (this.specialCooldown > 0) {
			this.specialCooldown--;
			return;
		}

		LivingEntity target = this.getTarget();
		if (target == null || !target.isAlive() || this.distanceToSqr(target) > this.spec.followRange * this.spec.followRange) {
			return;
		}
		tickSpecialSkill((ServerLevel) this.level(), target);
	}

	/** 周期性施放各物种原著招牌特技 */
	protected void tickSpecialSkill(ServerLevel sl, LivingEntity target) {
		double distSq = this.distanceToSqr(target);
		switch (this.spec.combatKit) {
			case BROOD_SPAWN_TENDRIL -> {
				// 五阶蜈蚣母体：喷吐影子触手 + 最多召唤 4 只影子蜈蚣子体
				this.specialCooldown = 110;
				if (this.summonCount < 4) {
					var child = XishenEntities.SHADOW_CENTIPEDE.create(sl);
					if (child != null) {
						child.moveTo(this.getX() + (this.random.nextDouble() - 0.5) * 3.0, this.getY(),
								this.getZ() + (this.random.nextDouble() - 0.5) * 3.0, this.getYRot(), 0.0F);
						child.setTarget(target);
						sl.addFreshEntity(child);
						this.summonCount++;
					}
				}
				if (distSq <= 169.0) {
					drawParticleBeam(sl, this.getEyePosition(), target.getEyePosition(), ParticleTypes.CRIMSON_SPORE, 10);
					target.hurt(this.damageSources().indirectMagic(this, this), 7.5F);
					target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
				}
			}
			case LEAP_CRUSH_POISON -> {
				// 七阶影子蟾蜍：高跃震地毒爆
				if (distSq <= 144.0) {
					this.specialCooldown = 85;
					Vec3 dir = target.position().subtract(this.position()).normalize();
					this.push(dir.x * 1.1, 0.72, dir.z * 1.1);
					sl.sendParticles(ParticleTypes.CRIMSON_SPORE, this.getX(), this.getY() + 0.6, this.getZ(), 24, 2.0, 0.5, 2.0, 0.08);
					for (LivingEntity e : nearbyTargets(sl, 5.5)) {
						e.hurt(this.damageSources().mobAttack(this), 11.0F);
						e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
					}
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 1.2F, 0.6F);
				}
			}
			case LORD_CENTIPEDE_GALE -> {
				// 八阶蜈蚣毒首：横扫狂风击飞 + 半血以下原始狂暴
				this.specialCooldown = 75;
				if (this.getHealth() < this.getMaxHealth() * 0.45F) {
					this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
					this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 1));
				}
				for (LivingEntity e : nearbyTargets(sl, 9.0)) {
					Vec3 push = e.position().subtract(this.position()).normalize().scale(1.6);
					e.push(push.x, 0.55, push.z);
					e.hurt(this.damageSources().mobAttack(this), 14.0F);
					e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 2));
				}
				sl.sendParticles(ParticleTypes.SWEEP_ATTACK, this.getX(), this.getY() + 1.2, this.getZ(), 14, 3.0, 0.6, 3.0, 0.0);
				sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.1F, 0.75F);
			}
			case LORD_TOAD_TONGUE -> {
				// 八阶蟾蜍毒首：雷鸣呱叫震荡 + 16 格黑色电光长舌直接拉人重摔！
				this.specialCooldown = 80;
				if (distSq > 20.0 && distSq <= 256.0 && this.hasLineOfSight(target)) {
					drawParticleBeam(sl, this.getEyePosition(), target.getEyePosition(), ParticleTypes.ELECTRIC_SPARK, 14);
					drawParticleBeam(sl, this.getEyePosition(), target.getEyePosition(), ParticleTypes.SQUID_INK, 12);
					Vec3 pull = this.position().subtract(target.position()).normalize().scale(1.85);
					target.push(pull.x, 0.45, pull.z);
					target.hurtMarked = true;
					target.hurt(this.damageSources().mobAttack(this), 15.0F);
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.HOSTILE, 1.3F, 0.5F);
				} else {
					for (LivingEntity e : nearbyTargets(sl, 9.5)) {
						e.hurt(this.damageSources().indirectMagic(this, this), 13.0F);
						e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
						Vec3 push = e.position().subtract(this.position()).normalize().scale(1.5);
						e.push(push.x, 0.6, push.z);
					}
					sl.sendParticles(ParticleTypes.SONIC_BOOM, this.getX(), this.getY() + 1.4, this.getZ(), 2, 0.5, 0.2, 0.5, 0.0);
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.3F, 0.55F);
				}
			}
			case LORD_GECKO_AMBUSH -> {
				// 八阶壁虎毒首：打破拟态瞬间突袭闪至目标身旁重咬
				if (distSq <= 256.0) {
					this.specialCooldown = 75;
					this.removeEffect(MobEffects.INVISIBILITY);
					Vec3 behind = target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2.2));
					BlockPos bp = BlockPos.containing(behind);
					if (sl.getBlockState(bp).isAir()) {
						this.teleportTo(behind.x, target.getY(), behind.z);
					}
					target.hurt(this.damageSources().mobAttack(this), 16.0F);
					target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 2));
					sl.sendParticles(ParticleTypes.CRIMSON_SPORE, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.6, 0.5, 0.6, 0.08);
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.7F);
				}
			}
			case LORD_SCORPION_PIERCE -> {
				// 八阶蝎子毒首：穿甲毒尾三连激射
				if (distSq <= 196.0 && this.hasLineOfSight(target)) {
					this.specialCooldown = 70;
					drawParticleBeam(sl, this.getEyePosition(), target.getEyePosition(), ParticleTypes.CRIMSON_SPORE, 12);
					target.hurt(this.damageSources().indirectMagic(this, this), 16.0F);
					target.addEffect(new MobEffectInstance(MobEffects.POISON, 140, 2));
					target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.HOSTILE, 1.0F, 0.7F);
				}
			}
			case LORD_SERPENT_STRIKE -> {
				// 八阶黑蛇毒首：暗影疾闪绞杀
				if (distSq <= 225.0) {
					this.specialCooldown = 70;
					Vec3 dash = target.position().subtract(this.position()).normalize().scale(1.4);
					this.push(dash.x, 0.3, dash.z);
					target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 3));
					target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
					if (distSq <= 36.0) {
						target.hurt(this.damageSources().mobAttack(this), 15.0F);
					}
					sl.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY() + 0.9, this.getZ(), 18, 0.8, 0.5, 0.8, 0.08);
				}
			}
			case EEL_FIRE_LEAP -> {
				// 二阶咒文鳝鱼：跃出水面撞击目标爆裂火球（不炸方块）
				if (distSq <= 81.0) {
					this.specialCooldown = 70;
					Vec3 leap = target.position().subtract(this.position()).normalize().scale(1.1);
					this.push(leap.x, 0.65, leap.z);
					if (distSq <= 12.25) {
						sl.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 0.8, target.getZ(), 26, 0.9, 0.6, 0.9, 0.12);
						sl.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY() + 0.8, target.getZ(), 1, 0, 0, 0, 0);
						sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.8F, 1.3F);
						target.igniteForSeconds(4);
						target.hurt(this.damageSources().inFire(), 7.5F);
					}
				}
			}
			case FLYING_SHOCK -> {
				// 五阶电光飞鱼：高空释放蓝电弧打击
				if (distSq <= 225.0 && this.hasLineOfSight(target)) {
					this.specialCooldown = 60;
					drawParticleBeam(sl, this.getEyePosition(), target.getEyePosition(), ParticleTypes.ELECTRIC_SPARK, 12);
					target.hurt(this.damageSources().indirectMagic(this, this), 9.0F);
					target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
					sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.6F, 1.5F);
				}
			}
			case OCTOPUS_BLACK_LIGHTNING -> {
				// 七阶凛冬海草章鱼：漫天咒文海草拉扯 + 黑色闪电劈击！
				if (distSq <= 256.0) {
					this.specialCooldown = 85;
					LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
					if (bolt != null) {
						bolt.moveTo(target.getX(), target.getY(), target.getZ());
						bolt.setVisualOnly(true);
						sl.addFreshEntity(bolt);
					}
					sl.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY() + 1.0, target.getZ(), 26, 1.2, 1.2, 1.2, 0.1);
					target.hurt(this.damageSources().indirectMagic(this, this), 14.0F);
					target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
					Vec3 pull = this.position().subtract(target.position()).normalize().scale(0.8);
					target.push(pull.x, 0.2, pull.z);
				}
			}
			case GIANT_CLUB_QUAKE -> {
				// 八阶禁忌咒文巨人：重棍砸地环形震爆冲击波
				if (distSq <= 121.0) {
					this.specialCooldown = 75;
					for (LivingEntity e : nearbyTargets(sl, 10.0)) {
						Vec3 push = e.position().subtract(this.position()).normalize().scale(1.9);
						e.push(push.x, 0.85, push.z);
						e.hurt(this.damageSources().mobAttack(this), 18.0F);
					}
					sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 0.5, this.getZ(), 1, 0, 0, 0, 0);
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.3F, 0.65F);
				}
			}
			case TURTLE_FROST_TIDE -> {
				// 八阶深海三眼巨龟：极寒冻海寒潮大范围冰缓冻伤
				if (distSq <= 169.0) {
					this.specialCooldown = 85;
					for (LivingEntity e : nearbyTargets(sl, 12.0)) {
						e.hurt(this.damageSources().freeze(), 13.0F);
						e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
						e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 2));
						e.setTicksFrozen(Math.min(200, e.getTicksFrozen() + 100));
					}
					sl.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.2, this.getZ(), 45, 4.5, 1.5, 4.5, 0.08);
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.HOSTILE, 1.3F, 0.7F);
				}
			}
			case EAGLE_BONE_VOLLEY -> {
				// 五阶骨鹰：高空俯冲齐射 4 根穿透骨刺
				if (distSq <= 400.0 && this.hasLineOfSight(target)) {
					this.specialCooldown = 65;
					Vec3 baseDir = target.getEyePosition().subtract(this.getEyePosition()).normalize();
					for (int i = -1; i <= 2; i++) {
						Vec3 dir = baseDir.yRot((float) Math.toRadians((i - 0.5) * 6.0));
						Arrow spike = new Arrow(sl, this, new ItemStack(Items.ARROW), null);
						spike.setPos(this.getX(), this.getY() + 0.4, this.getZ());
						spike.shoot(dir.x, dir.y, dir.z, 2.4F, 1.5F);
						spike.setBaseDamage(4.5);
						spike.pickup = Arrow.Pickup.CREATIVE_ONLY;
						sl.addFreshEntity(spike);
					}
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SKELETON_SHOOT, SoundSource.HOSTILE, 1.1F, 0.75F);
				}
			}
			case LION_SIGH_ROAR -> {
				// 七阶叹息骨狮：苍凉狮吼虚弱 + 狂暴扑击
				if (distSq <= 144.0) {
					this.specialCooldown = 80;
					for (LivingEntity e : nearbyTargets(sl, 9.0)) {
						e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
						e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
						e.hurt(this.damageSources().indirectMagic(this, this), 9.0F);
					}
					Vec3 leap = target.position().subtract(this.position()).normalize().scale(1.1);
					this.push(leap.x, 0.45, leap.z);
					sl.sendParticles(ParticleTypes.ASH, this.getX(), this.getY() + 1.2, this.getZ(), 32, 2.5, 0.8, 2.5, 0.1);
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 1.2F, 0.65F);
				}
			}
			case BEHEMOTH_TRAMPLE -> {
				// 八阶骸骨巨兽：震地骸骨践踏冲击波
				if (distSq <= 144.0) {
					this.specialCooldown = 75;
					for (LivingEntity e : nearbyTargets(sl, 10.5)) {
						Vec3 push = e.position().subtract(this.position()).normalize().scale(2.0);
						e.push(push.x, 0.8, push.z);
						e.hurt(this.damageSources().mobAttack(this), 17.0F);
					}
					sl.sendParticles(ParticleTypes.WHITE_ASH, this.getX(), this.getY() + 0.5, this.getZ(), 45, 3.5, 0.5, 3.5, 0.12);
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 0.6F);
				}
			}
			case PUMPKIN_MIASMA_ROLL -> {
				// 五阶苦肉南瓜怪：滚动冲撞并爆散幽绿致幻瘴气
				if (distSq <= 121.0) {
					this.specialCooldown = 80;
					Vec3 roll = target.position().subtract(this.position()).normalize().scale(1.0);
					this.push(roll.x, 0.32, roll.z);
					for (LivingEntity e : nearbyTargets(sl, 6.5)) {
						e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
						e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
						e.hurt(this.damageSources().indirectMagic(this, this), 7.5F);
					}
					sl.sendParticles(ParticleTypes.WARPED_SPORE, this.getX(), this.getY() + 1.0, this.getZ(), 32, 2.2, 0.8, 2.2, 0.08);
				}
			}
			case SKIN_PEEL_GAZE -> {
				// 八阶缝合画皮兽：复数兽瞳「剥离凝视」剥除 1 条正面增益 + 削弱真伤 + 轻盈侧闪
				if (distSq <= 256.0 && this.hasLineOfSight(target)) {
					this.specialCooldown = 75;
					for (MobEffectInstance eff : new ArrayList<>(target.getActiveEffects())) {
						if (eff.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
							target.removeEffect(eff.getEffect());
							break;
						}
					}
					drawParticleBeam(sl, this.getEyePosition(), target.getEyePosition(), ParticleTypes.CLOUD, 12);
					target.hurt(this.damageSources().indirectMagic(this, this), 15.0F);
					target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
					target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0));
					sl.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PHANTOM_BITE, SoundSource.HOSTILE, 1.2F, 0.6F);
				}
			}
			case LIZARD_BLACKFIRE -> {
				// 五阶灰界黑火巨蜥：喷吐黑火焚烧锥
				if (distSq <= 144.0 && this.hasLineOfSight(target)) {
					this.specialCooldown = 65;
					drawParticleBeam(sl, this.getEyePosition(), target.getEyePosition(), ParticleTypes.LARGE_SMOKE, 12);
					drawParticleBeam(sl, this.getEyePosition(), target.getEyePosition(), ParticleTypes.SOUL_FIRE_FLAME, 10);
					target.igniteForSeconds(6);
					target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
					target.hurt(this.damageSources().inFire(), 9.5F);
					sl.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0F, 0.7F);
				}
			}
			default -> {}
		}
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		boolean hit = super.hurt(source, amount);
		if (hit && !this.level().isClientSide && this.isAlive()) {
			// 五阶黑火巨蜥满身软刺近战反伤
			if (this.spec.combatKit == CalamitySpec.CombatKit.LIZARD_BLACKFIRE
					&& source.getDirectEntity() instanceof LivingEntity attacker && attacker != this) {
				attacker.hurt(this.damageSources().thorns(this), 4.0F);
			}
			// 八阶缝合画皮兽受创轻盈侧闪
			if (this.spec.combatKit == CalamitySpec.CombatKit.SKIN_PEEL_GAZE
					&& this.random.nextFloat() < 0.30F
					&& source.getEntity() instanceof LivingEntity attacker) {
				double ang = (this.random.nextBoolean() ? 1 : -1) * Math.PI * 0.6;
				Vec3 off = attacker.getLookAngle().multiply(1, 0, 1).normalize().yRot((float) ang).scale(5.5);
				BlockPos dest = BlockPos.containing(attacker.getX() + off.x, attacker.getY() + 0.3, attacker.getZ() + off.z);
				if (this.level().getBlockState(dest).isAir() && this.level().getBlockState(dest.above()).isAir()) {
					this.teleportTo(dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5);
				}
			}
		}
		return hit;
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit && target instanceof LivingEntity living) {
			switch (this.spec.combatKit) {
				case PACK_BITE -> living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
				case VENOM_STING, LORD_SCORPION_PIERCE -> living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, this.spec.tier >= 8 ? 2 : 1));
				case CONSTRICT_VENOM -> {
					living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 3));
					living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
				}
				case STEED_CHARGE -> {
					Vec3 push = living.position().subtract(this.position()).normalize().scale(1.65);
					living.push(push.x, 0.55, push.z);
				}
				case CATFISH_SLAM -> {
					living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
					Vec3 push = living.position().subtract(this.position()).normalize().scale(1.2);
					living.push(push.x, 0.35, push.z);
				}
				case WEASEL_HALLUCINATE -> {
					living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
					living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
				}
				case LIZARD_BLACKFIRE -> living.igniteForSeconds(5);
				default -> {}
			}
			// 原著领地天敌克制（1922 章实锤：嘲→戏、忌→巫/卜、息→巧、浊→力）
			if (living instanceof Player player) {
				PathData data = PathAttachments.get(player);
				if (this.spec.faction == CalamitySpec.Faction.GHOST_ABYSS
						&& data.isChosen(PathType.XI)
						&& data.chosenRoute() != PathRoute.XI_NIUQU) {
					living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 50, 0));
				} else if (this.spec.faction == CalamitySpec.Faction.FORBIDDEN_SEA
						&& (data.isChosen(PathType.WU) || data.isChosen(PathType.BU))) {
					living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
				} else if (this.spec.faction == CalamitySpec.Faction.SIGH_PLAIN && data.isChosen(PathType.QIAO)) {
					living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 80, 1));
				} else if (this.spec.faction == CalamitySpec.Faction.ROT_FOREST && data.isChosen(PathType.LI)) {
					living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
				}
			}
		}
		return hit;
	}

	protected List<LivingEntity> nearbyTargets(ServerLevel sl, double radius) {
		return sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius),
				e -> e != this && e.isAlive()
						&& (e instanceof Player || isRivalFaction(this.spec.faction, e)));
	}

	protected static void drawParticleBeam(ServerLevel sl, Vec3 start, Vec3 end,
			net.minecraft.core.particles.ParticleOptions particle, int steps) {
		for (int i = 1; i <= steps; i++) {
			Vec3 pt = start.lerp(end, i / (double) steps);
			sl.sendParticles(particle, pt.x, pt.y, pt.z, 2, 0.12, 0.12, 0.12, 0.02);
		}
	}

	private void spawnAmbientParticles() {
		if (this.random.nextInt(7) != 0) {
			return;
		}
		var particle = switch (this.spec.faction) {
			case GHOST_ABYSS -> ParticleTypes.CRIMSON_SPORE;
			case FORBIDDEN_SEA -> ParticleTypes.GLOW;
			case SIGH_PLAIN -> ParticleTypes.ASH;
			case ROT_FOREST -> this.spec.tier >= 5 ? ParticleTypes.WARPED_SPORE : ParticleTypes.CRIMSON_SPORE;
			case VAIN_RANGE -> ParticleTypes.SMOKE;
			case GRAY_FOG -> ParticleTypes.SOUL_FIRE_FLAME;
		};
		this.level().addParticle(particle,
				this.getRandomX(0.75), this.getRandomY(), this.getRandomZ(0.75), 0.0, 0.025, 0.0);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return switch (this.spec.faction) {
			case GHOST_ABYSS -> this.spec.tier >= 8 ? SoundEvents.RAVAGER_AMBIENT : SoundEvents.SPIDER_AMBIENT;
			case FORBIDDEN_SEA -> SoundEvents.GUARDIAN_AMBIENT;
			case SIGH_PLAIN -> SoundEvents.WITHER_SKELETON_AMBIENT;
			case ROT_FOREST -> SoundEvents.SLIME_SQUISH_SMALL;
			case VAIN_RANGE -> SoundEvents.PHANTOM_AMBIENT;
			case GRAY_FOG -> SoundEvents.BLAZE_AMBIENT;
		};
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return switch (this.spec.faction) {
			case SIGH_PLAIN -> SoundEvents.SKELETON_HURT;
			case ROT_FOREST -> SoundEvents.WART_BLOCK_HIT;
			case FORBIDDEN_SEA -> SoundEvents.GUARDIAN_HURT;
			default -> SoundEvents.RAVAGER_HURT;
		};
	}

	@Override
	protected SoundEvent getDeathSound() {
		return switch (this.spec.faction) {
			case SIGH_PLAIN -> SoundEvents.SKELETON_DEATH;
			case ROT_FOREST -> SoundEvents.SLIME_DEATH;
			case FORBIDDEN_SEA -> SoundEvents.GUARDIAN_DEATH;
			default -> SoundEvents.RAVAGER_DEATH;
		};
	}

	public static boolean checkGrayLandSpawn(EntityType<? extends Monster> type, ServerLevelAccessor level,
			MobSpawnType reason, BlockPos pos, RandomSource random) {
		return level.getDifficulty() != Difficulty.PEACEFUL
				&& checkMobSpawnRules(type, level, reason, pos, random);
	}

	/** 飞行类灾厄（电光飞鱼、骨鹰）空中刷新判定 */
	public static boolean checkGrayAirSpawn(EntityType<? extends Monster> type, ServerLevelAccessor level,
			MobSpawnType reason, BlockPos pos, RandomSource random) {
		return level.getDifficulty() != Difficulty.PEACEFUL
				&& level.getBlockState(pos).isAir()
				&& level.getBlockState(pos.above()).isAir();
	}

	/** 禁忌咒文巨人：支持在禁忌之海岛岸或浅水涉水处刷新 */
	public static boolean checkSeaGiantSpawn(EntityType<? extends Monster> type, ServerLevelAccessor level,
			MobSpawnType reason, BlockPos pos, RandomSource random) {
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			return false;
		}
		if (checkMobSpawnRules(type, level, reason, pos, random)) {
			return true;
		}
		if (!level.getBlockState(pos.above()).isAir()) {
			return false;
		}
		if (level.getFluidState(pos).is(FluidTags.WATER) || level.getFluidState(pos.below()).is(FluidTags.WATER)) {
			for (int dy = 1; dy <= 5; dy++) {
				BlockPos floor = pos.below(dy);
				if (!level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()) {
					return true;
				}
			}
		}
		return false;
	}
}
