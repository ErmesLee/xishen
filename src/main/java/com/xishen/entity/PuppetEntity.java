package com.xishen.entity;

import com.xishen.item.XishenItems;
import com.xishen.path.PathAttachments;
import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * 偶神道专属实体「提线木偶」：
 * <ul>
 *   <li><b>未觉醒偶神道（凡人阶段）</b>：纯粹的静态木偶，无法自主移动；右键只能手动牵线摆弄动作（摆臂/行礼/转身演练）与木板修补，积累偶道熟练度</li>
 *   <li><b>已觉醒偶神道（超凡阶段）</b>：解锁灵丝驱动，右键可切换「驻守 / 跟随主人 / 环绕巡演」自主行动模式</li>
 *   <li>潜行右键可随时将木偶收回背包</li>
 * </ul>
 */
public class PuppetEntity extends PathfinderMob {
	public static final int MODE_STAND = 0;
	public static final int MODE_FOLLOW = 1;
	public static final int MODE_PATROL = 2;

	private static final String[] MANUAL_POSE_KEYS = {
			"message.xishen.puppet.manual.salute",
			"message.xishen.puppet.manual.wave",
			"message.xishen.puppet.manual.bow"
	};

	private static final EntityDataAccessor<Integer> DATA_MODE =
			SynchedEntityData.defineId(PuppetEntity.class, EntityDataSerializers.INT);

	private UUID ownerUuid;
	private double homeX;
	private double homeZ;
	private int manualPoseIndex = 0;
	private long lastCommandTick = -9999L;

