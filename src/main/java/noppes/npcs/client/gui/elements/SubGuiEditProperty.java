package noppes.npcs.client.gui.elements;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import noppes.npcs.shared.client.gui.GuiBasic;
import noppes.npcs.shared.client.gui.components.GuiButtonNop;
import noppes.npcs.shared.client.gui.components.GuiTextFieldNop;
import noppes.npcs.shared.client.gui.listeners.ITextfieldListener;
import noppes.npcs.util.ValueUtil;

public class SubGuiEditProperty extends GuiBasic implements ITextfieldListener {

    protected final CompoundTag nbtData;
    protected final CompoundTag firstProp;
    protected byte type;
    protected int typeIndex;
    // 区分完成与取消 ESC 也要还原
    protected boolean done = false;

    protected static final Object[] PROP_TYPES = {
            Component.translatable("ai.tactic.none"), // 0
            Component.translatable("element.property.type.boolean"),   // 1
            Component.translatable("element.property.type.integer"),   // 3
            Component.translatable("element.property.type.direction")  // 4
    };

    public SubGuiEditProperty(CompoundTag parentNbt) {
        super();
        setBackground("smallbg.png");
        closeOnEsc = true;
        imageWidth = 200;
        imageHeight = 110;
        title = Component.translatable("element.edit.property.title");
        nbtData = parentNbt;
        CompoundTag prop = parentNbt.get("Property") instanceof CompoundTag tag ? tag : new CompoundTag();
        firstProp = prop.copy();
        type = prop.contains("Type") ? prop.getByteOr("Type", (byte) 0) : (byte) 0;
        // 1->1, 3->2, 4->3 对应下拉索引
        typeIndex = type == 1 ? 1 : type == 3 ? 2 : type == 4 ? 3 : 0;
    }

    @Override
    public void init() {
        super.init();
        int x0 = guiLeft + 5;
        int x1 = x0 + 76;
        int y = guiTop + 17;
        CompoundTag prop = nbtData.get("Property") instanceof CompoundTag tag ? tag : new CompoundTag();
        String name = prop.contains("Name") ? prop.getStringOr("Name", "") : type == 4 ? "facing" : "value";
        int min = prop.contains("Min") ? prop.getIntOr("Min", 0) : 0;
        int max = prop.contains("Max") ? prop.getIntOr("Max", 3) : 3;

        addLabel(0, x0, y + 2, "element.property.type").withSize(74, 10);
        addButton(0, x1, y, true, typeIndex, PROP_TYPES).withSize(114, 16).setHoverTexts("element.hover.property.type");

        // GuiLabel 隐藏仍会绘制 这里按类型只添加需要的行
        if (typeIndex > 0) {
            addLabel(1, x0, (y += 18) + 2, "element.property.name").withSize(74, 10);
            addTextField(0, x1 + 1, y + 1, 112, 14, name).setMaxStringLength(16).setResourceLocationType(2)
                    .setHoverTexts("element.hover.registry.name");
        }
        if (typeIndex == 2) {
            // int min
            addLabel(2, x0, (y += 18) + 2, "gui.min").withSize(74, 10);
            addTextField(1, x1 + 1, y + 1, 112, 14, min).setMinMaxDefault(0L, 64L, min)
                    .setHoverTexts("element.hover.property.min");
            // int max
            addLabel(3, x0, (y += 18) + 2, "gui.max").withSize(74, 10);
            addTextField(2, x1 + 1, y + 1, 112, 14, max).setMinMaxDefault(0L, 64L, max)
                    .setHoverTexts("element.hover.property.max");
        }
        // done
        y = guiTop + imageHeight - 21;
        addButton(1, x0, y, "gui.done").withSize(60, 16).setHoverTexts("element.hover.property.done");
        addButton(2, guiLeft + imageWidth / 2 - 30, y, "gui.clear").withSize(60, 16).setHoverTexts("element.hover.property.clear");
        addButton(66, guiLeft + imageWidth - 65, y, "gui.cancel").withSize(60, 16).setHoverTexts("hover.exit");
    }

    private CompoundTag getProperty() {
        if (nbtData.get("Property") instanceof CompoundTag prop) { return prop; }
        CompoundTag prop = new CompoundTag();
        nbtData.put("Property", prop);
        return prop;
    }

    @Override
    public void buttonEvent(GuiButtonNop button) {
        switch (button.id) {
            case 0: {
                typeIndex = button.getValue();
                type = (byte) (typeIndex == 1 ? 1 : typeIndex == 2 ? 3 : typeIndex == 3 ? 4 : 0);
                if (type == 0) { nbtData.remove("Property"); }
                else {
                    CompoundTag prop = getProperty();
                    prop.putByte("Type", type);
                    if (type != 3) {
                        prop.remove("Min");
                        prop.remove("Max");
                    }
                    else {
                        if (!prop.contains("Min")) { prop.putInt("Min", 0); }
                        if (!prop.contains("Max")) { prop.putInt("Max", 3); }
                    }
                }
                init();
                break;
            }
            case 1: {
                flushFields();
                done = true;
                onClose();
                break;
            }
            case 2: {
                nbtData.remove("Property");
                typeIndex = 0;
                type = 0;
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
    public void unFocused(GuiTextFieldNop textField) {
        if (typeIndex <= 0) { return; }
        switch (textField.id) {
            case 0: applyName(textField); break;
            case 1: applyInt("Min", textField, 0); break;
            case 2: applyInt("Max", textField, 3); break;
            default: break;
        }
    }

    private void flushFields() {
        if (typeIndex <= 0) { return; }
        GuiTextFieldNop name = getTextField(0);
        if (name != null) { applyName(name); }
        if (typeIndex == 2) {
            GuiTextFieldNop min = getTextField(1);
            GuiTextFieldNop max = getTextField(2);
            if (min != null) { applyInt("Min", min, 0); }
            if (max != null) { applyInt("Max", max, 3); }
        }
    }

    private void applyName(GuiTextFieldNop field) {
        CompoundTag prop = getProperty();
        if (!prop.contains("Type")) { prop.putByte("Type", type); }
        prop.putString("Name", field.getValue());
    }

    private void applyInt(String key, GuiTextFieldNop field, int def) {
        if (type != 3) { return; }
        int value = field.isInteger() ? field.getInteger() : def;
        getProperty().putInt(key, ValueUtil.correctInt(value, 0, 64));
    }

    @Override
    public void onClose() {
        // 取消或 ESC 时还原进入前的 Property
        if (!done) {
            if (firstProp.isEmpty()) { nbtData.remove("Property"); }
            else { nbtData.put("Property", firstProp.copy()); }
        }
        super.onClose();
    }

}
