package com.xishen.world;

import com.xishen.block.XishenBlocks;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 灰界统一地形采样器：{@code fillFromNoise}、{@code buildSurface}、{@code getBaseHeight}
 * 与 {@code getBaseColumn} 全部共享这里的高度、水面与岩层计算，保证区块间无缝衔接且高度图精准。
 *
 * <p>各区域地貌特色（全黑白灰基调，仅保留鬼嘲深渊暗红氛围与苦肉浊林血肉树木）：
 * <ul>
 *   <li><b>灰雾带 / 边界灰雾带</b>：微起伏的灰烬荒原、浅干涸洼地与零星露石；超出世界半径后地貌渐趋裂碎暗沉</li>
 *   <li><b>禁忌之海</b>：经砾石海岸平滑过渡入海，含海棚、深海沟、域扭曲群岛与尖峭海蚀柱</li>
 *   <li><b>鬼嘲深渊</b>：抬升的裂崖台地、蜿蜒主大峡谷与 2~3 条分叉支裂隙、不规则岩阶与谷底暗红积水池</li>
 *   <li><b>苦肉浊林</b>：起伏泥泞林丘与低洼黑水潭交错，为多层血肉林留出林间空隙与水岸</li>
 *   <li><b>叹息旷野</b>：风蚀长坡、柔和阶地、蜿蜒干涸风蚀沟壑与孤立风化岩峰</li>
 *   <li><b>虚妄山脉</b>：域扭曲脊状多分形高山、刀锋山脊、高山垭口与坡度/海拔分层岩壁与碎石坡</li>
 * </ul>
 */
public final class GrayRealmTerrain {
	public static final int SEA_LEVEL = 96;
	public static final int MIN_Y = -64;
	public static final int MAX_Y = 320;

	/**
	 * 单列地形采样结果。
	 *
	 * @param surfaceY       实心陆地/海底的顶面 Y
	 * @param waterY         水面 Y（若无积水则 <= surfaceY）
	 * @param regionId       所属区域 id，灰雾带/边界为 null
	 * @param interiorWeight 区域内部融合权重（0=边缘，1=核心）
	 * @param featureHint    区域专属辅助信号（如鬼嘲深渊峡谷深度占比、海蚀柱强度、沟壑深度等）
	 */
	public record Column(int surfaceY, int waterY, String regionId, double interiorWeight, double featureHint) {
		public int topY() {
			return Math.max(this.surfaceY, this.waterY);
		}
	}

	private GrayRealmTerrain() {
	}

	/** 采样世界坐标 (x, z) 的完整地形列参数 */
	public static Column sampleColumn(GrayRealmLayout layout, int x, int z) {
		long seed = layout.noiseSeed();
		double fogH = fogHeight(seed, x, z);

		GrayRealmLayout.RegionSample sample = layout.sampleRegion(x, z);
		GrayRealmLayout.PlacedRegion region = sample.region();
		if (region == null) {
			int surface = clampY((int) Math.round(fogH));
			return new Column(surface, MIN_Y - 1, null, 0.0, 0.0);
		}

		double w = sample.interiorWeight();
		String id = region.id();

		return switch (id) {
			case "forbidden_sea" -> sampleForbiddenSea(seed, region, sample.normalizedDist(), w, fogH, x, z);
			case "ghost_abyss" -> sampleGhostAbyss(seed, region, sample.normalizedDist(), w, fogH, x, z);
			case "rot_forest" -> sampleRotForest(seed, w, fogH, x, z);
			case "sigh_plain" -> sampleSighPlain(seed, w, fogH, x, z);
			case "vain_range" -> sampleVainRange(seed, w, fogH, x, z);
			default -> new Column(clampY((int) Math.round(fogH)), MIN_Y - 1, id, w, 0.0);
		};
	}

