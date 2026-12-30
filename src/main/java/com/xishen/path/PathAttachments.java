package com.xishen.path;

import com.xishen.XishenMod;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * 神道数据的附件注册：持久化 + 死亡不掉 + 自动同步给客户端。
 */
public final class PathAttachments {
	private PathAttachments() {
	}

	public static final AttachmentType<PathData> PATH_DATA = AttachmentRegistry.create(
			XishenMod.id("path_data"),
			builder -> builder
					.persistent(PathData.CODEC)
					.copyOnDeath()
					.syncWith(PathData.STREAM_CODEC, AttachmentSyncPredicate.all())
					.initializer(PathData::empty));

	/** 原版觉醒生物的神道数据（按需挂载，不给普通未觉醒生物分配附件） */
	public static final AttachmentType<MobPathData> MOB_PATH_DATA = AttachmentRegistry.create(
			XishenMod.id("mob_path_data"),
			builder -> builder
					.persistent(MobPathData.CODEC)
					.syncWith(MobPathData.STREAM_CODEC, AttachmentSyncPredicate.all())
					.initializer(MobPathData::empty));

	public static void register() {
		// 触发类加载
	}

	/** 取玩家数据，没有就创建默认值 */
	public static PathData get(Player player) {
		return player.getAttachedOrCreate(PATH_DATA);
	}

	/** 写回玩家数据 */
	public static void set(Player player, PathData data) {
		player.setAttached(PATH_DATA, data);
	}

	/** 读取非玩家生物的神道数据（未觉醒时返回空对象且不写入附件） */
	public static MobPathData getMobPath(LivingEntity entity) {
		if (entity == null) {
			return MobPathData.empty();
		}
		MobPathData data = entity.getAttached(MOB_PATH_DATA);
		return data == null ? MobPathData.empty() : data;
	}

	/** 判断非玩家生物是否已觉醒神道 */
	public static boolean hasMobPath(LivingEntity entity) {
		return getMobPath(entity).isAwakened();
	}

	/** 设置或清除非玩家生物的神道数据 */
	public static void setMobPath(LivingEntity entity, MobPathData data) {
		if (entity == null) {
			return;
		}
		if (data == null || !data.isAwakened()) {
			entity.removeAttached(MOB_PATH_DATA);
		} else {
			entity.setAttached(MOB_PATH_DATA, data);
		}
	}
}
