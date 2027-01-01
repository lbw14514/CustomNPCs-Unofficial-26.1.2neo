package noppes.npcs.mixin.world.level.block.entity;

import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.ValueInput;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.api.mixin.world.level.block.entity.ITileEntityBanner;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(value = BannerBlockEntity.class, priority = 498)
public class BannerBlockEntityMixin implements ITileEntityBanner {

    @Mutable @Final @Shadow private DyeColor baseColor;
    @Shadow private BannerPatternLayers patterns;

    @Unique public int npcs$factionId = -1;
    @Unique public Identifier npcs$resourceFlag = null;

    @Override
    public int npcs$getFactionId() { return npcs$factionId; }

    @Override
    public void npcs$setFactionId(int newFactionId) {
        if (newFactionId < 0) { newFactionId = -1; }
        npcs$factionId = newFactionId;
        if (npcs$factionId > -1) { npcs$clearMain(); }
    }

    @Override
    public Identifier npcs$getResourceFlag() { return npcs$resourceFlag; }

    @Override
    public void npcs$setResourceFlag(Identifier newResourceFlag) {
        npcs$resourceFlag = newResourceFlag;
        if (npcs$resourceFlag != null) { npcs$clearMain(); }
    }

    /**
     * @author BetaZavr
     * @reason Added faction ID for flag display
     */
    @Inject(method = "saveAdditional(Lnet/minecraft/world/level/storage/ValueOutput;)V", at = @At("TAIL"))
    public void npcs$saveAdditional(net.minecraft.world.level.storage.ValueOutput compound, CallbackInfo ci) {
        compound.putInt("FactionID", npcs$factionId);
        if (npcs$resourceFlag != null) { compound.putString("FlagResource", npcs$resourceFlag.toString()); }
    }

    @Inject(method = "loadAdditional(Lnet/minecraft/world/level/storage/ValueInput;)V", at = @At("TAIL"))
    public void npcs$loadAdditional(ValueInput input, CallbackInfo ci) {
        boolean needClear = false;
        Optional<Integer> factionId = input.getInt("FactionID");
        if (factionId.isPresent()) {
            npcs$factionId = factionId.get();
            needClear = true;
        }
        Optional<String> flagResource = input.getString("FlagResource");
        if (flagResource.isPresent() && !flagResource.get().isEmpty()) {
            npcs$resourceFlag = Identifier.parse(NoppesUtilServer.validLocation(flagResource.get()));
            needClear = true;
        }
        if (needClear) { npcs$clearMain(); }
    }

    @Inject(method = "applyImplicitComponents(Lnet/minecraft/core/component/DataComponentGetter;)V", at = @At("TAIL"))
    public void npcs$applyImplicitComponents(DataComponentGetter components, CallbackInfo ci) {
        CompoundTag compound = null;
        TypedEntityData<BlockEntityType<?>> blockData = components.get(DataComponents.BLOCK_ENTITY_DATA);
        if (blockData != null) { compound = blockData.copyTagWithoutId(); }
        if (compound == null) {
            CustomData customData = components.get(DataComponents.CUSTOM_DATA);
            if (customData != null) {
                CompoundTag tag = customData.copyTag();
                if (tag.contains("BlockEntityTag")) { compound = tag.getCompoundOrEmpty("BlockEntityTag"); }
            }
        }
        npcs$readFlagData(compound);
    }

    @Unique
    private void npcs$readFlagData(CompoundTag compound) {
        if (compound == null) { return; }
        boolean needClear = false;
        if (compound.contains("FactionID")) {
            npcs$factionId = compound.getIntOr("FactionID", -1);
            needClear = true;
        }
        if (compound.contains("FlagResource")) {
            String resource = compound.getStringOr("FlagResource", "");
            if (!resource.isEmpty()) {
                npcs$resourceFlag = Identifier.parse(NoppesUtilServer.validLocation(resource));
                needClear = true;
            }
        }
        if (needClear) { npcs$clearMain(); }
    }

    @Unique
    private void npcs$clearMain() {
        baseColor = DyeColor.WHITE;
        patterns = BannerPatternLayers.EMPTY;
    }

}
