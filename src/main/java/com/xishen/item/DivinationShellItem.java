package com.xishen.item;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * 卜神道专属道具「铜钱龟甲」：摇卦占卜（45 秒冷却），真实探测周围隐藏矿脉方位、
 * 附近敌对生灵数量或天象，并记下卦象指引；完成起卦即积累卜神道熟练度。
 */
public class DivinationShellItem extends Item {
	private static final String[] TRIGRAM_NAMES = {
			"乾为天", "坤为地", "水雷屯", "山水蒙", "火天大有", "雷风恒", "泽火革", "风泽中孚"
	};

	public DivinationShellItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.fail(stack);
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			String hexagram = TRIGRAM_NAMES[level.random.nextInt(TRIGRAM_NAMES.length)];

			// 真实占卜探测：优先寻近处稀有矿脉 -> 否则卜算周围凶兆敌怪 -> 否则卜算天时
			BlockPos foundOre = findNearbyOre(sl, player.blockPosition(), 18);
			int hostiles = sl.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
					player.getBoundingBox().inflate(28.0), e -> e instanceof Enemy && e.isAlive()).size();

			Component omen;
			if (foundOre != null) {
				String dir = directionText(foundOre.getX() - player.getBlockX(), foundOre.getZ() - player.getBlockZ());
				int dist = (int) Math.round(Math.sqrt(foundOre.distSqr(player.blockPosition())));
				String depthHint = foundOre.getY() < player.getBlockY() - 3 ? "深处" : (foundOre.getY() > player.getBlockY() + 3 ? "高处" : "平层");
				omen = Component.translatable("message.xishen.divination.ore", hexagram, dir, depthHint, dist);
				PathProficiency.armDivinationOmen(sp.getUUID(), foundOre, level.getGameTime() + 1200L);
			} else if (hostiles > 0) {
				omen = Component.translatable("message.xishen.divination.danger", hexagram, hostiles);
			} else {
				String weather = sl.isThundering() ? "雷霆将至" : (sl.isRaining() ? "阴雨绵绵" : "清风无波");
				omen = Component.translatable("message.xishen.divination.calm", hexagram, weather);
			}

			sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.4, player.getZ(),
					14, 0.45, 0.45, 0.45, 0.04);
			level.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.AMETHYST_CLUSTER_STEP, SoundSource.PLAYERS, 1.0F, 1.4F);
			level.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 0.9F);

			player.getCooldowns().addCooldown(this, 900); // 45 秒冷却
			PathProficiency.gain(sp, PathType.BU, PathValues.BU_PER_DIVINE);
			sp.sendSystemMessage(omen.copy().withStyle(ChatFormatting.AQUA));
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	private static BlockPos findNearbyOre(ServerLevel level, BlockPos origin, int radius) {
		BlockPos best = null;
		double bestDist = Double.MAX_VALUE;
		// 步长 2 快速扫描 3D 立方体，兼顾精度与极低耗时
		for (int dx = -radius; dx <= radius; dx += 2) {
			for (int dz = -radius; dz <= radius; dz += 2) {
				for (int dy = -12; dy <= 10; dy += 2) {
					BlockPos p = origin.offset(dx, dy, dz);
					BlockState s = level.getBlockState(p);
					if (isValuableOre(s)) {
						double d = p.distSqr(origin);
						if (d < bestDist) {
							bestDist = d;
							best = p;
						}
					}
				}
			}
		}
		return best;
	}

	private static boolean isValuableOre(BlockState s) {
		return s.is(BlockTags.DIAMOND_ORES) || s.is(BlockTags.EMERALD_ORES) || s.is(BlockTags.GOLD_ORES)
				|| s.is(BlockTags.IRON_ORES) || s.is(BlockTags.LAPIS_ORES) || s.is(BlockTags.REDSTONE_ORES)
				|| s.is(Blocks.ANCIENT_DEBRIS);
	}

	private static String directionText(int dx, int dz) {
		if (Math.abs(dx) < 3 && Math.abs(dz) < 3) {
			return "脚下近旁";
		}
		String ns = dz < -3 ? "北" : (dz > 3 ? "南" : "");
		String ew = dx > 3 ? "东" : (dx < -3 ? "西" : "");
		return ew + ns + "方";
	}
}
