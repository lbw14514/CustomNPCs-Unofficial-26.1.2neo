package noppes.npcs.client.gui.elements;

import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import noppes.npcs.shared.client.gui.GuiBasic;
import noppes.npcs.shared.client.gui.components.GuiButtonNop;
import noppes.npcs.shared.client.gui.components.GuiTextFieldNop;
import noppes.npcs.shared.client.gui.listeners.ITextfieldListener;
import noppes.npcs.util.TagUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 所有非简单方块子类型通用的结构化字段表单 递归编辑同一个 CompoundTag 的路径
 */
public class SubGuiElementForm extends GuiBasic implements ITextfieldListener {

    private static final int PAGE_SIZE = 10;
    private static final int ROW_HEIGHT = 16;
    private static final int BTN_PREV = 1000;
    private static final int BTN_NEXT = 1001;
    private static final int BTN_DONE = 1002;
    private static final int BTN_CANCEL = 1003;

    private enum Kind {
        STRING, NUMBER, BOOLEAN, COMPOUND, AABB, STRING_LIST, NUM_LIST, INT_ARRAY, READONLY
    }

    private static final class Row {
        final String key;
        final Kind kind;
        final byte tagType;
        final byte listElemType;
        String text;

        Row(String key, Kind kind, byte tagType, byte listElemType) {
            this.key = key;
            this.kind = kind;
            this.tagType = tagType;
            this.listElemType = listElemType;
        }
    }

    protected final CompoundTag root;
    protected final List<String> path;
    protected final CompoundTag current;
    protected final CompoundTag snapshot;
    protected final List<Row> rows = new ArrayList<>();
    protected final Map<Integer, Row> rowById = new HashMap<>();
    protected int page = 0;
    protected int pageCount = 1;
    protected boolean completed = false;

    public SubGuiElementForm(CompoundTag root) {
        this(root, new ArrayList<>());
    }

    public SubGuiElementForm(CompoundTag root, List<String> path) {
        super();
        this.root = root;
        this.path = new ArrayList<>(path);
        current = resolveCurrent();
        snapshot = current.copy();
        setBackground("standardbg.png");
        closeOnEsc = true;
        imageWidth = 420;
        imageHeight = 237;
        title = Component.translatable("gui.manage.custom.elements");
    }

    public CompoundTag getNbtData() { return root; }

    public boolean isCompleted() { return completed; }

    private CompoundTag resolveCurrent() {
        CompoundTag tag = root;
        for (String key : path) {
            if (tag.get(key) instanceof CompoundTag child) { tag = child; }
            else {
                CompoundTag child = new CompoundTag();
                tag.put(key, child);
                tag = child;
            }
        }
        return tag;
    }

