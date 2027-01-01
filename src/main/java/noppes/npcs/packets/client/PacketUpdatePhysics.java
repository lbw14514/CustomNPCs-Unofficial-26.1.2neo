package noppes.npcs.packets.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.controllers.PhysicsHelper;
import noppes.npcs.shared.common.PacketBasic;
import noppes.npcs.shared.common.util.LogWriter;

public class PacketUpdatePhysics extends PacketBasic {

   protected static int channelId;
   final ClientboundAddEntityPacket pkt;
   final int id;

   public PacketUpdatePhysics(Entity entity) {
      id = entity.getId();
      ClientboundAddEntityPacket p = null;
      try { p = new ClientboundAddEntityPacket(entity, 0, entity.blockPosition()); }
      catch (Exception e) { LogWriter.error(e); }
      pkt = p;
   }

   public PacketUpdatePhysics(int idIn, ClientboundAddEntityPacket pktIn) {
      id = idIn;
      pkt = pktIn;
   }

   public static void encode(PacketUpdatePhysics msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.id);
      if (msg.pkt != null && buf instanceof RegistryFriendlyByteBuf regBuf) {
         ClientboundAddEntityPacket.STREAM_CODEC.encode(regBuf, msg.pkt);
      }
   }

   public static PacketUpdatePhysics decode(FriendlyByteBuf buf) {
      // 先读 id 与 encode 写入顺序对齐 否则从 id 字节开始解码会错位
      int id = buf.readInt();
      // pkt 为空时 encode 不写包体 无剩余字节就不解码
      ClientboundAddEntityPacket pkt = buf instanceof RegistryFriendlyByteBuf regBuf && buf.isReadable() ? ClientboundAddEntityPacket.STREAM_CODEC.decode(regBuf) : null;
      return new PacketUpdatePhysics(id, pkt);
   }

   @Override
   public int getChannelId() { return channelId; }

   @Override
   protected void handle() {
      ClientPacketHandler.handleUpdatePhysics(this);
   }
}
