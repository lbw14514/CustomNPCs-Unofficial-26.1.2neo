package noppes.npcs.client.compat;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.state.BannerRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.client.model.custom.CustomCube;
import noppes.npcs.controllers.FactionController;
import noppes.npcs.controllers.data.Faction;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;

// 26.1 移除 BlockEntityWithoutLevelRenderer 与旧渲染状态 这里集中放势力旗帜渲染与协议屏幕共用的小工具
public final class LegacyClientCompat {

    public static final Model<BannerRenderState> BANNER_FACTION_FLAG = new BannerFlagModel(
            new ModelPart(Collections.singletonList(CustomCube.createBannerFlag()), new HashMap<>()));

    public static final ModelPart SHIELD_FACTION_FLAG = new ModelPart(
            Collections.singletonList(CustomCube.createShieldFlag()), new HashMap<>());

    private LegacyClientCompat() {
    }

    public static @Nullable Identifier resolveFlag(@Nullable Identifier resourceFlag, int factionId) {
        if (resourceFlag != null) {
            return resourceFlag;
        }
        Faction faction = FactionController.instance.getFaction(factionId);
        return faction != null ? faction.flag : null;
    }

    public static @Nullable Identifier resolveShieldFlag(@Nullable DataComponentGetter components) {
        if (components == null) {
            return null;
        }
        CompoundTag compound = null;
        TypedEntityData<BlockEntityType<?>> blockData = components.get(DataComponents.BLOCK_ENTITY_DATA);
        if (blockData != null) {
            compound = blockData.copyTagWithoutId();
        }
        if (compound == null) {
            CustomData customData = components.get(DataComponents.CUSTOM_DATA);
            if (customData != null) {
                CompoundTag tag = customData.copyTag();
                if (tag.contains("BlockEntityTag")) {
                    compound = tag.getCompoundOrEmpty("BlockEntityTag");
                }
            }
        }
        if (compound == null) {
            return null;
        }
        if (compound.contains("FlagResource")) {
            String resource = compound.getStringOr("FlagResource", "");
            if (!resource.isEmpty()) {
                return Identifier.parse(NoppesUtilServer.validLocation(resource));
            }
        }
        if (compound.contains("FactionID")) {
            Faction faction = FactionController.instance.getFaction(compound.getIntOr("FactionID", -1));
            if (faction != null) {
                return faction.flag;
            }
        }
        return null;
    }

    public record FishingRodRenderData(int lineColor, Identifier hookTexture) {
    }

    private static final class BannerFlagModel extends Model<BannerRenderState> {

        private BannerFlagModel(ModelPart root) {
            super(root, RenderTypes::entityCutout);
        }

        @Override
        public void setupAnim(BannerRenderState state) {
            this.root.xRot = (-0.0125F + 0.01F * Mth.cos((float) (Math.PI * 2) * state.phase)) * (float) Math.PI;
            boolean wall = state.attachmentType == BannerBlock.AttachmentType.WALL;
            this.root.y = wall ? -20.5F : -44.0F;
            this.root.z = wall ? 10.5F : 0.0F;
        }
    }
}
