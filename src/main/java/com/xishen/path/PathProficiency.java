package com.xishen.path;

import com.xishen.item.LockpickItem;
import com.xishen.item.OperaMaskItem;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.CropBlock;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 十四神道职业熟练度总控中心：
 *
 * <pre>
 *   力：挖掘方块
 *   兵：正面击杀生物
 *   黄：收割成熟作物、与村民交易
 *   巧：合成取走成品（ResultSlotMixin）、真实放置方块（BlockItemPlaceMixin）
 *   戏：佩戴戏面潜行起腔献艺 / 戴戏面残血反杀或陷阵击杀赢喝彩
 *   医：金疮绷带受伤自救或救治他人 / 清毒药散驱散负面状态
 *   弈：棋盘方块破解 7×7 围棋吃子残局
 *   偶：刻偶刀削原木制木偶 / 放置、操控、木板修补提线木偶实体
 *   青：丹青画卷长按蓄力采风写生（生物写生 / 山水采风）
 *   卜：铜钱龟甲摇卦占卜 + 卦象应验 + 首次踏足全新群系
 *   书：狼毫墨笔研读抄录书架/讲台 + 真实完成附魔（EnchantmentMenuMixin）+ 签字成书（SignBookMixin）
 *   巫：夜晚/灰界焚烧引魂香 + 巫祝铃超度亡灵 + 真实酿造取药（BrewingStandPotionMixin）
 *   盗：首次开启自然遗迹战利品箱 + 细铁撬钩潜行探囊取物
 *   娼：魅香粉迷心脱战 + 潜行/背后暗杀
 * </pre>
 */
public final class PathProficiency {
	private PathProficiency() {
	}

	private record DivinationOmen(BlockPos target, long expireTick) {
	}

	private static final Map<UUID, Integer> LAST_TRADE_COUNT = new HashMap<>();
	private static final Map<UUID, Set<String>> VISITED_BIOMES = new HashMap<>();
	private static final Map<UUID, Set<String>> SKETCHED_SUBJECTS = new HashMap<>();
	private static final Map<UUID, Map<Long, Long>> STUDIED_BLOCKS = new HashMap<>();
	private static final Map<UUID, Map<UUID, Long>> PICKPOCKETED_ENTITIES = new HashMap<>();
	private static final Map<UUID, DivinationOmen> ACTIVE_OMENS = new HashMap<>();

	/** 服务端：给玩家某条神道增加熟练度，并在合适时机触发神道星邀请或主修升阶 */
	public static void gain(ServerPlayer player, PathType type, int amount) {
		if (amount <= 0) {
			return;
		}
		PathData before = PathAttachments.get(player);
		int oldProf = before.proficiency(type);
		PathData updated = before.addProficiency(type, amount);
		int newProf = updated.proficiency(type);
		if (updated.equals(before)) {
			return;
		}

		if (updated.isChosen(type)) {
			PathAttachments.set(player, updated);
			PathFeedback.onChosenProficiencyChanged(player, type, oldProf, newProf);
			return;
		}

		boolean crossedInvite = !updated.hasChosenPath()
				&& oldProf < PathType.ACTIVATION_PROFICIENCY
				&& newProf >= PathType.ACTIVATION_PROFICIENCY;
		if (crossedInvite) {
			PathRoute rolled = PathRoute.rollFor(type, player.getRandom(), before.lastDeclinedRoute());
			updated = updated.withPendingInvite(type, rolled);
			PathAttachments.set(player, updated);
			PathFeedback.onInviteReceived(player, type, rolled);
			PathNetworking.sendOpenInvite(player, type, rolled);
		} else {
			PathAttachments.set(player, updated);
		}
	}

	/** 记录青神道写生题材，返回是否属于本次会话首次描摹该题材 */
	public static boolean recordSketchSubject(UUID playerUuid, String subjectKey) {
		return SKETCHED_SUBJECTS.computeIfAbsent(playerUuid, k -> new HashSet<>()).add(subjectKey);
	}