    @Override
    public void init() {
        super.init();
        rows.clear();
        rowById.clear();
        collectRows();
        pageCount = Math.max(1, (rows.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        if (page >= pageCount) { page = pageCount - 1; }
        if (page < 0) { page = 0; }
        int x0 = guiLeft + 8;
        int x1 = guiLeft + 152;
        int controlW = 256;
        int y = guiTop + 30;
        int start = page * PAGE_SIZE;
        int end = Math.min(rows.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            Row row = rows.get(i);
            int id = i - start;
            rowById.put(id, row);
            addLabel(id, x0, y + 3, Component.literal(row.key)).withSize(140, 10);
            addRowControl(row, id, x1, y, controlW);
            y += ROW_HEIGHT;
        }
        addLabel(900, x0, guiTop + 17, Component.literal(pathLabel())).withSize(400, 10);
        int by = guiTop + imageHeight - 22;
        addButton(BTN_PREV, x0, by, Component.literal("上一页")).withSize(70, 16);
        addButton(BTN_NEXT, x0 + 74, by, Component.literal("下一页")).withSize(70, 16);
        addButton(BTN_DONE, guiLeft + imageWidth - 154, by, Component.literal("完成")).withSize(70, 16);
        addButton(BTN_CANCEL, guiLeft + imageWidth - 80, by, Component.literal("取消")).withSize(70, 16);
    }

    private String pathLabel() {
        String p = path.isEmpty() ? "/" : String.join(".", path);
        return p + "   " + (page + 1) + "/" + pageCount;
    }

    private void collectRows() {
        List<String> keys = new ArrayList<>(current.keySet());
        keys.sort(String::compareTo);
        for (String key : keys) {
            if ("-Description".equals(key)) { continue; }
            Tag tag = current.get(key);
            if (tag == null) { continue; }
            if (tag instanceof CompoundTag) {
                rows.add(new Row(key, Kind.COMPOUND, tag.getId(), (byte) 0));
            }
            else if (tag instanceof ListTag list) {
                int elem = TagUtil.elementType(list);
                if ("AABB".equals(key) && (list.isEmpty() || elem == Tag.TAG_DOUBLE)) {
                    rows.add(new Row(key, Kind.AABB, tag.getId(), (byte) 0));
                }
                else if (list.isEmpty()) {
                    rows.add(new Row(key, Kind.STRING_LIST, tag.getId(), (byte) 0));
                }
                else if (elem == Tag.TAG_STRING) {
                    rows.add(new Row(key, Kind.STRING_LIST, tag.getId(), (byte) elem));
                }
                else if (elem >= Tag.TAG_BYTE && elem <= Tag.TAG_DOUBLE) {
                    rows.add(new Row(key, Kind.NUM_LIST, tag.getId(), (byte) elem));
                }
                else {
                    rows.add(new Row(key, Kind.READONLY, tag.getId(), (byte) 0));
                }
            }
            else if (tag instanceof StringTag) {
                rows.add(new Row(key, Kind.STRING, tag.getId(), (byte) 0));
            }
            else if (tag instanceof ByteTag) {
                rows.add(new Row(key, isBooleanValue(key, tag) ? Kind.BOOLEAN : Kind.NUMBER, tag.getId(), (byte) 0));
            }
            else if (tag instanceof NumericTag) {
                rows.add(new Row(key, Kind.NUMBER, tag.getId(), (byte) 0));
            }
            else if (tag instanceof IntArrayTag) {
                rows.add(new Row(key, Kind.INT_ARRAY, tag.getId(), (byte) 0));
            }
            else {
                rows.add(new Row(key, Kind.READONLY, tag.getId(), (byte) 0));
            }
        }
    }

    // NBT 里 boolean 与 byte 都是 ByteTag 只有 0/1 才当布尔
    private static boolean isBooleanValue(String key, Tag tag) {
        if ("BlockType".equals(key) || "ItemType".equals(key) || "Type".equals(key)) { return false; }
        return tag.asByte().map(b -> b == 0 || b == 1).orElse(false);
    }

    private void addRowControl(Row row, int id, int x, int y, int width) {
        Tag tag = current.get(row.key);
        switch (row.kind) {
            case STRING -> {
                row.text = current.getStringOr(row.key, "");
                addTextField(id, x, y, width, 14, row.text);
            }
            case NUMBER -> {
                row.text = formatNumber(tag);
                addTextField(id, x, y, width, 14, row.text);
            }
            case BOOLEAN -> {
                boolean value = tag instanceof NumericTag n && n.byteValue() != 0;
                addButton(id, x, y, true, value ? 1 : 0, Component.literal("false"), Component.literal("true"))
                        .withSize(width, 14);
            }
            case COMPOUND -> addButton(id, x, y, Component.translatable("gui.edit")).withSize(width, 14);
            case AABB -> addButton(id, x, y, Component.translatable("element.edit.aabb")).withSize(width, 14);
            case STRING_LIST, NUM_LIST -> {
                ListTag list = tag instanceof ListTag l ? l : new ListTag();
                row.text = formatList(list);
                addTextField(id, x, y, width, 14, row.text);
            }
            case INT_ARRAY -> {
                row.text = formatIntArray(tag);
                addTextField(id, x, y, width, 14, row.text);
            }
            case READONLY -> addLabel(id + 500, x, y + 3, Component.literal(describe(tag))).withSize(width, 10);
        }
    }

    private String formatNumber(Tag tag) {
        if (tag instanceof NumericTag n) {
            return switch (tag.getId()) {
                case Tag.TAG_BYTE -> Byte.toString(n.byteValue());
                case Tag.TAG_SHORT -> Short.toString(n.shortValue());
                case Tag.TAG_LONG -> Long.toString(n.longValue());
                case Tag.TAG_FLOAT -> Float.toString(n.floatValue());
                case Tag.TAG_DOUBLE -> Double.toString(n.doubleValue());
                default -> Integer.toString(n.intValue());
            };
        }
        return "0";
    }

    private String formatList(ListTag list) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Tag tag = list.get(i);
            if (tag instanceof StringTag s) { parts.add(s.value()); }
            else if (tag instanceof NumericTag) { parts.add(formatNumber(tag)); }
            else { parts.add("Tag(" + tag.getId() + ")"); }
        }
        return String.join(", ", parts);
    }