	/** 灰雾带与边界灰雾带基准高度：不再是死板的纯平，而是荒芜微起伏的灰烬原野 */
	private static double fogHeight(long seed, int x, int z) {
		double broad = GrayRealmNoise.warpedFbm2(seed ^ 0x1011L, x * 0.0055, z * 0.0055, 0.55, 0.45, 3);
		double ripple = GrayRealmNoise.fbm2(seed ^ 0x1022L, x * 0.022, z * 0.022, 2);
		double h = SEA_LEVEL + 1.5 + broad * 3.4 + ripple * 0.85;

		// 浅干涸洼地（偶尔微微凹陷 1~2.5 格）
		double basin = GrayRealmNoise.fbm2(seed ^ 0x1033L, x * 0.011, z * 0.011, 2);
		if (basin < -0.35) {
			h -= GrayRealmNoise.smoothstep(-0.35, -0.75, basin) * 2.6;
		}

		// 越过 WORLD_RADIUS 进入边界灰雾带：地貌逐渐破碎暗沉，形成明显视觉警示
		double fromCenter = GrayRealmLayout.distanceFromCenter(x, z);
		if (fromCenter > GrayRealmRegions.WORLD_RADIUS) {
			double edgeFactor = GrayRealmNoise.smoothstep(
					GrayRealmRegions.WORLD_RADIUS, GrayRealmRegions.WORLD_RADIUS + 260.0, fromCenter);
			double crag = (GrayRealmNoise.ridged2(seed ^ 0x1044L, x * 0.024, z * 0.024, 3) - 0.45) * 9.0;
			h += edgeFactor * crag;
		}
		return h;
	}

	/** 禁忌之海：平缓砾石海岸 -> 浅海棚 -> 深海盆地/海沟 + 域扭曲群岛 + 尖峭海蚀柱 */
	private static Column sampleForbiddenSea(long seed, GrayRealmLayout.PlacedRegion region,
			double normDist, double w, double fogH, int x, int z) {
		// 1) 海岸平滑下潜：normDist=1.0 时在岸上(fogH)，到 0.82 时下潜到深海基线
		double basinWeight = GrayRealmNoise.smoothstep(0.99, 0.78, normDist);

		// 海底大起伏（y=42..68）
		double seabedNoise = GrayRealmNoise.warpedFbm2(seed ^ 0x2011L, x * 0.0045, z * 0.0045, 0.5, 0.55, 3);
		double seabed = SEA_LEVEL - 42.0 + seabedNoise * 13.0;

		// 深海裂谷沟槽（最深下切到 y≈22）
		double trenchRaw = Math.abs(GrayRealmNoise.warpedFbm2(seed ^ 0x2022L, x * 0.0038, z * 0.0038, 0.6, 0.65, 2));
		double trench = 1.0 - GrayRealmNoise.smoothstep(0.0, 0.14, trenchRaw);
		seabed -= trench * 22.0;

		// 2) 零星荒岛（离外岸留出开阔水道，在 normDist < 0.80 才允许浮出水面）
		double openSeaMask = GrayRealmNoise.smoothstep(0.84, 0.62, normDist);
		double islandField = GrayRealmNoise.warpedFbm2(seed ^ 0x2033L, x * 0.0072, z * 0.0072, 0.5, 0.6, 4);
		double islandHeight = 0.0;
		if (islandField > 0.14 && openSeaMask > 0.0) {
			double t = GrayRealmNoise.smoothstep(0.14, 0.50, islandField);
			// 岛屿缓慢抬升形成砾石滩 -> 荒岩丘（海面以上 2~24 格）
			double peak = GrayRealmNoise.ridged2(seed ^ 0x2044L, x * 0.02, z * 0.02, 2);
			islandHeight = openSeaMask * (t * 58.0 + t * t * peak * 24.0);
		}

		// 3) 戏剧性海蚀柱 / 黑色孤礁（Voronoi 细胞尖峰，刺破海面形成海面奇景）
		double stackMask = GrayRealmNoise.smoothstep(0.86, 0.58, normDist)
				* GrayRealmNoise.smoothstep(0.05, 0.36,
						GrayRealmNoise.fbm2(seed ^ 0x2055L, x * 0.0045, z * 0.0045, 2));
		double stackHint = 0.0;
		if (stackMask > 0.01) {
			double f1 = GrayRealmNoise.voronoiF1(seed ^ 0x2066L, x * 0.014, z * 0.014);
			if (f1 < 0.25) {
				double spire = Math.pow(1.0 - f1 / 0.25, 1.35);
				double detail = 0.8 + 0.3 * GrayRealmNoise.noise2(seed ^ 0x2077L, x * 0.08, z * 0.08);
				stackHint = spire * stackMask;
				double stackTop = SEA_LEVEL + 4.0 + spire * stackMask * 28.0 * detail;
				islandHeight = Math.max(islandHeight, Math.max(0.0, stackTop - seabed));
			}
		}

		double seaTarget = seabed + islandHeight;
		double h = GrayRealmNoise.lerp(fogH, seaTarget, basinWeight);
		int surface = clampY((int) Math.round(h));
		int waterY = surface < SEA_LEVEL ? SEA_LEVEL : MIN_Y - 1;
		return new Column(surface, waterY, region.id(), w, stackHint);
	}

