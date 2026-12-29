package com.xishen.item;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathType;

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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 青神道采风成品「绘成画卷」：
 * <ul>
 *   <li>凡人阶段：右键展卷品鉴画作题名与落款</li>
 *   <li>已觉醒青神道 3 阶及以上：展卷触发「画意灵气」，汲取画境之力获得迅捷、力量与生命回复赐福</li>
 * </ul>
 */
public class FinishedPaintingItem extends Item {
	public FinishedPaintingItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			level.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.1F);
			int qingLv = PathAttachments.get(sp).level(PathType.QING);
			if (qingLv >= 3 && !player.getCooldowns().isOnCooldown(this)) {
				int dur = 160 + qingLv * 30;
				sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, dur, qingLv >= 7 ? 2 : 1));
				sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, qingLv >= 7 ? 2 : 1));
				sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, dur / 2, 1));
				sl.sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 1.1, sp.getZ(), 22, 0.6, 0.6, 0.6, 0.15);
				player.getCooldowns().addCooldown(this, Math.max(160, 340 - qingLv * 20));
				sp.displayClientMessage(Component.translatable("message.xishen.painting.blessed", stack.getHoverName())
						.withStyle(ChatFormatting.AQUA), true);
			} else {
				sp.displayClientMessage(Component.translatable("message.xishen.painting.admire", stack.getHoverName())
						.withStyle(ChatFormatting.AQUA), true);
			}
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}
}