	/** 记录书神道在某处书架/讲台的研墨时间（同一坐标 2 分钟内不重复计分） */
	public static boolean tryStudyAt(UUID playerUuid, BlockPos pos, long nowTick) {
		Map<Long, Long> map = STUDIED_BLOCKS.computeIfAbsent(playerUuid, k -> new HashMap<>());
		long key = pos.asLong();
		Long last = map.get(key);
		if (last != null && nowTick - last < 2400L) {
			return false;
		}
		map.put(key, nowTick);
		return true;
	}

	/** 记录盗神道对某只生物的探囊冷却（同一只生物 60 秒内仅可探囊一次） */
	public static boolean tryPickpocketEntity(UUID playerUuid, UUID targetUuid, long nowTick) {
		Map<UUID, Long> map = PICKPOCKETED_ENTITIES.computeIfAbsent(playerUuid, k -> new HashMap<>());
		Long last = map.get(targetUuid);
		if (last != null && nowTick - last < 1200L) {
			return false;
		}
		map.put(targetUuid, nowTick);
		return true;
	}

	/** 挂起一条卜神道矿脉卦象应验监测 */
	public static void armDivinationOmen(UUID playerUuid, BlockPos orePos, long expireTick) {
		ACTIVE_OMENS.put(playerUuid, new DivinationOmen(orePos, expireTick));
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

		// ② 首次开启自然遗迹战利品箱（未解包过 LootTable 的野箱子）→ 盗（自家箱子不触发）
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (world.isClientSide || hand != InteractionHand.MAIN_HAND
					|| !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			if (player.isSecondaryUseActive() && !player.getMainHandItem().isEmpty()) {
				return InteractionResult.PASS;
			}
			BlockPos pos = hitResult.getBlockPos();
			if (world.getBlockEntity(pos) instanceof RandomizableContainer container
					&& container.getLootTable() != null) {
				gain(serverPlayer, PathType.DAO, PathValues.DAO_PER_LOOT_CHEST);
				serverPlayer.displayClientMessage(Component.translatable("message.xishen.thief.loot_chest",
						PathValues.DAO_PER_LOOT_CHEST).withStyle(ChatFormatting.GOLD), true);
			}
			return InteractionResult.PASS;
		});

		// ③ 击杀分发：戴戏面高光喝彩 → 戏；潜行/背后暗杀 → 娼；常规正面击杀 → 兵
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			if (!(damageSource.getEntity() instanceof ServerPlayer player) || !(entity instanceof LivingEntity target)) {
				return;
			}
			// 佩戴戏面时的戏剧性高光喝彩（残血反杀或身陷 3+ 敌怪重围击杀）
			if (OperaMaskItem.isWearing(player)) {
				boolean clutch = player.getHealth() <= player.getMaxHealth() * 0.4F;
				int nearbyHostiles = player.level().getEntitiesOfClass(LivingEntity.class,
						player.getBoundingBox().inflate(10.0), e -> e != target && e.isAlive() && e instanceof Enemy).size();
				if (clutch) {
					gain(player, PathType.XI, PathValues.XI_PER_CLUTCH_KILL);
					player.displayClientMessage(Component.translatable("message.xishen.opera.clutch",
							PathValues.XI_PER_CLUTCH_KILL).withStyle(ChatFormatting.GOLD), true);
					player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
				} else if (nearbyHostiles >= 2) {
					gain(player, PathType.XI, PathValues.XI_PER_DRAMATIC_KILL);
					player.displayClientMessage(Component.translatable("message.xishen.opera.dramatic",
							PathValues.XI_PER_DRAMATIC_KILL).withStyle(ChatFormatting.LIGHT_PURPLE), true);
				}
			}