	/** 鬼嘲深渊：抬升裂崖台地 + 蜿蜒主峡谷 + 分叉支裂隙 + 自然岩阶 + 谷底暗红浅池 */
	private static Column sampleGhostAbyss(long seed, GrayRealmLayout.PlacedRegion region,
			double normDist, double w, double fogH, int x, int z) {
		double dx = x - region.centerX();
		double dz = z - region.centerZ();
		double radius = region.radius();

		// 主峡谷走向（每世界每区域固定）
		double angle = GrayRealmNoise.hash01(seed ^ 0x3011L, (int) region.centerX(), (int) region.centerZ()) * Math.PI;
		double ux = Math.cos(angle);
		double uz = Math.sin(angle);
		double along = dx * ux + dz * uz;
		double perp = -dx * uz + dz * ux;

		// 区域外围逐渐抬升成破碎黑岩台地（+2..+18 格）
		double rimRelief = GrayRealmNoise.warpedFbm2(seed ^ 0x3022L, x * 0.012, z * 0.012, 0.5, 0.5, 3) * 6.5
				+ GrayRealmNoise.ridged2(seed ^ 0x3033L, x * 0.025, z * 0.025, 2) * 5.0;
		double plateau = fogH + w * (7.5 + rimRelief);

		// 主峡谷中心线摆动 + 宽窄变化
		double wobble = GrayRealmNoise.fbm2(seed ^ 0x3044L, along * 0.0042, 3.7, 3) * 78.0;
		double halfWidth = 26.0 + (GrayRealmNoise.fbm2(seed ^ 0x3055L, along * 0.0065, 19.1, 2) + 1.0) * 14.0;
		double mainDist = Math.abs(perp - wobble);
		double mainTaper = GrayRealmNoise.smoothstep(0.92, 0.58, Math.abs(along) / radius);
		double mainCarve = canyonProfile(seed ^ 0x3066L, mainDist, halfWidth, mainTaper, 114.0, x, z);

		// 两条斜向分叉支裂隙（汇入主峡谷）
		double branchCarve = 0.0;
		for (int b = 0; b < 2; b++) {
			double sideSign = (b == 0) ? 1.0 : -1.0;
			double anchorAlong = (b == 0 ? -0.18 : 0.22) * radius;
			double bAngle = angle + sideSign * (0.88 + 0.25 * b);
			double bux = Math.cos(bAngle);
			double buz = Math.sin(bAngle);
			// 锚点落在主峡谷中心线上
			double anchorWobble = GrayRealmNoise.fbm2(seed ^ 0x3044L, anchorAlong * 0.0042, 3.7, 3) * 78.0;
			double ax = anchorAlong * ux - anchorWobble * uz;
			double az = anchorAlong * uz + anchorWobble * ux;
			double rdx = dx - ax;
			double rdz = dz - az;
			double bAlong = rdx * bux + rdz * buz;
			double bPerp = -rdx * buz + rdz * bux;
			if (bAlong > -20.0 && bAlong < radius * 0.78) {
				double bWobble = GrayRealmNoise.fbm2(seed ^ (0x3100L + b * 17L), bAlong * 0.009, 5.3, 2) * 26.0;
				double bHalfW = 13.0 + (GrayRealmNoise.noise2(seed ^ (0x3200L + b), bAlong * 0.015, 0.0) + 1.0) * 6.0;
				double bTaper = GrayRealmNoise.smoothstep(-20.0, 15.0, bAlong)
						* GrayRealmNoise.smoothstep(radius * 0.76, radius * 0.36, bAlong);
				double c = canyonProfile(seed ^ (0x3300L + b), Math.abs(bPerp - bWobble), bHalfW, bTaper, 72.0, x, z);
				branchCarve = Math.max(branchCarve, c);
			}
		}

		// 边界保护：靠近区域边缘时将峡谷自然收平
		double edgeGuard = GrayRealmNoise.smoothstep(0.95, 0.78, normDist);
		double carveDepth = Math.max(mainCarve, branchCarve) * edgeGuard;

		// 峡谷边缘略微翘起（裂谷断层唇）
		double lipBoost = 0.0;
		if (mainDist >= halfWidth * 0.85 && mainDist < halfWidth * 1.65 && mainTaper > 0.05) {
			double lipT = 1.0 - Math.abs(mainDist - halfWidth * 1.18) / (halfWidth * 0.48);
			lipBoost = Math.max(0.0, lipT) * mainTaper * edgeGuard * 6.0;
		}

		double h = plateau + lipBoost - carveDepth;

		// 谷底自然碎石起伏
		if (carveDepth > 25.0) {
			double floorRough = GrayRealmNoise.fbm2(seed ^ 0x3099L, x * 0.045, z * 0.045, 3) * 4.5;
			h += floorRough;
		}

		int surface = clampY((int) Math.round(h));
		// 极深谷底凹槽积聚暗红浅池（y <= 8）
		int abyssPoolLevel = 8;
		int waterY = (carveDepth > 62.0 && surface < abyssPoolLevel) ? abyssPoolLevel : MIN_Y - 1;
		double canyonIntensity = GrayRealmNoise.clamp(carveDepth / 95.0, 0.0, 1.0);
		return new Column(surface, waterY, region.id(), w, canyonIntensity);
	}

