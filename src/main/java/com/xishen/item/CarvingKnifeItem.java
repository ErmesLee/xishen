package com.xishen.item;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 偶神道专属工具「刻偶刀」：对着任意原木右键，削刻原木制出一尊「提线木偶」并积累偶神道熟练度。
 */
public class CarvingKnifeItem extends Item {
	public CarvingKnifeItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		if (!state.is(BlockTags.LOGS)) {
			return InteractionResult.PASS;
		}
		Player player = context.getPlayer();
		if (player == null) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			level.removeBlock(pos, false);
			sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
					pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
					18, 0.3, 0.3, 0.3, 0.08);
			level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.9F, 1.15F);

			ItemStack puppet = new ItemStack(XishenItems.WOODEN_PUPPET);
			if (!player.getInventory().add(puppet)) {
				player.drop(puppet, false);
			}
			EquipmentSlot slot = context.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND
					? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
			context.getItemInHand().hurtAndBreak(1, player, slot);

			PathProficiency.gain(sp, PathType.OU, PathValues.OU_PER_CARVE);
			sp.displayClientMessage(Component.translatable("message.xishen.puppet.carved")
					.withStyle(ChatFormatting.LIGHT_PURPLE), true);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
