package com.xishen.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.Map;
import java.util.stream.Stream;

/**
 * 灰界专用 biome source：按 {@link GrayRealmLayout} 生成的世界布局分配群系。
 *
 * <ul>
 *   <li>落在某个区域内 → {@code regions} 映射表中对应的群系</li>
 *   <li>区域之外、灰界半径内 → 常规灰雾带（{@code fog_band}）</li>
 *   <li>超出灰界半径 → 边界灰雾带（{@code edge}）</li>
 * </ul>
 *
 * <p>布局种子从 {@link Climate.Sampler} 派生：不同世界随机不同，同一世界内所有模块共享同一实例。
 */
public class GrayRealmBiomeSource extends BiomeSource {
	public static final MapCodec<GrayRealmBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.unboundedMap(Codec.STRING, RegistryFixedCodec.create(Registries.BIOME))
					.fieldOf("regions").forGetter(source -> source.regionBiomes),
			RegistryFixedCodec.create(Registries.BIOME).fieldOf("fog_band").forGetter(source -> source.fogBand),
			RegistryFixedCodec.create(Registries.BIOME).fieldOf("edge").forGetter(source -> source.edge)
	).apply(instance, GrayRealmBiomeSource::new));

	private final Map<String, Holder<Biome>> regionBiomes;
	private final Holder<Biome> fogBand;
	private final Holder<Biome> edge;

	/** 当前世界的布局实例（首次按采样器派生创建后缓存复用） */
	private volatile GrayRealmLayout layout;

	public GrayRealmBiomeSource(Map<String, Holder<Biome>> regionBiomes, Holder<Biome> fogBand, Holder<Biome> edge) {
		this.regionBiomes = Map.copyOf(regionBiomes);
		this.fogBand = fogBand;
		this.edge = edge;
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec() {
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes() {
		return Stream.concat(this.regionBiomes.values().stream(), Stream.of(this.fogBand, this.edge));
	}

	/** 返回已初始化的布局；若尚未采样则可能为 null（推荐传入 sampler 调用 {@link #layout(Climate.Sampler)}） */
	public GrayRealmLayout layout() {
		return this.layout;
	}

	/** 获取或按采样器初始化当前世界的布局（线程安全，始终返回非空实例） */
	public GrayRealmLayout layout(Climate.Sampler sampler) {
		GrayRealmLayout current = this.layout;
		if (current == null) {
			synchronized (this) {
				current = this.layout;
				if (current == null) {
					current = GrayRealmLayout.generate(seedFrom(sampler));
					this.layout = current;
				}
			}
		}
		return current;
	}

	/**
	 * 从气候采样器多点派生稳定的世界种子。
	 * 采样器密度函数由世界种子驱动，多点混合可避免单点偶然碰撞。
	 */
	private static long seedFrom(Climate.Sampler sampler) {
		long h = 0x243F6A8885A308D3L;
		int[][] probes = { { 0, 64, 0 }, { 1024, 64, 0 }, { 0, 64, 1024 } };
		for (int[] p : probes) {
			Climate.TargetPoint pt = sampler.sample(p[0], p[1], p[2]);
			h = mix(h ^ pt.temperature());
			h = mix(h ^ pt.humidity());
			h = mix(h ^ pt.continentalness());
			h = mix(h ^ pt.erosion());
			h = mix(h ^ pt.depth());
			h = mix(h ^ pt.weirdness());
		}
		return h;
	}

	private static long mix(long v) {
		v ^= v >>> 30;
		v *= 0xBF58476D1CE4E5B9L;
		v ^= v >>> 27;
		v *= 0x94D049BB133111EBL;
		return v ^ (v >>> 31);
	}

	@Override
	public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
		GrayRealmLayout worldLayout = layout(sampler);
		// 四分坐标取中心点（+2）以对齐方块级区域边界
		double blockX = (quartX << 2) + 2;
		double blockZ = (quartZ << 2) + 2;

		String regionId = worldLayout.regionIdAt(blockX, blockZ);
		if (regionId != null) {
			Holder<Biome> biome = this.regionBiomes.get(regionId);
			if (biome != null) {
				return biome;
			}
		}
		return GrayRealmLayout.distanceFromCenter(blockX, blockZ) <= GrayRealmRegions.WORLD_RADIUS
				? this.fogBand
				: this.edge;
	}
}
