package com.xishen.item;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 娼神道专属道具「魅香粉」：右键撒出迷心香雾（10 秒冷却），
 * 暂时清除 7 格内敌对生物的锁定仇恨并施加短暂迷惘（缓慢 + 虚弱），便于绕后暗杀或脱战，并积累娼神道熟练度。
 */
public class AllureIncenseItem extends Item {
	public AllureIncenseItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.fail(stack);
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			List<Mob> enemies = sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(7.0),
					m -> m.isAlive() && m instanceof Enemy);
			if (enemies.isEmpty()) {
				sp.displayClientMessage(Component.translatable("message.xishen.allure.no_target")
						.withStyle(ChatFormatting.GRAY), true);
				return InteractionResultHolder.fail(stack);
			}

			for (Mob mob : enemies) {
				if (mob.getTarget() == player) {
					mob.setTarget(null);
				}
				mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
				mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
				sl.sendParticles(ParticleTypes.CHERRY_LEAVES, mob.getX(), mob.getY() + 1.2, mob.getZ(),
						10, 0.4, 0.4, 0.4, 0.04);
			}
			sl.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.3, player.getZ(),
					12, 1.2, 0.5, 1.2, 0.02);
			sl.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.5F);

			stack.consume(1, player);
			player.getCooldowns().addCooldown(this, 200); // 10 秒冷却
			PathProficiency.gain(sp, PathType.CHANG, PathValues.CHANG_PER_ALLURE);
			sp.displayClientMessage(Component.translatable("message.xishen.allure.cast",
					enemies.size(), PathValues.CHANG_PER_ALLURE).withStyle(ChatFormatting.LIGHT_PURPLE), true);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}
}
