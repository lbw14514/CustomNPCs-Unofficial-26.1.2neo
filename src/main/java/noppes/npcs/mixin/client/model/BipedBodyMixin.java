package noppes.npcs.mixin.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import noppes.npcs.client.ClientProxy;
import noppes.npcs.client.model.animation.AnimationHandler;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.entity.EntityCustomNpc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = HumanoidModel.class, priority = 498)
public class BipedBodyMixin {

   @SuppressWarnings("unchecked")
   @Inject(
      at = {@At("HEAD")},
      method = {"setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V"}
   )
   private void cnpcs$setupAnimPre(HumanoidRenderState state, CallbackInfo callbackInfo) {
      if (!(state instanceof RenderNPCInterface.NpcRenderState npcState) || !(npcState.npc instanceof EntityCustomNpc npc)) {
         return;
      }
      HumanoidModel<?> bipedModel = (HumanoidModel<?>) (Object) this;
      ClientProxy.data = npc.modelData;
      ClientProxy.playerModel = bipedModel;
      AnimationHandler.animateBipedPre(ClientProxy.data, state, bipedModel, npc,
            state.walkAnimationPos, state.walkAnimationSpeed, state.ageInTicks, state.yRot, state.xRot);
   }

   @SuppressWarnings("unchecked")
   @Inject(
      at = {@At("TAIL")},
      method = {"setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V"}
   )
   private void cnpcs$setupAnimPost(HumanoidRenderState state, CallbackInfo callbackInfo) {
      if (!(state instanceof RenderNPCInterface.NpcRenderState npcState) || !(npcState.npc instanceof EntityCustomNpc npc)) {
         return;
      }
      HumanoidModel<?> bipedModel = (HumanoidModel<?>) (Object) this;
      AnimationHandler.animateBipedPost(ClientProxy.data, state, bipedModel, npc,
            state.walkAnimationPos, state.walkAnimationSpeed, state.ageInTicks, state.yRot, state.xRot);
      if (npc.advanced.animationType == 1 && npc.puppet.isActive()) {
         float pi = (float) Math.PI;
         // 26.1 渲染状态已带当前帧部分刻
         float partialTicks = state.partialTick;
         if (!npc.puppet.head.disabled) {
            bipedModel.hat.xRot = bipedModel.head.xRot = npc.puppet.getRotationX(npc.puppet.head, npc.puppet.head2, partialTicks) * pi;
            bipedModel.hat.yRot = bipedModel.head.yRot = npc.puppet.getRotationY(npc.puppet.head, npc.puppet.head2, partialTicks) * pi;
            bipedModel.hat.zRot = bipedModel.head.zRot = npc.puppet.getRotationZ(npc.puppet.head, npc.puppet.head2, partialTicks) * pi;
         }
         if (!npc.puppet.body.disabled) {
            bipedModel.body.xRot = npc.puppet.getRotationX(npc.puppet.body, npc.puppet.body2, partialTicks) * pi;
            bipedModel.body.yRot = npc.puppet.getRotationY(npc.puppet.body, npc.puppet.body2, partialTicks) * pi;
            bipedModel.body.zRot = npc.puppet.getRotationZ(npc.puppet.body, npc.puppet.body2, partialTicks) * pi;
         }
         if (!npc.puppet.larm.disabled) {
            bipedModel.leftArm.xRot = npc.puppet.getRotationX(npc.puppet.larm, npc.puppet.larm2, partialTicks) * pi;
            bipedModel.leftArm.yRot = npc.puppet.getRotationY(npc.puppet.larm, npc.puppet.larm2, partialTicks) * pi;
            bipedModel.leftArm.zRot = npc.puppet.getRotationZ(npc.puppet.larm, npc.puppet.larm2, partialTicks) * pi;
            if (npc.display.getHasLivingAnimation()) {
               bipedModel.leftArm.zRot -= Mth.cos(state.ageInTicks * 0.09F) * 0.05F + 0.05F;
               bipedModel.leftArm.xRot -= Mth.sin(state.ageInTicks * 0.067F) * 0.05F;
            }
         }
         if (!npc.puppet.rarm.disabled) {
            bipedModel.rightArm.xRot = npc.puppet.getRotationX(npc.puppet.rarm, npc.puppet.rarm2, partialTicks) * pi;
            bipedModel.rightArm.yRot = npc.puppet.getRotationY(npc.puppet.rarm, npc.puppet.rarm2, partialTicks) * pi;
            bipedModel.rightArm.zRot = npc.puppet.getRotationZ(npc.puppet.rarm, npc.puppet.rarm2, partialTicks) * pi;
            if (npc.display.getHasLivingAnimation()) {
               bipedModel.rightArm.zRot += Mth.cos(state.ageInTicks * 0.09F) * 0.05F + 0.05F;
               bipedModel.rightArm.xRot += Mth.sin(state.ageInTicks * 0.067F) * 0.05F;
            }
         }
         if (!npc.puppet.rleg.disabled) {
            bipedModel.rightLeg.xRot = npc.puppet.getRotationX(npc.puppet.rleg, npc.puppet.rleg2, partialTicks) * pi;
            bipedModel.rightLeg.yRot = npc.puppet.getRotationY(npc.puppet.rleg, npc.puppet.rleg2, partialTicks) * pi;
            bipedModel.rightLeg.zRot = npc.puppet.getRotationZ(npc.puppet.rleg, npc.puppet.rleg2, partialTicks) * pi;
         }
         if (!npc.puppet.lleg.disabled) {
            bipedModel.leftLeg.xRot = npc.puppet.getRotationX(npc.puppet.lleg, npc.puppet.lleg2, partialTicks) * pi;
            bipedModel.leftLeg.yRot = npc.puppet.getRotationY(npc.puppet.lleg, npc.puppet.lleg2, partialTicks) * pi;
            bipedModel.leftLeg.zRot = npc.puppet.getRotationZ(npc.puppet.lleg, npc.puppet.lleg2, partialTicks) * pi;
         }
      }
   }

}
