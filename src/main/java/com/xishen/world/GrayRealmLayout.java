package com.xishen.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 一个世界里灰界区域的实际布局：区域位置、半径、边界扰动与平滑过渡权重。
 *
 * <p>生成规则：
 * <ul>
 *   <li>每个世界按种子随机摆放，单个区域是一整块连通的变形圆盘，不会碎裂</li>
 *   <li>区域之间始终保留灰雾带空隙，且所有区域完整落在 {@link GrayRealmRegions#WORLD_RADIUS} 以内</li>
 *   <li>禁忌之海永远以 (0, 0) 为中心</li>
 *   <li>区域边缘提供连续过渡权重（{@link RegionSample#interiorWeight}），消除区域与灰雾带之间的硬断崖</li>
 * </ul>
 *
 * <p>不可变对象，可安全在多线程区块生成与服务端 tick 间共享。
 */
public final class GrayRealmLayout {
	/** 边界噪声最大振幅（±24%） */
	private static final double BOUNDARY_WOBBLE = 0.24;

	/** 布局里的一块区域 */
	public record PlacedRegion(String id, double centerX, double centerZ, double radius) {
	}

	/**
	 * 某一点对区域的归属与过渡权重采样。
	 *
	 * @param region         所在区域；若在灰雾带/边界则为 null
	 * @param normalizedDist 噪声扰动后的归一化距离（<1 表示在区域内）
	 * @param interiorWeight 区域内部融合权重：边界处(d=1.0)平滑为 0，深入区域(d≤0.76)平滑为 1
	 */
	public record RegionSample(PlacedRegion region, double normalizedDist, double interiorWeight) {
		public static final RegionSample NONE = new RegionSample(null, Double.POSITIVE_INFINITY, 0.0);

		public String regionId() {
			return this.region == null ? null : this.region.id();
		}
	}

	/** 风暴孤岛高空浮岛基准海拔（原著第 1097/1396 章：灰界天穹中的思灾领地） */
	public static final int STORM_ISLE_Y = 152;

	private final List<PlacedRegion> regions;
	private final PlacedRegion stormIsle;
	private final long worldSeed;
	private final long noiseSeed;

	private GrayRealmLayout(List<PlacedRegion> regions, PlacedRegion stormIsle, long worldSeed, long noiseSeed) {
		this.regions = List.copyOf(regions);
		this.stormIsle = stormIsle;
		this.worldSeed = worldSeed;
		this.noiseSeed = noiseSeed;
	}

	public List<PlacedRegion> regions() {
		return this.regions;
	}

	/** 返回思灾栖身的空中浮岛「风暴孤岛」位置（不占地面 5 大区域版图） */
	public PlacedRegion stormIsle() {
		return this.stormIsle;
	}

	public long worldSeed() {
		return this.worldSeed;
	}

	public long noiseSeed() {
		return this.noiseSeed;
	}

	/** 按世界种子生成布局 */
	public static GrayRealmLayout generate(long seed) {
		Random random = new Random(seed);
		List<PlacedRegion> placed = new ArrayList<>();

		List<GrayRealmRegions.Spec> specs = GrayRealmRegions.SPECS;
		int freeCount = 0;
		for (GrayRealmRegions.Spec spec : specs) {
			if (!spec.pinnedAtOrigin()) {
				freeCount++;
			}
		}

		// 给整体环分布加一个世界级随机偏转，避免每个世界区域方位近似
		double globalRotation = random.nextDouble() * Math.PI * 2.0;

		int freeIndex = 0;
		for (GrayRealmRegions.Spec spec : specs) {
			double radius = spec.radiusMin() + random.nextDouble() * (spec.radiusMax() - spec.radiusMin());
			double cx;
			double cz;
			if (spec.pinnedAtOrigin()) {
				cx = 0.0;
				cz = 0.0;
			} else {
				double baseAngle = globalRotation + (Math.PI * 2.0) * freeIndex / Math.max(1, freeCount)
						+ (random.nextDouble() - 0.5) * 0.45;
				double maxEffectiveRadius = radius * (1.0 + BOUNDARY_WOBBLE);
				// 保证即便边界向外凸出 24%，区域也不会越过 WORLD_RADIUS 误入致死边界灰雾带
				double maxSafeRing = GrayRealmRegions.WORLD_RADIUS - maxEffectiveRadius - 90.0;
				double minSafeRing = Math.min(GrayRealmRegions.RING_MIN, maxSafeRing);
				double desiredRing = GrayRealmRegions.RING_MIN
						+ random.nextDouble() * (GrayRealmRegions.RING_MAX - GrayRealmRegions.RING_MIN);
				double ring = Math.max(minSafeRing, Math.min(desiredRing, maxSafeRing));

				double angle = baseAngle;
				cx = Math.cos(angle) * ring;
				cz = Math.sin(angle) * ring;
				for (int attempt = 0; attempt < 32; attempt++) {
					if (!collides(placed, cx, cz, radius)) {
						break;
					}
					angle = baseAngle + (attempt + 1) * 0.21;
					double tryRing = Math.max(minSafeRing, Math.min(maxSafeRing,
							ring + ((attempt % 3) - 1) * 80.0));
					cx = Math.cos(angle) * tryRing;
					cz = Math.sin(angle) * tryRing;
				}
				freeIndex++;
			}
			placed.add(new PlacedRegion(spec.id(), cx, cz, radius));
		}

		long nSeed = seed * 0x9E3779B97F4A7C15L + 0x1234_5678_9ABC_DEF0L;
		// 在灰雾带高空选一处不压在地面五大区域正上方的浮岛坐标作为「风暴孤岛」（思灾领地）
		double isleRadius = 42.0;
		double isleAngle = globalRotation + Math.PI * 0.65;
		double isleX = Math.cos(isleAngle) * 1220.0;
		double isleZ = Math.sin(isleAngle) * 1220.0;
		for (int attempt = 0; attempt < 24; attempt++) {
			double tryAng = isleAngle + attempt * 0.27;
			double tryRing = 1120.0 + (attempt % 4) * 110.0;
			double tx = Math.cos(tryAng) * tryRing;
			double tz = Math.sin(tryAng) * tryRing;
			if (!collides(placed, tx, tz, isleRadius + 60.0)) {
				isleX = tx;
				isleZ = tz;
				break;
			}
		}
		PlacedRegion stormIsle = new PlacedRegion("storm_isle", isleX, isleZ, isleRadius);
		return new GrayRealmLayout(placed, stormIsle, seed, nSeed);
	}

	/** 碰撞检测（计入 ±24% 边界扰动，确保两区域外凸耳也不会粘连） */
	private static boolean collides(List<PlacedRegion> placed, double cx, double cz, double radius) {
		double inflate = 1.0 + BOUNDARY_WOBBLE;
		for (PlacedRegion other : placed) {
			double minDistance = (radius + other.radius()) * inflate + GrayRealmRegions.REGION_GAP * 0.45;
			if (Math.hypot(cx - other.centerX(), cz - other.centerZ()) < minDistance) {
				return true;
			}
		}
		return false;
	}

	/** 按 id 查找布局里的区域（含高空风暴孤岛） */
	public PlacedRegion regionById(String id) {
		if ("storm_isle".equals(id)) {
			return this.stormIsle;
		}
		for (PlacedRegion region : this.regions) {
			if (region.id().equals(id)) {
				return region;
			}
		}
		return null;
	}

	/** 判断给定三维坐标是否位于高空风暴孤岛范围内 */
	public boolean isOnStormIsle(double x, double y, double z) {
		if (y < STORM_ISLE_Y - 30.0) {
			return false;
		}
		return Math.hypot(x - this.stormIsle.centerX(), z - this.stormIsle.centerZ()) <= this.stormIsle.radius() + 14.0;
	}

	/** 采样某点的区域归属与边缘融合权重 */
	public RegionSample sampleRegion(double x, double z) {
		PlacedRegion best = null;
		double bestScore = 1.0;
		for (PlacedRegion region : this.regions) {
			double score = normalizedDistance(region, x, z);
			if (score < bestScore) {
				bestScore = score;
				best = region;
			}
		}
		if (best == null) {
			return RegionSample.NONE;
		}
		// 边界 d=1.0 处权重为 0，深入区域至 d<=0.76 时平滑达到 1.0
		double weight = GrayRealmNoise.smoothstep(1.0, 0.76, bestScore);
		return new RegionSample(best, bestScore, weight);
	}

	/** 该点属于哪个区域；不属于任何区域返回 null */
	public String regionIdAt(double x, double z) {
		return sampleRegion(x, z).regionId();
	}

	/** 归一化距离：< 1 表示在区域内；低频多倍频噪声使边界呈自然曲线 */
	public double normalizedDistance(PlacedRegion region, double x, double z) {
		double dx = x - region.centerX();
		double dz = z - region.centerZ();
		double distance = Math.hypot(dx, dz);
		double wobble = boundaryWobble(region, x, z);
		return distance / (region.radius() * wobble);
	}

	private double boundaryWobble(PlacedRegion region, double x, double z) {
		long regSeed = this.noiseSeed ^ (region.id().hashCode() * 0x9E3779B97F4A7C15L);
		double n = GrayRealmNoise.fbm2(regSeed, x * 0.0017, z * 0.0017, 3);
		return 1.0 + BOUNDARY_WOBBLE * n;
	}

	/** 到最近区域边界的大致距离（在区域内为 0） */
	public double distanceToNearestRegion(double x, double z) {
		double best = Double.MAX_VALUE;
		for (PlacedRegion region : this.regions) {
			double effectiveRadius = region.radius() * boundaryWobble(region, x, z);
			double d = Math.max(0.0, Math.hypot(x - region.centerX(), z - region.centerZ()) - effectiveRadius);
			best = Math.min(best, d);
		}
		return best;
	}

	public static double distanceFromCenter(double x, double z) {
		return Math.hypot(x, z);
	}

	/** 灰蚀等级：区域 0；灰雾带 1~3；边界 4~8 */
	public int erosionLevel(double x, double z) {
		if (regionIdAt(x, z) != null) {
			return 0;
		}
		double fromCenter = distanceFromCenter(x, z);
		if (fromCenter <= GrayRealmRegions.WORLD_RADIUS) {
			return 1 + (int) Math.min(2, distanceToNearestRegion(x, z) / GrayRealmRegions.FOG_LEVEL_STEP);
		}
		double beyond = fromCenter - GrayRealmRegions.WORLD_RADIUS;
		return 4 + (int) Math.min(4, beyond / GrayRealmRegions.EDGE_LEVEL_STEP);
	}
}
