package com.xishen.item;

import com.xishen.path.PathAttachments;
import com.xishen.world.GrayConvergenceManager;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 赤星引香（原著第 595 / 623 章「赤星气息引动灰界交汇」生存向触发道具）：
 * <ul>
 *   <li>在主世界潜行右键点燃：于前方 12~16 格处主动引动一处灰界交汇点，供生存模式主动进入灰界探索或挑战灾厄</li>
 *   <li>在灰界潜行右键点燃：于前方引出一道临时「回程灰色旋涡雏形」，确保备香的探索者随时能打通返程退路</li>
 * </ul>
 */
public class CrimsonBeaconIncenseItem extends Item {
	public CrimsonBeaconIncenseItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.pass(stack);
		}
		if (!player.isShiftKeyDown()) {
			if (!level.isClientSide && player instanceof ServerPlayer sp) {
				sp.displayClientMessage(Component.translatable("message.xishen.crimson_incense.sneak_hint")
						.withStyle(ChatFormatting.RED), true);
			}
			return InteractionResultHolder.pass(stack);
		}

		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			Vec3 look = sp.getLookAngle();
			double flatLen = Math.hypot(look.x, look.z);
			double dx = flatLen > 0.05 ? look.x / flatLen : 1.0;
			double dz = flatLen > 0.05 ? look.z / flatLen : 0.0;
			BlockPos ahead = BlockPos.containing(sp.getX() + dx * 14.0, sp.getY(), sp.getZ() + dz * 14.0);

			if (sl.dimension().equals(Level.OVERWORLD)) {
				int playerLv = PathAttachments.get(sp).chosenLevel();
				int threat = playerLv >= 6 ? 2 : 1;
				GrayConvergenceManager.spawnBreachAt(sl, ahead, "random", threat, false);
				sl.sendParticles(ParticleTypes.CRIMSON_SPORE, sp.getX(), sp.getY() + 1.2, sp.getZ(), 24, 0.5, 0.6, 0.5, 0.05);
				sl.playSound(null, sp.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.9F, 0.7F);
				stack.consume(1, player);
				player.getCooldowns().addCooldown(this, 600); // 30 秒冷却
			} else if (sl.dimension().equals(GrayRealmTicker.GRAY_REALM)) {
				GrayConvergenceManager.spawnReturnVortexNear(sl, ahead);
				sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 20, 0.5, 0.6, 0.5, 0.06);
				sl.playSound(null, sp.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.9F, 1.1F);
				stack.consume(1, player);
				player.getCooldowns().addCooldown(this, 600);
			} else {
				sp.displayClientMessage(Component.translatable("message.xishen.crimson_incense.wrong_dim")
						.withStyle(ChatFormatting.GRAY), true);
				return InteractionResultHolder.fail(stack);
			}
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("tooltip.xishen.crimson_beacon_incense").withStyle(ChatFormatting.GRAY));
	}
}
