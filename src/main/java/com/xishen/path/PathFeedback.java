package com.xishen.path;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * 神道进阶反馈：熟练度跨过 100（激活）或每跨过 100（升阶）时，
 * 依次触发等级效果钩子，并给玩家发送本地化提示与音效。
 */
public final class PathFeedback {
	private PathFeedback() {
	}

	/** 对比熟练度变化前后阶数，逐阶触发效果钩子并发送提示 */
	public static void onProficiencyChanged(ServerPlayer player, PathType type, int before, int after) {
		int oldLevel = PathType.levelFor(before);
		int newLevel = PathType.levelFor(after);
		if (newLevel <= oldLevel) {
			if (newLevel != oldLevel) {
				PathEffects.applyPassive(player);
			}
			return;
		}

		for (int level = oldLevel + 1; level <= newLevel; level++) {
			PathEffects.onTierUp(player, type, level);
		}
		PathEffects.applyPassive(player);

		Component pathName = Component.translatable(type.translationKey());
		if (oldLevel == 0) {
			player.sendSystemMessage(Component.translatable("message.xishen.path.activated", pathName)
					.withStyle(ChatFormatting.GOLD));
			player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.4F);
			if (newLevel > 1) {
				player.sendSystemMessage(Component.translatable("message.xishen.path.tier_up", pathName, newLevel)
						.withStyle(ChatFormatting.YELLOW));
			}
		} else {
			player.sendSystemMessage(Component.translatable("message.xishen.path.tier_up", pathName, newLevel)
					.withStyle(ChatFormatting.YELLOW));
			player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.2F);
		}
	}
}
