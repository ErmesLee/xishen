package com.xishen.item;

import com.xishen.world.GrayConvergenceManager;
import com.xishen.world.GrayConvergenceSavedData;
import com.xishen.world.GrayRealmTicker;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 灾厄探测仪（原著第 3 / 7 章）：
 * <ul>
 *   <li>定位当前维度内最近的灰界交汇点（或灰界侧回程灰色旋涡），播报方位、距离、领地与剩余愈合时间</li>
 *   <li>扫描周围 96 格内最高量级的灰界灾厄波动（1~8 阶）；若仅为单纯交汇无灾厄爬出则指针静默；监测到八阶巅峰时指针剧烈震颤预警</li>
 * </ul>
 */
public class CalamityDetectorItem extends Item {
	public CalamityDetectorItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.pass(stack);
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			player.getCooldowns().addCooldown(this, 40); // 2 秒冷却

			boolean inGray = sl.dimension().equals(GrayRealmTicker.GRAY_REALM);
			GrayConvergenceSavedData.Breach nearestBreach = GrayConvergenceManager.findNearestBreach(
					sp.server, sl.dimension(), sp.position(), -1.0D);
			GrayConvergenceSavedData.ReturnVortex nearestReturn = inGray
					? GrayConvergenceManager.findNearestReturnVortex(sp.server, sp.position(), -1.0D)
					: null;

			// 1. 播报交汇点或回程旋涡方位
			if (nearestBreach != null) {
				BlockPos anchor = inGray ? nearestBreach.grayRealmPos : nearestBreach.overworldPos;
				double dist = Math.sqrt(sp.blockPosition().distSqr(anchor));
				String dir = GrayConvergenceManager.compassDirZh(sp.position(), Vec3.atCenterOf(anchor));
				int secs = Math.max(0, nearestBreach.remainingTicks / 20);
				sp.sendSystemMessage(Component.translatable("message.xishen.detector.breach_found",
						GrayConvergenceManager.regionDisplayZh(nearestBreach.regionId),
						GrayConvergenceManager.threatLabelZh(nearestBreach.threatLevel, nearestBreach.pureRift),
						dir, (int) Math.round(dist), nearestBreach.stability, secs)
						.withStyle(nearestBreach.threatLevel >= 3 ? ChatFormatting.RED : ChatFormatting.AQUA));
			} else if (nearestReturn != null) {
				double dist = Math.sqrt(sp.blockPosition().distSqr(nearestReturn.grayPos));
				String dir = GrayConvergenceManager.compassDirZh(sp.position(), Vec3.atCenterOf(nearestReturn.grayPos));
				int secs = Math.max(0, nearestReturn.remainingTicks / 20);
				sp.sendSystemMessage(Component.translatable("message.xishen.detector.return_found",
						dir, (int) Math.round(dist), secs).withStyle(ChatFormatting.AQUA));
			} else {
				sp.sendSystemMessage(Component.translatable("message.xishen.detector.no_breach")
						.withStyle(ChatFormatting.GRAY));
			}

			// 2. 扫描周围 96 格内灰界灾厄危险等级
			AABB scanBox = sp.getBoundingBox().inflate(96.0D, 48.0D, 96.0D);
			List<LivingEntity> entities = sl.getEntitiesOfClass(LivingEntity.class, scanBox,
					e -> e.isAlive() && GrayConvergenceManager.calamityTierOf(e) > 0);
			int maxTier = 0;
			LivingEntity highestMob = null;
			for (LivingEntity mob : entities) {
				int tier = GrayConvergenceManager.calamityTierOf(mob);
				if (tier > maxTier || (tier == maxTier && highestMob != null && mob.distanceToSqr(sp) < highestMob.distanceToSqr(sp))) {
					maxTier = tier;
					highestMob = mob;
				}
			}

			if (maxTier == 0 || highestMob == null) {
				if (nearestBreach != null && nearestBreach.pureRift) {
					sp.sendSystemMessage(Component.translatable("message.xishen.detector.pure_rift_silent")
							.withStyle(ChatFormatting.GRAY));
				} else {
					sp.sendSystemMessage(Component.translatable("message.xishen.detector.no_calamity")
							.withStyle(ChatFormatting.GREEN));
				}
				sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.35F);
			} else {
				String dir = GrayConvergenceManager.compassDirZh(sp.position(), highestMob.position());
				int dist = (int) Math.round(Math.sqrt(sp.distanceToSqr(highestMob)));
				if (maxTier >= 8) {
					sp.sendSystemMessage(Component.translatable("message.xishen.detector.calamity_apex",
							dir, dist, entities.size()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
					sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.55F);
					sl.sendParticles(ParticleTypes.CRIMSON_SPORE, sp.getX(), sp.getY() + 1.2, sp.getZ(), 16, 0.4, 0.4, 0.4, 0.05);
				} else {
					sp.sendSystemMessage(Component.translatable("message.xishen.detector.calamity_found",
							maxTier, dir, dist, entities.size())
							.withStyle(maxTier >= 5 ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
					sl.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8F, 0.7F + maxTier * 0.1F);
				}
			}
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("tooltip.xishen.calamity_detector").withStyle(ChatFormatting.GRAY));
	}
}
