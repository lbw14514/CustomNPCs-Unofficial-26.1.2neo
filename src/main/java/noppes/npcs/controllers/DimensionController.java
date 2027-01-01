package noppes.npcs.controllers;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.gui.IDimensionGetter;
import noppes.npcs.controllers.data.DimensionData;
import noppes.npcs.dimensions.DimensionHandler;
import noppes.npcs.shared.common.util.LogWriter;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.File;
import java.util.*;

public class DimensionController {

    private static boolean isLoad = false;
    private static final Map<String, DimensionData> data = new LinkedHashMap<>();

    public static void load() {
        if (isLoad) { return; }
        File dir = CustomNpcs.getLevelSaveDirectory();
        if (dir != null) {
            File file = new File(dir, "dimensions.dat");
            if (file.exists()) {
                try { load(NbtIo.readCompressed(file.toPath(),  net.minecraft.nbt.NbtAccounter.unlimitedHeap())); } catch (Exception e) { LogWriter.error(e); }
            }
            isLoad = true;
        }
    }

    public static void load(CompoundTag compound) {
        if (compound == null) { return; }
        data.clear();
        for (int i = 0; i < compound.getListOrEmpty("Data").size(); i++) {
            CompoundTag nbt = compound.getListOrEmpty("Data").getCompoundOrEmpty(i);
            data.put(nbt.getStringOr("id", ""), new DimensionData(nbt));
        }
        refreshClientDimensionGui();
    }

    private static void refreshClientDimensionGui() {
        if (FMLEnvironment.getDist() != Dist.CLIENT) { return; }
        // 专用服务端没有 Minecraft 客户端类，反射隔离避免类加载报错
        try {
            Object minecraft = Class.forName("net.minecraft.client.Minecraft").getMethod("getInstance").invoke(null);
            Object screen = minecraft.getClass().getField("screen").get(minecraft);
            if (screen instanceof IDimensionGetter gui) { gui.resetDimension(); }
        } catch (Throwable ignored) { }
    }

    public static void save() {
        File file = new File(CustomNpcs.getLevelSaveDirectory(), "dimensions.dat");
        CompoundTag compound = new CompoundTag();
        ListTag list = new ListTag();
        for (String location : data.keySet()) {
            CompoundTag nbt = data.get(location).save();
            nbt.putString("name", location);
            list.add(nbt);
        }
        compound.put("Data", list);
        try { NbtIo.writeCompressed(compound, file.toPath()); } catch (Exception e) { LogWriter.error(e); }
    }

    public static List<String> getLineKeys() {
        return new ArrayList<>(data.keySet());
    }

    public static boolean has(ResourceKey<Level> location) {
        if (location == null) { return false; }
        for (String line : data.keySet()) {
            if (line.equals(location.identifier().toString())) { return true; }
        }
        return false;
    }

    public static void setSpawn(Level level, BlockPos pos, float angle) {
        if (level == null || pos == null) { return; }
        String key = level.dimension().identifier().toString();
        if (!data.containsKey(key)) { data.put(key, new DimensionData(level)); }
        data.get(key).spawnPos = pos;
        data.get(key).spawnAngle = angle;
        save();
    }

    public static @Nonnull DimensionData get(ServerLevel level) {
        if (level == null) { return new DimensionData(); }
        String key = level.dimension().identifier().toString();
        if (data.containsKey(key)) { return data.get(key); }
        data.put(key, new DimensionData(level));
        return data.get(key);
    }

    public static @Nullable DimensionData get(String dimensionId) {
        if (data.containsKey(dimensionId)) { return data.get(dimensionId); }
        return null;
    }


    public static void deleteDimension(ServerPlayer player, ResourceKey<Level> dimensionID) {
        if (dimensionID == null || CustomNpcs.Server == null) { return; }
        // 实际标记与卸载逻辑已迁到 DimensionHandler 的 SavedData
        DimensionHandler.getInstance().deleteDimension(player, dimensionID);
    }

    public static void restoreDimension(ServerPlayer player, ResourceKey<Level> dimension) {
        if (dimension == null || CustomNpcs.Server == null) { return; }
        DimensionHandler.getInstance().restoreDimension(player, dimension);
    }

    public static boolean isDelete(ResourceKey<Level> id) {
        if (id == null || CustomNpcs.Server == null) { return false; }
        return DimensionHandler.getInstance().isDelete(id);
    }

}
