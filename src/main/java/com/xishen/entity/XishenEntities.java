package com.xishen.entity;

import com.xishen.XishenMod;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * 实体注册：血肉船与偶神道提线木偶。
 */
public final class XishenEntities {
	private XishenEntities() {
	}

	public static final EntityType<FleshBoat> FLESH_BOAT = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			XishenMod.id("flesh_boat"),
			EntityType.Builder.<FleshBoat>of(FleshBoat::new, MobCategory.MISC)
					.sized(1.375F, 0.5625F)
					.clientTrackingRange(10)
					.build("flesh_boat"));

	public static final EntityType<PuppetEntity> WOODEN_PUPPET = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			XishenMod.id("wooden_puppet"),
			EntityType.Builder.<PuppetEntity>of(PuppetEntity::new, MobCategory.MISC)
					.sized(0.6F, 1.8F)
					.clientTrackingRange(10)
					.build("wooden_puppet"));

	public static void register() {
		FabricDefaultAttributeRegistry.register(WOODEN_PUPPET, PuppetEntity.createAttributes());
	}
}
