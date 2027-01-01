package noppes.npcs.packets.server;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import noppes.npcs.CustomNpcs;
import noppes.npcs.CustomNpcsPermissions;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.api.item.INPCToolItem;
import noppes.npcs.api.item.ISpecBuilder;
import noppes.npcs.blocks.custom.tiles.CustomTileEntityChest;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.controllers.AuctionController;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.common.PacketServerBasic;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class SPacketContainerOpen extends PacketServerBasic {

    protected static int channelId;
    private final EnumGuiType gui;
    private final FriendlyByteBuf buffer;

    public SPacketContainerOpen(EnumGuiType guiIn, Consumer<FriendlyByteBuf> consumer) {
        gui = guiIn;
        buffer = new FriendlyByteBuf(Unpooled.buffer());
        consumer.accept(buffer);
    }

    @Override
    public boolean requiresNpc() { return false; }

    @Override
    public List<PermissionNode<Boolean>> getPermission() {
        if (gui == null) { return Collections.singletonList(CustomNpcsPermissions.ADMIN); }
        return switch (gui) {
            // 普通玩家拍卖界面 由 handle 校验拍卖存在
            case PlayerAuctionCreateLot -> Collections.emptyList();
            case SetupDrop -> List.of(CustomNpcsPermissions.NPC_GUI, CustomNpcsPermissions.NPC_INVENTORY,
                    CustomNpcsPermissions.GLOBAL_MARKETS, CustomNpcsPermissions.GLOBAL_QUEST,
                    CustomNpcsPermissions.GLOBAL_DROP_TEMPLATE);
            case AvailabilityStack -> List.of(CustomNpcsPermissions.NPC_GUI, CustomNpcsPermissions.NPC_ADVANCED,
                    CustomNpcsPermissions.NPC_INVENTORY, CustomNpcsPermissions.GLOBAL_DIALOG,
                    CustomNpcsPermissions.GLOBAL_QUEST, CustomNpcsPermissions.GLOBAL_MARKETS,
                    CustomNpcsPermissions.GLOBAL_RECIPE, CustomNpcsPermissions.EDIT_BLOCKS);
            case MerchantAdd, EntityLivingInventory -> Collections.singletonList(CustomNpcsPermissions.EDIT_VILLAGER);
            case CustomChest -> Collections.singletonList(CustomNpcsPermissions.EDIT_BLOCKS);
            default -> Collections.singletonList(CustomNpcsPermissions.ADMIN);
        };
    }

    @Override
    public boolean toolAllowed(ItemStack item) {
        if (gui == EnumGuiType.PlayerAuctionCreateLot) { return true; }
        // 允许开发工具 或具备对应权限的管理员 避免在界面内切换快捷栏物品时被误拒
        if (item.getItem() instanceof INPCToolItem || (item.getItem() instanceof ISpecBuilder && player != null && player.isCreative())) { return true; }
        for (PermissionNode<Boolean> permission : getPermission()) {
            if (CustomNpcsPermissions.hasPermission(player, permission)) { return true; }
        }
        return false;
    }

    public static void encode(SPacketContainerOpen msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.gui);
        buf.writeBytes(msg.buffer.nioBuffer());
    }

    public static SPacketContainerOpen decode(FriendlyByteBuf buf) {
        EnumGuiType gui = buf.readEnum(EnumGuiType.class);
        ByteBuf data = buf.readBytes(buf.readableBytes());
        return new SPacketContainerOpen(gui, (b) -> b.writeBytes(data.nioBuffer()));
    }

    @Override
    public int getChannelId() { return channelId; }

    @Override
    public void handle() {
        CustomNpcs.debugData.start("Packets");
        if (validate()) {
            NoppesUtilServer.openContainerGui(player, gui, b -> b.writeBytes(buffer.nioBuffer()));
        }
        CustomNpcs.debugData.end("Packets");
    }

    private boolean validate() {
        if (gui == null || !gui.hasContainer) { return false; }
        try {
            FriendlyByteBuf data = new FriendlyByteBuf(buffer.copy());
            return switch (gui) {
                case SetupDrop, AvailabilityStack -> true;
                case PlayerAuctionCreateLot -> {
                    BlockPos pos = data.readBlockPos();
                    yield AuctionController.getInstance().getAuction(pos.getX()) != null;
                }
                case MerchantAdd -> {
                    Entity entity = player.level().getEntity(data.readInt());
                    yield entity instanceof Villager && player.distanceToSqr(entity) <= 64.0d;
                }
                case EntityLivingInventory -> {
                    Entity entity = player.level().getEntity(data.readInt());
                    // 只允许近距离编辑普通生物 不允许通过此包打开玩家或 NPC 装备栏
                    yield entity instanceof LivingEntity living && !(living instanceof Player)
                            && !(living instanceof EntityNPCInterface) && player.distanceToSqr(living) <= 64.0d;
                }
                case CustomChest -> {
                    BlockPos pos = data.readBlockPos();
                    if (!(player.level().getBlockEntity(pos) instanceof CustomTileEntityChest chest)) { yield false; }
                    if (chest.isLocked() && !chest.canUnlock(player)) { yield false; }
                    yield player.distanceToSqr(pos.getX() + 0.5d, pos.getY() + 0.5d, pos.getZ() + 0.5d) <= 64.0d;
                }
                default -> false;
            };
        }
        catch (Exception e) {
            return false;
        }
    }

}