	/** 计算单条峡谷横截面下切深度：峭壁 + 噪声扰动的不规则天然岩阶 */
	private static double canyonProfile(long seed, double dist, double halfWidth, double taper,
			double maxDepth, int x, int z) {
		if (taper <= 0.001) {
			return 0.0;
		}
		// 用高频噪声轻微锯齿化崖壁边缘
		double edgeJitter = GrayRealmNoise.fbm2(seed, x * 0.032, z * 0.032, 2) * 5.5;
		double effectiveHalfW = Math.max(5.0, halfWidth + edgeJitter);
		if (dist >= effectiveHalfW) {
			return 0.0;
		}
		double t = dist / effectiveHalfW; // 0=谷心，1=谷缘
		// 主陡壁曲线：底部宽阔、崖壁陡峭
		double smoothWall = Math.pow(1.0 - t * t, 0.85);
		double rawDepth = maxDepth * taper * smoothWall;

		// 叠加 2~3 道被噪声弯曲的自然岩阶（而非机械 4 格整数取整）
		double ledgePhase = (rawDepth / 18.0) + GrayRealmNoise.noise2(seed ^ 0x99L, x * 0.018, z * 0.018) * 0.7;
		double ledgeMod = Math.sin(ledgePhase * Math.PI * 2.0) * 2.4;
		return Math.max(0.0, rawDepth + ledgeMod * (1.0 - smoothWall * 0.5));
	}

	/** 苦肉浊林：起伏泥泞丘陵 + 浅黑水潭/湿洼通道，林间既有高低层次又有天然林中空地 */
	private static Column sampleRotForest(long seed, double w, double fogH, int x, int z) {
		double hills = GrayRealmNoise.warpedFbm2(seed ^ 0x4011L, x * 0.011, z * 0.011, 0.5, 0.45, 3);
		double detail = GrayRealmNoise.fbm2(seed ^ 0x4022L, x * 0.038, z * 0.038, 2);

		// 蜿蜒浅沼泽水系（暗色水潭 y=93..95）
		double bogChannel = Math.abs(GrayRealmNoise.warpedFbm2(seed ^ 0x4033L, x * 0.0085, z * 0.0085, 0.55, 0.6, 2));
		double bogDip = (1.0 - GrayRealmNoise.smoothstep(0.0, 0.13, bogChannel)) * 6.2;

		double forestTarget = SEA_LEVEL + 3.2 + hills * 6.8 + detail * 1.4 - bogDip;
		double h = GrayRealmNoise.lerp(fogH, forestTarget, w);
		int surface = clampY((int) Math.round(h));

		// 林内低洼处蓄满黑水（水位 95，略低于外围地面，避免外溢）
		int bogWaterLevel = SEA_LEVEL - 1;
		int waterY = (w > 0.25 && surface < bogWaterLevel) ? bogWaterLevel : MIN_Y - 1;
		return new Column(surface, waterY, "rot_forest", w, bogDip / 6.2);
	}

