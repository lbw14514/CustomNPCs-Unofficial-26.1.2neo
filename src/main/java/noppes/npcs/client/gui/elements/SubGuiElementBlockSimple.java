package noppes.npcs.client.gui.elements;

import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.blocks.custom.CustomBlock;
import noppes.npcs.client.compat.GuiPreview3DCompat;
import noppes.npcs.client.gui.animation.GuiNpcAnimation;
import noppes.npcs.client.renderer.obj.ModelBuffer;
import noppes.npcs.shared.client.gui.GuiBasic;
import noppes.npcs.shared.client.gui.components.GuiButtonNop;
import noppes.npcs.shared.client.gui.components.GuiTextFieldNop;
import noppes.npcs.shared.client.gui.listeners.ITextfieldListener;
import noppes.npcs.util.ValueUtil;
import org.joml.Matrix4f;

/**
 * 简单自定义方块编辑器 字段对齐 26.1 模板键名
 */
public class SubGuiElementBlockSimple extends GuiBasic implements ITextfieldListener {

    protected static boolean showAxis = false;
    protected final boolean isNew;
    protected final CustomBlock block;
    protected final CompoundTag nbtData;
    protected boolean saved = false;

    public static final Object[] SOUND_TYPES = {
            "STONE", "WOOD", "GRAVEL", "GRASS", "LILY_PAD", "METAL", "GLASS", "WOOL", "SAND", "SNOW",
            "POWDER_SNOW", "LADDER", "ANVIL", "SLIME_BLOCK", "HONEY_BLOCK", "WET_GRASS", "CORAL_BLOCK",
            "BAMBOO", "SCAFFOLDING", "CROP", "VINE", "NETHER_WART", "LANTERN", "STEM", "NYLIUM", "FUNGUS",
            "ROOTS", "SHROOMLIGHT", "WEEPING_VINES", "TWISTING_VINES", "SOUL_SAND", "SOUL_SOIL", "BASALT",
            "WART_BLOCK", "NETHERRACK", "NETHER_BRICKS", "NETHER_SPROUTS", "NETHER_ORE", "BONE_BLOCK",
            "NETHERITE_BLOCK", "ANCIENT_DEBRIS", "LODESTONE", "CHAIN", "NETHER_GOLD_ORE", "GILDED_BLACKSTONE",
            "CANDLE", "AMETHYST", "TUFF", "CALCITE", "DRIPSTONE_BLOCK", "COPPER", "CAVE_VINES",
            "SPORE_BLOSSOM", "AZALEA", "MOSS", "BIG_DRIPLEAF", "ROOTED_DIRT", "SCULK", "DEEPSLATE", "MUD",
            "PACKED_MUD", "MUDDY_MANGROVE_ROOTS", "BAMBOO_WOOD", "NETHER_WOOD", "CHERRY_WOOD",
            "CHISELED_BOOKSHELF", "SUSPICIOUS_SAND", "SUSPICIOUS_GRAVEL", "DECORATED_POT"
    };

    public SubGuiElementBlockSimple(CompoundTag data, ICustomElement element) {
        super();
        isNew = element == null;
        block = element instanceof CustomBlock custom ? custom : null;
        nbtData = data;
        setBackground("standardbg.png");
        closeOnEsc = true;
        imageWidth = 420;
        imageHeight = 237;
    }

    public CompoundTag getNbtData() { return nbtData; }

    public boolean isSaved() { return saved; }

    private CompoundTag getProperties() {
        if (nbtData.get("Properties") instanceof CompoundTag props) { return props; }
        CompoundTag props = new CompoundTag();
        nbtData.put("Properties", props);
        return props;
    }

    private int indexOf(Object[] array, String value) {
        for (int i = 0; i < array.length; i++) {
            if (array[i].toString().equalsIgnoreCase(value)) { return i; }
        }
        return 0;
    }