			boolean backstab = LockpickItem.isBehindTarget(player, target)
					|| (target instanceof Mob mob && mob.getTarget() != player && player.isCrouching());
			if (player.isCrouching() && backstab) {
				gain(player, PathType.CHANG, PathValues.CHANG_PER_BACKSTAB_KILL);
				player.displayClientMessage(Component.translatable("message.xishen.allure.backstab",
						PathValues.CHANG_PER_BACKSTAB_KILL).withStyle(ChatFormatting.DARK_PURPLE), true);
			} else if (player.isCrouching()) {
				gain(player, PathType.CHANG, PathValues.CHANG_PER_SNEAK_KILL);
			} else {
				gain(player, PathType.BING, PathValues.BING_PER_KILL);
			}
		});

		// ④ 每秒检查：村民交易增量 → 黄；首次踏足全新群系 → 卜；卦象指引矿脉应验 → 卜
		ServerTickEvents.END_WORLD_TICK.register(world -> {
			long now = world.getGameTime();
			if (now % 20L != 0L) {
				return;
			}
			for (ServerPlayer player : world.players()) {
				UUID uuid = player.getUUID();

				// 村民交易增量 → 黄
				int trades = player.getStats().getValue(Stats.CUSTOM.get(Stats.TRADED_WITH_VILLAGER));
				Integer lastTrades = LAST_TRADE_COUNT.get(uuid);
				if (lastTrades == null) {
					LAST_TRADE_COUNT.put(uuid, trades);
				} else if (trades > lastTrades) {
					LAST_TRADE_COUNT.put(uuid, trades);
					gain(player, PathType.HUANG, PathValues.HUANG_PER_TRADE * (trades - lastTrades));
				}

				// 首次踏足新群系（记录已访集合，彻底杜绝边界左右横跳刷分）→ 卜
				ResourceKey<Biome> biomeKey = player.level().getBiome(player.blockPosition()).unwrapKey().orElse(null);
				if (biomeKey != null) {
					String biomeId = biomeKey.location().toString();
					Set<String> visited = VISITED_BIOMES.get(uuid);
					if (visited == null) {
						visited = new HashSet<>();
						visited.add(biomeId); // 初始所在群系不白给
						VISITED_BIOMES.put(uuid, visited);
					} else if (visited.add(biomeId)) {
						gain(player, PathType.BU, PathValues.BU_PER_NEW_BIOME);
					}
				}

				// 卦象应验检测：60 秒内抵近所卜矿脉 4 格以内 → 卜额外奖励
				DivinationOmen omen = ACTIVE_OMENS.get(uuid);
				if (omen != null) {
					if (now > omen.expireTick()) {
						ACTIVE_OMENS.remove(uuid);
					} else if (player.blockPosition().distSqr(omen.target()) <= 16.0) {
						ACTIVE_OMENS.remove(uuid);
						gain(player, PathType.BU, PathValues.BU_PER_OMEN_FULFILLED);
						player.displayClientMessage(Component.translatable("message.xishen.divination.fulfilled",
								PathValues.BU_PER_OMEN_FULFILLED).withStyle(ChatFormatting.AQUA), true);
						player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.5F);
					}
				}
			}
		});

		// ⑤ 登录 / 重生重算被动并同步技能冷却，断线清理缓存
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			PathEffects.applyPassive(handler.getPlayer());
			PathSkillSystem.syncCooldowns(handler.getPlayer());
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			PathEffects.applyPassive(newPlayer);
			PathSkillSystem.syncCooldowns(newPlayer);
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> forget(handler.getPlayer().getUUID()));
	}

	public static void forget(UUID uuid) {
		LAST_TRADE_COUNT.remove(uuid);
		VISITED_BIOMES.remove(uuid);
		SKETCHED_SUBJECTS.remove(uuid);
		STUDIED_BLOCKS.remove(uuid);
		PICKPOCKETED_ENTITIES.remove(uuid);
		ACTIVE_OMENS.remove(uuid);
		PathNetworking.forget(uuid);
		PathCombatHandler.forget(uuid);
		PathDomainManager.forget(uuid);
		PathSkillSystem.forget(uuid);
	}
}
