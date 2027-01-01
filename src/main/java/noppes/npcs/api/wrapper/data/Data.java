package noppes.npcs.api.wrapper.data;

import java.util.*;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.INbt;
import noppes.npcs.api.entity.data.IData;
import noppes.npcs.api.wrapper.NBTWrapper;
import noppes.npcs.util.Util;

public class Data implements IData {

    protected final Map<String, Object> map = new TreeMap<>();
    protected NBTWrapper cacheNbt = null;

    @Override
    public void clear() {
        map.clear();
        cacheNbt = null;
    }

    @Override
    public Object get(String key) {
        return map.get(key);
    }

    @Override
    public String[] getKeys() {
        Set<String> sets = map.keySet();
        return sets.toArray(new String[0]);
    }

    @Override
    public INbt getNbt() {
        CustomNpcs.debugData.start(this);
        if (cacheNbt == null) {
            // 每个实例独立标签 静态空包装可写会跨实例污染
            Tag tag = map.isEmpty() ? null : Util.instance.writeObjectToNbt(map);
            cacheNbt = new NBTWrapper(tag instanceof CompoundTag ? (CompoundTag) tag : new CompoundTag());
        }
        CustomNpcs.debugData.end(this);
        return cacheNbt;
    }

    @Override
    public boolean has(String key) {
        return map.containsKey(key);
    }

    @Override
    public void put(String key, Object value) {
        cacheNbt = null;
        if (value == null) {
            remove(key);
            return;
        }
        map.put(key, value);
    }

    @Override
    public void remove(String key) {
        map.remove(key);
        cacheNbt = null;
    }

    @SuppressWarnings("unchecked")
    public void setNbt(CompoundTag compound) {
        CustomNpcs.debugData.start(this);
        Object obj = Util.instance.readObjectFromNbt(compound);
        if (obj instanceof TreeMap) {
            try {
                map.clear();
                map.putAll((TreeMap<String, Object>) obj);
                cacheNbt = null;
            }
            catch (Exception ignored) { }
        }
        CustomNpcs.debugData.end(this);
    }

    @Override
    public void setNbt(INbt nbt) { setNbt(nbt.getMCNBT()); }

}