package com.xishen.path;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * 神道成长与神道星邀请反馈：邀请降临、正式觉醒、拒绝回落、主修升阶的提示、音效与效果钩子。
 */
public final class PathFeedback {
	private PathFeedback() {
	}

	/** 职业熟练度首次满 100，收到神道星邀请 */
	public static void onInviteReceived(ServerPlayer player, PathType type) {
		Component pathName = Component.translatable(type.translationKey());
		player.sendSystemMessage(Component.translatable("message.xishen.path.invite", pathName)
				.withStyle(ChatFormatting.AQUA));
		player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.35F);
	}

	/** 玩家接受邀请，正式觉醒唯一主修神道 */
	public static void onAwakened(ServerPlayer player, PathType type, int newLevel) {
		int targetLevel = Math.max(1, newLevel);
		for (int level = 1; level <= targetLevel; level++) {
			PathEffects.onTierUp(player, type, level);
		}
		PathEffects.applyPassive(player);

		Component pathName = Component.translatable(type.translationKey());
		player.sendSystemMessage(Component.translatable("message.xishen.path.activated", pathName)
				.withStyle(ChatFormatting.GOLD));
		player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.25F);
		if (targetLevel > 1) {
			player.sendSystemMessage(Component.translatable("message.xishen.path.tier_up", pathName, targetLevel)
					.withStyle(ChatFormatting.YELLOW));
		}
	}

	/** 玩家拒绝神道星邀请，熟练度回落 50 点 */
	public static void onInviteDeclined(ServerPlayer player, PathType type, int remainingProficiency) {
		Component pathName = Component.translatable(type.translationKey());
		player.sendSystemMessage(Component.translatable(
				"message.xishen.path.declined", pathName, PathValues.DECLINE_INVITE_PENALTY, remainingProficiency)
				.withStyle(ChatFormatting.GRAY));
		player.playNotifySound(SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.6F, 0.75F);
	}

	/** 主修神道升阶反馈（仅针对已绑定的主修神道调用） */
	public static void onChosenProficiencyChanged(ServerPlayer player, PathType type, int before, int after) {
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
		player.sendSystemMessage(Component.translatable("message.xishen.path.tier_up", pathName, newLevel)
				.withStyle(ChatFormatting.YELLOW));
		player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.2F);
	}
}
