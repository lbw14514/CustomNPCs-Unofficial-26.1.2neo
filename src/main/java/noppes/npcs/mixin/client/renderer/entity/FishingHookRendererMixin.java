package noppes.npcs.mixin.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import noppes.npcs.client.compat.LegacyClientCompat;
import noppes.npcs.items.custom.CustomFishingRod;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.WeakHashMap;

@Mixin(value = FishingHookRenderer.class, priority = 498)
public class FishingHookRendererMixin {

    @Final @Shadow private static RenderType RENDER_TYPE;

    // 26.1 渲染状态里没有手持物品 按状态对象挂自定义鱼竿数据
    @Unique private static final Map<FishingHookRenderState, LegacyClientCompat.FishingRodRenderData> npcs$rodData = new WeakHashMap<>();

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void npcs$extractRod(FishingHook entity, FishingHookRenderState state, float partialTicks, CallbackInfo ci) {
        CustomFishingRod item = npcs$getCustomFishingRod(entity);
        if (item != null && (item.getFishingLineColor() != 0 || item.getFishingHookTexture() != null)) {
            npcs$rodData.put(state, new LegacyClientCompat.FishingRodRenderData(item.getFishingLineColor(), item.getFishingHookTexture()));
        } else {
            npcs$rodData.remove(state);
        }
    }

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private void npcs$submitRod(FishingHookRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                CameraRenderState camera, CallbackInfo ci) {
        LegacyClientCompat.FishingRodRenderData data = npcs$rodData.get(state);
        if (data == null) {
            return;
        }
        ci.cancel();
        poseStack.pushPose();
        poseStack.pushPose();
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(camera.orientation);
        Identifier customTexture = data.hookTexture();
        RenderType hookType = customTexture != null ? RenderTypes.entityTranslucent(customTexture) : RENDER_TYPE;
        submitNodeCollector.submitCustomGeometry(poseStack, hookType, (pose, buffer) -> {
            npcs$vertex(buffer, pose, state.lightCoords, 0.0F, 0, 0, 1);
            npcs$vertex(buffer, pose, state.lightCoords, 1.0F, 0, 1, 1);
            npcs$vertex(buffer, pose, state.lightCoords, 1.0F, 1, 1, 0);
            npcs$vertex(buffer, pose, state.lightCoords, 0.0F, 1, 0, 0);
        });
        poseStack.popPose();
        float xa = (float) state.lineOriginOffset.x;
        float ya = (float) state.lineOriginOffset.y;
        float za = (float) state.lineOriginOffset.z;
        float width = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
        int lineColor = data.lineColor();
        int vertexColor = ARGB.color(255, ARGB.red(lineColor), ARGB.green(lineColor), ARGB.blue(lineColor));
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, buffer) -> {
            int steps = 16;
            for (int i = 0; i < steps; i++) {
                float a0 = (float) i / steps;
                float a1 = (float) (i + 1) / steps;
                npcs$stringVertex(xa, ya, za, buffer, pose, a0, a1, vertexColor, width);
                npcs$stringVertex(xa, ya, za, buffer, pose, a1, a0, vertexColor, width);
            }
        });
        poseStack.popPose();
    }

    @Unique
    private static void npcs$vertex(VertexConsumer builder, PoseStack.Pose pose, int lightCoords, float x, int y, int u, int v) {
        builder.addVertex(pose, x - 0.5F, y - 0.5F, 0.0F)
                .setColor(-1)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(lightCoords)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Unique
    private static void npcs$stringVertex(float xa, float ya, float za, VertexConsumer buffer, PoseStack.Pose pose,
                                           float aa, float nexta, int color, float width) {
        float x = xa * aa;
        float y = ya * (aa * aa + aa) * 0.5F + 0.25F;
        float z = za * aa;
        float nx = xa * nexta - x;
        float ny = ya * (nexta * nexta + nexta) * 0.5F + 0.25F - y;
        float nz = za * nexta - z;
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= length;
        ny /= length;
        nz /= length;
        buffer.addVertex(pose, x, y, z).setColor(color).setNormal(pose, nx, ny, nz).setLineWidth(width);
    }

    @Unique
    private static CustomFishingRod npcs$getCustomFishingRod(FishingHook hook) {
        Player player = hook.getPlayerOwner();
        if (player != null) {
            ItemStack stack;
            if (player.getMainHandItem().getItem() instanceof FishingRodItem) {
                stack = player.getMainHandItem();
            } else {
                stack = player.getOffhandItem();
            }
            if (stack.getItem() instanceof CustomFishingRod item) {
                return item;
            }
        }
        return null;
    }
}
