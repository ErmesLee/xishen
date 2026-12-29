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
 * 神道网络包：
 * <ul>
 *   <li>S2C {@link OpenPathInvite}：服务端通知客户端弹出「神道星邀请」选择界面</li>
 *   <li>C2S {@link InviteDecision}：玩家在邀请界面点击「接受」或「拒绝（-50）」</li>
 *   <li>C2S {@link CreativeAddProficiency}：创造模式在面板点击「+」调试熟练度</li>
 * </ul>
 */
public final class PathNetworking {
	private PathNetworking() {
	}

	/** S2C：打开指定神道的「神道星邀请」界面 */
	public record OpenPathInvite(String pathId) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<OpenPathInvite> TYPE =
				new CustomPacketPayload.Type<>(XishenMod.id("open_path_invite"));

		public static final StreamCodec<RegistryFriendlyByteBuf, OpenPathInvite> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, OpenPathInvite::pathId,
				OpenPathInvite::new);

		@Override
		public CustomPacketPayload.Type<OpenPathInvite> type() {
			return TYPE;
		}
	}

	/** C2S：响应神道星邀请（accept=true 绑定唯一主修，false 拒绝并扣除 50 熟练度） */
	public record InviteDecision(String pathId, boolean accept) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<InviteDecision> TYPE =
				new CustomPacketPayload.Type<>(XishenMod.id("invite_decision"));

		public static final StreamCodec<RegistryFriendlyByteBuf, InviteDecision> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, InviteDecision::pathId,
				ByteBufCodecs.BOOL, InviteDecision::accept,
				InviteDecision::new);

		@Override
		public CustomPacketPayload.Type<InviteDecision> type() {
			return TYPE;
		}
	}

	/** C2S：创造模式调试用「+」按钮（生存模式由服务端直接拒绝） */
	public record CreativeAddProficiency(String pathId) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<CreativeAddProficiency> TYPE =
				new CustomPacketPayload.Type<>(XishenMod.id("creative_add_prof"));

		public static final StreamCodec<RegistryFriendlyByteBuf, CreativeAddProficiency> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, CreativeAddProficiency::pathId,
				CreativeAddProficiency::new);

		@Override
		public CustomPacketPayload.Type<CreativeAddProficiency> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(OpenPathInvite.TYPE, OpenPathInvite.CODEC);
		PayloadTypeRegistry.playC2S().register(InviteDecision.TYPE, InviteDecision.CODEC);
		PayloadTypeRegistry.playC2S().register(CreativeAddProficiency.TYPE, CreativeAddProficiency.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(InviteDecision.TYPE, (payload, context) ->
				context.server().execute(() -> handleDecision(context.player(), payload.pathId(), payload.accept())));

		ServerPlayNetworking.registerGlobalReceiver(CreativeAddProficiency.TYPE, (payload, context) ->
				context.server().execute(() -> handleCreativeAdd(context.player(), payload.pathId())));
	}

	/** 服务端通知客户端打开神道星邀请界面 */
	public static void sendOpenInvite(ServerPlayer player, PathType type) {
		if (type != null) {
			ServerPlayNetworking.send(player, new OpenPathInvite(type.id()));
		}
	}

	private static void handleDecision(ServerPlayer player, String pathId, boolean accept) {
		PathType type = PathType.byId(pathId);
		if (type == null) {
			return;
		}
		PathData data = PathAttachments.get(player);
		if (!data.canRespondInvite(type)) {
			return;
		}
		if (accept) {
			PathData updated = data.withChosenPath(type);
			PathAttachments.set(player, updated);
			PathFeedback.onAwakened(player, type, updated.level(type));
		} else {
			PathData updated = data.declineInvite(type);
			PathAttachments.set(player, updated);
			PathFeedback.onInviteDeclined(player, type, updated.proficiency(type));
		}
	}

	private static void handleCreativeAdd(ServerPlayer player, String pathId) {
		if (!player.isCreative()) {
			return;
		}
		PathType type = PathType.byId(pathId);
		if (type == null) {
			return;
		}
		PathProficiency.gain(player, type, PathValues.CREATIVE_PROFICIENCY_STEP);
	}
}
