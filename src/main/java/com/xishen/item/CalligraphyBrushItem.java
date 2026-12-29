package com.xishen.item;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathCombatHandler;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 书神道专属工具「狼毫墨笔」：对着书架、雕纹书架或摆有书籍的讲台右键研墨抄录，
 * 积累书神道熟练度（同一坐标 2 分钟内不重复计分，鼓励游历藏书与潜心研读）。
 */
public class CalligraphyBrushItem extends Item {
	private static final String[] QUOTES = {
			"笔落惊风雨，书成泣鬼神。",
			"万卷归心，一字定乾坤。",
			"墨痕未干，字里已藏锋芒。",
			"读破陈编旧简，方知世间万法同源。",
			"纸上春秋三千载，一笔点墨见真章。"
	};

	public CalligraphyBrushItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (!target.isAlive() || player.getCooldowns().isOnCooldown(this)) {
			return InteractionResult.PASS;
		}
		int shuLv = PathAttachments.get(player).level(PathType.SHU);
		if (shuLv < 1) {
			return InteractionResult.PASS; // 凡人不可用墨笔封镇敌怪
		}
		if (!player.level().isClientSide && player instanceof ServerPlayer sp
				&& player.level() instanceof ServerLevel sl) {
			// 书神道 1 阶起【封字 · 定】：落笔定身敌怪并造成文气真伤
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 + shuLv * 15, 6));
			target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80 + shuLv * 15, 0));
			target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
			PathCombatHandler.dealExtraPathDamage(sp, target, 4.0F + shuLv * 3.0F, true);
			sl.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getY() + 1.2, target.getZ(),
					16 + shuLv * 2, 0.4, 0.6, 0.4, 0.15);
			sl.playSound(null, target.getX(), target.getY(), target.getZ(),
					SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.9F, 1.2F);
			EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
			stack.hurtAndBreak(1, player, slot);
			player.getCooldowns().addCooldown(this, Math.max(40, 90 - shuLv * 5));
			sp.displayClientMessage(Component.translatable("message.xishen.book.sealed", target.getDisplayName())
					.withStyle(ChatFormatting.GOLD), true);
		}
		return InteractionResult.sidedSuccess(player.level().isClientSide);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		boolean isBookshelf = state.is(Blocks.BOOKSHELF) || state.is(Blocks.CHISELED_BOOKSHELF);
		boolean isFilledLectern = state.is(Blocks.LECTERN) && state.getValue(LecternBlock.HAS_BOOK);
		if (!isBookshelf && !isFilledLectern) {
			return InteractionResult.PASS;
		}
		Player player = context.getPlayer();
		if (player == null || player.getCooldowns().isOnCooldown(this)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			long now = level.getGameTime();
			if (!PathProficiency.tryStudyAt(sp.getUUID(), pos, now)) {
				sp.displayClientMessage(Component.translatable("message.xishen.book.already_studied")
						.withStyle(ChatFormatting.GRAY), true);
				return InteractionResult.FAIL;
			}
			int gain = isFilledLectern ? PathValues.SHU_PER_LECTERN_STUDY : PathValues.SHU_PER_BOOKSHELF_STUDY;
			PathProficiency.gain(sp, PathType.SHU, gain);
			player.getCooldowns().addCooldown(this, 100); // 5 秒研墨间隔

			EquipmentSlot slot = context.getHand() == InteractionHand.MAIN_HAND
					? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
			context.getItemInHand().hurtAndBreak(1, player, slot);

			sl.sendParticles(ParticleTypes.ENCHANT,
					pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
					12, 0.35, 0.35, 0.35, 0.25);
			level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.9F, 1.05F);
			String quote = QUOTES[level.random.nextInt(QUOTES.length)];
			sp.displayClientMessage(Component.translatable("message.xishen.book.studied", quote, gain)
					.withStyle(ChatFormatting.GOLD), true);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
