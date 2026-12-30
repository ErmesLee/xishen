package com.xishen.item;

import com.xishen.path.PathAttachments;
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
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * 戏神道专属道具「戏面」：
 * <ul>
 *   <li>直接右键：佩戴到头盔栏进入「入戏」状态，佩戴时残血反杀或陷阵击杀将赢得观众喝彩</li>
 *   <li>潜行右键：当众「起腔献艺」（10 秒冷却），周围 12 格内存在观众（村民/玩家/生物）即可赢得喝彩并积累戏神道熟练度</li>
 * </ul>
 */
public class OperaMaskItem extends Item implements Equipable {
	public OperaMaskItem(Properties properties) {
		super(properties);
	}

	@Override
	public EquipmentSlot getEquipmentSlot() {
		return EquipmentSlot.HEAD;
	}

	/** 判断玩家当前是否正佩戴戏面（头盔栏） */
	public static boolean isWearing(Player player) {
		return player.getItemBySlot(EquipmentSlot.HEAD).is(XishenItems.OPERA_MASK);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		// 潜行右键：起腔献艺吸引观众喝彩
		if (player.isShiftKeyDown()) {
			if (player.getCooldowns().isOnCooldown(this)) {
				return InteractionResultHolder.fail(stack);
			}
			if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel sl) {
				AABB box = player.getBoundingBox().inflate(12.0);
				List<LivingEntity> audience = level.getEntitiesOfClass(LivingEntity.class, box,
						e -> e != player && e.isAlive());
				if (audience.isEmpty()) {
					serverPlayer.displayClientMessage(Component.translatable("message.xishen.opera.no_audience")
							.withStyle(ChatFormatting.GRAY), true);
					return InteractionResultHolder.fail(stack);
				}

				int watchers = Math.min(4, audience.size());
				// 让观众转头注视登台的戏子
				for (LivingEntity watcher : audience) {
					if (watcher instanceof Mob mob) {
						mob.getLookControl().setLookAt(player, 30.0F, 30.0F);
					}
				}
				int xiLv = PathAttachments.get(serverPlayer).level(PathType.XI);
				boolean awakenedXi = xiLv >= 1;
				boolean wearingRobe = OperaRobeItem.isWearing(serverPlayer);
				sl.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 2.1, player.getZ(),
						6 + watchers * 2 + (wearingRobe ? 4 : 0), 0.7, 0.4, 0.7, 0.5);
				if (awakenedXi) {
					sl.sendParticles(ParticleTypes.FIREWORK, player.getX(), player.getY() + 1.5, player.getZ(),
							8 + xiLv * 2 + (wearingRobe ? 6 : 0), 0.5, 0.5, 0.5, 0.08);
					// 3 阶起：登台喝彩转化为自身战意爆发（穿戴戏袍额外延长增益）；6 阶起震慑敌对观众使其失神虚弱
					int stageDur = 140 + xiLv * 15 + (wearingRobe ? 60 : 0);
					if (xiLv >= 3) {
						serverPlayer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, stageDur, xiLv >= 7 ? 2 : 1));
						serverPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, stageDur, 1));
					}
					if (xiLv >= 6) {
						for (LivingEntity watcher : audience) {
							if (watcher instanceof Enemy) {
								watcher.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
								watcher.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
							}
						}
					}
				}
				level.playSound(null, player.getX(), player.getY(), player.getZ(),
						SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0F, 1.15F);
				level.playSound(null, player.getX(), player.getY(), player.getZ(),
						SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.4F);

				int gain = PathValues.XI_PER_PERFORM_BASE + (watchers - 1) + (wearingRobe ? 2 : 0);
				PathProficiency.gain(serverPlayer, PathType.XI, gain);
				player.getCooldowns().addCooldown(this, 200); // 10 秒冷却
				serverPlayer.displayClientMessage(Component.translatable("message.xishen.opera.applause", watchers, gain)
						.withStyle(ChatFormatting.LIGHT_PURPLE), true);
			}
			return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
		}

		// 普通右键：戴上/换下戏面
		return swapWithEquipmentSlot(this, level, player, hand);
	}
}