    @Override
    public void init() {
        super.init();
        CompoundTag props = getProperties();
        int lId = 0;
        int x0 = guiLeft + 5;
        int x1 = x0 + 125;
        int x2 = x0 + 101;
        int x3 = x0 + 202;
        int y = guiTop + 4;
        addLabel(lId++, x0, y, isNew ? "element.create.block.simple" : "element.edit.block.simple").withSize(200, 10);
        // RegistryName
        addLabel(lId++, x0, y += 11, "element.registry.name").withSize(200, 10);
        addTextField(1, x0 + 1, y += 12, 198, 12, nbtData.getStringOr("RegistryName", ""))
                .setMaxStringLength(16).setResourceLocationType(2).setAllowUppercase(false)
                .setHoverTexts("element.hover.registry.name");
        // 26.1 模板里硬度抗性亮度音效都在 Properties 下
        addLabel(lId++, x0, (y += 16) + 2, "element.hardness").withSize(123, 10);
        float destroyTime = props.getFloatOr("destroyTime", 0.0f);
        addTextField(2, x1 + 1, y, 73, 12, String.valueOf(destroyTime))
                .setMinMaxDefault(0.0d, (double) Float.MAX_VALUE, (double) destroyTime)
                .setHoverTexts("element.hover.hardness");
        addLabel(lId++, x0, (y += 16) + 2, "element.resistance").withSize(123, 10);
        float resistance = props.getFloatOr("explosionResistance", 0.0f);
        addTextField(3, x1 + 1, y, 73, 12, String.valueOf(resistance))
                .setMinMaxDefault(0.0d, (double) Float.MAX_VALUE, (double) resistance)
                .setHoverTexts("element.hover.resistance");
        addLabel(lId++, x0, (y += 16) + 2, "element.light.level").withSize(123, 10);
        int light = ValueUtil.correctInt(props.getIntOr("lightLevel", 0), 0, 15);
        addTextField(4, x1 + 1, y, 73, 12, light).setMinMaxDefault(0L, 15L, light)
                .setHoverTexts("element.hover.light.level");
        // Sound
        addLabel(lId++, x0, (y += 16) + 2, "element.sound.type").withSize(123, 10);
        addButton(5, x1, y, true, indexOf(SOUND_TYPES, props.getStringOr("sound", "STONE")), SOUND_TYPES)
                .withSize(75, 14).setHoverTexts("element.hover.sound.type");
        // bool rows
        addLabel(lId++, x0, (y += 16) + 2, "element.is.ladder").withSize(67, 10);
        addYesNo(6, x2 - 32, y, nbtData.getBooleanOr("IsLadder", false)).withSize(30, 14)
                .setHoverTexts("element.hover.is.ladder");
        addLabel(lId++, x2, y + 2, "element.is.passable").withSize(67, 10);
        addYesNo(7, x3 - 32, y, nbtData.getBooleanOr("IsPassable", false)).withSize(30, 14)
                .setHoverTexts("element.hover.is.passable");
        addLabel(lId++, x0, (y += 16) + 2, Component.literal("IsValidSpawn:")).withSize(67, 10);
        addYesNo(8, x2 - 32, y, nbtData.getBooleanOr("IsValidSpawn", false)).withSize(30, 14);
        addLabel(lId++, x2, y + 2, "element.show.in.creative").withSize(67, 10);
        boolean showCreative = !nbtData.contains("ShowInCreative") || nbtData.getBooleanOr("ShowInCreative", true);
        addYesNo(9, x3 - 32, y, showCreative).withSize(30, 14).setHoverTexts("element.hover.show.in.creative");
        // sub editors
        addButton(10, x0, y += 16, "element.edit.aabb").withSize(99, 14)
                .setHoverTexts("element.hover.edit.aabb");
        addButton(11, x2, y, "element.edit.property").withSize(99, 14)
                .setHoverTexts("element.hover.edit.property");
        y = guiTop + imageHeight - 21;
        addButton(66, x0, y, "gui.cancel").withSize(99, 14);
        addButton(16, guiLeft + imageWidth - 104, y, "gui.save").withSize(99, 14);
        // preview
        y = guiTop + 4;
        addLabel(100, guiLeft + imageWidth - 146, y, "element.preview.slot").withSize(58, 10);
        addLabel(101, guiLeft + imageWidth - 84, y, "element.preview.world").withSize(60, 10);
        addCheckBox(17, guiLeft + imageWidth - 27, y, "", "", GuiNpcAnimation.backColor == 0xFF000000)
                .withSize(10, 10).setHoverTexts("animation.hover.color");
        addCheckBox(18, guiLeft + imageWidth - 15, y, "", "", showAxis)
                .withSize(10, 10).setHoverTexts("element.hover.show.axis");
    }