	/** 叹息旷野：长波风蚀丘陵 + 柔和阶地 + 蜿蜒干涸沟壑 + 零星孤立风化岩峰 */
	private static Column sampleSighPlain(long seed, double w, double fogH, int x, int z) {
		// 辽阔风蚀长坡（-3..+16）
		double sweep = GrayRealmNoise.warpedFbm2(seed ^ 0x5011L, x * 0.0048, z * 0.0048, 0.45, 0.5, 4);
		double baseH = SEA_LEVEL + 4.5 + sweep * 13.0;

		// 柔和的风蚀台阶感（轻度软阶化，保留自然过渡）
		double stepVal = (baseH - SEA_LEVEL) / 5.5;
		double softStep = Math.floor(stepVal) + GrayRealmNoise.smoothstep(0.18, 0.82, stepVal - Math.floor(stepVal));
		double terraced = SEA_LEVEL + GrayRealmNoise.lerp(stepVal, softStep, 0.42) * 5.5;

		// 蜿蜒干涸风蚀沟壑（取代机械 96 格圆坑）
		double gullyField = Math.abs(GrayRealmNoise.warpedFbm2(seed ^ 0x5022L, x * 0.0068, z * 0.0068, 0.6, 0.7, 3));
		double gullyDepth = (1.0 - GrayRealmNoise.smoothstep(0.0, 0.11, gullyField)) * 8.5;

		// 零星孤立风化岩峰 / 巨石丘（Voronoi + 区域稀疏遮罩）
		double torMask = GrayRealmNoise.smoothstep(0.06, 0.36,
				GrayRealmNoise.fbm2(seed ^ 0x5033L, x * 0.0055, z * 0.0055, 2));
		double torBoost = 0.0;
		if (torMask > 0.01) {
			double f1 = GrayRealmNoise.voronoiF1(seed ^ 0x5044L, x * 0.013, z * 0.013);
			if (f1 < 0.25) {
				double rock = Math.pow(1.0 - f1 / 0.25, 1.45);
				double crag = 0.75 + 0.35 * GrayRealmNoise.ridged2(seed ^ 0x5055L, x * 0.06, z * 0.06, 2);
				torBoost = rock * torMask * 22.0 * crag;
			}
		}

		double micro = GrayRealmNoise.fbm2(seed ^ 0x5066L, x * 0.032, z * 0.032, 2) * 1.1;
		double plainTarget = terraced - gullyDepth + torBoost + micro;
		double h = GrayRealmNoise.lerp(fogH, plainTarget, w);
		int surface = clampY((int) Math.round(h));
		double hint = Math.max(gullyDepth / 8.0, -torBoost / 16.0);
		return new Column(surface, MIN_Y - 1, "sigh_plain", w, hint);
	}

	/** 虚妄山脉：域扭曲脊状多分形高山、刀锋山脊、高山谷地与垭口（峰值 y≈195~215） */
	private static Column sampleVainRange(long seed, double w, double fogH, int x, int z) {
		// 域扭曲采样坐标，使山脉走向自然弯曲分叉
		double wx = GrayRealmNoise.fbm2(seed ^ 0x6011L, x * 0.0032, z * 0.0032, 2) * 85.0;
		double wz = GrayRealmNoise.fbm2(seed ^ 0x6022L, (x + 173.0) * 0.0032, (z - 91.0) * 0.0032, 2) * 85.0;
		double sx = x + wx;
		double sz = z + wz;

		// 主脊状多分形山链（4 倍频）
		double primaryRidge = GrayRealmNoise.ridged2(seed ^ 0x6033L, sx * 0.0046, sz * 0.0046, 4);
		// 次级支脉与岩刺
		double secondaryRidge = GrayRealmNoise.ridged2(seed ^ 0x6044L, sx * 0.0115, sz * 0.0115, 3);
		// 宏观山体隆起与山间谷地调制（留出可通行的高山垭口和盆谷）
		double massif = (GrayRealmNoise.fbm2(seed ^ 0x6055L, sx * 0.0024, sz * 0.0024, 3) + 1.0) * 0.5;
		double massifBoost = GrayRealmNoise.smoothstep(0.18, 0.85, massif);

		double foothills = 8.0 + massifBoost * 16.0;
		double peaks = Math.pow(primaryRidge, 1.55) * (58.0 + massifBoost * 42.0)
				+ Math.pow(secondaryRidge, 1.7) * 18.0 * (0.4 + 0.6 * primaryRidge);
		double cragDetail = GrayRealmNoise.fbm2(seed ^ 0x6066L, x * 0.04, z * 0.04, 2) * 2.5;

		// 随进入区域深度渐次拉高：外圈是缓坡山麓，核心区冲上云霄
		double coreScale = Math.pow(w, 1.25);
		double h = fogH + w * foothills + coreScale * (peaks + cragDetail);
		int surface = clampY((int) Math.round(h));
		return new Column(surface, MIN_Y - 1, "vain_range", w, primaryRidge);
	}

	// ---------------------------------------------------------------- 3D 深层灰界洞穴

