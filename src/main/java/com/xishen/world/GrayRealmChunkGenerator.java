package com.xishen.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import com.xishen.block.XishenBlocks;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 灰界专用地形生成器：直接由 {@link GrayRealmTerrain} 驱动体素地形、深层洞穴与地质分层。
 *
 * <p>相比早期的“先生成主世界地形再覆写”方案，本生成器彻底消除了：
 * <ul>
 *   <li>主世界山峰残留凸起与地下空洞残留</li>
 *   <li>区域与灰雾带交界处的垂直断崖接缝</li>
 *   <li>原版洞穴雕刻器冲毁海床与峡谷</li>
 *   <li>{@code getBaseHeight} / {@code getBaseColumn} 与真实地表不一致</li>
 * </ul>
 */
public class GrayRealmChunkGenerator extends ChunkGenerator {
	public static final MapCodec<GrayRealmChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
			RegistryFixedCodec.create(Registries.NOISE_SETTINGS).fieldOf("settings").forGetter(g -> g.settings)
	).apply(instance, GrayRealmChunkGenerator::new));

	/** 3D 洞穴三线性插值网格步长（4x4x4 块一个采样点，兼顾平滑与性能） */
	private static final int CAVE_CELL = 4;
	private static final int CAVE_GRID_XZ = 16 / CAVE_CELL + 1;

	private final Holder<NoiseGeneratorSettings> settings;

	public GrayRealmChunkGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings) {
		super(biomeSource);
		this.settings = settings;
	}

	@Override
	protected MapCodec<? extends ChunkGenerator> codec() {
		return CODEC;
	}

	private GrayRealmLayout resolveLayout(RandomState randomState) {
		if (getBiomeSource() instanceof GrayRealmBiomeSource source) {
			return source.layout(randomState.sampler());
		}
		return null;
	}

	// ---------------------------------------------------------------- 主体地形与洞穴生成

	@Override
	public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
			StructureManager structureManager, ChunkAccess chunk) {
		GrayRealmLayout layout = resolveLayout(randomState);
		if (layout == null) {
			return CompletableFuture.completedFuture(chunk);
		}
		return CompletableFuture.supplyAsync(() -> {
			generateChunkBase(chunk, layout);
			return chunk;
		}, Util.backgroundExecutor());
	}

	private void generateChunkBase(ChunkAccess chunk, GrayRealmLayout layout) {
		ChunkPos chunkPos = chunk.getPos();
		int startX = chunkPos.getMinBlockX();
		int startZ = chunkPos.getMinBlockZ();
		int minY = chunk.getMinBuildHeight();
		long seed = layout.noiseSeed();

		// 1) 预采样本区块 16x16 的地形列，找出深层洞穴采样上限
		GrayRealmTerrain.Column[] columns = new GrayRealmTerrain.Column[256];
		int maxCaveTop = minY;
		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				GrayRealmTerrain.Column col = GrayRealmTerrain.sampleColumn(layout, startX + lx, startZ + lz);
				columns[(lz << 4) | lx] = col;
				int allowedTop = Math.min(col.surfaceY() - 14, GrayRealmTerrain.SEA_LEVEL - 18);
				if (allowedTop > maxCaveTop) {
					maxCaveTop = allowedTop;
				}
			}
		}

		// 2) 仅在存在洞穴区间时，按 4x4x4 粗网格预采样 3D 洞穴密度
		int caveMinY = minY + 8;
		int caveCellsY = 0;
		double[] caveGrid = null;
		if (maxCaveTop > caveMinY) {
			caveCellsY = (maxCaveTop - caveMinY) / CAVE_CELL + 2;
			caveGrid = new double[CAVE_GRID_XZ * CAVE_GRID_XZ * caveCellsY];
			for (int cy = 0; cy < caveCellsY; cy++) {
				int wy = caveMinY + cy * CAVE_CELL;
				for (int cz = 0; cz < CAVE_GRID_XZ; cz++) {
					int wz = startZ + cz * CAVE_CELL;
					for (int cx = 0; cx < CAVE_GRID_XZ; cx++) {
						int wx = startX + cx * CAVE_CELL;
						int idx = (cy * CAVE_GRID_XZ + cz) * CAVE_GRID_XZ + cx;
						caveGrid[idx] = GrayRealmTerrain.sampleDeepCaveDensity(seed, wx, wy, wz);
					}
				}
			}
		}

		// 3) 写入初始岩体、水体与深层洞穴（新区块默认全空气，无需写顶面以上空气）
		BlockState baseStone = XishenBlocks.GRAY_STONE.defaultBlockState();
		BlockState water = Blocks.WATER.defaultBlockState();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		for (int lz = 0; lz < 16; lz++) {
			int wz = startZ + lz;
			for (int lx = 0; lx < 16; lx++) {
				int wx = startX + lx;
				GrayRealmTerrain.Column col = columns[(lz << 4) | lx];
				int surfaceY = col.surfaceY();
				int waterY = col.waterY();
				int caveCeiling = Math.min(surfaceY - 14, GrayRealmTerrain.SEA_LEVEL - 18);
				// 鬼嘲深渊底部与禁忌之海深海沟下方再保守留厚底板
				if (waterY > surfaceY) {
					caveCeiling = Math.min(caveCeiling, surfaceY - 16);
				}

				for (int y = minY; y <= surfaceY; y++) {
					if (caveGrid != null && y >= caveMinY + 2 && y <= caveCeiling) {
						double density = sampleCaveTrilinear(caveGrid, caveCellsY, lx, y - caveMinY, lz);
						if (density > 0.0) {
							continue; // 留空成深层灰界洞穴
						}
					}
					pos.set(wx, y, wz);
					chunk.setBlockState(pos, baseStone, false);
				}
				if (waterY > surfaceY) {
					for (int y = surfaceY + 1; y <= waterY; y++) {
						pos.set(wx, y, wz);
						chunk.setBlockState(pos, water, false);
					}
				}
			}
		}

		// 4) 若本区块与高空「风暴孤岛」（思灾领地）相交，雕琢浮空岛体与古老古堡断柱阵
		generateStormIsleIfIntersecting(chunk, layout, startX, startZ);
	}

	private static void generateStormIsleIfIntersecting(ChunkAccess chunk, GrayRealmLayout layout, int startX, int startZ) {
		GrayRealmLayout.PlacedRegion isle = layout.stormIsle();
		if (isle == null) {
			return;
		}
		double cx = isle.centerX();
		double cz = isle.centerZ();
		double rad = isle.radius();
		double maxSpan = rad + 16.0;
		if (startX + 15 < cx - maxSpan || startX > cx + maxSpan || startZ + 15 < cz - maxSpan || startZ > cz + maxSpan) {
			return;
		}

		int baseY = GrayRealmLayout.STORM_ISLE_Y;
		long seed = layout.noiseSeed() ^ 0x5708_151E_CAFE_BABEL;
		BlockState grayStone = XishenBlocks.GRAY_STONE.defaultBlockState();
		BlockState grayDirt = XishenBlocks.GRAY_DIRT.defaultBlockState();
		BlockState grayGrass = XishenBlocks.GRAY_GRASS_BLOCK.defaultBlockState();
		BlockState grayBrick = XishenBlocks.GRAY_STONE_BRICKS.defaultBlockState();
		BlockState deepslate = Blocks.DEEPSLATE.defaultBlockState();
		BlockState obsidian = Blocks.CRYING_OBSIDIAN.defaultBlockState();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		for (int lz = 0; lz < 16; lz++) {
			int wz = startZ + lz;
			for (int lx = 0; lx < 16; lx++) {
				int wx = startX + lx;
				double dx = wx - cx;
				double dz = wz - cz;
				double dist = Math.hypot(dx, dz);
				double edgeNoise = GrayRealmNoise.fbm2(seed, wx * 0.06, wz * 0.06, 3);
				double effectiveRad = rad * (1.0 + 0.16 * edgeNoise);
				if (dist > effectiveRad) {
					continue;
				}
				double norm = dist / effectiveRad;
				double topBump = GrayRealmNoise.fbm2(seed + 17L, wx * 0.08, wz * 0.08, 2);
				int topY = baseY + (dist <= 16.0 ? 1 : (int) Math.round(topBump * 3.0));
				int depth = (int) Math.round((1.0 - norm * norm) * 22.0 + Math.abs(edgeNoise) * 6.0) + 2;
				int bottomY = topY - depth;

				for (int y = bottomY; y <= topY; y++) {
					pos.set(wx, y, wz);
					if (y == topY) {
						if (dist <= 5.5) {
							chunk.setBlockState(pos, dist <= 2.2 ? obsidian : grayBrick, false);
						} else if (dist <= 16.5 && ((int) Math.floor(dist) % 3 == 0)) {
							chunk.setBlockState(pos, grayBrick, false);
						} else {
							chunk.setBlockState(pos, norm > 0.82 ? grayStone : grayGrass, false);
						}
					} else if (y >= topY - 2) {
						chunk.setBlockState(pos, grayDirt, false);
					} else if (y <= bottomY + 3) {
						chunk.setBlockState(pos, deepslate, false);
					} else {
						chunk.setBlockState(pos, grayStone, false);
					}
				}

				// 8 根高耸残破的古老石柱环绕中央祭台（原著第 1396 章：风暴孤岛古堡石柱）
				for (int p = 0; p < 8; p++) {
					double pAng = (Math.PI * 2.0 * p) / 8.0;
					int px = (int) Math.round(cx + Math.cos(pAng) * 14.0);
					int pz = (int) Math.round(cz + Math.sin(pAng) * 14.0);
					if (Math.abs(wx - px) <= 1 && Math.abs(wz - pz) <= 1) {
						boolean corner = Math.abs(wx - px) == 1 && Math.abs(wz - pz) == 1;
						if (!corner) {
							int pillarH = 9 + (p % 3) * 3 - (Math.abs(wx - px) + Math.abs(wz - pz));
							for (int dy = 1; dy <= pillarH; dy++) {
								pos.set(wx, topY + dy, wz);
								chunk.setBlockState(pos, dy == pillarH && p % 2 == 0 ? obsidian : grayBrick, false);
							}
						}
					}
				}
			}
		}
	}

	private static double sampleCaveTrilinear(double[] grid, int cellsY, int lx, int relY, int lz) {
		int cx = lx >> 2;
		int cy = relY >> 2;
		int cz = lz >> 2;
		if (cy + 1 >= cellsY) {
			return -1.0;
		}
		double tx = (lx & 3) * 0.25;
		double ty = (relY & 3) * 0.25;
		double tz = (lz & 3) * 0.25;

		int strideZ = CAVE_GRID_XZ;
		int strideY = CAVE_GRID_XZ * CAVE_GRID_XZ;
		int base = cy * strideY + cz * strideZ + cx;

		double c000 = grid[base];
		double c100 = grid[base + 1];
		double c010 = grid[base + strideY];
		double c110 = grid[base + strideY + 1];
		double c001 = grid[base + strideZ];
		double c101 = grid[base + strideZ + 1];
		double c011 = grid[base + strideY + strideZ];
		double c111 = grid[base + strideY + strideZ + 1];

		double x00 = c000 + (c100 - c000) * tx;
		double x10 = c010 + (c110 - c010) * tx;
		double x01 = c001 + (c101 - c001) * tx;
		double x11 = c011 + (c111 - c011) * tx;
		double xy0 = x00 + (x10 - x00) * ty;
		double xy1 = x01 + (x11 - x01) * ty;
		return xy0 + (xy1 - xy0) * tz;
	}

	// ---------------------------------------------------------------- 表层与地质分层着装

	@Override
	public void buildSurface(WorldGenRegion region, StructureManager structureManager,
			RandomState randomState, ChunkAccess chunk) {
		GrayRealmLayout layout = resolveLayout(randomState);
		if (layout == null) {
			return;
		}
		ChunkPos chunkPos = chunk.getPos();
		int startX = chunkPos.getMinBlockX();
		int startZ = chunkPos.getMinBlockZ();
		int minY = chunk.getMinBuildHeight();
		long seed = layout.noiseSeed();

		// 采样 20x20 高度栅格（外扩 2 格），用于无区块接缝地计算真实坡度
		int pad = 2;
		int span = 16 + pad * 2;
		int[] heights = new int[span * span];
		GrayRealmTerrain.Column[] innerCols = new GrayRealmTerrain.Column[256];

		for (int gz = 0; gz < span; gz++) {
			int wz = startZ + gz - pad;
			for (int gx = 0; gx < span; gx++) {
				int wx = startX + gx - pad;
				GrayRealmTerrain.Column col = GrayRealmTerrain.sampleColumn(layout, wx, wz);
				heights[gz * span + gx] = col.surfaceY();
				if (gx >= pad && gx < pad + 16 && gz >= pad && gz < pad + 16) {
					innerCols[((gz - pad) << 4) | (gx - pad)] = col;
				}
			}
		}

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockState baseStone = XishenBlocks.GRAY_STONE.defaultBlockState();

		for (int lz = 0; lz < 16; lz++) {
			int wz = startZ + lz;
			int gz = lz + pad;
			for (int lx = 0; lx < 16; lx++) {
				int wx = startX + lx;
				int gx = lx + pad;
				GrayRealmTerrain.Column col = innerCols[(lz << 4) | lx];
				int surfaceY = col.surfaceY();

				int hC = heights[gz * span + gx];
				int slope = Math.max(
						Math.max(Math.abs(hC - heights[gz * span + (gx + 2)]),
								Math.abs(hC - heights[gz * span + (gx - 2)])),
						Math.max(Math.abs(hC - heights[(gz + 2) * span + gx]),
								Math.abs(hC - heights[(gz - 2) * span + gx])));

				for (int y = minY; y <= surfaceY; y++) {
					pos.set(wx, y, wz);
					BlockState existing = chunk.getBlockState(pos);
					if (existing.isAir() || !existing.getFluidState().isEmpty()) {
						continue; // 保留深层洞穴空腔
					}
					int depth = surfaceY - y;
					BlockState desired = GrayRealmTerrain.resolveSolidBlock(seed, col, wx, y, wz, depth, slope);
					if (desired != baseStone) {
						chunk.setBlockState(pos, desired, false);
					}
				}

				// 禁忌之海极寒冻海着装：沿岸冰架、漂浮海冰与礁岛薄雪
				if ("forbidden_sea".equals(col.regionId())) {
					if (col.waterY() > surfaceY) {
						double iceNoise = GrayRealmNoise.fbm2(seed ^ 0x4F2A1189L, wx * 0.032, wz * 0.032, 3);
						double coastalBoost = (1.0 - col.interiorWeight()) * 0.28;
						double score = iceNoise + coastalBoost;
						if (score > 0.26) {
							pos.set(wx, col.waterY(), wz);
							BlockState ice = score > 0.46
									? Blocks.PACKED_ICE.defaultBlockState()
									: Blocks.ICE.defaultBlockState();
							chunk.setBlockState(pos, ice, false);
						}
					} else if (slope <= 3 && surfaceY + 1 < chunk.getMaxBuildHeight()) {
						double snowNoise = GrayRealmNoise.fbm2(seed ^ 0x7712A3CDL, wx * 0.06, wz * 0.06, 2);
						if (snowNoise > 0.05) {
							pos.set(wx, surfaceY + 1, wz);
							if (chunk.getBlockState(pos).isAir()) {
								chunk.setBlockState(pos, Blocks.SNOW.defaultBlockState(), false);
							}
						}
					}
				}
			}
		}
	}

	@Override
	public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager,
			StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving carving) {
		// 灰界洞穴与峡谷已由 GrayRealmTerrain 统一受控生成，禁用原版雕刻器避免冲穿海床与地表
	}

	@Override
	public void spawnOriginalMobs(WorldGenRegion region) {
		// 灰界当前不刷原版生物
	}

	// ---------------------------------------------------------------- 维度高度与列查询

	@Override
	public int getGenDepth() {
		return this.settings.value().noiseSettings().height();
	}

	@Override
	public int getSeaLevel() {
		return GrayRealmTerrain.SEA_LEVEL;
	}

	@Override
	public int getMinY() {
		return this.settings.value().noiseSettings().minY();
	}

	@Override
	public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
		GrayRealmLayout layout = resolveLayout(randomState);
		if (layout == null) {
			return GrayRealmTerrain.SEA_LEVEL;
		}
		GrayRealmTerrain.Column col = GrayRealmTerrain.sampleColumn(layout, x, z);
		if (type == Heightmap.Types.OCEAN_FLOOR || type == Heightmap.Types.OCEAN_FLOOR_WG) {
			return col.surfaceY() + 1;
		}
		return col.topY() + 1;
	}

	@Override
	public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
		int minY = level.getMinBuildHeight();
		int height = level.getHeight();
		BlockState[] states = new BlockState[height];
		BlockState air = Blocks.AIR.defaultBlockState();
		GrayRealmLayout layout = resolveLayout(randomState);
		if (layout == null) {
			java.util.Arrays.fill(states, air);
			return new NoiseColumn(minY, states);
		}
		GrayRealmTerrain.Column col = GrayRealmTerrain.sampleColumn(layout, x, z);
		BlockState stone = XishenBlocks.GRAY_STONE.defaultBlockState();
		BlockState water = Blocks.WATER.defaultBlockState();
		for (int i = 0; i < height; i++) {
			int y = minY + i;
			if (y <= col.surfaceY()) {
				states[i] = stone;
			} else if (y <= col.waterY()) {
				states[i] = water;
			} else {
				states[i] = air;
			}
		}
		return new NoiseColumn(minY, states);
	}

	@Override
	public void addDebugScreenInfo(List<String> lines, RandomState randomState, BlockPos pos) {
		GrayRealmLayout layout = resolveLayout(randomState);
		if (layout == null) {
			return;
		}
		GrayRealmTerrain.Column col = GrayRealmTerrain.sampleColumn(layout, pos.getX(), pos.getZ());
		lines.add("GrayRealm region=" + (col.regionId() == null ? "gray_fog" : col.regionId())
				+ " surfaceY=" + col.surfaceY()
				+ String.format(" weight=%.2f", col.interiorWeight()));
	}
}
