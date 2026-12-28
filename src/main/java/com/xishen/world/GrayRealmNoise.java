package com.xishen.world;

/**
 * 灰界地形专用噪声与数学工具（无状态、线程安全、确定性）。
 *
 * <p>提供五次平滑插值（quintic fade）的 2D/3D 梯度噪声、多倍频 fBM、
 * 脊状分形（ridged multifractal）、域扭曲（domain warping）与细胞（Voronoi）噪声，
 * 用于在灰界各区域生成自然连贯且无区块接缝的地貌。
 */
public final class GrayRealmNoise {
	private GrayRealmNoise() {
	}

	/** 五次平滑曲线：一阶和二阶导数在端点均为 0，消除晶格折痕 */
	public static double fade(double t) {
		return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
	}

	public static double clamp(double v, double min, double max) {
		return Math.max(min, Math.min(max, v));
	}

	public static double lerp(double a, double b, double t) {
		return a + (b - a) * t;
	}

	/** 平滑阶跃函数：x 在 edge0..edge1 之间平滑过渡到 0..1 */
	public static double smoothstep(double edge0, double edge1, double x) {
		double t = clamp((x - edge0) / (edge1 - edge0), 0.0, 1.0);
		return t * t * (3.0 - 2.0 * t);
	}

	public static long hash2(long seed, int x, int z) {
		long h = seed;
		h ^= x * 0x9E3779B97F4A7C15L;
		h ^= z * 0xC2B2AE3D27D4EB4FL;
		h ^= h >>> 33;
		h *= 0xFF51AFD7ED558CCDL;
		h ^= h >>> 33;
		h *= 0xC4CEB9FE1A85EC53L;
		h ^= h >>> 33;
		return h;
	}

	public static long hash3(long seed, int x, int y, int z) {
		long h = seed;
		h ^= x * 0x9E3779B97F4A7C15L;
		h ^= y * 0xBF58476D1CE4E5B9L;
		h ^= z * 0x94D049BB133111EBL;
		h ^= h >>> 33;
		h *= 0xFF51AFD7ED558CCDL;
		h ^= h >>> 33;
		h *= 0xC4CEB9FE1A85EC53L;
		h ^= h >>> 33;
		return h;
	}

	/** 确定性 0..1 随机数 */
	public static double hash01(long seed, int x, int z) {
		return ((hash2(seed, x, z) >>> 11) & 0x1FFFFFFFFFFFFFL) / (double) 0x20000000000000L;
	}

	/** 确定性 2D 梯度噪声，范围约 [-1, 1] */
	public static double noise2(long seed, double x, double z) {
		int x0 = (int) Math.floor(x);
		int z0 = (int) Math.floor(z);
		double fx = x - x0;
		double fz = z - z0;
		double u = fade(fx);
		double v = fade(fz);

		double n00 = grad2(hash2(seed, x0, z0), fx, fz);
		double n10 = grad2(hash2(seed, x0 + 1, z0), fx - 1.0, fz);
		double n01 = grad2(hash2(seed, x0, z0 + 1), fx, fz - 1.0);
		double n11 = grad2(hash2(seed, x0 + 1, z0 + 1), fx - 1.0, fz - 1.0);

		double nx0 = lerp(n00, n10, u);
		double nx1 = lerp(n01, n11, u);
		return lerp(nx0, nx1, v);
	}

	/** 确定性 3D 梯度噪声，范围约 [-1, 1] */
	public static double noise3(long seed, double x, double y, double z) {
		int x0 = (int) Math.floor(x);
		int y0 = (int) Math.floor(y);
		int z0 = (int) Math.floor(z);
		double fx = x - x0;
		double fy = y - y0;
		double fz = z - z0;
		double u = fade(fx);
		double v = fade(fy);
		double w = fade(fz);

		double n000 = grad3(hash3(seed, x0, y0, z0), fx, fy, fz);
		double n100 = grad3(hash3(seed, x0 + 1, y0, z0), fx - 1.0, fy, fz);
		double n010 = grad3(hash3(seed, x0, y0 + 1, z0), fx, fy - 1.0, fz);
		double n110 = grad3(hash3(seed, x0 + 1, y0 + 1, z0), fx - 1.0, fy - 1.0, fz);
		double n001 = grad3(hash3(seed, x0, y0, z0 + 1), fx, fy, fz - 1.0);
		double n101 = grad3(hash3(seed, x0 + 1, y0, z0 + 1), fx - 1.0, fy, fz - 1.0);
		double n011 = grad3(hash3(seed, x0, y0 + 1, z0 + 1), fx, fy - 1.0, fz - 1.0);
		double n111 = grad3(hash3(seed, x0 + 1, y0 + 1, z0 + 1), fx - 1.0, fy - 1.0, fz - 1.0);

		double nx00 = lerp(n000, n100, u);
		double nx10 = lerp(n010, n110, u);
		double nx01 = lerp(n001, n101, u);
		double nx11 = lerp(n011, n111, u);
		return lerp(lerp(nx00, nx10, v), lerp(nx01, nx11, v), w);
	}