	/**
	 * 采样深层 3D 洞穴密度（返回值 > 0 表示挖空成洞穴）。
	 * 严格限制在深层地底（远离地表和海底），绝不会把海洋或地表打穿成难看的漏斗。
	 */
	public static double sampleDeepCaveDensity(long seed, int x, int y, int z) {
		if (y <= MIN_Y + 10 || y >= SEA_LEVEL - 18) {
			return -1.0;
		}
		// 两条交织的 3D 隧道噪声（双零面交集 = 连续蜿蜒的地下洞道，空腔比控制在约 10%~14%）
		double n1 = GrayRealmNoise.noise3(seed ^ 0x7011L, x * 0.026, y * 0.042, z * 0.026);
		double n2 = GrayRealmNoise.noise3(seed ^ 0x7022L, x * 0.026 + 41.3, y * 0.042 - 17.9, z * 0.026 + 29.1);
		double spaghetti = 0.022 - (n1 * n1 + n2 * n2);

		// 深处偶尔出现空旷厅室（仅 y < 20）
		double chamber = -1.0;
		if (y < 20) {
			double c = GrayRealmNoise.noise3(seed ^ 0x7033L, x * 0.017, y * 0.028, z * 0.017);
			double verticalFade = GrayRealmNoise.smoothstep(20.0, 2.0, y)
					* GrayRealmNoise.smoothstep(MIN_Y + 10.0, MIN_Y + 24.0, y);
			chamber = (c - 0.62) * verticalFade;
		}
		return Math.max(spaghetti, chamber);
	}

	// ---------------------------------------------------------------- 岩层与表层材质分层

