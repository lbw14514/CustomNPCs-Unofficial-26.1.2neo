package noppes.npcs.mixin.client.model.geom;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import noppes.npcs.client.ClientProxy;
import noppes.npcs.client.model.ModelNpcPlayer;
import noppes.npcs.client.parts.ModelPartConfig;
import noppes.npcs.constants.EnumParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModelPart.class, priority = 498)
public class ModelPartMixin {

   @Unique
   public ModelPartConfig cnpcs$config;

   @Inject(
           at = {@At("HEAD")},
           method = {"translateAndRotate"}
   )
   private void translateAndRotatePre(PoseStack mStack, CallbackInfo callbackInfo) {
      cnpcs$config = cnpcs$getConfig();
      if (cnpcs$config != null) {
         mStack.translate(cnpcs$config.transX, cnpcs$config.transY, cnpcs$config.transZ);
      }
   }

   @Inject(
           at = {@At("TAIL")},
           method = {"translateAndRotate"}
   )
   private void translateAndRotatePost(PoseStack mStack, CallbackInfo callbackInfo) {
      cnpcs$config = cnpcs$getConfig();
      if (cnpcs$config != null) {
         mStack.scale(cnpcs$config.scaleX, cnpcs$config.scaleY, cnpcs$config.scaleZ);
      }
   }

   @Unique
   private ModelPartConfig cnpcs$getConfig() {
      if (ClientProxy.data == null) {
         return null;
      }
      // 26.1 盔甲层走 HumanoidRenderState 不再暴露旧 inner/outer 模型 这里按当前 setupAnim 记录的 HumanoidModel 匹配
      HumanoidModel<?> playerModel = ClientProxy.playerModel;
      if (playerModel == null) {
         return null;
      }
      EnumParts part = cnpcs$getPart(playerModel);
      return part == null ? null : ClientProxy.data.getPartConfig(part);
   }

   @Unique
   private EnumParts cnpcs$getPart(HumanoidModel<?> playerModel) {
      ModelPart model = (ModelPart) (Object) this;
      if (model == playerModel.head || model == playerModel.hat) {
         return EnumParts.HEAD;
      }
      if (model == playerModel.body) {
         return EnumParts.BODY;
      }
      if (model == playerModel.leftLeg) {
         return EnumParts.LEG_LEFT;
      }
      if (model == playerModel.rightLeg) {
         return EnumParts.LEG_RIGHT;
      }
      if (model == playerModel.leftArm) {
         return EnumParts.ARM_LEFT;
      }
      if (model == playerModel.rightArm) {
         return EnumParts.ARM_RIGHT;
      }
      if (playerModel instanceof PlayerModel player) {
         if (model == player.jacket) return EnumParts.BODY;
         if (model == player.leftPants) return EnumParts.LEG_LEFT;
         if (model == player.rightPants) return EnumParts.LEG_RIGHT;
         if (model == player.leftSleeve) return EnumParts.ARM_LEFT;
         if (model == player.rightSleeve) return EnumParts.ARM_RIGHT;
      } else if (playerModel instanceof ModelNpcPlayer npcPlayer) {
         if (model == npcPlayer.jacket) return EnumParts.BODY;
         if (model == npcPlayer.leftPants) return EnumParts.LEG_LEFT;
         if (model == npcPlayer.rightPants) return EnumParts.LEG_RIGHT;
         if (model == npcPlayer.leftSleeve) return EnumParts.ARM_LEFT;
         if (model == npcPlayer.rightSleeve) return EnumParts.ARM_RIGHT;
      }
      return null;
   }

}
