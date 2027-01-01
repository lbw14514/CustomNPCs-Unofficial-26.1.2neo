package noppes.npcs.client.gui.elements;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import noppes.npcs.shared.client.gui.GuiBasic;
import noppes.npcs.shared.client.gui.components.GuiButtonNop;
import noppes.npcs.shared.client.gui.components.GuiTextFieldNop;
import noppes.npcs.util.ValueUtil;

public class SubGuiEditAABB extends GuiBasic {

    protected final CompoundTag nbtData;
    protected final ListTag firstProp;
    // 区分完成与取消 ESC 也要还原
    protected boolean done = false;

    public SubGuiEditAABB(CompoundTag parentNbt) {
        super();
        setBackground("smallbg.png");
        closeOnEsc = true;
        imageWidth = 200;
        imageHeight = 91;
        title = Component.translatable("element.edit.aabb.title");
        nbtData = parentNbt;
        firstProp = parentNbt.get("AABB") instanceof ListTag list ? list.copy() : new ListTag();
    }

    @Override
    public void init() {
        super.init();
        int x0 = guiLeft + 5;
        int x1 = x0 + 22;
        int x2 = guiLeft + imageWidth / 2;
        int x3 = x2 + 22;
        int y = guiTop + 17;
        ListTag aabb = nbtData.get("AABB") instanceof ListTag list ? list : new ListTag();
        double[] values = new double[6];
        for (int i = 0; i < 6; i++) {
            double d0 = i < 3 ? 0.0d : 1.0d;
            if (i < aabb.size()) { d0 = aabb.getDoubleOr(i, d0); }
            values[i] = d0;
        }
        String[] labels = { "minX", "minY", "minZ", "maxX", "maxY", "maxZ" };
        for (int i = 0; i < 3; i++) {
            addLabel(i, x0, y + 2 + i * 18, labels[i]).withSize(20, 10);
            addTextField(i, x1, y + i * 18, 69, 14, values[i]).setMinMaxDefault(-2.5f, 2.5f, 0.0f);
            addLabel(i + 3, x2, y + 2 + i * 18, labels[i + 3]).withSize(20, 10);
            addTextField(i + 3, x3, y + i * 18, 69, 14, values[i + 3]).setMinMaxDefault(-2.5f, 2.5f, 0.0f);
        }
        y = guiTop + imageHeight - 21;
        addButton(0, x0, y, "gui.done").withSize(60, 16).setHoverTexts("element.hover.aabb.done");
        addButton(1, x2 - 30, y, "gui.clear").withSize(60, 16).setHoverTexts("element.hover.aabb.clear");
        addButton(66, guiLeft + imageWidth - 65, y, "gui.cancel").withSize(60, 16).setHoverTexts("hover.exit");
    }

    @Override
    public void buttonEvent(GuiButtonNop button) {
        switch (button.id) {
            case 0: {
                ListTag list = new ListTag();
                for (int i = 0; i < 6; i++) {
                    double def = i < 3 ? 0.0d : 1.0d;
                    GuiTextFieldNop field = getTextField(i);
                    double value = field != null && field.isDouble() ? field.getDouble() : def;
                    list.add(DoubleTag.valueOf(ValueUtil.correctDouble(value, -2.5d, 2.5d)));
                }
                nbtData.put("AABB", list);
                done = true;
                onClose();
                break;
            }
            case 1: {
                nbtData.remove("AABB");
                init();
                break;
            }
            case 66: {
                onClose();
                break;
            }
            default: break;
        }
    }

    @Override
    public void onClose() {
        // 取消或 ESC 时还原进入前的 AABB
        if (!done) {
            if (firstProp.isEmpty()) { nbtData.remove("AABB"); }
            else { nbtData.put("AABB", firstProp.copy()); }
        }
        super.onClose();
    }

}