    private String formatIntArray(Tag tag) {
        if (!(tag instanceof IntArrayTag arr)) { return ""; }
        List<String> parts = new ArrayList<>();
        for (int value : arr.getAsIntArray()) { parts.add(Integer.toString(value)); }
        return String.join(", ", parts);
    }

    private String describe(Tag tag) {
        if (tag instanceof ListTag list) { return "ListTag[" + list.size() + "]"; }
        if (tag instanceof IntArrayTag arr) { return "IntArray[" + arr.getAsIntArray().length + "]"; }
        return "Tag(" + tag.getId() + ")";
    }

    @Override
    public void unFocused(GuiTextFieldNop textField) {
        Row row = rowById.get(textField.id);
        if (row != null && isTextKind(row.kind)) { applyText(row, textField); }
    }

    private static boolean isTextKind(Kind kind) {
        return kind == Kind.STRING || kind == Kind.NUMBER || kind == Kind.STRING_LIST
                || kind == Kind.NUM_LIST || kind == Kind.INT_ARRAY;
    }

    private void applyText(Row row, GuiTextFieldNop field) {
        String value = field.getValue();
        switch (row.kind) {
            case STRING -> {
                current.putString(row.key, value);
                row.text = value;
            }
            case NUMBER -> {
                if (applyNumber(row, value)) { row.text = value; }
                else { field.setValue(row.text == null ? "" : row.text); }
            }
            case STRING_LIST -> {
                current.put(row.key, parseStringList(value));
                row.text = value;
            }
            case NUM_LIST -> {
                try {
                    current.put(row.key, parseNumberList(value, row.listElemType));
                    row.text = value;
                } catch (NumberFormatException e) {
                    field.setValue(row.text == null ? "" : row.text);
                }
            }
            case INT_ARRAY -> {
                try {
                    current.putIntArray(row.key, parseIntArray(value));
                    row.text = value;
                } catch (NumberFormatException e) {
                    field.setValue(row.text == null ? "" : row.text);
                }
            }
            default -> { }
        }
    }

