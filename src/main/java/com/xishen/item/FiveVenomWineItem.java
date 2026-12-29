package com.xishen.item;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * 原著鬼嘲深渊特产「五毒酒」（第 1309 章五大毒首接风宴所酿剧毒亢奋烈酒）：
 * 饮用后以毒攻毒，短时间大幅爆发力量、迅捷、再生与抗性，但伴随强烈眩晕醉意。
 */
public class FiveVenomWineItem extends Item {
	public FiveVenomWineItem(Properties properties) {
		super(properties);
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 28;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.DRINK;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		return ItemUtils.startUsingInstantly(level, player, hand);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (entity instanceof ServerPlayer sp) {
			CriteriaTriggers.CONSUME_ITEM.trigger(sp, stack);
			sp.awardStat(Stats.ITEM_USED.get(this));
		}
		if (!level.isClientSide && level instanceof ServerLevel sl) {
			entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
			entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 1));
			entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1));
			entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 0));
			entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 220, 0));
			sl.sendParticles(ParticleTypes.CRIMSON_SPORE, entity.getX(), entity.getY() + 1.1, entity.getZ(),
					22, 0.5, 0.6, 0.5, 0.08);
			sl.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
					SoundEvents.WITCH_DRINK, SoundSource.PLAYERS, 0.9F, 0.85F);
			if (entity instanceof ServerPlayer sp) {
				sp.displayClientMessage(Component.translatable("message.xishen.five_venom_wine.drunk")
						.withStyle(ChatFormatting.DARK_RED), true);
			}
		}
		if (entity instanceof Player player) {
			stack.consume(1, player);
		} else {
			stack.shrink(1);
		}
		return stack;
	}
}
