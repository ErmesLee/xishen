package com.xishen.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 青神道采风成品「绘成画卷」：记录画作题材与落款，右键可展卷品鉴。
 */
public class FinishedPaintingItem extends Item {
	public FinishedPaintingItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!level.isClientSide && player instanceof ServerPlayer sp) {
			level.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.1F);
			sp.displayClientMessage(Component.translatable("message.xishen.painting.admire", stack.getHoverName())
					.withStyle(ChatFormatting.AQUA), true);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}
}
