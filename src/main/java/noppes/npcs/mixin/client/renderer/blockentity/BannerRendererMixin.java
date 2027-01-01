package noppes.npcs.mixin.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.object.banner.BannerModel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.blockentity.state.BannerRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.api.mixin.world.level.block.entity.ITileEntityBanner;
import noppes.npcs.client.compat.LegacyClientCompat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.WeakHashMap;

@Mixin(value = BannerRenderer.class, priority = 498)
public class BannerRendererMixin {

    @Final @Shadow private SpriteGetter sprites;
    @Final @Shadow private BannerModel standingModel;
    @Final @Shadow private BannerModel wallModel;

    // 26.1 把方块实体数据拆成 extract/submit 两段 渲染状态里没有方块实体引用 只能按状态对象挂旗贴图
    @Unique private static final Map<BannerRenderState, Identifier> npcs$factionFlags = new WeakHashMap<>();

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void npcs$extractFlag(BannerBlockEntity blockEntity, BannerRenderState state, float partialTicks,
                                  Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress, CallbackInfo ci) {
        Identifier resource = null;
        if (blockEntity instanceof ITileEntityBanner mix) {
            resource = LegacyClientCompat.resolveFlag(mix.npcs$getResourceFlag(), mix.npcs$getFactionId());
        }
        if (resource != null) {
            npcs$factionFlags.put(state, resource);
        } else {
            npcs$factionFlags.remove(state);
        }
    }

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private void npcs$submitFlag(BannerRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                 CameraRenderState camera, CallbackInfo ci) {
        Identifier resource = npcs$factionFlags.get(state);
        if (resource == null) {
            return;
        }
        ci.cancel();
        poseStack.pushPose();
        poseStack.mulPose(state.transformation);
        BannerModel model = state.attachmentType == BannerBlock.AttachmentType.WALL ? this.wallModel : this.standingModel;
        submitNodeCollector.submitModel(model, Unit.INSTANCE, poseStack, state.lightCoords, OverlayTexture.NO_OVERLAY,
                -1, Sheets.BANNER_BASE, this.sprites, 0, state.breakProgress);
        submitNodeCollector.submitModel(LegacyClientCompat.BANNER_FACTION_FLAG, state, poseStack, resource,
                state.lightCoords, OverlayTexture.NO_OVERLAY, 0, state.breakProgress);
        poseStack.popPose();
    }
}
