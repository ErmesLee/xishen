package com.xishen.path;

import com.xishen.XishenMod;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * 加点的网络包：客户端点「+」→ 发这个包 → 服务端校验并扣点提升熟练度
 * （数据是同步附件，服务端改完会自动同步回客户端，并触发激活奖励与进阶反馈）。
 */
public final class PathNetworking {
	private PathNetworking() {
	}

	/** C2S：消耗 1 点加点提升某条神道熟练度 */
	public record SpendPoint(String pathId) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<SpendPoint> TYPE =
				new CustomPacketPayload.Type<>(XishenMod.id("spend_point"));

		public static final StreamCodec<RegistryFriendlyByteBuf, SpendPoint> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, SpendPoint::pathId,
				SpendPoint::new);

		@Override
		public CustomPacketPayload.Type<SpendPoint> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.playC2S().register(SpendPoint.TYPE, SpendPoint.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SpendPoint.TYPE, (payload, context) ->
				context.server().execute(() -> spend(context.player(), payload.pathId())));
	}

	/**
	 * 服务端校验：神道存在、熟练度未满 → 熟练度 +{@link PathValues#PROFICIENCY_PER_POINT}。
	 *
	 * <p>创造模式不消耗加点（便于测试）；生存模式要求有剩余加点并扣除 1 点。
	 * 若本次加点使神道首次激活或升阶，会正常发放激活奖励并触发反馈与效果钩子。
	 */
	private static void spend(ServerPlayer player, String pathId) {
		PathType type = PathType.byId(pathId);
		if (type == null) {
			return;
		}
		PathData data = PathAttachments.get(player);
		int before = data.proficiency(type);
		if (before >= PathType.MAX_PROFICIENCY) {
			return;
		}
		boolean creative = player.isCreative();
		if (!creative && data.points() <= 0) {
			return;
		}
		PathData updated = data.addProficiency(type, PathValues.PROFICIENCY_PER_POINT);
		if (!creative) {
			updated = updated.withPoints(updated.points() - 1);
		}
		boolean justActivated = !data.activated(type) && updated.activated(type);
		if (justActivated) {
			updated = updated.withPoints(updated.points() + PathValues.ACTIVATION_POINT_REWARD);
		}
		PathAttachments.set(player, updated);
		PathFeedback.onProficiencyChanged(player, type, before, updated.proficiency(type));
	}
}
