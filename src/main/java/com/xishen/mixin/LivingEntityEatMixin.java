package com.xishen.mixin;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 真正吃完食物时才增加医神道熟练度（避免满饱食度或取消右键时刷分）。
 */
@Mixin(LivingEntity.class)
public class LivingEntityEatMixin {
	@Inject(method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
			at = @At("HEAD"))
	private void xishen$onEat(Level level, ItemStack stack, FoodProperties food, CallbackInfoReturnable<ItemStack> cir) {
		if (!level.isClientSide && (Object) this instanceof ServerPlayer player) {
			PathProficiency.gain(player, PathType.YI, PathValues.YI_PER_EAT);
		}
	}
}