	/**
	 * 根据深度、坡度、区域和岩层噪声决定实心方块材质（严格全黑白灰单色系）。
	 *
	 * @param depthFromSurface 离地表向下的深度（0=最顶层）
	 * @param slope            局部坡度（相邻 2 格最大高差）
	 */
	public static BlockState resolveSolidBlock(long seed, Column col, int x, int y, int z,
			int depthFromSurface, int slope) {
		// 1) 底部锯齿基岩（防掉虚空）
		if (y <= MIN_Y) {
			return Blocks.BEDROCK.defaultBlockState();
		}
		if (y <= MIN_Y + 4) {
			double chance = (MIN_Y + 5 - y) / 5.0;
			if (GrayRealmNoise.hash01((seed ^ 0x8001L) + y * 31L, x, z) < chance) {
				return Blocks.BEDROCK.defaultBlockState();
			}
		}

		// 2) 地底岩层（深处自然过渡为深板岩，上部以灰石为主夹凝灰岩条带）
		if (depthFromSurface >= 4) {
			return deepRockBlock(seed, col, x, y, z);
		}

		// 3) 表层与浅层（depth 0..3）按区域 + 坡度 + 局部微纹理着色
		double patch = GrayRealmNoise.fbm2(seed ^ 0x8011L, x * 0.055, z * 0.055, 2);
		boolean submerged = col.waterY() > col.surfaceY();
		String id = col.regionId();

		// 鬼嘲深渊：深谷壁露暗岩条带，谷底铺灰砾石/碎深板岩/灰土；外围破碎裂崖台地偏暗岩粗土
		if ("ghost_abyss".equals(id)) {
			if (col.featureHint() > 0.12) {
				if (slope >= 4 || (col.featureHint() > 0.45 && slope >= 2)) {
					return abyssCliffBlock(seed, x, y, z);
				}
				if (depthFromSurface == 0) {
					if (submerged || patch > 0.25) {
						return XishenBlocks.GRAY_GRAVEL.defaultBlockState();
					}
					return patch < -0.22
							? Blocks.COBBLED_DEEPSLATE.defaultBlockState()
							: XishenBlocks.GRAY_DIRT.defaultBlockState();
				}
				return y < 40 ? Blocks.DEEPSLATE.defaultBlockState() : XishenBlocks.GRAY_STONE.defaultBlockState();
			}
			if (col.interiorWeight() > 0.25 && slope >= 3) {
				return abyssCliffBlock(seed, x, y, z);
			}
		}

		// 禁忌之海：海底灰砾石+深海沟深板岩，海岸线灰砾石滩，海蚀柱/陡崖露灰石与凝灰岩
		if ("forbidden_sea".equals(id)) {
			if (submerged) {
				if (depthFromSurface == 0) {
					if (y < 34) {
						return patch > 0.1 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.BASALT.defaultBlockState();
					}
					return (slope >= 4) ? XishenBlocks.GRAY_STONE.defaultBlockState()
							: XishenBlocks.GRAY_GRAVEL.defaultBlockState();
				}
				return y < 38 ? Blocks.DEEPSLATE.defaultBlockState() : XishenBlocks.GRAY_STONE.defaultBlockState();
			}
			// 海蚀柱与陡崖
			if (col.featureHint() > 0.22 || slope >= 4) {
				return strataRockBlock(seed, x, y, z);
			}
			// 海岸砾石滩（y <= SEA_LEVEL + 2）
			if (col.surfaceY() <= SEA_LEVEL + 2) {
				if (depthFromSurface <= 1) {
					return patch > -0.25
							? XishenBlocks.GRAY_GRAVEL.defaultBlockState()
							: XishenBlocks.GRAY_COARSE_DIRT.defaultBlockState();
				}
				return XishenBlocks.GRAY_STONE.defaultBlockState();
			}
			// 岛屿顶部：灰草 + 粗灰土斑块
			if (depthFromSurface == 0) {
				return patch > 0.30
						? XishenBlocks.GRAY_COARSE_DIRT.defaultBlockState()
						: XishenBlocks.GRAY_GRASS_BLOCK.defaultBlockState();
			}
			return XishenBlocks.GRAY_DIRT.defaultBlockState();
		}

		// 虚妄山脉：高海拔/陡壁露层状岩石，中坡铺灰砾石/粗灰土碎石坡，缓谷铺灰草
		if ("vain_range".equals(id)) {
			if (slope >= 5 || col.surfaceY() >= 174) {
				if (depthFromSurface == 0 && col.surfaceY() >= 178 && slope <= 3 && patch > 0.05) {
					// 高山风化岩屑（冷灰砾石/凝灰岩薄层）
					return patch > 0.35
							? XishenBlocks.GRAY_GRAVEL.defaultBlockState()
							: Blocks.TUFF.defaultBlockState();
				}
				return strataRockBlock(seed, x, y, z);
			}
			if (slope >= 3 || col.surfaceY() >= 152) {
				if (depthFromSurface == 0) {
					return patch > 0.0
							? XishenBlocks.GRAY_GRAVEL.defaultBlockState()
							: XishenBlocks.GRAY_COARSE_DIRT.defaultBlockState();
				}
				return XishenBlocks.GRAY_STONE.defaultBlockState();
			}
			if (depthFromSurface == 0) {
				return patch > 0.35
						? XishenBlocks.GRAY_COARSE_DIRT.defaultBlockState()
						: XishenBlocks.GRAY_GRASS_BLOCK.defaultBlockState();
			}
			return XishenBlocks.GRAY_DIRT.defaultBlockState();
		}

		// 苦肉浊林：沼泽水底泥砾，岸边粗灰土/湿砾石，林丘灰草+灰土斑驳
		if ("rot_forest".equals(id)) {
			if (submerged) {
				return depthFromSurface == 0
						? (patch > 0.0 ? XishenBlocks.GRAY_DIRT.defaultBlockState()
								: XishenBlocks.GRAY_GRAVEL.defaultBlockState())
						: XishenBlocks.GRAY_DIRT.defaultBlockState();
			}
			if (depthFromSurface == 0) {
				if (col.surfaceY() <= SEA_LEVEL && patch > -0.1) {
					return XishenBlocks.GRAY_COARSE_DIRT.defaultBlockState();
				}
				if (patch > 0.36) {
					return XishenBlocks.GRAY_COARSE_DIRT.defaultBlockState();
				}
				if (patch < -0.45) {
					return XishenBlocks.GRAY_DIRT.defaultBlockState();
				}
				return XishenBlocks.GRAY_GRASS_BLOCK.defaultBlockState();
			}
			return XishenBlocks.GRAY_DIRT.defaultBlockState();
		}

		// 叹息旷野：岩峰陡壁露石，风蚀沟底铺砾石，旷野灰草夹风蚀粗灰土
		if ("sigh_plain".equals(id)) {
			if (slope >= 4) {
				return strataRockBlock(seed, x, y, z);
			}
			if (col.featureHint() > 0.35 && depthFromSurface <= 1) {
				return patch > -0.15
						? XishenBlocks.GRAY_GRAVEL.defaultBlockState()
						: XishenBlocks.GRAY_COARSE_DIRT.defaultBlockState();
			}
			if (depthFromSurface == 0) {
				if (patch > 0.38) {
					return XishenBlocks.GRAY_COARSE_DIRT.defaultBlockState();
				}
				if (slope >= 3 && patch < -0.1) {
					return XishenBlocks.GRAY_GRAVEL.defaultBlockState();
				}
				return XishenBlocks.GRAY_GRASS_BLOCK.defaultBlockState();
			}
			return XishenBlocks.GRAY_DIRT.defaultBlockState();
		}

		// 灰雾带 & 边界灰雾带：斑驳的灰草/粗灰土/灰砾石荒原；越过边界渐转暗黑碎岩
		double fromCenter = GrayRealmLayout.distanceFromCenter(x, z);
		if (fromCenter > GrayRealmRegions.WORLD_RADIUS) {
			double edge = GrayRealmNoise.smoothstep(
					GrayRealmRegions.WORLD_RADIUS, GrayRealmRegions.WORLD_RADIUS + 240.0, fromCenter);
			if (edge > 0.35 && (slope >= 3 || patch < -0.25 + edge * 0.4)) {
				return depthFromSurface == 0 && patch > 0.15
						? Blocks.BASALT.defaultBlockState()
						: Blocks.DEEPSLATE.defaultBlockState();
			}
		}
		if (slope >= 4) {
			return strataRockBlock(seed, x, y, z);
		}
		if (depthFromSurface == 0) {
			if (patch > 0.36) {
				return XishenBlocks.GRAY_COARSE_DIRT.defaultBlockState();
			}
			if (patch < -0.48) {
				return XishenBlocks.GRAY_GRAVEL.defaultBlockState();
			}
			return XishenBlocks.GRAY_GRASS_BLOCK.defaultBlockState();
		}
		return XishenBlocks.GRAY_DIRT.defaultBlockState();
	}

