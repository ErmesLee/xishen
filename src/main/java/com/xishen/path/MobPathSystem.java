package com.xishen.path;

import com.xishen.XishenMod;
import com.xishen.entity.PuppetEntity;
import com.xishen.world.GrayRealmTicker;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 原版人形生物随机神道觉醒与实战引擎：
 *
 * <ul>
 *   <li><b>仅限原版人形生物（对标原著执法官与界域居民体系）</b>：
 *       铁傀儡·村落执法官（85%，起步 4~8 阶，专属重装执法官秘技与大范围领域） &gt;
 *       村民 / 流浪商人（8%，平民中的佼佼者，1~8 阶） &gt;
 *       人形怪物（僵尸系 / 骷髅系 / 灾厄村民系 / 女巫 / 猪灵系 / 末影人，4%，1~8 阶）</li>
 *   <li><b>严格排除非人形生物、灰界灾厄与原版 Boss</b>：猪、牛、羊、苦力怕、蜘蛛、史莱姆、恶魂等非人形生物，以及 {@code xishen:*}、{@code #xishen:gray_realm_immune}、
 *       木偶实体、末影龙、凋灵、监守者绝不会觉醒人类神道；随机池排除陈伶彩蛋路径 {@link PathRoute#XI_NIUQU}</li>
 *   <li><b>无重复抽取、轻量存档</b>：首次加载判定后写入 {@code xishen_path_checked} 标签，仅对觉醒个体挂载持久化附件</li>
 *   <li><b>和平安全与村落执法防卫</b>：觉醒铁傀儡与村民不会主动攻击未挑衅的玩家，遇到敌怪或灰界交汇灾厄会展开执法级秘技与四阶领域守护村落</li>
 *   <li><b>击杀回馈</b>：玩家击败觉醒敌怪可获额外经验与对应神道熟练度，四阶以上播报斩杀提示</li>
 * </ul>
 */
public final class MobPathSystem {
	private MobPathSystem() {
	}

	/** 标记实体已完成一次神道觉醒判定，防止区块重载反复重随 */
	public static final String TAG_CHECKED = "xishen_path_checked";

	/** 标记实体当前的自定义名称由本系统自动生成，避免覆盖玩家命名牌 */
	public static final String TAG_AUTO_NAME = "xishen_path_autoname";

	/** 铁傀儡·村落执法官觉醒概率（对标原著极光城执法官大概率神道，起步 4~8 阶） */
	public static final double CHANCE_ENFORCER = 0.85D;

	/** 村民与流浪商人觉醒概率（原著中神道者属平民佼佼者，保持稀缺感） */
	public static final double CHANCE_VILLAGER = 0.08D;

	/** 原版人形怪物觉醒概率（僵尸/骷髅/灾厄村民/女巫/猪灵/末影人） */
	public static final double CHANCE_MONSTER = 0.04D;

	private static final ResourceLocation MOD_HEALTH = XishenMod.id("mob_path_health");
	private static final ResourceLocation MOD_ATTACK = XishenMod.id("mob_path_attack");
	private static final ResourceLocation MOD_ARMOR = XishenMod.id("mob_path_armor");
	private static final ResourceLocation MOD_TOUGHNESS = XishenMod.id("mob_path_toughness");
	private static final ResourceLocation MOD_SPEED = XishenMod.id("mob_path_speed");
	private static final ResourceLocation MOD_KB_RES = XishenMod.id("mob_path_kb_res");

	/** 防止神道附加伤害/反伤递归触发自身监听 */
	private static final ThreadLocal<Boolean> IN_EXTRA_DAMAGE = ThreadLocal.withInitial(() -> false);

	/** 秘技冷却：entityUuid -> 可再次施放的 gameTime */
	private static final Map<UUID, Long> SKILL_COOLDOWN = new ConcurrentHashMap<>();

	/** 四阶领域脉动冷却：entityUuid -> 可再次展开的 gameTime */
	private static final Map<UUID, Long> DOMAIN_COOLDOWN = new ConcurrentHashMap<>();

	/** 高阶铁傀儡执法官残血绝境护村冷却 */
	private static final Map<UUID, Long> LAST_STAND_COOLDOWN = new ConcurrentHashMap<>();

	public enum Category {
		ENFORCER("执法守卫(铁傀儡)", CHANCE_ENFORCER),
		VILLAGER("村民/行商", CHANCE_VILLAGER),
		MONSTER("人形怪物", CHANCE_MONSTER),
		INELIGIBLE("非人形/不可觉醒", 0.0D);

		private final String labelZh;
		private final double chance;

		Category(String labelZh, double chance) {
			this.labelZh = labelZh;
			this.chance = chance;
		}

		public String labelZh() {
			return this.labelZh;
		}

		public double chance() {
			return this.chance;
		}
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register(MobPathSystem::onEntityLoad);
		ServerTickEvents.END_WORLD_TICK.register(MobPathSystem::onWorldTick);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(MobPathSystem::onAfterDamage);
		ServerLivingEntityEvents.AFTER_DEATH.register(MobPathSystem::onAfterDeath);
	}

	/** 判定实体是否属于允许随机觉醒神道的原版人形生物（排除猪/牛/苦力怕/蜘蛛等非人形、灰界灾厄与原版 Boss） */
	public static boolean isEligible(Entity entity) {
		if (!(entity instanceof Mob mob)) {
			return false;
		}
		if (mob instanceof PuppetEntity
				|| mob instanceof EnderDragon
				|| mob instanceof WitherBoss
				|| mob instanceof Warden) {
			return false;
		}
		ResourceLocation typeKey = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
		if (XishenMod.MOD_ID.equals(typeKey.getNamespace())) {
			return false;
		}
		if (mob.getType().is(GrayRealmTicker.GRAY_IMMUNE)) {
			return false;
		}
		return isHumanoidVillager(mob) || isHumanoidMonster(mob) || isHumanoidGuardian(mob);
	}

	private static boolean isHumanoidVillager(Mob mob) {
		return mob instanceof AbstractVillager;
	}

	private static boolean isHumanoidMonster(Mob mob) {
		return mob instanceof Zombie
				|| mob instanceof AbstractSkeleton
				|| mob instanceof AbstractIllager
				|| mob instanceof Witch
				|| mob instanceof AbstractPiglin
				|| mob instanceof EnderMan;
	}

	private static boolean isHumanoidGuardian(Mob mob) {
		return mob instanceof IronGolem;
	}

	/** 归类原版人形生物的觉醒概率档位 */
	public static Category categoryOf(Entity entity) {
		if (!isEligible(entity) || !(entity instanceof Mob mob)) {
			return Category.INELIGIBLE;
		}
		if (isHumanoidGuardian(mob)) {
			return Category.ENFORCER;
		}
		if (isHumanoidVillager(mob)) {
			return Category.VILLAGER;
		}
		return Category.MONSTER;
	}

	// =========================================================================
	// 1. 实体加载判定：首次刷新按档位概率觉醒；重载时同步属性且不重复抽取
	// =========================================================================

	private static void onEntityLoad(Entity entity, ServerLevel level) {
		if (!(entity instanceof Mob mob) || !isEligible(mob)) {
			return;
		}
		MobPathData existing = PathAttachments.getMobPath(mob);
		if (existing.isAwakened()) {
			mob.addTag(TAG_CHECKED);
			applyAttributes(mob, existing, false);
			applyNameplate(mob, existing);
			return;
		}
		if (mob.getTags().contains(TAG_CHECKED)) {
			return;
		}
		mob.addTag(TAG_CHECKED);

		Category category = categoryOf(mob);
		if (category == Category.INELIGIBLE) {
			return;
		}
		RandomSource random = mob.getRandom();
		if (random.nextDouble() >= category.chance()) {
			return;
		}

		PathType path = rollPathFor(mob, random);
		PathRoute route = rollWorldRoute(path, random);
		int tier = category == Category.ENFORCER ? rollEnforcerTier(random) : rollRandomTier(random);
		grantPath(mob, route, tier);
	}

	/** 供指令或内部直接赋予某只原版生物指定路径与阶位 */
	public static void grantPath(Mob mob, PathRoute route, int tier) {
		if (mob == null || route == null) {
			return;
		}
		MobPathData data = MobPathData.of(route, tier);
		if (!data.isAwakened()) {
			return;
		}
		mob.addTag(TAG_CHECKED);
		PathAttachments.setMobPath(mob, data);
		applyAttributes(mob, data, true);
		applyNameplate(mob, data);
	}

	/** 清除某只生物的神道觉醒数据、修饰符与自动头衔（保留玩家命名牌） */
	public static void clearPath(Mob mob) {
		if (mob == null) {
			return;
		}
		mob.addTag(TAG_CHECKED);
		PathAttachments.setMobPath(mob, MobPathData.empty());
		clearAttributes(mob);
		if (mob.getHealth() > mob.getMaxHealth()) {
			mob.setHealth(mob.getMaxHealth());
		}
		if (mob.getTags().contains(TAG_AUTO_NAME)) {
			mob.setCustomName(null);
			mob.removeTag(TAG_AUTO_NAME);
		}
		SKILL_COOLDOWN.remove(mob.getUUID());
		DOMAIN_COOLDOWN.remove(mob.getUUID());
		LAST_STAND_COOLDOWN.remove(mob.getUUID());
	}

	/** 按职业/物种亲和度加权随机抽取神道（保留充分跨神道惊喜感） */
	public static PathType rollPathFor(Mob mob, RandomSource random) {
		if (mob instanceof Villager villager) {
			if (random.nextDouble() < 0.55D) {
				PathType[] preferred = preferredPathsForProfession(villager.getVillagerData().getProfession());
				if (preferred != null && preferred.length > 0) {
					return preferred[random.nextInt(preferred.length)];
				}
			}
			return PathType.ALL[random.nextInt(PathType.COUNT)];
		}
		if (mob instanceof WanderingTrader) {
			if (random.nextDouble() < 0.55D) {
				PathType[] preferred = {PathType.DAO, PathType.BU, PathType.XI, PathType.QING};
				return preferred[random.nextInt(preferred.length)];
			}
			return PathType.ALL[random.nextInt(PathType.COUNT)];
		}
		if (mob instanceof Enemy) {
			if (random.nextDouble() < 0.45D) {
				PathType[] preferred = preferredPathsForMonster(mob);
				if (preferred != null && preferred.length > 0) {
					return preferred[random.nextInt(preferred.length)];
				}
			}
			return PathType.ALL[random.nextInt(PathType.COUNT)];
		}
		if (mob instanceof IronGolem) {
			// 对标原著极光城执法官：75% 主修兵/力/黄/巧/医/卜等强攻或护城神道（兵神道权重最高）
			if (random.nextDouble() < 0.75D) {
				PathType[] enforcerPool = {
						PathType.BING, PathType.BING, PathType.BING,
						PathType.LI, PathType.LI,
						PathType.HUANG, PathType.QIAO, PathType.YI, PathType.BU
				};
				return enforcerPool[random.nextInt(enforcerPool.length)];
			}
			return PathType.ALL[random.nextInt(PathType.COUNT)];
		}
		return PathType.ALL[random.nextInt(PathType.COUNT)];
	}

	/** 抽取世界观常规细分路径（自动排除玩家彩蛋路径 XI_NIUQU） */
	public static PathRoute rollWorldRoute(PathType path, RandomSource random) {
		PathRoute rolled = PathRoute.rollFor(path, random, PathRoute.XI_NIUQU);
		return rolled != null ? rolled : PathRoute.defaultFor(path);
	}

	/**
	 * 铁傀儡·执法官阶位权重分布（起步即四阶领域级 4~8 阶）：
	 * 4阶 30% / 5阶 28% / 6阶 22% / 7阶 14% / 8阶 6%。
	 */
	public static int rollEnforcerTier(RandomSource random) {
		int r = random.nextInt(100);
		if (r < 30) {
			return 4;
		}
		if (r < 58) {
			return 5;
		}
		if (r < 80) {
			return 6;
		}
		if (r < 94) {
			return 7;
		}
		return 8;
	}

	/**
	 * 野生原版生物阶位权重分布（1~8 阶）：
	 * 1阶 38% / 2阶 26% / 3阶 16% / 4阶 10% / 5阶 5% / 6阶 3% / 7阶 1.5% / 8阶 0.5%。
	 */
	public static int rollRandomTier(RandomSource random) {
		int r = random.nextInt(1000);
		if (r < 380) {
			return 1;
		}
		if (r < 640) {
			return 2;
		}
		if (r < 800) {
			return 3;
		}
		if (r < 900) {
			return 4;
		}
		if (r < 950) {
			return 5;
		}
		if (r < 980) {
			return 6;
		}
		if (r < 995) {
			return 7;
		}
		return 8;
	}

	private static PathType[] preferredPathsForProfession(VillagerProfession profession) {
		if (profession == VillagerProfession.LIBRARIAN) {
			return new PathType[]{PathType.SHU, PathType.BU, PathType.YIX};
		}
		if (profession == VillagerProfession.CLERIC) {
			return new PathType[]{PathType.WU, PathType.YI, PathType.BU};
		}
		if (profession == VillagerProfession.ARMORER || profession == VillagerProfession.WEAPONSMITH) {
			return new PathType[]{PathType.BING, PathType.QIAO, PathType.LI};
		}
		if (profession == VillagerProfession.TOOLSMITH || profession == VillagerProfession.MASON) {
			return new PathType[]{PathType.QIAO, PathType.LI, PathType.HUANG};
		}
		if (profession == VillagerProfession.FARMER
				|| profession == VillagerProfession.FISHERMAN
				|| profession == VillagerProfession.SHEPHERD) {
			return new PathType[]{PathType.HUANG, PathType.YI};
		}
		if (profession == VillagerProfession.CARTOGRAPHER) {
			return new PathType[]{PathType.QING, PathType.SHU, PathType.BU};
		}
		if (profession == VillagerProfession.BUTCHER || profession == VillagerProfession.LEATHERWORKER) {
			return new PathType[]{PathType.YI, PathType.BING, PathType.LI};
		}
		if (profession == VillagerProfession.FLETCHER) {
			return new PathType[]{PathType.YIX, PathType.BING, PathType.QIAO};
		}
		return null;
	}

	private static PathType[] preferredPathsForMonster(Mob mob) {
		if (mob instanceof Witch) {
			return new PathType[]{PathType.WU, PathType.YI, PathType.BU};
		}
		if (mob instanceof EnderMan) {
			return new PathType[]{PathType.DAO, PathType.YIX, PathType.BU, PathType.CHANG};
		}
		if (mob instanceof AbstractIllager) {
			return new PathType[]{PathType.BING, PathType.SHU, PathType.OU, PathType.CHANG, PathType.XI};
		}
		if (mob instanceof AbstractSkeleton) {
			return new PathType[]{PathType.YIX, PathType.BING, PathType.QIAO};
		}
		if (mob instanceof Zombie || mob instanceof PiglinBrute) {
			return new PathType[]{PathType.LI, PathType.BING, PathType.YI, PathType.DAO};
		}
		return null;
	}

	// =========================================================================
	// 2. 属性缩放与头衔铭牌（永久修饰符防重载截断血量，同时永不叠加）
	// =========================================================================

	private static void clearAttributes(Mob mob) {
		removeModifier(mob, Attributes.MAX_HEALTH, MOD_HEALTH);
		removeModifier(mob, Attributes.ATTACK_DAMAGE, MOD_ATTACK);
		removeModifier(mob, Attributes.ARMOR, MOD_ARMOR);
		removeModifier(mob, Attributes.ARMOR_TOUGHNESS, MOD_TOUGHNESS);
		removeModifier(mob, Attributes.MOVEMENT_SPEED, MOD_SPEED);
		removeModifier(mob, Attributes.KNOCKBACK_RESISTANCE, MOD_KB_RES);
	}

	private static void applyAttributes(Mob mob, MobPathData data, boolean healToFull) {
		clearAttributes(mob);
		PathRoute route = data.route();
		if (route == null || !data.isAwakened()) {
			return;
		}
		int tier = data.tier();
		PathType path = route.path();
		boolean enforcer = mob instanceof IronGolem;

		double hpBonus = enforcer
				? (tier * 22.0D + (tier >= 7 ? (tier - 6) * 26.0D : 0.0D))
				: (tier * 6.0D + (tier >= 4 ? (tier - 3) * 8.0D : 0.0D));
		double atkBonus = enforcer
				? (tier * 1.8D + (tier >= 6 ? (tier - 5) * 1.4D : 0.0D))
				: (tier * 0.9D + (tier >= 5 ? (tier - 4) * 0.7D : 0.0D));
		double armorBonus = enforcer ? (tier * 2.2D) : (tier * 1.4D);
		double toughnessBonus = enforcer ? (tier * 1.0D) : 0.0D;
		double speedBonus = enforcer
				? Math.min(0.38D, tier * 0.05D)
				: Math.min(0.28D, tier * 0.03D);
		double kbBonus = tier >= 3 ? Math.min(0.75D, (tier - 2) * 0.11D) : 0.0D;

		switch (path) {
			case BING, LI -> {
				hpBonus *= 1.25D;
				atkBonus *= 1.25D;
				armorBonus += 1.5D;
			}
			case HUANG, YI -> {
				hpBonus *= 1.20D;
				armorBonus += 1.0D;
			}
			case DAO, CHANG -> {
				speedBonus = Math.min(0.40D, speedBonus + 0.07D);
				atkBonus *= 1.15D;
			}
			case XI, YIX -> {
				speedBonus = Math.min(0.36D, speedBonus + 0.04D);
				atkBonus *= 1.10D;
			}
			case QIAO, BU, SHU, QING, OU, WU -> armorBonus += 0.8D;
		}

		addPermanent(mob, Attributes.MAX_HEALTH, MOD_HEALTH, round1(hpBonus), AttributeModifier.Operation.ADD_VALUE);
		addPermanent(mob, Attributes.ATTACK_DAMAGE, MOD_ATTACK, round1(atkBonus), AttributeModifier.Operation.ADD_VALUE);
		addPermanent(mob, Attributes.ARMOR, MOD_ARMOR, round1(armorBonus), AttributeModifier.Operation.ADD_VALUE);
		if (toughnessBonus > 0.01D) {
			addPermanent(mob, Attributes.ARMOR_TOUGHNESS, MOD_TOUGHNESS, round1(toughnessBonus), AttributeModifier.Operation.ADD_VALUE);
		}
		addPermanent(mob, Attributes.MOVEMENT_SPEED, MOD_SPEED, round2(speedBonus), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		if (kbBonus > 0.01D) {
			addPermanent(mob, Attributes.KNOCKBACK_RESISTANCE, MOD_KB_RES, round2(kbBonus), AttributeModifier.Operation.ADD_VALUE);
		}

		if (healToFull) {
			mob.setHealth(mob.getMaxHealth());
		} else if (mob.getHealth() > mob.getMaxHealth()) {
			mob.setHealth(mob.getMaxHealth());
		}
	}

	private static void applyNameplate(Mob mob, MobPathData data) {
		PathRoute route = data.route();
		if (route == null || !data.isAwakened()) {
			return;
		}
		if (mob.hasCustomName() && !mob.getTags().contains(TAG_AUTO_NAME)) {
			return;
		}
		PathType path = route.path();
		int tier = data.tier();
		boolean enforcer = mob instanceof IronGolem;
		String star = tier >= 7 ? "★" : "";
		Style badgeStyle = Style.EMPTY
				.withColor(TextColor.fromRgb(readableBadgeColor(path)))
				.withBold(enforcer || tier >= 7);

		String prefix = enforcer
				? star + "【执法 · " + path.zhName() + "·" + route.zhName() + " " + data.tierLabelZh() + "】"
				: star + "[" + path.zhName() + "·" + route.zhName() + " " + data.tierLabelZh() + "] ";
		MutableComponent badge = Component.literal(prefix).withStyle(badgeStyle);
		MutableComponent fullName = badge.append(mob.getType().getDescription().copy().withStyle(
				enforcer ? ChatFormatting.GOLD : ChatFormatting.WHITE));
		mob.setCustomName(fullName);
		mob.setCustomNameVisible(false);
		mob.addTag(TAG_AUTO_NAME);
	}

	/** 适度提亮偏暗神道主色，确保在原版半透明铭牌底色上清晰可读 */
	private static int readableBadgeColor(PathType path) {
		return switch (path) {
			case SHU -> 0xE2C17A;
			case YI -> 0x72DF7A;
			case BING -> 0xF06060;
			case HUANG -> 0xF5DE5B;
			case QING -> 0x5CE0DC;
			case QIAO -> 0xE8AE5B;
			case YIX -> 0xD8DCE6;
			case XI -> 0xF25BA2;
			case OU -> 0x9FA3F2;
			case WU -> 0xB38CF0;
			case LI -> 0xD9A162;
			case BU -> 0x6AA8F5;
			case DAO -> 0xA8B5C9;
			case CHANG -> 0xF0859F;
		};
	}

	// =========================================================================
	// 3. 运行时驱动：灵气粒子、村民自卫索敌、神道秘技与四阶精简领域脉动
	// =========================================================================

	private static void onWorldTick(ServerLevel level) {
		long gameTime = level.getGameTime();
		if (gameTime % 10L != 0L) {
			return;
		}
		// 每分钟轻量清理一次已过期冷却条目
		if (gameTime % 1200L == 0L) {
			SKILL_COOLDOWN.entrySet().removeIf(e -> e.getValue() < gameTime - 600L);
			DOMAIN_COOLDOWN.entrySet().removeIf(e -> e.getValue() < gameTime - 600L);
			LAST_STAND_COOLDOWN.entrySet().removeIf(e -> e.getValue() < gameTime - 600L);
		}

		for (Entity entity : level.getAllEntities()) {
			if (!(entity instanceof Mob mob) || !mob.isAlive()) {
				continue;
			}
			MobPathData data = PathAttachments.getMobPath(mob);
			if (!data.isAwakened()) {
				continue;
			}
			PathRoute route = data.route();
			if (route == null) {
				continue;
			}
			int tier = data.tier();
			boolean enforcer = mob instanceof IronGolem;

			// 1. 轻度神道灵气粒子（按实体 ID 错峰，低开销且一眼可辨）
			if (((gameTime / 10L) + mob.getId()) % (enforcer ? 2L : 3L) == 0L) {
				spawnAmbientAura(level, mob, route.path(), tier);
			}

			// 1.5 铁傀儡执法官：缓速自修铁躯 + 六阶以上残血触发绝境护村霸体
			if (enforcer) {
				if (gameTime % 60L == 0L && mob.getHealth() < mob.getMaxHealth()) {
					mob.heal(3.0F + tier * 0.5F);
				}
				if (tier >= 6
						&& mob.getHealth() <= mob.getMaxHealth() * 0.28F
						&& gameTime >= LAST_STAND_COOLDOWN.getOrDefault(mob.getUUID(), 0L)) {
					triggerEnforcerLastStand(level, mob, route, tier);
					LAST_STAND_COOLDOWN.put(mob.getUUID(), gameTime + 1800L);
				}
			}

			// 2. 解析当前战斗目标（和平生物绝不主动攻击玩家）
			LivingEntity target = resolveCombatTarget(level, mob, gameTime);
			if (target == null) {
				continue;
			}

			// 3. 四阶以上展开粒子领域环（铁傀儡执法官展开 9 格全威力执法领域）
			if (tier >= 4 && gameTime >= DOMAIN_COOLDOWN.getOrDefault(mob.getUUID(), 0L)) {
				if (enforcer) {
					triggerEnforcerDomainPulse(level, mob, route, tier, target);
					DOMAIN_COOLDOWN.put(mob.getUUID(), gameTime + Math.max(150L, 230L - tier * 10L));
				} else {
					triggerMobDomainPulse(level, mob, route, tier, target);
					DOMAIN_COOLDOWN.put(mob.getUUID(), gameTime + Math.max(180L, 280L - tier * 10L));
				}
			}

			// 4. 施放神道秘技（铁傀儡执法官使用重装加强版执法战技）
			if (gameTime >= SKILL_COOLDOWN.getOrDefault(mob.getUUID(), 0L)) {
				if (enforcer) {
					triggerEnforcerSecretSkill(level, mob, route, tier, target);
					SKILL_COOLDOWN.put(mob.getUUID(), gameTime + Math.max(45L, 85L - tier * 4L));
				} else {
					triggerMobSecretSkill(level, mob, route, tier, target);
					SKILL_COOLDOWN.put(mob.getUUID(), gameTime + Math.max(60L, 110L - tier * 5L));
				}
			}
		}
	}

	private static LivingEntity resolveCombatTarget(ServerLevel level, Mob mob, long gameTime) {
		if (mob instanceof Enemy) {
			LivingEntity t = mob.getTarget();
			if (isValidTarget(mob, t, 16.0D)) {
				return t;
			}
			return null;
		}

		// 和平/中立生物优先自卫反击最近攻击者（且不攻击创造/旁观玩家）
		LivingEntity attacker = mob.getLastHurtByMob();
		if (attacker != null
				&& mob.tickCount - mob.getLastHurtByMobTimestamp() <= 160
				&& isValidTarget(mob, attacker, 16.0D)) {
			return attacker;
		}

		// 觉醒铁傀儡（18 格大范围巡逻锁敌）与村民/行商（11 格）主动守护村庄对抗敌怪（绝不攻击玩家）
		if ((mob instanceof AbstractVillager || mob instanceof AbstractGolem)
				&& (((gameTime / 10L) + mob.getId()) % 2L == 0L)) {
			double scanRad = mob instanceof IronGolem ? 18.0D : 11.0D;
			AABB box = mob.getBoundingBox().inflate(scanRad, 7.0D, scanRad);
			List<Mob> threats = level.getEntitiesOfClass(Mob.class, box,
					m -> m != mob && m.isAlive() && m instanceof Enemy && mob.hasLineOfSight(m));
			Mob nearest = null;
			double bestDist = Double.MAX_VALUE;
			for (Mob threat : threats) {
				double d = mob.distanceToSqr(threat);
				if (d < bestDist) {
					bestDist = d;
					nearest = threat;
				}
			}
			if (nearest != null && mob instanceof IronGolem) {
				mob.setTarget(nearest);
			}
			return nearest;
		}
		return null;
	}

	private static boolean isValidTarget(Mob self, LivingEntity target, double maxDist) {
		if (target == null || target == self || !target.isAlive() || target.isRemoved()) {
			return false;
		}
		if (target instanceof Player p && (p.isCreative() || p.isSpectator())) {
			return false;
		}
		return self.distanceToSqr(target) <= maxDist * maxDist;
	}

	private static void spawnAmbientAura(ServerLevel level, Mob mob, PathType path, int tier) {
		ParticleOptions particle = particleForPath(path);
		int count = tier >= 7 ? 4 : (tier >= 4 ? 2 : 1);
		level.sendParticles(particle,
				mob.getX(), mob.getY() + mob.getBbHeight() * 0.65D, mob.getZ(),
				count, mob.getBbWidth() * 0.45D, mob.getBbHeight() * 0.35D, mob.getBbWidth() * 0.45D, 0.015D);
		if (tier >= 7) {
			level.sendParticles(ParticleTypes.END_ROD,
					mob.getX(), mob.getY() + mob.getBbHeight() + 0.15D, mob.getZ(),
					1, 0.25D, 0.15D, 0.25D, 0.01D);
		}
	}

	private static ParticleOptions particleForPath(PathType path) {
		return switch (path) {
			case SHU -> ParticleTypes.ENCHANT;
			case YI -> ParticleTypes.HAPPY_VILLAGER;
			case BING -> ParticleTypes.CRIT;
			case HUANG -> ParticleTypes.ELECTRIC_SPARK;
			case QING -> ParticleTypes.WAX_OFF;
			case QIAO -> ParticleTypes.WAX_ON;
			case YIX -> ParticleTypes.END_ROD;
			case XI -> ParticleTypes.FLAME;
			case OU -> ParticleTypes.CLOUD;
			case WU -> ParticleTypes.SOUL_FIRE_FLAME;
			case LI -> ParticleTypes.POOF;
			case BU -> ParticleTypes.GLOW;
			case DAO -> ParticleTypes.SMOKE;
			case CHANG -> ParticleTypes.CHERRY_LEAVES;
		};
	}

	/** 神道秘技：各路径均有差异化动作、粒子与平衡数值 */
	private static void triggerMobSecretSkill(ServerLevel level, Mob mob, PathRoute route, int tier, LivingEntity target) {
		float baseDmg = 2.0F + tier * 1.15F;
		PathType path = route.path();

		switch (path) {
			case BING -> {
				if (route == PathRoute.BING_XIULUO) {
					// 【扼雷指】红电穿刺 + 嗜血回春
					dealMobPathDamage(mob, target, baseDmg * 1.25F, true);
					mob.heal(1.5F + tier * 0.4F);
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.4, 0.5, 0.4, 0.08);
				} else if (route == PathRoute.BING_ZHIGE) {
					// 【止戈】镇压敌方攻势
					target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, tier >= 5 ? 1 : 0));
					target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
					dealMobPathDamage(mob, target, baseDmg * 0.9F, true);
				} else if (route == PathRoute.BING_WANYU) {
					// 【万御】震空压制
					target.push(0.0, 0.42, 0.0);
					dealMobPathDamage(mob, target, baseDmg * 1.1F, false);
					level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 0.8, target.getZ(), 12, 0.5, 0.4, 0.5, 0.12);
				} else {
					// 【审判/天狼】疾掠破甲斩
					Vec3 dash = target.position().subtract(mob.position()).normalize().scale(0.55);
					mob.push(dash.x, 0.15, dash.z);
					dealMobPathDamage(mob, target, baseDmg * 1.15F, false);
					level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0, target.getZ(), 2, 0.2, 0.2, 0.2, 0.0);
				}
				level.playSound(null, mob.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.7F, 1.1F);
			}
			case XI -> {
				// 戏神道：身法腾挪 + 火焰醒狮/戏法斩击 + 登台战意
				mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, tier >= 5 ? 1 : 0));
				dealMobPathDamage(mob, target, baseDmg * 1.05F, true);
				level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.45, 0.5, 0.45, 0.06);
				level.playSound(null, mob.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, 0.55F, 1.3F);
			}
			case YI -> {
				if (route == PathRoute.YI_XUETU) {
					// 【血屠】外科解剖吸血爆发
					dealMobPathDamage(mob, target, baseDmg * 1.25F, false);
					mob.heal(2.0F + tier * 0.6F);
					level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY() + 1.0, target.getZ(), 6, 0.3, 0.4, 0.3, 0.05);
				} else {
					// 【弥留/针语】银针渡厄：自愈 + 治疗附近友军 + 毒针封脉
					float healAmt = 2.5F + tier * 0.85F;
					mob.heal(healAmt);
					for (LivingEntity ally : findNearbyAllies(level, mob, 7.0D)) {
						ally.heal(healAmt * 0.75F);
						level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + ally.getBbHeight() + 0.2, ally.getZ(), 3, 0.3, 0.2, 0.3, 0.02);
					}
					if (route == PathRoute.YI_ZHENYU) {
						target.addEffect(new MobEffectInstance(MobEffects.POISON, 70, tier >= 6 ? 1 : 0));
						dealMobPathDamage(mob, target, baseDmg * 0.85F, true);
					}
				}
			}
			case SHU -> {
				// 【封字·定】落笔镇压
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, tier >= 5 ? 2 : 1));
				target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 1));
				dealMobPathDamage(mob, target, baseDmg, true);
				level.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getY() + 1.2, target.getZ(), 18, 0.5, 0.6, 0.5, 0.35);
				level.playSound(null, mob.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.NEUTRAL, 0.65F, 1.25F);
			}
			case HUANG -> {
				if (route == PathRoute.HUANG_TIANSI) {
					// 【天司】仅视觉落雷（绝不点火烧村！）+ 精准雷伤
					LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
					if (bolt != null) {
						bolt.moveTo(target.getX(), target.getY(), target.getZ());
						bolt.setVisualOnly(true);
						level.addFreshEntity(bolt);
					}
					dealMobPathDamage(mob, target, baseDmg * 1.2F, true);
				} else {
					// 【土夫】厚土护体 + 地脉震退
					mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, tier >= 6 ? 1 : 0));
					Vec3 knock = target.position().subtract(mob.position()).normalize().scale(0.65);
					target.push(knock.x, 0.25, knock.z);
					dealMobPathDamage(mob, target, baseDmg * 0.95F, false);
					level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + 0.8, mob.getZ(), 10, 0.6, 0.4, 0.6, 0.05);
				}
			}
			case QING -> {
				// 彩丝缚魂 / 留影显形定格
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1));
				target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
				if (route == PathRoute.QING_LIUYING) {
					target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 45, 0));
				}
				dealMobPathDamage(mob, target, baseDmg, true);
				level.sendParticles(ParticleTypes.WAX_OFF, target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.45, 0.5, 0.45, 0.06);
			}
			case YIX -> {
				// 【投壶/棋魂】连珠箭矢点杀 + 气尽弱点显形
				int shots = tier >= 6 ? 3 : (tier >= 3 ? 2 : 1);
				Vec3 origin = mob.getEyePosition();
				for (int i = 0; i < shots; i++) {
					Vec3 dir = target.getEyePosition().subtract(origin).normalize();
					Arrow arrow = new Arrow(level, mob, new ItemStack(Items.ARROW), null);
					arrow.setPos(origin.x, origin.y, origin.z);
					arrow.shoot(dir.x, dir.y, dir.z, 2.2F, 2.0F + i * 1.5F);
					arrow.setBaseDamage(2.2D + tier * 0.55D);
					arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
					level.addFreshEntity(arrow);
				}
				target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
				level.playSound(null, mob.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL, 0.7F, 1.15F);
			}
			case LI -> {
				// 【巨力震地】无破坏方块的近身冲击波
				AABB area = mob.getBoundingBox().inflate(4.2D, 2.0D, 4.2D);
				for (LivingEntity foe : findHostileTargetsInBox(level, mob, area, target)) {
					Vec3 push = foe.position().subtract(mob.position()).normalize().scale(0.65);
					foe.push(push.x, 0.32, push.z);
					dealMobPathDamage(mob, foe, baseDmg * 1.1F, false);
				}
				level.sendParticles(ParticleTypes.EXPLOSION, mob.getX(), mob.getY() + 0.5, mob.getZ(), 1, 0, 0, 0, 0);
				level.playSound(null, mob.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.5F, 1.35F);
			}
			case QIAO -> {
				if (route == PathRoute.QIAO_HUOSHEN) {
					// 【火神】机关爆裂箭
					Vec3 origin = mob.getEyePosition();
					Vec3 dir = target.getEyePosition().subtract(origin).normalize();
					Arrow arrow = new Arrow(level, mob, new ItemStack(Items.ARROW), null);
					arrow.setPos(origin.x, origin.y, origin.z);
					arrow.shoot(dir.x, dir.y, dir.z, 2.4F, 1.5F);
					arrow.setBaseDamage(2.6D + tier * 0.65D);
					arrow.igniteForSeconds(3.0F);
					arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
					level.addFreshEntity(arrow);
				} else {
					// 【缝合家】丝线缝伤护盾 + 束缚
					mob.heal(2.0F + tier * 0.45F);
					mob.setAbsorptionAmount(Math.min(10.0F, mob.getAbsorptionAmount() + 2.0F + tier * 0.5F));
					target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
					dealMobPathDamage(mob, target, baseDmg * 0.9F, true);
				}
			}
			case OU -> {
				// 【纸偶/重格】纸刃灵丝割裂
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
				dealMobPathDamage(mob, target, baseDmg * 1.05F, true);
				level.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.4, 0.5, 0.4, 0.08);
			}
			case WU -> {
				// 【祭司/炼金】魂火焚煞（对亡灵加伤）或炼金蚀毒
				float mult = target.getType().is(EntityTypeTags.UNDEAD) ? 1.5F : 1.0F;
				dealMobPathDamage(mob, target, baseDmg * mult, true);
				target.addEffect(new MobEffectInstance(
						route == PathRoute.WU_LIANJIN ? MobEffects.POISON : MobEffects.WITHER,
						70, tier >= 6 ? 1 : 0));
				level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.35, 0.5, 0.35, 0.05);
			}
			case BU -> {
				// 【先知/锦囊】趋吉避凶预判护体 + 因果星光震击
				mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 70, tier >= 5 ? 1 : 0));
				mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 70, 0));
				target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
				dealMobPathDamage(mob, target, baseDmg * 0.95F, true);
				level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.1, target.getZ(), 10, 0.4, 0.5, 0.4, 0.06);
			}
			case DAO -> {
				// 【借月/拈星/盗尸】盗光致盲 + 影步掠夺生命
				mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 45, 0, true, false, false));
				mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 70, 1));
				target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 45, 0));
				dealMobPathDamage(mob, target, baseDmg, true);
				mob.heal(1.5F + tier * 0.35F);
				level.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + 1.0, mob.getZ(), 12, 0.4, 0.5, 0.4, 0.06);
			}
			case CHANG -> {
				if (route == PathRoute.CHANG_CIKE) {
					// 【刺客】影袭切入爆发
					mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
					dealMobPathDamage(mob, target, baseDmg * 1.3F, false);
					level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.4, 0.5, 0.4, 0.12);
				} else {
					// 【逆昌】牵丝僵身定格
					target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
					target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
					dealMobPathDamage(mob, target, baseDmg * 0.9F, true);
					level.sendParticles(ParticleTypes.CHERRY_LEAVES, target.getX(), target.getY() + 1.1, target.getZ(), 12, 0.5, 0.5, 0.5, 0.04);
				}
			}
		}
	}

	/**
	 * 铁傀儡·执法官专属高武重装战技（对标原著极光城执法官队长战力，大范围压制入侵怪物与灰界灾厄）。
	 */
	private static void triggerEnforcerSecretSkill(ServerLevel level, Mob mob, PathRoute route, int tier, LivingEntity target) {
		float heavyDmg = 7.5F + tier * 2.1F;
		AABB area = mob.getBoundingBox().inflate(9.5D, 4.0D, 9.5D);
		List<LivingEntity> foes = findHostileTargetsInBox(level, mob, area, target);

		switch (route.path()) {
			case BING -> {
				if (route == PathRoute.BING_SHENPAN) {
					// 【审判庭 · 宗罪裁决】：凌空降下裁决光柱制裁最多 4 名敌怪 + 自叠铁衣护盾
					mob.setAbsorptionAmount(Math.min(20.0F, mob.getAbsorptionAmount() + 6.0F + tier * 0.8F));
					int count = 0;
					for (LivingEntity foe : foes) {
						for (double y = 0.0; y <= 5.0; y += 0.7) {
							level.sendParticles(ParticleTypes.END_ROD, foe.getX(), foe.getY() + y, foe.getZ(), 3, 0.25, 0.1, 0.25, 0.02);
						}
						foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
						foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
						dealMobPathDamage(mob, foe, heavyDmg * 1.15F, true);
						if (++count >= 4) {
							break;
						}
					}
					level.playSound(null, mob.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.85F, 1.35F);
				} else if (route == PathRoute.BING_XIULUO) {
					// 【扼雷指 · 冥轮血斩】：猩红电弧贯敌 + 巨额嗜血续航
					for (LivingEntity foe : foes) {
						dealMobPathDamage(mob, foe, heavyDmg * 1.25F, true);
						level.sendParticles(ParticleTypes.ELECTRIC_SPARK, foe.getX(), foe.getY() + 1.2, foe.getZ(), 14, 0.45, 0.6, 0.45, 0.1);
						level.sendParticles(ParticleTypes.CRIMSON_SPORE, foe.getX(), foe.getY() + 1.0, foe.getZ(), 12, 0.5, 0.5, 0.5, 0.06);
					}
					mob.heal(10.0F + tier * 1.8F);
					level.playSound(null, mob.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.NEUTRAL, 0.7F, 1.4F);
				} else if (route == PathRoute.BING_ZHIGE) {
					// 【止戈镇武 · 万兵伏首】：大幅削弱敌群攻击并给全村守军加抗性护盾
					for (LivingEntity foe : foes) {
						foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 3));
						foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 2));
						Vec3 push = foe.position().subtract(mob.position()).normalize().scale(1.1D);
						foe.push(push.x, 0.35D, push.z);
						dealMobPathDamage(mob, foe, heavyDmg * 0.95F, true);
					}
					for (LivingEntity ally : findNearbyAllies(level, mob, 12.0D)) {
						ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
					}
					level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + 1.4, mob.getZ(), 28, 3.0, 0.8, 3.0, 0.05);
					level.playSound(null, mob.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.NEUTRAL, 0.8F, 1.2F);
				} else {
					// 【万御巨手 / 天狼锋丝】：强力疾掠重斩横扫敌群
					Vec3 dash = target.position().subtract(mob.position()).normalize().scale(0.85D);
					mob.push(dash.x, 0.18D, dash.z);
					for (LivingEntity foe : foes) {
						dealMobPathDamage(mob, foe, heavyDmg * 1.20F, false);
						foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
						level.sendParticles(ParticleTypes.SWEEP_ATTACK, foe.getX(), foe.getY() + 1.1, foe.getZ(), 3, 0.3, 0.3, 0.3, 0.0);
					}
					level.playSound(null, mob.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 1.0F, 0.8F);
				}
			}
			case LI -> {
				// 【撼岳神拳 · 山岳崩裂】：无损方块重锤震地，将 9.5 格内全部敌怪掀飞至高空
				for (LivingEntity foe : foes) {
					Vec3 blast = foe.position().subtract(mob.position()).normalize().scale(1.05D);
					foe.push(blast.x, 0.82D, blast.z);
					dealMobPathDamage(mob, foe, heavyDmg * 1.28F, false);
				}
				level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, mob.getX(), mob.getY() + 0.6, mob.getZ(), 1, 0, 0, 0, 0);
				level.playSound(null, mob.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.9F, 0.95F);
			}
			case HUANG -> {
				if (route == PathRoute.HUANG_TIANSI) {
					// 【九霄神雷】：同时劈落最多 3 道无火视觉神雷震杀敌群
					int bolts = 0;
					for (LivingEntity foe : foes) {
						LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
						if (bolt != null) {
							bolt.moveTo(foe.getX(), foe.getY(), foe.getZ());
							bolt.setVisualOnly(true);
							level.addFreshEntity(bolt);
						}
						dealMobPathDamage(mob, foe, heavyDmg * 1.20F, true);
						foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
						if (++bolts >= 3) {
							break;
						}
					}
				} else {
					// 【厚土不灭】：全村护盾 + 震退敌群
					mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
					mob.setAbsorptionAmount(Math.min(20.0F, mob.getAbsorptionAmount() + 8.0F));
					for (LivingEntity ally : findNearbyAllies(level, mob, 12.0D)) {
						ally.heal(6.0F);
						ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1));
					}
					for (LivingEntity foe : foes) {
						Vec3 knock = foe.position().subtract(mob.position()).normalize().scale(1.15D);
						foe.push(knock.x, 0.45D, knock.z);
						dealMobPathDamage(mob, foe, heavyDmg, false);
					}
					level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + 1.0, mob.getZ(), 24, 2.5, 0.8, 2.5, 0.05);
				}
			}
			case QIAO -> {
				if (route == PathRoute.QIAO_HUOSHEN) {
					// 【百工火域 · 五连爆裂机弩】：专为防空拦截骨鹰与电光飞鱼
					Vec3 origin = mob.getEyePosition();
					Vec3 baseDir = target.getEyePosition().subtract(origin).normalize();
					for (int i = -2; i <= 2; i++) {
						double yaw = i * 0.08D;
						double dx = baseDir.x * Math.cos(yaw) - baseDir.z * Math.sin(yaw);
						double dz = baseDir.x * Math.sin(yaw) + baseDir.z * Math.cos(yaw);
						Arrow arrow = new Arrow(level, mob, new ItemStack(Items.ARROW), null);
						arrow.setPos(origin.x, origin.y, origin.z);
						arrow.shoot(dx, baseDir.y, dz, 2.7F, 1.0F);
						arrow.setBaseDamage(4.5D + tier * 0.85D);
						arrow.igniteForSeconds(4.0F);
						arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
						level.addFreshEntity(arrow);
					}
					level.playSound(null, mob.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.NEUTRAL, 1.0F, 0.9F);
				} else {
					// 【缝合铁壁】：强力修补铁躯 + 护盾 + 钢丝震荡
					mob.heal(16.0F + tier * 1.5F);
					mob.setAbsorptionAmount(Math.min(24.0F, mob.getAbsorptionAmount() + 10.0F));
					for (LivingEntity foe : foes) {
						foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
						dealMobPathDamage(mob, foe, heavyDmg, true);
					}
					level.playSound(null, mob.blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.NEUTRAL, 1.0F, 1.0F);
				}
			}
			case YI -> {
				// 【弥留/针语/血屠】重装执法医护：高额群奶全村与玩家，血屠额外重创敌群
				float healAmt = 10.0F + tier * 1.4F;
				mob.heal(healAmt);
				for (LivingEntity ally : findNearbyAllies(level, mob, 12.0D)) {
					ally.heal(healAmt);
					ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
					ally.removeEffect(MobEffects.POISON);
					ally.removeEffect(MobEffects.WITHER);
					level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + ally.getBbHeight() + 0.3, ally.getZ(), 5, 0.4, 0.3, 0.4, 0.02);
				}
				if (route == PathRoute.YI_XUETU || route == PathRoute.YI_ZHENYU) {
					for (LivingEntity foe : foes) {
						dealMobPathDamage(mob, foe, heavyDmg * (route == PathRoute.YI_XUETU ? 1.25F : 0.95F), true);
					}
				}
			}
			default -> {
				// 其余神道执法官：双倍范围与威力的强化秘技
				triggerMobSecretSkill(level, mob, route, tier, target);
				for (LivingEntity foe : foes) {
					if (foe != target) {
						dealMobPathDamage(mob, foe, heavyDmg * 0.75F, true);
					}
				}
			}
		}
	}

	/** 铁傀儡·执法官 9 格全威力四阶领域展开 */
	private static void triggerEnforcerDomainPulse(ServerLevel level, Mob mob, PathRoute route, int tier, LivingEntity primaryTarget) {
		double radius = tier >= 7 ? 10.5D : 9.0D;
		ParticleOptions ringParticle = particleForPath(route.path());
		int points = 40;
		for (int i = 0; i < points; i++) {
			double angle = (Math.PI * 2.0D * i) / points;
			double px = mob.getX() + Math.cos(angle) * radius;
			double pz = mob.getZ() + Math.sin(angle) * radius;
			level.sendParticles(ringParticle, px, mob.getY() + 0.3D, pz, 1, 0.04, 0.15, 0.04, 0.01);
		}
		level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + 2.0D, mob.getZ(), 18, 0.7, 1.0, 0.7, 0.12);
		level.playSound(null, mob.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.85F, 1.2F);

		AABB area = mob.getBoundingBox().inflate(radius, 4.0D, radius);
		PathRoute.DomainStyle domain = route.domainStyle();

		if (domain == PathRoute.DomainStyle.LINGERING_REALM) {
			float heal = 12.0F + tier * 1.5F;
			mob.heal(heal);
			mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1));
			for (LivingEntity ally : findNearbyAllies(level, mob, radius)) {
				ally.heal(heal);
				ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
				ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1));
				ally.removeEffect(MobEffects.POISON);
				ally.removeEffect(MobEffects.WITHER);
			}
			return;
		}

		float domainDmg = 6.0F + (tier - 3) * 2.0F;
		for (LivingEntity foe : findHostileTargetsInBox(level, mob, area, primaryTarget)) {
			foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
			foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
			if (domain == PathRoute.DomainStyle.MAOHUA_TIME_GAP || domain == PathRoute.DomainStyle.QUNCHANG_FREEZE) {
				foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 6));
				foe.setDeltaMovement(0.0, Math.min(0.0, foe.getDeltaMovement().y), 0.0);
			}
			dealMobPathDamage(mob, foe, domainDmg, true);
		}
	}

	/** 六阶及以上铁傀儡执法官残血绝境霸体：自救回血 + 震开围攻敌群 */
	private static void triggerEnforcerLastStand(ServerLevel level, Mob mob, PathRoute route, int tier) {
		mob.heal(mob.getMaxHealth() * 0.25F);
		mob.setAbsorptionAmount(Math.max(mob.getAbsorptionAmount(), 18.0F + tier * 2.0F));
		mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 140, 2));
		mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 1));
		level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, mob.getX(), mob.getY() + 1.6, mob.getZ(), 36, 1.0, 1.2, 1.0, 0.25);
		level.playSound(null, mob.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.NEUTRAL, 0.9F, 0.9F);
		AABB area = mob.getBoundingBox().inflate(8.0D, 3.0D, 8.0D);
		for (LivingEntity foe : findHostileTargetsInBox(level, mob, area, mob.getTarget())) {
			Vec3 push = foe.position().subtract(mob.position()).normalize().scale(1.3D);
			foe.push(push.x, 0.5D, push.z);
			dealMobPathDamage(mob, foe, 8.0F + tier * 1.5F, true);
		}
	}

	/** 四阶及以上觉醒生物的精简粒子领域脉动 */
	private static void triggerMobDomainPulse(ServerLevel level, Mob mob, PathRoute route, int tier, LivingEntity primaryTarget) {
		double radius = tier >= 7 ? 7.0D : 5.5D;
		ParticleOptions ringParticle = particleForPath(route.path());
		int points = 24;
		for (int i = 0; i < points; i++) {
			double angle = (Math.PI * 2.0D * i) / points;
			double px = mob.getX() + Math.cos(angle) * radius;
			double pz = mob.getZ() + Math.sin(angle) * radius;
			level.sendParticles(ringParticle, px, mob.getY() + 0.25D, pz, 1, 0.02, 0.08, 0.02, 0.01);
		}
		level.playSound(null, mob.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.45F, 1.4F);

		AABB area = mob.getBoundingBox().inflate(radius, 3.0D, radius);
		PathRoute.DomainStyle domain = route.domainStyle();

		// 原著【弥留之国】：定桩无杀伤力，赋予域内友军（含友好村民身边的玩家）回血与抗性
		if (domain == PathRoute.DomainStyle.LINGERING_REALM) {
			float heal = 4.0F + tier * 0.9F;
			mob.heal(heal);
			mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));
			for (LivingEntity ally : findNearbyAllies(level, mob, radius)) {
				ally.heal(heal);
				ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1));
				ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0));
			}
			return;
		}

		float domainDmg = 2.5F + (tier - 3) * 1.1F;
		List<LivingEntity> foes = findHostileTargetsInBox(level, mob, area, primaryTarget);
		for (LivingEntity foe : foes) {
			if (domain == PathRoute.DomainStyle.MAOHUA_TIME_GAP || domain == PathRoute.DomainStyle.QUNCHANG_FREEZE) {
				// 【卯花时刻 / 群娼】：短暂冻结敌方行动
				foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 5));
				foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 55, 1));
				foe.setDeltaMovement(0.0, Math.min(0.0, foe.getDeltaMovement().y), 0.0);
				dealMobPathDamage(mob, foe, domainDmg * 0.8F, true);
			} else if (domain == PathRoute.DomainStyle.MOUNTAIN_PRESSURE || domain == PathRoute.DomainStyle.ZHIGE_DOMAIN) {
				foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 2));
				foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 1));
				dealMobPathDamage(mob, foe, domainDmg, false);
			} else if (domain == PathRoute.DomainStyle.MIASMA_DOMAIN || domain == PathRoute.DomainStyle.SPIRIT_ALTAR) {
				foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
				dealMobPathDamage(mob, foe, domainDmg, true);
			} else {
				dealMobPathDamage(mob, foe, domainDmg, true);
			}
		}
	}

	private static List<LivingEntity> findNearbyAllies(ServerLevel level, Mob mob, double radius) {
		AABB box = mob.getBoundingBox().inflate(radius, 3.0D, radius);
		boolean isMonster = mob instanceof Enemy;
		return level.getEntitiesOfClass(LivingEntity.class, box, e -> {
			if (e == mob || !e.isAlive()) {
				return false;
			}
			if (isMonster) {
				return e instanceof Enemy;
			}
			return (e instanceof AbstractVillager || e instanceof AbstractGolem || e instanceof Player)
					&& mob.getLastHurtByMob() != e;
		});
	}

	private static List<LivingEntity> findHostileTargetsInBox(ServerLevel level, Mob mob, AABB box, LivingEntity primaryTarget) {
		boolean isMonster = mob instanceof Enemy;
		return level.getEntitiesOfClass(LivingEntity.class, box, e -> {
			if (e == mob || !e.isAlive()) {
				return false;
			}
			if (e instanceof Player p && (p.isCreative() || p.isSpectator())) {
				return false;
			}
			if (e == primaryTarget) {
				return true;
			}
			if (isMonster) {
				return e instanceof Player || e instanceof AbstractVillager || e instanceof AbstractGolem;
			}
			return e instanceof Enemy;
		});
	}

	// =========================================================================
	// 4. 命中被动、因果反震与击杀回馈（经验 + 对应神道熟练度）
	// =========================================================================

	private static void onAfterDamage(LivingEntity victim, DamageSource source, float baseDamage, float damageTaken, boolean blocked) {
		if (IN_EXTRA_DAMAGE.get() || damageTaken <= 0.1F || !victim.isAlive()) {
			return;
		}
		// 攻击方为觉醒生物：附带神道命中被动
		if (source.getEntity() instanceof Mob attacker && attacker != victim && attacker.isAlive()) {
			MobPathData atkData = PathAttachments.getMobPath(attacker);
			if (atkData.isAwakened() && atkData.route() != null) {
				int tier = atkData.tier();
				switch (atkData.route().passiveTrait()) {
					case BLOOD_LIFESTEAL, DEATH_DEFY_REBIRTH, KILL_SIPHON, CHARM_LEECH ->
							attacker.heal(Math.min(6.0F, damageTaken * (0.14F + tier * 0.02F)));
					case ARMOR_SHRED, UNSTOPPABLE_FORCE ->
							dealMobPathDamage(attacker, victim, 0.8F + tier * 0.45F, true);
					case POISON_IMMUNE_LEECH, VENOM_AND_HEAL ->
							victim.addEffect(new MobEffectInstance(MobEffects.POISON, 60, tier >= 6 ? 1 : 0));
					case SILK_BLEED, FREEZE_CRIT ->
							victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
					default -> {
					}
				}
			}
		}

		// 受击方为觉醒生物：卜·锦囊 / 兵·止戈 / 巧道反震因果伤害
		if (victim instanceof Mob defender && source.getEntity() instanceof LivingEntity striker && striker != defender && striker.isAlive()) {
			MobPathData defData = PathAttachments.getMobPath(defender);
			if (defData.isAwakened() && defData.route() != null) {
				PathRoute.PassiveTrait trait = defData.route().passiveTrait();
				if (trait == PathRoute.PassiveTrait.KARMA_COUNTER || trait == PathRoute.PassiveTrait.CRAFT_REPAIR_THORNS) {
					float reflect = Math.min(8.0F, damageTaken * (0.18F + defData.tier() * 0.025F));
					dealMobPathDamage(defender, striker, reflect, true);
					if (defender.level() instanceof ServerLevel sl) {
						sl.sendParticles(ParticleTypes.ENCHANTED_HIT,
								striker.getX(), striker.getY() + 1.0, striker.getZ(), 6, 0.3, 0.4, 0.3, 0.06);
					}
				}
			}
		}
	}

	private static void onAfterDeath(LivingEntity entity, DamageSource source) {
		SKILL_COOLDOWN.remove(entity.getUUID());
		DOMAIN_COOLDOWN.remove(entity.getUUID());
		LAST_STAND_COOLDOWN.remove(entity.getUUID());

		if (!(entity instanceof Mob mob) || !(mob instanceof Enemy)) {
			return;
		}
		MobPathData data = PathAttachments.getMobPath(mob);
		if (!data.isAwakened() || data.route() == null) {
			return;
		}
		if (!(source.getEntity() instanceof ServerPlayer killer)) {
			return;
		}

		int tier = data.tier();
		PathRoute route = data.route();
		PathType path = route.path();

		// 击杀觉醒敌怪给予额外经验与少量对应神道熟练度
		killer.giveExperiencePoints(tier * 8);
		int profGain = Math.min(12, 2 + tier);
		PathProficiency.gain(killer, path, profGain);

		if (tier >= 4) {
			killer.displayClientMessage(
					Component.translatable("message.xishen.mob_path.slain",
							Component.translatable(path.translationKey()),
							route.zhName(),
							data.tierLabelZh(),
							profGain).withStyle(tier >= 7 ? ChatFormatting.GOLD : ChatFormatting.AQUA),
					true);
		}
	}

	private static void dealMobPathDamage(Mob attacker, LivingEntity target, float amount, boolean magic) {
		if (amount <= 0.05F || !target.isAlive() || target == attacker) {
			return;
		}
		boolean prev = IN_EXTRA_DAMAGE.get();
		IN_EXTRA_DAMAGE.set(true);
		try {
			DamageSource ds = magic
					? attacker.damageSources().indirectMagic(attacker, attacker)
					: attacker.damageSources().mobAttack(attacker);
			target.hurt(ds, amount);
		} finally {
			IN_EXTRA_DAMAGE.set(prev);
		}
	}

	private static void removeModifier(Mob mob, Holder<Attribute> attr, ResourceLocation id) {
		AttributeInstance inst = mob.getAttribute(attr);
		if (inst != null) {
			inst.removeModifier(id);
		}
	}

	private static void addPermanent(Mob mob, Holder<Attribute> attr, ResourceLocation id,
			double amount, AttributeModifier.Operation op) {
		if (Math.abs(amount) < 1e-4) {
			return;
		}
		AttributeInstance inst = mob.getAttribute(attr);
		if (inst != null) {
			inst.addPermanentModifier(new AttributeModifier(id, amount, op));
		}
	}

	private static double round1(double v) {
		return Math.round(v * 10.0D) / 10.0D;
	}

	private static double round2(double v) {
		return Math.round(v * 100.0D) / 100.0D;
	}
}
