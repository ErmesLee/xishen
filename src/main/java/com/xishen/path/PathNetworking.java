package com.xishen.path;

import com.xishen.XishenMod;
import com.xishen.block.XishenBlocks;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 神道网络包：
 * <ul>
 *   <li>S2C {@link OpenPathInvite}：弹出「神道星邀请」选择界面</li>
 *   <li>C2S {@link InviteDecision}：接受（绑定唯一主修）或拒绝（熟练度 -50）</li>
 *   <li>C2S {@link CreativeAddProficiency}：创造模式调试「+」</li>
 *   <li>S2C {@link OpenGoBoard}：右键棋盘后打开围棋吃子残局界面</li>
 *   <li>C2S {@link SolveGoPuzzle}：提交围棋破局坐标，由服务端按真实规则校验并加弈道熟练度</li>
 * </ul>
 */
public final class PathNetworking {
	private static final Map<UUID, Long> LAST_GO_SOLVE_TICK = new HashMap<>();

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

	/** C2S：响应神道星邀请 */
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

	/** C2S：创造模式调试用「+」按钮 */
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

	/** S2C：打开棋盘残局界面 */
	public record OpenGoBoard(BlockPos boardPos, int puzzleId) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<OpenGoBoard> TYPE =
				new CustomPacketPayload.Type<>(XishenMod.id("open_go_board"));

		public static final StreamCodec<RegistryFriendlyByteBuf, OpenGoBoard> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, OpenGoBoard::boardPos,
				ByteBufCodecs.VAR_INT, OpenGoBoard::puzzleId,
				OpenGoBoard::new);

		@Override
		public CustomPacketPayload.Type<OpenGoBoard> type() {
			return TYPE;
		}
	}

	/** C2S：提交围棋破局坐标 */
	public record SolveGoPuzzle(BlockPos boardPos, int puzzleId, int row, int col) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<SolveGoPuzzle> TYPE =
				new CustomPacketPayload.Type<>(XishenMod.id("solve_go_puzzle"));

		public static final StreamCodec<RegistryFriendlyByteBuf, SolveGoPuzzle> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, SolveGoPuzzle::boardPos,
				ByteBufCodecs.VAR_INT, SolveGoPuzzle::puzzleId,
				ByteBufCodecs.VAR_INT, SolveGoPuzzle::row,
				ByteBufCodecs.VAR_INT, SolveGoPuzzle::col,
				SolveGoPuzzle::new);

		@Override
		public CustomPacketPayload.Type<SolveGoPuzzle> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(OpenPathInvite.TYPE, OpenPathInvite.CODEC);
		PayloadTypeRegistry.playS2C().register(OpenGoBoard.TYPE, OpenGoBoard.CODEC);
		PayloadTypeRegistry.playC2S().register(InviteDecision.TYPE, InviteDecision.CODEC);
		PayloadTypeRegistry.playC2S().register(CreativeAddProficiency.TYPE, CreativeAddProficiency.CODEC);
		PayloadTypeRegistry.playC2S().register(SolveGoPuzzle.TYPE, SolveGoPuzzle.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(InviteDecision.TYPE, (payload, context) ->
				context.server().execute(() -> handleDecision(context.player(), payload.pathId(), payload.accept())));

		ServerPlayNetworking.registerGlobalReceiver(CreativeAddProficiency.TYPE, (payload, context) ->
				context.server().execute(() -> handleCreativeAdd(context.player(), payload.pathId())));

		ServerPlayNetworking.registerGlobalReceiver(SolveGoPuzzle.TYPE, (payload, context) ->
				context.server().execute(() -> handleSolveGoPuzzle(context.player(), payload)));
	}

	public static void sendOpenInvite(ServerPlayer player, PathType type) {
		if (type != null) {
			ServerPlayNetworking.send(player, new OpenPathInvite(type.id()));
		}
	}

	public static void sendOpenGoBoard(ServerPlayer player, BlockPos boardPos) {
		int puzzleId = player.getRandom().nextInt(GoPuzzles.ALL.size());
		ServerPlayNetworking.send(player, new OpenGoBoard(boardPos, puzzleId));
	}

	public static void forget(UUID uuid) {
		LAST_GO_SOLVE_TICK.remove(uuid);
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

	private static void handleSolveGoPuzzle(ServerPlayer player, SolveGoPuzzle payload) {
		// 校验距离与棋盘方块真实存在
		if (player.blockPosition().distSqr(payload.boardPos()) > 64.0) {
			return;
		}
		if (!player.level().getBlockState(payload.boardPos()).is(XishenBlocks.GO_BOARD)) {
			return;
		}
		// 服务端按真实围棋规则校验是否一手提子
		if (!GoPuzzles.isWinningMove(payload.puzzleId(), payload.row(), payload.col())) {
			return;
		}
		long now = player.level().getGameTime();
		Long last = LAST_GO_SOLVE_TICK.get(player.getUUID());
		if (last != null && now - last < 120L) { // 6 秒防刷冷却
			return;
		}
		LAST_GO_SOLVE_TICK.put(player.getUUID(), now);
		PathProficiency.gain(player, PathType.YIX, PathValues.YIX_PER_GO_PUZZLE);
	}
}
