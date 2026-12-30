package com.xishen.effect;

import com.xishen.XishenMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * 灰界污染（原 ID {@code xishen:gray_erosion}，保持旧存档与指令 100% 兼容）：
 * <ul>
 *   <li>0 级（领地内轻度污染）：不再莫名每秒掉血，而是周期性引发精神虚弱与轻微眩晕，还原原著“灰界精神污染”</li>
 *   <li>1 级及以上（深入无色荒原/重度污染）：每 3 秒按污染深度造成持续生命侵蚀并伴随精神滞涩</li>
 * </ul>
 */
public class GrayErosionEffect extends MobEffect {
	public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, XishenMod.id("gray_erosion"));

	private static final int HEAVY_DAMAGE_INTERVAL = 60; // 3 秒
	private static final int MENTAL_PULSE_INTERVAL = 160; // 8 秒

	public GrayErosionEffect() {
		super(MobEffectCategory.HARMFUL, 0x3A3F45);
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
		return true;
	}

	@Override
	public boolean applyEffectTick(LivingEntity entity, int amplifier) {
		if (!(entity.level() instanceof ServerLevel serverLevel)) {
			return true;
		}
		// 轻度精神污染：仅周期性引发虚弱与短暂眩晕，不直接扣血
		if (entity.tickCount % MENTAL_PULSE_INTERVAL == 0) {
			entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, amplifier >= 2 ? 1 : 0, true, false, true));
			if (amplifier == 0) {
				entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, true, false, false));
			}
		}
		// 重度灰界污染（深入无色荒原，amplifier >= 1）：逐步侵蚀生机
		if (amplifier >= 1 && entity.tickCount % HEAVY_DAMAGE_INTERVAL == 0) {
			DamageSource source = new DamageSource(
					serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE));
			entity.hurt(source, 1.0F * amplifier);
		}
		return true;
	}
}
