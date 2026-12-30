package com.xishen.item;

import com.xishen.entity.ApocalypseSpec;
import com.xishen.path.PathCombatHandler;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 六大灭世灾厄专属战利品遗物（击败对应灭世 Boss 必掉，右键施放一次灭世残韵威能，15~18 秒冷却）：
 * <ul>
 *   <li>嘲灾残伞：红纸风暴斩 + 猩红疾步</li>
 *   <li>忌灾溟灯：深海极寒咒潮（冰冻 + 迟缓 + 虚弱）</li>
 *   <li>息灾骨羽：苍白叹息狂风穿透击飞</li>
 *   <li>浊灾拈花：血肉圣莲大额回春护盾 + 周边剧毒</li>
 *   <li>妄灾瞳皮：剥离敌方增益显形 + 隐匿极速</li>
 *   <li>思灾梦核：孤岛思绪惊雷轰击 + 缓降抗性</li>
 * </ul>
 */
public class ApocalypseRelicItem extends Item {
	private final ApocalypseSpec spec;

	public ApocalypseRelicItem(ApocalypseSpec spec, Properties properties) {
		super(properties.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
		this.spec = spec;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.pass(stack);
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			AABB box = sp.getBoundingBox().inflate(10.0D, 5.0D, 10.0D);
			List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, box,
					e -> e != sp && e.isAlive() && e instanceof Enemy);

			switch (this.spec) {
				case CHAO -> {
					Vec3 dash = sp.getLookAngle().normalize().scale(1.1D);
					sp.push(dash.x, 0.28D, dash.z);
					sp.hurtMarked = true;
					sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 2));
					sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 2));
					for (LivingEntity foe : foes) {
						PathCombatHandler.dealExtraPathDamage(sp, foe, 16.0F, true);
					}
					sl.sendParticles(ParticleTypes.CRIMSON_SPORE, sp.getX(), sp.getY() + 1.1, sp.getZ(), 42, 2.5, 1.2, 2.5, 0.12);
					sl.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.7F);
					player.getCooldowns().addCooldown(this, 300);
				}
				case JI -> {
					for (LivingEntity foe : foes) {
						foe.setTicksFrozen(Math.min(foe.getTicksRequiredToFreeze() + 120, foe.getTicksFrozen() + 120));
						foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
						foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 2));
						PathCombatHandler.dealExtraPathDamage(sp, foe, 14.0F, true);
					}
					sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(), 44, 3.0, 1.0, 3.0, 0.08);
					sl.sendParticles(ParticleTypes.SNOWFLAKE, sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 3.2, 1.2, 3.2, 0.08);
					sl.playSound(null, sp.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.85F, 1.0F);
					player.getCooldowns().addCooldown(this, 300);
				}
				case XI -> {
					Vec3 origin = sp.getEyePosition();
					Vec3 dir = sp.getLookAngle().normalize();
					for (double d = 1.5; d <= 16.0; d += 1.2) {
						Vec3 pt = origin.add(dir.scale(d));
						sl.sendParticles(ParticleTypes.WHITE_ASH, pt.x, pt.y, pt.z, 6, 0.5, 0.5, 0.5, 0.04);
						AABB hit = new AABB(pt.x - 1.7, pt.y - 1.7, pt.z - 1.7, pt.x + 1.7, pt.y + 1.7, pt.z + 1.7);
						for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, hit, e -> e != sp && e.isAlive() && e instanceof Enemy)) {
							PathCombatHandler.dealExtraPathDamage(sp, foe, 17.0F, true);
							foe.push(dir.x * 1.4D, 0.45D, dir.z * 1.4D);
						}
					}
					sl.playSound(null, sp.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.0F, 1.1F);
					player.getCooldowns().addCooldown(this, 300);
				}
				case ZHUO -> {
					sp.heal(10.0F);
					sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 2));
					sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 2));
					for (LivingEntity foe : foes) {
						foe.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 2));
						foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
						PathCombatHandler.dealExtraPathDamage(sp, foe, 10.0F, true);
					}
					sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, sp.getX(), sp.getY() + 1.2, sp.getZ(), 40, 2.5, 1.2, 2.5, 0.05);
					sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9F, 0.85F);
					player.getCooldowns().addCooldown(this, 360);
				}
				case WANG -> {
					sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
					sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 2));
					for (LivingEntity foe : foes) {
						List<MobEffectInstance> ben = new ArrayList<>();
						for (MobEffectInstance inst : foe.getActiveEffects()) {
							if (inst.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
								ben.add(inst);
							}
						}
						for (MobEffectInstance inst : ben) {
							foe.removeEffect(inst.getEffect());
						}
						foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
						PathCombatHandler.dealExtraPathDamage(sp, foe, 14.0F + ben.size() * 4.0F, true);
					}
					sl.sendParticles(ParticleTypes.WITCH, sp.getX(), sp.getY() + 1.2, sp.getZ(), 36, 2.4, 1.2, 2.4, 0.12);
					sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.2F);
					player.getCooldowns().addCooldown(this, 300);
				}
				case SI -> {
					sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140, 0));
					sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
					int strikes = 0;
					for (LivingEntity foe : foes) {
						LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
						if (bolt != null) {
							bolt.moveTo(foe.getX(), foe.getY(), foe.getZ());
							bolt.setVisualOnly(true);
							sl.addFreshEntity(bolt);
						}
						PathCombatHandler.dealExtraPathDamage(sp, foe, 16.0F, true);
						foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 2));
						strikes++;
						if (strikes >= 5) {
							break;
						}
					}
					sl.playSound(null, sp.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.85F, 1.1F);
					player.getCooldowns().addCooldown(this, 300);
				}
			}
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.literal("【" + this.spec.epithetZh + "】").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
		tooltip.add(Component.translatable("tooltip.xishen." + this.spec.relicId).withStyle(ChatFormatting.GRAY));
	}
}
