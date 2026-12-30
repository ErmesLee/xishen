package com.xishen.entity;

import com.xishen.XishenMod;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.EnumMap;
import java.util.Map;

/**
 * 实体注册：血肉船、偶神道提线木偶与 32 种灰界原生 1~8 阶灾厄（6 种首批 + 26 种原著全生态扩展，不含五大灭世）。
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
					.build());

	public static final EntityType<PuppetEntity> WOODEN_PUPPET = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			XishenMod.id("wooden_puppet"),
			EntityType.Builder.<PuppetEntity>of(PuppetEntity::new, MobCategory.MISC)
					.sized(0.6F, 1.8F)
					.clientTrackingRange(10)
					.build());

	// ======================== 首批 6 种灰界原生灾厄 ========================

	/** 鬼嘲深渊：鬼嘲影虫（嘲灾眷属） */
	public static final EntityType<AbyssShadowBugEntity> ABYSS_SHADOW_BUG = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			XishenMod.id("abyss_shadow_bug"),
			EntityType.Builder.of(AbyssShadowBugEntity::new, MobCategory.MONSTER)
					.sized(1.15F, 0.75F)
					.clientTrackingRange(8)
					.build());

	/** 禁忌之海：禁忌咒鱼（忌灾眷属） */
	public static final EntityType<CursedAbyssalFishEntity> CURSED_ABYSSAL_FISH = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			XishenMod.id("cursed_abyssal_fish"),
			EntityType.Builder.of(CursedAbyssalFishEntity::new, MobCategory.WATER_CREATURE)
					.sized(2.1F, 1.15F)
					.clientTrackingRange(10)
					.build());

	/** 叹息旷野：叹息骨狼（息灾眷属） */
	public static final EntityType<SighBoneHoundEntity> SIGH_BONE_HOUND = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			XishenMod.id("sigh_bone_hound"),
			EntityType.Builder.of(SighBoneHoundEntity::new, MobCategory.MONSTER)
					.sized(1.05F, 1.15F)
					.clientTrackingRange(10)
					.build());

	/** 苦肉浊林：苦肉根株（浊灾眷属） */
	public static final EntityType<RotFleshStalkEntity> ROT_FLESH_STALK = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			XishenMod.id("rot_flesh_stalk"),
			EntityType.Builder.of(RotFleshStalkEntity::new, MobCategory.MONSTER)
					.sized(1.0F, 1.75F)
					.clientTrackingRange(8)
					.build());

	/** 虚妄山脉：虚妄空皮（妄灾眷属） */
	public static final EntityType<VainHollowSkinEntity> VAIN_HOLLOW_SKIN = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			XishenMod.id("vain_hollow_skin"),
			EntityType.Builder.of(VainHollowSkinEntity::new, MobCategory.MONSTER)
					.sized(0.9F, 1.65F)
					.clientTrackingRange(10)
					.build());

	/** 灰雾带：灰雾游荡诡影（游荡灾厄） */
	public static final EntityType<GrayMistWraithEntity> GRAY_MIST_WRAITH = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			XishenMod.id("gray_mist_wraith"),
			EntityType.Builder.of(GrayMistWraithEntity::new, MobCategory.MONSTER)
					.sized(0.75F, 1.85F)
					.clientTrackingRange(10)
					.build());

	// ======================== 26 种原著 1~8 阶扩展灾厄 ========================

	private static final Map<CalamitySpec, EntityType<GrayCalamityEntity>> CALAMITIES = new EnumMap<>(CalamitySpec.class);

	// ======================== 六大灭世灾厄世界级 Boss ========================

	private static final Map<ApocalypseSpec, EntityType<ApocalypseBossEntity>> APOCALYPSES = new EnumMap<>(ApocalypseSpec.class);

	static {
		for (CalamitySpec spec : CalamitySpec.ALL) {
			EntityType.Builder<GrayCalamityEntity> builder = EntityType.Builder.<GrayCalamityEntity>of(
							(type, level) -> createCalamity(type, level, spec), MobCategory.MONSTER)
					.sized(spec.hitboxW, spec.hitboxH)
					.clientTrackingRange(spec.tier >= 7 ? 12 : 10);
			if (spec == CalamitySpec.BLACKFIRE_LIZARD || spec == CalamitySpec.CURSED_EEL) {
				builder.fireImmune();
			}
			EntityType<GrayCalamityEntity> registered = Registry.register(
					BuiltInRegistries.ENTITY_TYPE,
					XishenMod.id(spec.id),
					builder.build());
			CALAMITIES.put(spec, registered);
		}
		for (ApocalypseSpec spec : ApocalypseSpec.ALL) {
			EntityType<ApocalypseBossEntity> bossType = Registry.register(
					BuiltInRegistries.ENTITY_TYPE,
					XishenMod.id(spec.id),
					EntityType.Builder.<ApocalypseBossEntity>of(
									(type, level) -> new ApocalypseBossEntity(type, level, spec), MobCategory.MONSTER)
							.sized(spec.hitboxW, spec.hitboxH)
							.fireImmune()
							.clientTrackingRange(16)
							.build());
			APOCALYPSES.put(spec, bossType);
		}
	}

	/** 常用快捷引用：五阶蜈蚣母体召唤子体时直接调用 */
	public static final EntityType<GrayCalamityEntity> SHADOW_CENTIPEDE = getCalamity(CalamitySpec.SHADOW_CENTIPEDE);

	public static EntityType<GrayCalamityEntity> getCalamity(CalamitySpec spec) {
		return CALAMITIES.get(spec);
	}

	public static EntityType<ApocalypseBossEntity> getApocalypse(ApocalypseSpec spec) {
		return APOCALYPSES.get(spec);
	}

	private static GrayCalamityEntity createCalamity(EntityType<GrayCalamityEntity> type,
			net.minecraft.world.level.Level level, CalamitySpec spec) {
		return switch (spec.moveKind) {
			case AQUATIC -> new AquaticCalamityEntity(type, level, spec);
			case FLYING -> new FlyingCalamityEntity(type, level, spec);
			case ROOTED -> new RootedCalamityEntity(type, level, spec);
			case GROUND -> new GroundCalamityEntity(type, level, spec);
		};
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(WOODEN_PUPPET, PuppetEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(ABYSS_SHADOW_BUG, AbyssShadowBugEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(CURSED_ABYSSAL_FISH, CursedAbyssalFishEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SIGH_BONE_HOUND, SighBoneHoundEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(ROT_FLESH_STALK, RotFleshStalkEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(VAIN_HOLLOW_SKIN, VainHollowSkinEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(GRAY_MIST_WRAITH, GrayMistWraithEntity.createAttributes());

		SpawnPlacements.register(ABYSS_SHADOW_BUG, SpawnPlacementTypes.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AbyssShadowBugEntity::checkGraySpawnRules);
		SpawnPlacements.register(CURSED_ABYSSAL_FISH, SpawnPlacementTypes.IN_WATER,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CursedAbyssalFishEntity::checkAbyssalWaterSpawnRules);
		SpawnPlacements.register(SIGH_BONE_HOUND, SpawnPlacementTypes.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SighBoneHoundEntity::checkGraySpawnRules);
		SpawnPlacements.register(ROT_FLESH_STALK, SpawnPlacementTypes.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RotFleshStalkEntity::checkGraySpawnRules);
		SpawnPlacements.register(VAIN_HOLLOW_SKIN, SpawnPlacementTypes.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VainHollowSkinEntity::checkGraySpawnRules);
		SpawnPlacements.register(GRAY_MIST_WRAITH, SpawnPlacementTypes.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GrayMistWraithEntity::checkGraySpawnRules);

		for (CalamitySpec spec : CalamitySpec.ALL) {
			EntityType<GrayCalamityEntity> type = getCalamity(spec);
			FabricDefaultAttributeRegistry.register(type, GrayCalamityEntity.createAttributes(spec));
			if (spec.moveKind == CalamitySpec.MoveKind.AQUATIC) {
				SpawnPlacements.register(type, SpawnPlacementTypes.IN_WATER,
						Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AquaticCalamityEntity::checkGrayWaterSpawn);
			} else if (spec.moveKind == CalamitySpec.MoveKind.FLYING) {
				SpawnPlacements.register(type, SpawnPlacementTypes.NO_RESTRICTIONS,
						Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GrayCalamityEntity::checkGrayAirSpawn);
			} else if (spec == CalamitySpec.CURSED_SEA_GIANT) {
				SpawnPlacements.register(type, SpawnPlacementTypes.NO_RESTRICTIONS,
						Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GrayCalamityEntity::checkSeaGiantSpawn);
			} else {
				SpawnPlacements.register(type, SpawnPlacementTypes.ON_GROUND,
						Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GrayCalamityEntity::checkGrayLandSpawn);
			}
		}
		for (ApocalypseSpec spec : ApocalypseSpec.ALL) {
			FabricDefaultAttributeRegistry.register(getApocalypse(spec), ApocalypseBossEntity.createAttributes(spec));
		}
	}
}
