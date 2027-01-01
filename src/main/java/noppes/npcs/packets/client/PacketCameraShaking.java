package noppes.npcs.packets.client;

import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.client.compat.CameraShakeCompat;
import noppes.npcs.shared.common.PacketBasic;

public class PacketCameraShaking extends PacketBasic {

   protected static int channelId;
   private final int time;
   private final int amplitude;
   private final int type;
   private final boolean fading;
   private final boolean stop;

   public PacketCameraShaking(int timeIn, int amplitudeIn, int typeIn, boolean fadingIn) {
      time = timeIn;
      amplitude = amplitudeIn;
      type = typeIn;
      fading = fadingIn;
      stop = false;
   }

   private PacketCameraShaking(boolean stopIn) {
      time = 0;
      amplitude = 0;
      type = 0;
      fading = false;
      stop = stopIn;
   }

   public static PacketCameraShaking stopPacket() {
      return new PacketCameraShaking(true);
   }

   @OnlyIn(Dist.CLIENT)
   public static void playLocal(int time, int amplitude, int type, boolean fading) {
      CameraShakeCompat.start(time, amplitude, type, fading);
   }

   @OnlyIn(Dist.CLIENT)
   public static void stopLocal() {
      CameraShakeCompat.stop();
   }

   public static void encode(PacketCameraShaking msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.stop);
      if (!msg.stop) {
         buf.writeInt(msg.time);
         buf.writeInt(msg.amplitude);
         buf.writeInt(msg.type);
         buf.writeBoolean(msg.fading);
      }
   }

   public static PacketCameraShaking decode(FriendlyByteBuf buf) {
      boolean stop = buf.readBoolean();
      if (stop) { return stopPacket(); }
      return new PacketCameraShaking(buf.readInt(), buf.readInt(), buf.readInt(), buf.readBoolean());
   }

   @Override
   public int getChannelId() { return channelId; }

   @OnlyIn(Dist.CLIENT)
   protected void handle() {
      if (stop) { CameraShakeCompat.stop(); }
      else { CameraShakeCompat.start(time, amplitude, type, fading); }
   }

}
