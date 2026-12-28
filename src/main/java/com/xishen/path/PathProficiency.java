package com.xishen.path;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 职业熟练度的获取（行为 → 神道）。数值集中在 {@link PathValues}。
 *
 * <pre>
 *   挖方块            → 力 +1
 *   收割成熟作物      → 黄 +1
 *   与村民交易        → 黄 +2      （按交易统计增量）
 *   普通击杀生物      → 兵 +3
 *   潜行击杀生物      → 娼 +5
 *   合成物品          → 巧 +2      （ResultSlotMixin）
 *   真实放置方块      → 巧 +1      （BlockItemPlaceMixin）
 *   放置红石元件      → 弈 +1      （BlockItemPlaceMixin）
 *   成功投掷末影之眼  → 卜 +3      （EnderEyeUseMixin）
 *   进入新群系        → 卜 +2
 *   真实放置画作      → 青 +3      （HangingEntityPlaceMixin）
 *   使用附魔台        → 书 +2
 *   使用酿造台        → 巫 +2
 *   打开箱子 / 木桶   → 盗 +1
 *   真正驯服动物      → 偶 +2      （TamableAnimalTameMixin）
 *   吃完食物          → 医 +2      （LivingEntityEatMixin）
 *   音符盒 / 唱片机   → 戏 +2
 * </pre>
 */
public final class PathProficiency {
	private PathProficiency() {
	}

	private static final Map<UUID, Integer> LAST_TRADE_COUNT = new HashMap<>();
	private static final Map<UUID, String> LAST_BIOME = new HashMap<>();

	/** 服务端：给玩家某条神道加熟练度（超过上限会截断，激活时发放奖励并触发反馈） */
	public static void gain(ServerPlayer player, PathType type, int amount) {
		if (amount <= 0) {
			return;
		}
		PathData data = PathAttachments.get(player);
		PathData updated = data.addProficiency(type, amount);
		if (!updated.equals(data)) {
			boolean justActivated = !data.activated(type) && updated.activated(type);
			if (justActivated) {
				updated = updated.withPoints(updated.points() + PathValues.ACTIVATION_POINT_REWARD);
			}
			PathAttachments.set(player, updated);
			PathFeedback.onProficiencyChanged(player, type, data.proficiency(type), updated.proficiency(type));
		}
	}

	public static void register() {
		// ① 挖方块 → 力；收割成熟作物 → 黄
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (!(player instanceof ServerPlayer serverPlayer)) {
				return;
			}
			gain(serverPlayer, PathType.LI, PathValues.LI_PER_BLOCK);
			if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
				gain(serverPlayer, PathType.HUANG, PathValues.HUANG_PER_CROP);
			}
		});

		// ② 使用交互方块：附魔台 → 书；酿造台 → 巫；箱子/木桶 → 盗；音符盒/唱片机 → 戏
		// 仅主手触发，且排除潜行贴块场景，避免双倍触发或放方块误判
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (world.isClientSide || hand != InteractionHand.MAIN_HAND
					|| !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			if (player.isSecondaryUseActive() && !player.getMainHandItem().isEmpty()) {
				return InteractionResult.PASS;
			}
			BlockPos pos = hitResult.getBlockPos();
			var state = world.getBlockState(pos);

			if (state.getBlock() instanceof EnchantingTableBlock) {
				gain(serverPlayer, PathType.SHU, PathValues.SHU_PER_ENCHANT);
			}
			if (state.getBlock() instanceof BrewingStandBlock) {
				gain(serverPlayer, PathType.WU, PathValues.WU_PER_BREW);
			}
			if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST) || state.is(Blocks.BARREL)
					|| state.is(Blocks.SHULKER_BOX)) {
				gain(serverPlayer, PathType.DAO, PathValues.DAO_PER_CHEST);
			}
			if (state.is(Blocks.NOTE_BLOCK) || state.is(Blocks.JUKEBOX)) {
				gain(serverPlayer, PathType.XI, PathValues.XI_PER_MUSIC);
			}
			return InteractionResult.PASS;
		});

		// ③ 击杀：潜行击杀 → 娼，普通击杀 → 兵
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			if (!(damageSource.getEntity() instanceof ServerPlayer player) || !(entity instanceof LivingEntity)) {
				return;
			}
			if (player.isCrouching()) {
				gain(player, PathType.CHANG, PathValues.CHANG_PER_SNEAK_KILL);
			} else {
				gain(player, PathType.BING, PathValues.BING_PER_KILL);
			}
		});

		// ④ 每秒检查：与村民交易增量 → 黄；切换群系 → 卜
		ServerTickEvents.END_WORLD_TICK.register(world -> {
			if (world.getGameTime() % 20L != 0L) {
				return;
			}
			for (ServerPlayer player : world.players()) {
				int trades = player.getStats().getValue(Stats.CUSTOM.get(Stats.TRADED_WITH_VILLAGER));
				Integer lastTrades = LAST_TRADE_COUNT.get(player.getUUID());
				if (lastTrades == null) {
					LAST_TRADE_COUNT.put(player.getUUID(), trades);
				} else if (trades > lastTrades) {
					LAST_TRADE_COUNT.put(player.getUUID(), trades);
					gain(player, PathType.HUANG, PathValues.HUANG_PER_TRADE * (trades - lastTrades));
				}

				ResourceKey<Biome> biomeKey = player.level().getBiome(player.blockPosition()).unwrapKey().orElse(null);
				String biome = biomeKey == null ? "" : biomeKey.location().toString();
				String lastBiome = LAST_BIOME.get(player.getUUID());
				if (lastBiome == null) {
					LAST_BIOME.put(player.getUUID(), biome);
				} else if (!biome.isEmpty() && !biome.equals(lastBiome)) {
					LAST_BIOME.put(player.getUUID(), biome);
					gain(player, PathType.BU, PathValues.BU_PER_BIOME);
				}
			}
		});

		// ⑤ 登录 / 重生重算被动，断线清理缓存
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				PathEffects.applyPassive(handler.getPlayer()));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
				PathEffects.applyPassive(newPlayer));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> forget(handler.getPlayer().getUUID()));
	}

	public static void forget(UUID uuid) {
		LAST_TRADE_COUNT.remove(uuid);
		LAST_BIOME.remove(uuid);
	}
}