	/** 陡崖水平波状地质条带：以灰石为主，夹杂凝灰岩与深板岩薄层（100% 纯灰阶） */
	private static BlockState strataRockBlock(long seed, int x, int y, int z) {
		double warp = GrayRealmNoise.noise2(seed ^ 0x8111L, x * 0.025, z * 0.025) * 6.0;
		double band = Math.sin((y + warp) * 0.28);
		if (band > 0.72) {
			return Blocks.TUFF.defaultBlockState();
		}
		if (band < -0.78 && y < 145) {
			return Blocks.DEEPSLATE.defaultBlockState();
		}
		return XishenBlocks.GRAY_STONE.defaultBlockState();
	}

	/** 鬼嘲深渊崖壁材质：上层灰石/凝灰岩，深处渐转深板岩、玄武岩与黑石暗纹 */
	private static BlockState abyssCliffBlock(long seed, int x, int y, int z) {
		double warp = GrayRealmNoise.noise2(seed ^ 0x8211L, x * 0.03, z * 0.03) * 5.0;
		double strata = Math.sin((y + warp) * 0.32);
		if (y < 24) {
			if (strata < -0.55) {
				return Blocks.BLACKSTONE.defaultBlockState();
			}
			if (strata > 0.55) {
				return Blocks.BASALT.defaultBlockState();
			}
			return Blocks.DEEPSLATE.defaultBlockState();
		}
		if (y < 58) {
			if (strata < -0.45) {
				return Blocks.DEEPSLATE.defaultBlockState();
			}
			if (strata > 0.65) {
				return Blocks.TUFF.defaultBlockState();
			}
			return XishenBlocks.GRAY_STONE.defaultBlockState();
		}
		return strata > 0.60 ? Blocks.TUFF.defaultBlockState() : XishenBlocks.GRAY_STONE.defaultBlockState();
	}

	/** 深层地底岩石：y=0..16 之间平滑由灰石过渡至深板岩 */
	private static BlockState deepRockBlock(long seed, Column col, int x, int y, int z) {
		double transitionY = 8.0 + GrayRealmNoise.noise2(seed ^ 0x8311L, x * 0.04, z * 0.04) * 8.0;
		if (y < transitionY) {
			double vein = GrayRealmNoise.noise3(seed ^ 0x8322L, x * 0.07, y * 0.09, z * 0.07);
			if (vein > 0.62) {
				return Blocks.TUFF.defaultBlockState();
			}
			return Blocks.DEEPSLATE.defaultBlockState();
		}
		double band = GrayRealmNoise.noise3(seed ^ 0x8333L, x * 0.05, y * 0.12, z * 0.05);
		if (band > 0.68) {
			return Blocks.TUFF.defaultBlockState();
		}
		return XishenBlocks.GRAY_STONE.defaultBlockState();
	}

	private static int clampY(int y) {
		return Math.max(MIN_Y + 6, Math.min(MAX_Y - 12, y));
	}
}