	/** 多倍频 fBM，返回约 [-1, 1] */
	public static double fbm2(long seed, double x, double z, int octaves) {
		double sum = 0.0;
		double amp = 1.0;
		double freq = 1.0;
		double norm = 0.0;
		for (int i = 0; i < octaves; i++) {
			sum += amp * noise2(seed + i * 0x632BE59BD9B4E019L, x * freq, z * freq);
			norm += amp;
			amp *= 0.5;
			freq *= 2.03;
		}
		return sum / norm;
	}

	/** 域扭曲 fBM：用低频向量场先弯曲采样坐标，消除生硬的轴对齐纹路 */
	public static double warpedFbm2(long seed, double x, double z, double warpScale, double warpAmp, int octaves) {
		double wx = fbm2(seed ^ 0x1A2B3C4D5E6F7788L, x * warpScale, z * warpScale, 2) * warpAmp;
		double wz = fbm2(seed ^ 0x5162738495A6B7C8L, (x + 31.7) * warpScale, (z - 19.3) * warpScale, 2) * warpAmp;
		return fbm2(seed, x + wx, z + wz, octaves);
	}

	/**
	 * 脊状多分形（Ridged Multifractal），返回 [0, 1]。
	 * 适合山脊、刀锋山峰与峡谷裂隙；高倍频细节会随低频脊线权重自动增强。
	 */
	public static double ridged2(long seed, double x, double z, int octaves) {
		double sum = 0.0;
		double amp = 0.55;
		double freq = 1.0;
		double weight = 1.0;
		double norm = 0.0;
		for (int i = 0; i < octaves; i++) {
			double n = 1.0 - Math.abs(noise2(seed + i * 0x517CC1B727220A95L, x * freq, z * freq));
			n = n * n * weight;
			weight = clamp(n * 1.8, 0.2, 1.0);
			sum += n * amp;
			norm += amp;
			amp *= 0.5;
			freq *= 2.07;
		}
		return clamp(sum / norm, 0.0, 1.0);
	}

	/**
	 * 2D 细胞（Voronoi / Worley）噪声：返回最近特征点距离 F1（约 0..1.2）。
	 * 适合生成分散而自然的海蚀柱、岩峰与孤石，而不是网格化圆坑。
	 */
	public static double voronoiF1(long seed, double x, double z) {
		int cx = (int) Math.floor(x);
		int cz = (int) Math.floor(z);
		double bestDistSq = 10.0;
		for (int ox = -1; ox <= 1; ox++) {
			for (int oz = -1; oz <= 1; oz++) {
				int gx = cx + ox;
				int gz = cz + oz;
				long h = hash2(seed, gx, gz);
				double px = gx + ((h & 0xFFFFL) / 65535.0);
				double pz = gz + (((h >>> 16) & 0xFFFFL) / 65535.0);
				double dx = x - px;
				double dz = z - pz;
				double d2 = dx * dx + dz * dz;
				if (d2 < bestDistSq) {
					bestDistSq = d2;
				}
			}
		}
		return Math.sqrt(bestDistSq);
	}

	// 8 方向 2D 梯度（单位/近单位长度，范围 [-1, 1]）
	private static double grad2(long hash, double x, double z) {
		return switch ((int) (hash & 7L)) {
			case 0 -> x + z;
			case 1 -> -x + z;
			case 2 -> x - z;
			case 3 -> -x - z;
			case 4 -> x * 1.41421356237;
			case 5 -> -x * 1.41421356237;
			case 6 -> z * 1.41421356237;
			default -> -z * 1.41421356237;
		} * 0.70710678118;
	}

	// 12 方向 3D 梯度（标准 Perlin 边方向）
	private static double grad3(long hash, double x, double y, double z) {
		int h = (int) (hash & 15L);
		double u = h < 8 ? x : y;
		double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
		return (((h & 1) == 0) ? u : -u) + (((h & 2) == 0) ? v : -v);
	}
}
