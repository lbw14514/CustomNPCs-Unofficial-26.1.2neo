package noppes.npcs.client.compat;

import net.minecraft.util.Mth;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import noppes.npcs.CustomNpcs;
import net.neoforged.api.distmarker.Dist;

@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public class CameraShakeCompat {

   private static int totalTicks;
   private static int remainingTicks;
   private static float amplitude;
   private static int type;
   private static boolean fading;

   public static void start(int time, int amplitudeIn, int typeIn, boolean fadingIn) {
      totalTicks = Math.max(1, time);
      remainingTicks = totalTicks;
      amplitude = amplitudeIn;
      type = typeIn;
      fading = fadingIn;
   }

   public static void stop() {
      remainingTicks = 0;
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent.Post event) {
      if (remainingTicks > 0) { remainingTicks--; }
   }

   @SubscribeEvent
   public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
      if (remainingTicks <= 0 || amplitude <= 0) { return; }
      float elapsed = totalTicks - remainingTicks + (float) event.getPartialTick();
      float fade = fading ? Mth.clamp(remainingTicks / (float) totalTicks, 0f, 1f) : 1f;
      float amp = amplitude * fade;
      float yaw = 0f;
      float pitch = 0f;
      float roll = 0f;
      switch (type) {
         case 0 -> {
            yaw = Mth.sin(elapsed * 1.7f) * amp * 0.05f;
            pitch = Mth.cos(elapsed * 2.3f) * amp * 0.05f;
         }
         case 1 -> pitch = Mth.sin(elapsed * 1.3f) * amp * 0.08f;
         case 2 -> yaw = Mth.sin(elapsed * 1.3f) * amp * 0.08f;
         case 3 -> roll = Mth.sin(elapsed * 1.1f) * amp * 0.15f;
         case 4 -> {
            yaw = Mth.cos(elapsed * 1.5f) * amp * 0.05f;
            pitch = Mth.sin(elapsed * 1.5f) * amp * 0.05f;
         }
         default -> {
            yaw = Mth.sin(elapsed * 1.9f) * amp * 0.05f;
            pitch = Mth.cos(elapsed * 2.7f) * amp * 0.05f;
            roll = Mth.sin(elapsed * 1.1f) * amp * 0.08f;
         }
      }
      event.setYaw(event.getYaw() + yaw);
      event.setPitch(event.getPitch() + pitch);
      event.setRoll(event.getRoll() + roll);
   }

}
