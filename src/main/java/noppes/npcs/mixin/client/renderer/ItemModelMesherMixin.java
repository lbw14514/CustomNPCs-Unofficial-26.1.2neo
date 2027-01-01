package noppes.npcs.mixin.client.renderer;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import noppes.npcs.CustomItems;
import noppes.npcs.util.StackNbt;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 26.1 物品模型改走 ItemModelResolver 脚本物品要按 ScriptTexture 借用目标物品模型 与 1.20.1 ItemModelMesher 注入等价
@Mixin(value = ItemModelResolver.class, priority = 498)
public class ItemModelMesherMixin {

   @Shadow
   private ClientItem.Properties getItemProperties(Identifier modelId) { throw new AssertionError(); }

   @Shadow
   private ItemModel getItemModel(Identifier modelId) { throw new AssertionError(); }

   @Inject(at = {@At("HEAD")}, method = {"appendItemLayers"}, cancellable = true)
   public void appendItemLayers(ItemStackRenderState output, ItemStack item, ItemDisplayContext displayContext, @Nullable Level level, @Nullable ItemOwner owner, int seed, CallbackInfo ci) {
      if (item.getItem() != CustomItems.scripted_item) { return; }
      Identifier texture = readTexture(item);
      if (texture == null) { return; }
      Item target = BuiltInRegistries.ITEM.getValue(texture);
      if (target == null || target == CustomItems.scripted_item) { return; }
      // 用目标物品默认组件取模型 id 自身无模型时原逻辑会跳过 这里同样不拦截
      Identifier modelId = new ItemStack(target).get(DataComponents.ITEM_MODEL);
      if (modelId == null) { return; }
      output.setOversizedInGui(this.getItemProperties(modelId).oversizedInGui());
      // 仍传脚本物品堆 保留脚本物品染色等组件语义
      this.getItemModel(modelId).update(output, item, (ItemModelResolver) (Object) this, displayContext, level instanceof ClientLevel clientLevel ? clientLevel : null, owner, seed);
      ci.cancel();
   }

   private static @Nullable Identifier readTexture(ItemStack item) {
      CompoundTag tag = StackNbt.getTag(item);
      String texture = tag.getStringOr("ScriptTexture", "");
      if (texture.isEmpty()) {
         texture = tag.getCompoundOrEmpty("ScriptedData").getStringOr("ScriptTexture", "");
      }
      return texture.isEmpty() ? null : Identifier.tryParse(texture);
   }
}
