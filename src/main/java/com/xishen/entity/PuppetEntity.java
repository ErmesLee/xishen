package com.xishen.entity;

import com.xishen.item.XishenItems;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * 偶神道专属实体「提线木偶」：绑定制作者 UUID，支持三种操控模式（驻守 / 跟随 / 巡演）、
 * 木板修补与潜行收回。操控与修补木偶可积累偶神道职业熟练度。
 */
public class PuppetEntity extends PathfinderMob {
	public static final int MODE_STAND = 0;
	public static final int MODE_FOLLOW = 1;
	public static final int MODE_PATROL = 2;

	private static final EntityDataAccessor<Integer> DATA_MODE =
			SynchedEntityData.defineId(PuppetEntity.class, EntityDataSerializers.INT);

	private UUID ownerUuid;
	private double homeX;
	private double homeZ;
	private long lastCommandTick = -9999L;

	public PuppetEntity(EntityType<? extends PathfinderMob> type, Level level) {
		super(type, level);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_MODE, MODE_STAND);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
	}

	public void setOwner(Player player) {
		this.ownerUuid = player.getUUID();
		this.homeX = this.getX();
		this.homeZ = this.getZ();
	}

	public boolean isOwner(Player player) {
		return this.ownerUuid == null || this.ownerUuid.equals(player.getUUID());
	}

	public int getMode() {
		return this.entityData.get(DATA_MODE);
	}

	public void setMode(int mode) {
		this.entityData.set(DATA_MODE, mode % 3);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (this.level().isClientSide) {
			return;
		}
		int mode = getMode();
		if (mode == MODE_STAND) {
			this.getNavigation().stop();
		} else if (mode == MODE_FOLLOW && this.ownerUuid != null && this.tickCount % 10 == 0) {
			Player owner = this.level().getPlayerByUUID(this.ownerUuid);
			if (owner != null && owner.isAlive() && owner.level() == this.level()) {
				double distSq = this.distanceToSqr(owner);
				if (distSq > 9.0 && distSq < 625.0) {
					this.getNavigation().moveTo(owner, 1.15);
				} else if (distSq <= 4.0) {
					this.getNavigation().stop();
				}
			}
		} else if (mode == MODE_PATROL && this.tickCount % 30 == 0) {
			double angle = (this.tickCount / 30.0) * 0.9;
			double tx = this.homeX + Math.cos(angle) * 4.5;
			double tz = this.homeZ + Math.sin(angle) * 4.5;
			this.getNavigation().moveTo(tx, this.getY(), tz, 0.9);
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

		// 潜行右键：直接把木偶完整收回背包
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
		// 手持任意木板且木偶受损：修补木偶
		if (stack.is(ItemTags.PLANKS) && this.getHealth() < this.getMaxHealth()) {
			stack.consume(1, player);
			this.heal(8.0F);
			spawnPuppetParticles();
			this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
					SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.8F, 1.1F);
			PathProficiency.gain(serverPlayer, PathType.OU, PathValues.OU_PER_REPAIR);
			serverPlayer.displayClientMessage(Component.translatable("message.xishen.puppet.repaired")
					.withStyle(ChatFormatting.GREEN), true);
			return InteractionResult.SUCCESS;
		}

		// 其余右键：下达提线操控指令（驻守 -> 跟随 -> 环绕巡演）
		int nextMode = (getMode() + 1) % 3;
		setMode(nextMode);
		if (nextMode == MODE_PATROL) {
			this.homeX = this.getX();
			this.homeZ = this.getZ();
		}
		spawnPuppetParticles();
		this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
				SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.6F, 1.35F);

		String modeKey = switch (nextMode) {
			case MODE_FOLLOW -> "message.xishen.puppet.mode.follow";
			case MODE_PATROL -> "message.xishen.puppet.mode.patrol";
			default -> "message.xishen.puppet.mode.stand";
		};
		serverPlayer.displayClientMessage(Component.translatable(modeKey).withStyle(ChatFormatting.LIGHT_PURPLE), true);

		long now = this.level().getGameTime();
		if (now - this.lastCommandTick >= 160L) { // 8 秒冷却防止狂点刷偶道熟练度
			this.lastCommandTick = now;
			PathProficiency.gain(serverPlayer, PathType.OU, PathValues.OU_PER_COMMAND);
		}
		return InteractionResult.SUCCESS;
	}

	private void spawnPuppetParticles() {
		if (this.level() instanceof ServerLevel sl) {
			Vec3 p = this.position();
			sl.sendParticles(ParticleTypes.ENCHANT, p.x, p.y + 1.2, p.z, 10, 0.3, 0.5, 0.3, 0.05);
		}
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
