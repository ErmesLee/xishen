package com.xishen.item;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * 盗神道专属工具「细铁撬钩」：潜行状态下靠近村民或人形怪物执行「探囊取物」。
 *
 * <ul>
 *   <li>处于目标背后视野死角成功率约 75%，正面仅 30%</li>
 *   <li>每只生物 60 秒内仅可被探囊一次，防止反复刷分</li>
 *   <li>得手可顺走随身小物件并大幅涨盗道熟练度；失手会惊动目标（敌怪立刻锁定反击）</li>
 * </ul>
 */
public class LockpickItem extends Item {
	public LockpickItem(Properties properties) {
		super(properties);
	}

	private static boolean isPickpocketTarget(LivingEntity target) {
		return target instanceof AbstractVillager
				|| target instanceof AbstractIllager
				|| target instanceof Zombie
				|| target instanceof AbstractSkeleton
				|| target instanceof AbstractPiglin;
	}

	/** 判断玩家是否处于目标的背后视野盲区 */
	public static boolean isBehindTarget(Player player, LivingEntity target) {
		Vec3 targetLook = Vec3.directionFromRotation(0.0F, target.getYHeadRot()).normalize();
		Vec3 toPlayer = player.position().subtract(target.position());
		toPlayer = new Vec3(toPlayer.x, 0.0, toPlayer.z);
		if (toPlayer.lengthSqr() < 1.0E-4) {
			return false;
		}
		return targetLook.dot(toPlayer.normalize()) < -0.25;
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (!player.isShiftKeyDown() || !target.isAlive() || !isPickpocketTarget(target)) {
			return InteractionResult.PASS;
		}
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResult.FAIL;
		}
		if (!player.level().isClientSide && player instanceof ServerPlayer sp
				&& player.level() instanceof ServerLevel sl) {
			long now = sl.getGameTime();
			if (!PathProficiency.tryPickpocketEntity(sp.getUUID(), target.getUUID(), now)) {
				sp.displayClientMessage(Component.translatable("message.xishen.thief.already_picked")
						.withStyle(ChatFormatting.GRAY), true);
				return InteractionResult.FAIL;
			}

			boolean behind = isBehindTarget(player, target);
			double successRate = behind ? 0.75 : 0.30;
			EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
			player.getCooldowns().addCooldown(this, 60); // 3 秒动作间隔

			if (sl.random.nextDouble() < successRate) {
				ItemStack loot = rollPocketLoot(target, sl);
				if (!player.getInventory().add(loot)) {
					player.drop(loot, false);
				}
				stack.hurtAndBreak(1, player, slot);
				sl.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(),
						6, 0.25, 0.25, 0.25, 0.05);
				sl.playSound(null, player.getX(), player.getY(), player.getZ(),
						SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.3F);
				PathProficiency.gain(sp, PathType.DAO, PathValues.DAO_PER_PICKPOCKET);
				sp.displayClientMessage(Component.translatable("message.xishen.thief.success",
						loot.getHoverName(), PathValues.DAO_PER_PICKPOCKET).withStyle(ChatFormatting.GOLD), true);
			} else {
				// 失手惊动目标
				stack.hurtAndBreak(2, player, slot);
				if (target instanceof Mob mob && !(target instanceof AbstractVillager)) {
					mob.setTarget(player);
				}
				sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, target.getX(), target.getY() + 1.6, target.getZ(),
						4, 0.3, 0.2, 0.3, 0.0);
				sl.playSound(null, target.getX(), target.getY(), target.getZ(),
						target instanceof AbstractVillager ? SoundEvents.VILLAGER_NO : SoundEvents.ITEM_BREAK,
						SoundSource.NEUTRAL, 0.9F, 1.0F);
				PathProficiency.gain(sp, PathType.DAO, PathValues.DAO_PER_PICKPOCKET_FAIL);
				sp.displayClientMessage(Component.translatable("message.xishen.thief.caught")
						.withStyle(ChatFormatting.RED), true);
			}
		}
		return InteractionResult.sidedSuccess(player.level().isClientSide);
	}

	private static ItemStack rollPocketLoot(LivingEntity target, ServerLevel level) {
		int r = level.random.nextInt(100);
		if (target instanceof AbstractVillager) {
			if (r < 30) return new ItemStack(Items.EMERALD, 1);
			if (r < 65) return new ItemStack(Items.BREAD, 1 + level.random.nextInt(2));
			return new ItemStack(Items.PAPER, 2 + level.random.nextInt(3));
		}
		if (target instanceof AbstractPiglin) {
			if (r < 55) return new ItemStack(Items.GOLD_NUGGET, 2 + level.random.nextInt(4));
			return new ItemStack(Items.ARROW, 2 + level.random.nextInt(3));
		}
		if (r < 40) return new ItemStack(Items.IRON_NUGGET, 2 + level.random.nextInt(4));
		if (r < 75) return new ItemStack(Items.COAL, 1 + level.random.nextInt(2));
		return new ItemStack(Items.STRING, 1 + level.random.nextInt(2));
	}
}