    private boolean applyNumber(Row row, String text) {
        try {
            String s = text.trim();
            switch (row.tagType) {
                case Tag.TAG_BYTE -> current.putByte(row.key, (byte) Integer.parseInt(s));
                case Tag.TAG_SHORT -> current.putShort(row.key, Short.parseShort(s));
                case Tag.TAG_INT -> current.putInt(row.key, Integer.parseInt(s));
                case Tag.TAG_LONG -> current.putLong(row.key, Long.parseLong(s));
                case Tag.TAG_FLOAT -> current.putFloat(row.key, Float.parseFloat(s));
                case Tag.TAG_DOUBLE -> current.putDouble(row.key, Double.parseDouble(s));
                default -> { return false; }
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private ListTag parseStringList(String text) {
        ListTag list = new ListTag();
        if (text.trim().isEmpty()) { return list; }
        for (String part : text.split(",")) {
            String s = part.trim();
            if (!s.isEmpty()) { list.add(StringTag.valueOf(s)); }
        }
        return list;
    }

    private ListTag parseNumberList(String text, byte elemType) {
        ListTag list = new ListTag();
        if (text.trim().isEmpty()) { return list; }
        for (String part : text.split(",")) {
            String s = part.trim();
            if (s.isEmpty()) { continue; }
            switch (elemType) {
                case Tag.TAG_BYTE -> list.add(ByteTag.valueOf((byte) Integer.parseInt(s)));
                case Tag.TAG_SHORT -> list.add(ShortTag.valueOf(Short.parseShort(s)));
                case Tag.TAG_INT -> list.add(IntTag.valueOf(Integer.parseInt(s)));
                case Tag.TAG_LONG -> list.add(LongTag.valueOf(Long.parseLong(s)));
                case Tag.TAG_FLOAT -> list.add(FloatTag.valueOf(Float.parseFloat(s)));
                case Tag.TAG_DOUBLE -> list.add(DoubleTag.valueOf(Double.parseDouble(s)));
                default -> throw new NumberFormatException("unknown list element type");
            }
        }
        return list;
    }

    private int[] parseIntArray(String text) {
        if (text.trim().isEmpty()) { return new int[0]; }
        List<Integer> values = new ArrayList<>();
        for (String part : text.split(",")) {
            String s = part.trim();
            if (s.isEmpty()) { continue; }
            if (s.startsWith("0x") || s.startsWith("0X")) { values.add(Integer.parseUnsignedInt(s.substring(2), 16)); }
            else { values.add(Integer.parseInt(s)); }
        }
        int[] result = new int[values.size()];
        for (int i = 0; i < result.length; i++) { result[i] = values.get(i); }
        return result;
    }

    private void commitTextFields() {
        for (Map.Entry<Integer, Row> entry : rowById.entrySet()) {
            Row row = entry.getValue();
            if (!isTextKind(row.kind)) { continue; }
            GuiTextFieldNop field = getTextField(entry.getKey());
            if (field != null) { applyText(row, field); }
        }
    }

    @Override
    public void buttonEvent(GuiButtonNop button) {
        switch (button.id) {
            case BTN_PREV -> {
                commitTextFields();
                page = Math.max(0, page - 1);
                init();
            }
            case BTN_NEXT -> {
                commitTextFields();
                page = Math.min(pageCount - 1, page + 1);
                init();
            }
            case BTN_DONE -> {
                commitTextFields();
                completed = true;
                onClose();
            }
            case BTN_CANCEL -> onClose();
            default -> {
                Row row = rowById.get(button.id);
                if (row == null) { return; }
                if (row.kind == Kind.BOOLEAN) {
                    current.putBoolean(row.key, button.getValue() == 1);
                }
                else if (row.kind == Kind.COMPOUND) {
                    commitTextFields();
                    List<String> childPath = new ArrayList<>(path);
                    childPath.add(row.key);
                    setSubGui(new SubGuiElementForm(root, childPath));
                }
                else if (row.kind == Kind.AABB) {
                    commitTextFields();
                    setSubGui(new SubGuiEditAABB(current));
                }
            }
        }
    }

    @Override
    public void onClose() {
        // 未点完成时还原 包含 ESC 与嵌套子表单取消
        if (!completed) { restoreSnapshot(); }
        super.onClose();
    }

    private void restoreSnapshot() {
        List<String> keys = new ArrayList<>(current.keySet());
        for (String key : keys) { current.remove(key); }
        for (Map.Entry<String, Tag> entry : snapshot.entrySet()) {
            current.put(entry.getKey(), entry.getValue().copy());
        }
    }

}
