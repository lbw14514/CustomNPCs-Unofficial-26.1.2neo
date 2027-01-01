package noppes.npcs.packets.client;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.gui.player.GuiNpcAuction;
import noppes.npcs.controllers.AuctionController;
import noppes.npcs.controllers.data.AuctionHouse;
import noppes.npcs.controllers.data.AuctionLot;
import noppes.npcs.shared.common.PacketBasic;

public class PacketAuctionLotUpdate extends PacketBasic {

    protected static int channelId;
    protected final int auctionId;
    protected final long lotId;
    protected final CompoundTag compound;

    public PacketAuctionLotUpdate(int auctionIdIn, long lotIdIn, CompoundTag compoundIn) {
        auctionId = auctionIdIn;
        lotId = lotIdIn;
        compound = compoundIn;
    }

    public static void encode(PacketAuctionLotUpdate msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.auctionId);
        buf.writeLong(msg.lotId);
        buf.writeNbt(msg.compound);
    }

    public static PacketAuctionLotUpdate decode(FriendlyByteBuf buf) {
        return new PacketAuctionLotUpdate(buf.readInt(), buf.readLong(), buf.readNbt());
    }

    @Override
    public int getChannelId() {
        return channelId;
    }

    @OnlyIn(Dist.CLIENT)
    protected void handle() {
        CustomNpcs.debugData.start("Packets");
        AuctionHouse auction = AuctionController.getInstance().getAuction(auctionId);
        if (auction != null) {
            GuiNpcAuction gui = null;
            if (Minecraft.getInstance().screen instanceof GuiNpcAuction) { gui = (GuiNpcAuction) Minecraft.getInstance().screen; }
            boolean removal = compound == null || compound.isEmpty() || !compound.contains("CreationDate");
            long targetId = removal ? lotId : compound.getLongOr("CreationDate", lotId);
            if (removal) {
                if (auction.getLot(targetId) != null) { auction.removeLot(targetId); }
                if (gui != null) { gui.updateLot(targetId); }
            } else {
                AuctionLot existingLot = (AuctionLot) auction.getLot(targetId);
                if (existingLot != null) {
                    // 只更新已有拍品 新拍品走 PacketAuctionHouseAddLots 避免已移除拍品被复活
                    existingLot.load(compound);
                    if (gui != null) { gui.updateLot(targetId); }
                }
            }
        }
        CustomNpcs.debugData.end("Packets");
    }

}