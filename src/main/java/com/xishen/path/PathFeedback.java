package com.xishen.path;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * 神道成长与神道星邀请反馈：邀请降临（含随机抽取的细分路径）、正式觉醒、拒绝回落重刷、主修升阶的提示、音效与效果钩子。
 */
public final class PathFeedback {
	private PathFeedback() {
	}

	/** 职业熟练度首次满 100，收到神道星邀请（附随机抽中的路径） */
	public static void onInviteReceived(ServerPlayer player, PathType type, PathRoute rolledRoute) {
		Component pathName = Component.translatable(type.translationKey());
		PathRoute route = rolledRoute != null ? rolledRoute : PathRoute.defaultFor(type);
		if (route.isRare()) {
			player.sendSystemMessage(Component.translatable("message.xishen.path.invite_rare",
					pathName, route.zhName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
			player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.85F, 1.2F);
		} else {
			player.sendSystemMessage(Component.translatable("message.xishen.path.invite_route",
					pathName, route.zhName()).withStyle(ChatFormatting.AQUA));
			player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.35F);
		}
	}

	public static void onInviteReceived(ServerPlayer player, PathType type) {
		onInviteReceived(player, type, PathRoute.defaultFor(type));
	}

	/** 玩家接受邀请，正式觉醒唯一主修神道与路径 */
	public static void onAwakened(ServerPlayer player, PathType type, int newLevel) {
		int targetLevel = Math.max(1, newLevel);
		PathEffects.applyPassive(player);
		for (int level = 1; level <= targetLevel; level++) {
			PathEffects.onTierUp(player, type, level);
		}
		PathSkillSystem.syncCooldowns(player);

		Component pathName = Component.translatable(type.translationKey());
		PathRoute route = PathAttachments.get(player).chosenRoute();
		String routeName = route != null ? route.zhName() : PathRoute.defaultFor(type).zhName();
		player.sendSystemMessage(Component.translatable("message.xishen.path.activated_route",
				pathName, routeName).withStyle(ChatFormatting.GOLD));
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

		PathEffects.applyPassive(player);
		for (int level = oldLevel + 1; level <= newLevel; level++) {
			PathEffects.onTierUp(player, type, level);
		}
		PathSkillSystem.syncCooldowns(player);

		Component pathName = Component.translatable(type.translationKey());
		player.sendSystemMessage(Component.translatable("message.xishen.path.tier_up", pathName, newLevel)
				.withStyle(ChatFormatting.YELLOW));
		player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.2F);
	}
}
