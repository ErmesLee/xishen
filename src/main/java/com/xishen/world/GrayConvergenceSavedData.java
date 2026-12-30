package com.xishen.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 灰界交汇世界持久化存档（挂在主世界 DimensionDataStorage 下，重启服务器后活跃交汇点与回程旋涡不丢失）。
 */
public final class GrayConvergenceSavedData extends SavedData {
	private static final String DATA_NAME = "xishen_gray_convergence";

	public static final Factory<GrayConvergenceSavedData> FACTORY = new Factory<>(
			GrayConvergenceSavedData::new,
			GrayConvergenceSavedData::load,
			null);

	/** 一处正在开启的两界交汇点（主世界 ↔ 灰界对应领地双向联通） */
	public static final class Breach {
		public final UUID id;
		public final BlockPos overworldPos;
		public final BlockPos grayRealmPos;
		public final String regionId;
		public final int threatLevel;
		public final boolean pureRift;
		public final int maxTicks;
		public int remainingTicks;
		public int stability;
		public int wavesRemaining;
		public int nextWaveCooldown;
		public int bellsRemaining;
		public int bellCooldown;
		public int terrainStage;

		public Breach(UUID id, BlockPos overworldPos, BlockPos grayRealmPos, String regionId,
				int threatLevel, boolean pureRift, int maxTicks, int remainingTicks, int stability,
				int wavesRemaining, int nextWaveCooldown, int bellsRemaining, int bellCooldown, int terrainStage) {
			this.id = id;
			this.overworldPos = overworldPos;
			this.grayRealmPos = grayRealmPos;
			this.regionId = regionId;
			this.threatLevel = Math.max(1, Math.min(3, threatLevel));
			this.pureRift = pureRift;
			this.maxTicks = Math.max(200, maxTicks);
			this.remainingTicks = Math.max(0, remainingTicks);
			this.stability = Math.max(0, Math.min(100, stability));
			this.wavesRemaining = Math.max(0, wavesRemaining);
			this.nextWaveCooldown = Math.max(0, nextWaveCooldown);
			this.bellsRemaining = Math.max(0, bellsRemaining);
			this.bellCooldown = Math.max(0, bellCooldown);
			this.terrainStage = Math.max(0, terrainStage);
		}

		public String entityTag() {
			return "xishen_breach_" + this.id.toString().substring(0, 8);
		}

		public CompoundTag toTag() {
			CompoundTag t = new CompoundTag();
			t.putUUID("id", this.id);
			t.putInt("owX", this.overworldPos.getX());
			t.putInt("owY", this.overworldPos.getY());
			t.putInt("owZ", this.overworldPos.getZ());
			t.putInt("grX", this.grayRealmPos.getX());
			t.putInt("grY", this.grayRealmPos.getY());
			t.putInt("grZ", this.grayRealmPos.getZ());
			t.putString("region", this.regionId);
			t.putInt("level", this.threatLevel);
			t.putBoolean("pure", this.pureRift);
			t.putInt("maxTicks", this.maxTicks);
			t.putInt("remTicks", this.remainingTicks);
			t.putInt("stability", this.stability);
			t.putInt("waves", this.wavesRemaining);
			t.putInt("waveCd", this.nextWaveCooldown);
			t.putInt("bells", this.bellsRemaining);
			t.putInt("bellCd", this.bellCooldown);
			t.putInt("terrainStage", this.terrainStage);
			return t;
		}

		public static Breach fromTag(CompoundTag t) {
			UUID id = t.hasUUID("id") ? t.getUUID("id") : UUID.randomUUID();
			BlockPos ow = new BlockPos(t.getInt("owX"), t.getInt("owY"), t.getInt("owZ"));
			BlockPos gr = new BlockPos(t.getInt("grX"), t.getInt("grY"), t.getInt("grZ"));
			String region = t.getString("region");
			if (region.isEmpty()) {
				region = "ghost_abyss";
			}
			return new Breach(
					id, ow, gr, region,
					t.getInt("level"),
					t.getBoolean("pure"),
					t.getInt("maxTicks"),
					t.getInt("remTicks"),
					t.getInt("stability"),
					t.getInt("waves"),
					t.getInt("waveCd"),
					t.getInt("bells"),
					t.getInt("bellCd"),
					t.getInt("terrainStage"));
		}
	}