	public PuppetEntity(EntityType<? extends PathfinderMob> type, Level level) {
		super(type, level);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.ATTACK_DAMAGE, 5.0)
				.add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_MODE, MODE_STAND);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.35, true));
		this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 6.0F));
	}

	public void setOwner(Player player) {
		this.ownerUuid = player.getUUID();
		this.homeX = this.getX();
		this.homeZ = this.getZ();
	}

	public boolean isOwner(Player player) {
		return this.ownerUuid == null || this.ownerUuid.equals(player.getUUID());
	}

	public boolean isOwnedBy(UUID uuid) {
		return uuid != null && uuid.equals(this.ownerUuid);
	}

	public int getMode() {
		return this.entityData.get(DATA_MODE);
	}

	public void setMode(int mode) {
		this.entityData.set(DATA_MODE, mode % 3);
	}

	private int ownerOuLevel() {
		if (this.ownerUuid == null) {
			return 0;
		}
		Player owner = this.level().getPlayerByUUID(this.ownerUuid);
		if (owner == null) {
			return 0;
		}
		return PathAttachments.get(owner).level(PathType.OU);
	}

	private boolean isOwnerAwakenedOu() {
		return ownerOuLevel() >= 1;
	}

	private void syncCombatScale(int ouLv) {
		double targetHp = 20.0 + ouLv * 10.0;
		double targetDmg = 5.0 + ouLv * 3.5;
		AttributeInstance hpAttr = this.getAttribute(Attributes.MAX_HEALTH);
		if (hpAttr != null && Math.abs(hpAttr.getBaseValue() - targetHp) > 0.5) {
			hpAttr.setBaseValue(targetHp);
			if (this.getHealth() < targetHp) {
				this.setHealth((float) Math.min(targetHp, this.getHealth() + 10.0));
			}
		}
		AttributeInstance dmgAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
		if (dmgAttr != null && Math.abs(dmgAttr.getBaseValue() - targetDmg) > 0.2) {
			dmgAttr.setBaseValue(targetDmg);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide) {
			return;
		}
		int ouLv = ownerOuLevel();
		if (ouLv < 1) {
			if (getMode() != MODE_STAND) {
				setMode(MODE_STAND);
			}
			this.setTarget(null);
			this.getNavigation().stop();
			return;
		}

		if (this.tickCount % 40 == 0) {
			syncCombatScale(ouLv);
		}

		// 3 阶起【灵丝护主】：自主跟随/巡演状态下主动迎击主人周遭敌怪
		if (ouLv >= 3 && getMode() != MODE_STAND && this.tickCount % 15 == 0) {
			LivingEntity curTarget = this.getTarget();
			if (curTarget == null || !curTarget.isAlive() || curTarget.distanceToSqr(this) > 400.0) {
				Player owner = this.ownerUuid == null ? null : this.level().getPlayerByUUID(this.ownerUuid);
				if (owner != null && owner.isAlive() && owner.level() == this.level()) {
					var foes = this.level().getEntitiesOfClass(LivingEntity.class,
							owner.getBoundingBox().inflate(12.0),
							e -> e != this && e != owner && e.isAlive()
									&& !(e instanceof PuppetEntity p && p.isOwnedBy(this.ownerUuid))
									&& (e instanceof Enemy || (e instanceof Mob m && m.getTarget() == owner)));
					if (!foes.isEmpty()) {
						this.setTarget(foes.get(0));
					} else {
						this.setTarget(null);
					}
				}
			}
		} else if (ouLv < 3) {
			this.setTarget(null);
		}

		int mode = getMode();
		if (mode == MODE_STAND) {
			this.setTarget(null);
			this.getNavigation().stop();
			return;
		}
		// 若当前正在追击敌怪，把导航权交给 MeleeAttackGoal
		if (this.getTarget() != null && this.getTarget().isAlive()) {
			return;
		}
		if (mode == MODE_FOLLOW && this.ownerUuid != null && this.tickCount % 10 == 0) {
			Player owner = this.level().getPlayerByUUID(this.ownerUuid);
			if (owner != null && owner.isAlive() && owner.level() == this.level()) {
				double distSq = this.distanceToSqr(owner);
				if (distSq > 9.0 && distSq < 625.0) {
					this.getNavigation().moveTo(owner, 1.2);
				} else if (distSq <= 4.0) {
					this.getNavigation().stop();
				}
			}
		} else if (mode == MODE_PATROL && this.tickCount % 30 == 0) {
			double angle = (this.tickCount / 30.0) * 0.9;
			double tx = this.homeX + Math.cos(angle) * 4.5;
			double tz = this.homeZ + Math.sin(angle) * 4.5;
			this.getNavigation().moveTo(tx, this.getY(), tz, 0.95);
		}
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (this.level().isClientSide) {
			return InteractionResult.SUCCESS;
		}
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.PASS;
		}
		if (!isOwner(player)) {
			serverPlayer.displayClientMessage(Component.translatable("message.xishen.puppet.not_owner")
					.withStyle(ChatFormatting.RED), true);
			return InteractionResult.FAIL;
		}

		// 潜行右键：收回背包
		if (player.isShiftKeyDown()) {
			ItemStack drop = new ItemStack(XishenItems.WOODEN_PUPPET);
			if (!player.getInventory().add(drop)) {
				player.drop(drop, false);
			}
			this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
					SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 0.7F, 1.2F);
			this.discard();
			return InteractionResult.SUCCESS;
		}

		ItemStack stack = player.getItemInHand(hand);
		// 手持任意木板且木偶受损：手工修补（凡人也可做）
		if (stack.is(ItemTags.PLANKS) && this.getHealth() < this.getMaxHealth()) {
			stack.consume(1, player);
			this.heal(8.0F);
			this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
					SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.8F, 1.1F);
			PathProficiency.gain(serverPlayer, PathType.OU, PathValues.OU_PER_REPAIR);
			serverPlayer.displayClientMessage(Component.translatable("message.xishen.puppet.repaired")
					.withStyle(ChatFormatting.GREEN), true);
			return InteractionResult.SUCCESS;
		}

		boolean awakenedOu = PathAttachments.get(serverPlayer).isChosen(PathType.OU);
		long now = this.level().getGameTime();

		if (!awakenedOu) {
			// 凡人阶段：只能原地手动提线摆弄动作，不能自主移动
			setMode(MODE_STAND);
			this.getLookControl().setLookAt(player, 90.0F, 90.0F);
			this.setYRot(player.getYRot() + 180.0F);
			this.setYHeadRot(this.getYRot());
			this.swing(InteractionHand.MAIN_HAND);
			this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
					SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 0.6F, 1.3F);

			String poseKey = MANUAL_POSE_KEYS[this.manualPoseIndex % MANUAL_POSE_KEYS.length];
			this.manualPoseIndex++;
			serverPlayer.displayClientMessage(Component.translatable(poseKey).withStyle(ChatFormatting.YELLOW), true);

			if (now - this.lastCommandTick >= 160L) { // 8 秒冷却
				this.lastCommandTick = now;
				PathProficiency.gain(serverPlayer, PathType.OU, PathValues.OU_PER_COMMAND);
			}
			return InteractionResult.SUCCESS;
		}

		// 已觉醒偶神道：解锁灵丝驱动（驻守 -> 跟随 -> 环绕巡演）
		int nextMode = (getMode() + 1) % 3;
		setMode(nextMode);
		if (nextMode == MODE_PATROL) {
			this.homeX = this.getX();
			this.homeZ = this.getZ();
		}
		if (this.level() instanceof ServerLevel sl) {
			Vec3 p = this.position();
			sl.sendParticles(ParticleTypes.ENCHANT, p.x, p.y + 1.2, p.z, 10, 0.3, 0.5, 0.3, 0.05);
		}
		this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
				SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.6F, 1.35F);

		String modeKey = switch (nextMode) {
			case MODE_FOLLOW -> "message.xishen.puppet.mode.follow";
			case MODE_PATROL -> "message.xishen.puppet.mode.patrol";
			default -> "message.xishen.puppet.mode.stand";
		};
		serverPlayer.displayClientMessage(Component.translatable(modeKey).withStyle(ChatFormatting.LIGHT_PURPLE), true);

		if (now - this.lastCommandTick >= 160L) {
			this.lastCommandTick = now;
			PathProficiency.gain(serverPlayer, PathType.OU, PathValues.OU_PER_COMMAND);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
		super.dropCustomDeathLoot(level, damageSource, recentlyHit);
		this.spawnAtLocation(XishenItems.WOODEN_PUPPET);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("PuppetMode", getMode());
		tag.putDouble("HomeX", this.homeX);
		tag.putDouble("HomeZ", this.homeZ);
		if (this.ownerUuid != null) {
			tag.putUUID("Owner", this.ownerUuid);
		}
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		setMode(tag.getInt("PuppetMode"));
		this.homeX = tag.getDouble("HomeX");
		this.homeZ = tag.getDouble("HomeZ");
		if (tag.hasUUID("Owner")) {
			this.ownerUuid = tag.getUUID("Owner");
		}
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}
}
