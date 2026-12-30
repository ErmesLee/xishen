package com.xishen.item;

import com.xishen.world.GrayConvergenceManager;
import com.xishen.world.GrayConvergenceSavedData;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 镇界封印（原著第 613 / 697 章封堵交汇点机制）：
 * 在灰界交汇点 10 格内右键施印，直接削减 50% 稳定度并阻断现实气息外泄；稳定度归零时彻底闭合交汇点并返还经验与神道熟练度。
 */
public class BreachSealItem extends Item {
	public BreachSealItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.pass(stack);
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp) {
			int res = GrayConvergenceManager.sealBreachByItem(sp);
			if (res == 0) {
				sp.displayClientMessage(Component.translatable("message.xishen.breach_seal.no_breach")
						.withStyle(ChatFormatting.GRAY), true);
				return InteractionResultHolder.fail(stack);
			}
			stack.consume(1, player);
			player.getCooldowns().addCooldown(this, 30);
			if (res == 1) {
				GrayConvergenceSavedData.Breach nearest = GrayConvergenceManager.findNearestBreach(
						sp.server, sp.level().dimension(), sp.position(), 12.0D);
				int rem = nearest == null ? 0 : nearest.stability;
				sp.displayClientMessage(Component.translatable("message.xishen.breach_seal.weakened", rem)
						.withStyle(ChatFormatting.AQUA), true);
			}
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("tooltip.xishen.breach_seal").withStyle(ChatFormatting.GRAY));
	}
}