	/** 灰界侧自然浮现的临时「灰色旋涡雏形」（原路愈合后仍可供滞留灰界的玩家寻找返回现实的出口） */
	public static final class ReturnVortex {
		public final UUID id;
		public final BlockPos grayPos;
		public int remainingTicks;

		public ReturnVortex(UUID id, BlockPos grayPos, int remainingTicks) {
			this.id = id;
			this.grayPos = grayPos;
			this.remainingTicks = Math.max(0, remainingTicks);
		}

		public CompoundTag toTag() {
			CompoundTag t = new CompoundTag();
			t.putUUID("id", this.id);
			t.putInt("x", this.grayPos.getX());
			t.putInt("y", this.grayPos.getY());
			t.putInt("z", this.grayPos.getZ());
			t.putInt("rem", this.remainingTicks);
			return t;
		}

		public static ReturnVortex fromTag(CompoundTag t) {
			UUID id = t.hasUUID("id") ? t.getUUID("id") : UUID.randomUUID();
			return new ReturnVortex(id, new BlockPos(t.getInt("x"), t.getInt("y"), t.getInt("z")), t.getInt("rem"));
		}
	}

	private final List<Breach> breaches = new ArrayList<>();
	private final List<ReturnVortex> returnVortexes = new ArrayList<>();
	private long nextNaturalCheckTick = 6000L;
	private long nextGrayReturnCheckTick = 1200L;

	public GrayConvergenceSavedData() {
	}

	public static GrayConvergenceSavedData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
	}

	public List<Breach> breaches() {
		return this.breaches;
	}

	public List<ReturnVortex> returnVortexes() {
		return this.returnVortexes;
	}

	public long nextNaturalCheckTick() {
		return this.nextNaturalCheckTick;
	}

	public void setNextNaturalCheckTick(long tick) {
		this.nextNaturalCheckTick = tick;
		setDirty();
	}

	public long nextGrayReturnCheckTick() {
		return this.nextGrayReturnCheckTick;
	}

	public void setNextGrayReturnCheckTick(long tick) {
		this.nextGrayReturnCheckTick = tick;
		setDirty();
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		ListTag bList = new ListTag();
		for (Breach b : this.breaches) {
			bList.add(b.toTag());
		}
		tag.put("breaches", bList);

		ListTag rList = new ListTag();
		for (ReturnVortex rv : this.returnVortexes) {
			rList.add(rv.toTag());
		}
		tag.put("returnVortexes", rList);

		tag.putLong("nextNaturalCheck", this.nextNaturalCheckTick);
		tag.putLong("nextGrayReturnCheck", this.nextGrayReturnCheckTick);
		return tag;
	}

	public static GrayConvergenceSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
		GrayConvergenceSavedData data = new GrayConvergenceSavedData();
		ListTag bList = tag.getList("breaches", Tag.TAG_COMPOUND);
		for (int i = 0; i < bList.size(); i++) {
			data.breaches.add(Breach.fromTag(bList.getCompound(i)));
		}
		ListTag rList = tag.getList("returnVortexes", Tag.TAG_COMPOUND);
		for (int i = 0; i < rList.size(); i++) {
			data.returnVortexes.add(ReturnVortex.fromTag(rList.getCompound(i)));
		}
		data.nextNaturalCheckTick = tag.getLong("nextNaturalCheck");
		data.nextGrayReturnCheckTick = tag.getLong("nextGrayReturnCheck");
		return data;
	}
}
