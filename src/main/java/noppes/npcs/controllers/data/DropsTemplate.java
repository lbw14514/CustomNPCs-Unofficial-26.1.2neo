package noppes.npcs.controllers.data;

import java.util.*;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import noppes.npcs.entity.data.DropSet;

public class DropsTemplate {

    public final Map<String, Map<Integer, DropSet>> groups = new TreeMap<>(); // <id, <pos, drop>>
    private boolean allDropsFromGroup = false; // or random
    private final Random rnd = new Random();

    public DropsTemplate() { groups.put("default", new TreeMap<>()); }

    public DropsTemplate(CompoundTag nbtTemplate) {
        this();
        load(nbtTemplate);
    }

    public DropSet addDropItem(String id, ItemStack item, double chance) {
        if (id == null ||id.isEmpty()) { id = "Group #" + groups.size(); }
        if (!groups.containsKey(id)) { groups.put(id, new TreeMap<>()); }
        DropSet ds = new DropSet(null);
        ds.item = item;
        ds.setChance(chance);
        ds.pos = groups.get(id).size();
        groups.get(id).put(ds.pos, ds);
        return ds;
    }

    public List<DropSet> getDrops() {
        List<DropSet> allDrops = new ArrayList<>();
        for (String groupId : groups.keySet()) {
            ArrayList<DropSet> preList = new ArrayList<>(groups.get(groupId).values());
            if (preList.isEmpty()) { continue; }
            if (allDropsFromGroup) { allDrops.addAll(preList); }
            else { allDrops.add(preList.get(rnd.nextInt(preList.size()))); }
        }
        return allDrops;
    }

    public CompoundTag getNBT() {
        CompoundTag nbtTemplate = new CompoundTag();
        nbtTemplate.putBoolean("DropType", allDropsFromGroup);
        for (String id : groups.keySet()) {
            ListTag list = new ListTag();
            for (DropSet ds : groups.get(id).values()) { list.add(ds.save()); }
            // 兼容旧版 Group_ 键前缀
            nbtTemplate.put("Group_" + id, list);
        }
        return nbtTemplate;
    }

    public void load(CompoundTag nbtTemplate) {
        // 旧版整数 DropType 用 3 表示每组全部 新版布尔直接读
        if (nbtTemplate.get("DropType") instanceof IntTag type) { allDropsFromGroup = type.intValue() == 3; }
        else if (nbtTemplate.contains("DropType")) { allDropsFromGroup = nbtTemplate.getBooleanOr("DropType", false); }
        groups.clear();
        for (String key : nbtTemplate.keySet()) {
            if ("DropType".equals(key)) { continue; } // 控制键不是分组
            // 只剥一层前缀 保存再读取才不会反复叠加
            String id = key.startsWith("Group_") ? key.substring("Group_".length()) : key;
            if (id.isEmpty()) { continue; }
            ListTag list = nbtTemplate.getListOrEmpty(key);
            if (!groups.containsKey(id)) { groups.put(id, new TreeMap<>()); }
            for (int j = 0; j < list.size(); j++) {
                DropSet ds = new DropSet(null);
                ds.load(list.getCompoundOrEmpty(j));
                ds.pos = j;
                groups.get(id).put(ds.pos, ds);
            }
        }
    }

    public void removeDrop(String groupId, int slot) {
        if (!groups.containsKey(groupId) || !groups.get(groupId).containsKey(slot)) { return; }
        if (groups.get(groupId).remove(slot) != null) {
            int j = 0;
            for (int s : groups.get(groupId).keySet()) { groups.get(groupId).get(s).pos = j++; }
        }
    }

    public void removeGroup(String groupId) { groups.remove(groupId); }

    public static DropsTemplate from(DropsTemplate dropTemplate) {
        DropsTemplate dt = new DropsTemplate();
        if (dropTemplate != null) { dt.load(dropTemplate.getNBT()); }
        return dt;
    }

}