    @Override
    public void buttonEvent(GuiButtonNop button) {
        CompoundTag props = getProperties();
        switch (button.id) {
            case 5: props.putString("sound", SOUND_TYPES[button.getValue()].toString()); break;
            case 6: nbtData.putBoolean("IsLadder", button.getValue() == 1); break;
            case 7: nbtData.putBoolean("IsPassable", button.getValue() == 1); break;
            case 8: nbtData.putBoolean("IsValidSpawn", button.getValue() == 1); break;
            case 9: nbtData.putBoolean("ShowInCreative", button.getValue() == 1); break;
            case 10: flushFields(); setSubGui(new SubGuiEditAABB(nbtData)); break;
            case 11: flushFields(); setSubGui(new SubGuiEditProperty(nbtData)); break;
            case 16: flushFields(); saved = true; onClose(); break;
            case 66: onClose(); break;
            case 17: GuiNpcAnimation.backColor = GuiNpcAnimation.backColor == 0xFF000000 ? 0xFFFFFFFF : 0xFF000000; break;
            case 18: showAxis = !showAxis; break;
            default: break;
        }
    }

    @Override
    public void unFocused(GuiTextFieldNop textField) {
        applyField(textField.id, textField);
    }

    private void flushFields() {
        for (int id = 1; id <= 4; id++) {
            GuiTextFieldNop field = getTextField(id);
            if (field != null) { applyField(id, field); }
        }
    }

    private void applyField(int id, GuiTextFieldNop field) {
        CompoundTag props = getProperties();
        switch (id) {
            case 1: nbtData.putString("RegistryName", field.getValue()); break;
            case 2: {
                float value = field.isFloat() ? field.getFloat() : props.getFloatOr("destroyTime", 0.0f);
                props.putFloat("destroyTime", ValueUtil.correctFloat(value, 0.0f, Float.MAX_VALUE));
                break;
            }
            case 3: {
                float value = field.isFloat() ? field.getFloat() : props.getFloatOr("explosionResistance", 0.0f);
                props.putFloat("explosionResistance", ValueUtil.correctFloat(value, 0.0f, Float.MAX_VALUE));
                break;
            }
            case 4: {
                int value = field.isInteger() ? field.getInteger() : props.getIntOr("lightLevel", 0);
                props.putInt("lightLevel", ValueUtil.correctInt(value, 0, 15));
                break;
            }
            default: break;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
        if (!hasSubGui()) { drawPreviews(graphics); }
    }

    private void drawPreviews(GuiGraphicsExtractor graphics) {
        graphics.verticalLine(guiLeft + 207, guiTop + 4, guiTop + imageHeight - 5, 0xFF373737);
        drawSlotPreview(graphics);
        drawBlockPreview(graphics);
    }

    private void drawSlotPreview(GuiGraphicsExtractor graphics) {
        int slotS = 18;
        int slotX = guiLeft + imageWidth - 148;
        int slotY = guiTop + 14;
        graphics.blit(RenderPipelines.GUI_TEXTURED, RESOURCE_SLOT, slotX, slotY, 0.0F, 0.0F, 16, 16, 256, 256);
        if (block == null) { return; }
        ItemStack stack = new ItemStack(block.asItem());
        if (!stack.isEmpty()) { graphics.item(stack, slotX + (slotS - 16) / 2, slotY + (slotS - 16) / 2); }
    }

    private void drawBlockPreview(GuiGraphicsExtractor graphics) {
        int slotS = 80;
        int slotX = guiLeft + imageWidth - 85;
        int slotY = guiTop + 14;
        graphics.fill(slotX, slotY, slotX + slotS, slotY + slotS, 0xFFF080F0);
        graphics.fill(slotX + 1, slotY + 1, slotX + slotS - 1, slotY + slotS - 1, GuiNpcAnimation.backColor);
        if (block == null) { return; }
        float centerX = slotX + slotS / 2.0F + 1.0F;
        float centerY = slotY + slotS / 2.0F + 1.0F;
        BlockState state = block.defaultBlockState();
        long time = 10000L;
        float angle = (System.currentTimeMillis() % time) * 360.0F / time;
        float scale = slotS / 1.75F;
        Matrix4f transform = ModelBuffer.guiMatrix(graphics)
                .translate(centerX - 1.25F, centerY - 1.0F, 50.0F)
                .rotate(Axis.XP.rotationDegrees(-30.0F))
                .rotate(Axis.YP.rotationDegrees(angle))
                .scale(-scale, -scale, -scale)
                .translate(-0.5F, -0.5F, -0.5F);
        if (state.getBlock() instanceof DoorBlock) { transform.translate(0.0F, -0.5F, -0.4F); }
        BlockPos pos = minecraft.level != null && player != null ? player.blockPosition() : BlockPos.ZERO;
        if (!GuiPreview3DCompat.renderBlockPreview(graphics, state, pos, transform, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY)) {
            ItemStack stack = new ItemStack(block.asItem());
            if (!stack.isEmpty()) { graphics.item(stack, (int) centerX - 8, (int) centerY - 8); }
        }
    }

}
