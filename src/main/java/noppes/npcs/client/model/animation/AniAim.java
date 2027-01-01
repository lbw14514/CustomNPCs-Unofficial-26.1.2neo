package noppes.npcs.client.model.animation;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;

public class AniAim implements AnimationBase {

   public void animatePre(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, Entity entity, HumanoidModel<?> model, int animationStart) {
      HumanoidRenderState state = AnimationHandler.getRenderState();
      if (state != null) {
         state.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
      }
   }

   public void animatePost(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, Entity entity, HumanoidModel<?> model, int animationStart) {
      HumanoidRenderState state = AnimationHandler.getRenderState();
      if (state != null) {
         state.rightArmPose = HumanoidModel.ArmPose.EMPTY;
      }
   }

}
