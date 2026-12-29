package com.xishen.item;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathDomainManager;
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
import net.minecraft.tags.EntityTypeTags;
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
 * 娼神道专属道具「魅香粉」：
 * <ul>
 *   <li><b>未觉醒娼神道（凡人阶段）</b>：普通呛人香雾/烟粉——仅对近身 4.5 格内非亡灵生物造成 2.5 秒微弱迟滞，无法强行抹除全图怪物仇恨</li>
 *   <li><b>已觉醒娼神道（超凡阶段）</b>：解锁真正「魅心迷雾」——7 格内清除敌对生物锁定仇恨并施加 5 秒缓慢与虚弱</li>
 * </ul>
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
			int changLv = PathAttachments.get(sp).level(PathType.CHANG);
			boolean awakenedChang = changLv >= 1;
			double range = awakenedChang ? (7.0 + changLv * 0.8) : 4.5;

			List<Mob> targets = sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(range),
					m -> m.isAlive() && m instanceof Enemy
							&& (awakenedChang || !m.getType().is(EntityTypeTags.UNDEAD)));
			if (targets.isEmpty()) {
				sp.displayClientMessage(Component.translatable(
						awakenedChang ? "message.xishen.allure.no_target" : "message.xishen.allure.no_mortal_target")
						.withStyle(ChatFormatting.GRAY), true);
				return InteractionResultHolder.fail(stack);
			}

			for (Mob mob : targets) {
				if (awakenedChang) {
					if (mob.getTarget() == player) {
						mob.setTarget(null);
					}
					mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100 + changLv * 15, Math.min(3, 1 + changLv / 3)));
					mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100 + changLv * 15, Math.min(2, changLv / 3)));
					sl.sendParticles(ParticleTypes.CHERRY_LEAVES, mob.getX(), mob.getY() + 1.2, mob.getZ(),
							10, 0.4, 0.4, 0.4, 0.04);
				} else {
					// 凡人烟粉：仅短暂呛迷活体敌手，不具备强清仇恨的魅惑超凡力
					mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 0));
					sl.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY() + 1.2, mob.getZ(),
							6, 0.35, 0.35, 0.35, 0.02);
				}
			}

			// 3 阶起【摄魂魅香】：令范围内非 Boss 敌怪自相残杀
			if (changLv >= 3) {
				PathDomainManager.provokeInfighting(new java.util.ArrayList<>(targets));
			}

			sl.sendParticles(awakenedChang ? ParticleTypes.HEART : ParticleTypes.CLOUD,
					player.getX(), player.getY() + 1.3, player.getZ(),
					10, 0.9, 0.4, 0.9, 0.02);
			sl.playSound(null, player.getX(), player.getY(), player.getZ(),
					awakenedChang ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.SAND_BREAK,
					SoundSource.PLAYERS, 0.85F, 1.35F);

			stack.consume(1, player);
			player.getCooldowns().addCooldown(this, Math.max(80, 200 - changLv * 14));
			PathProficiency.gain(sp, PathType.CHANG, PathValues.CHANG_PER_ALLURE);
			sp.displayClientMessage(Component.translatable(
					awakenedChang ? "message.xishen.allure.cast" : "message.xishen.allure.cast_mortal",
					targets.size(), PathValues.CHANG_PER_ALLURE)
					.withStyle(awakenedChang ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY), true);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}
}
