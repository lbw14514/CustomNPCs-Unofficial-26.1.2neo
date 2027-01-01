package noppes.npcs.api.wrapper;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.WritableBookItem;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
import noppes.npcs.api.constants.ItemType;
import noppes.npcs.api.item.IItemBook;
import noppes.npcs.util.StackNbt;

public class ItemBookWrapper extends ItemStackWrapper implements IItemBook {

   protected ItemBookWrapper(ItemStack item) { super(item); }

   @Override
   public String getTitle() {
      WrittenBookContent content = item.get(DataComponents.WRITTEN_BOOK_CONTENT);
      if (content != null) { return content.title().get(false); }
      return StackNbt.getTag(item).getStringOr("title", "");
   }

   @Override
   public void setTitle(String title) {
      String value = title == null ? "" : title;
      if (isWrittenBook()) {
         WrittenBookContent base = writtenContent();
         item.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
               Filterable.passThrough(value), base.author(), base.generation(), base.pages(), base.resolved()));
         clearLegacy("title");
      } else {
         StackNbt.updateTag(item, tag -> tag.putString("title", value));
      }
   }

   @Override
   public String getAuthor() {
      WrittenBookContent content = item.get(DataComponents.WRITTEN_BOOK_CONTENT);
      if (content != null) { return content.author(); }
      return StackNbt.getTag(item).getStringOr("author", "");
   }

   @Override
   public void setAuthor(String author) {
      String value = author == null ? "" : author;
      if (isWrittenBook()) {
         WrittenBookContent base = writtenContent();
         item.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
               base.title(), value, base.generation(), base.pages(), base.resolved()));
         clearLegacy("author");
      } else {
         StackNbt.updateTag(item, tag -> tag.putString("author", value));
      }
   }

   @Override
   public String[] getText() {
      List<String> list = new ArrayList<>();
      WrittenBookContent written = item.get(DataComponents.WRITTEN_BOOK_CONTENT);
      if (written != null) {
         for (Component page : written.getPages(false)) { list.add(page.getString()); }
         return list.toArray(new String[0]);
      }
      WritableBookContent writable = item.get(DataComponents.WRITABLE_BOOK_CONTENT);
      if (writable != null && !writable.pages().isEmpty()) {
         for (String page : writable.getPages(false).toList()) { list.add(page); }
         return list.toArray(new String[0]);
      }
      ListTag pages = StackNbt.getTag(item).getListOrEmpty("pages");
      for (int i = 0; i < pages.size(); ++i) { list.add(pages.getStringOr(i, "")); }
      return list.toArray(new String[0]);
   }

   @Override
   public void setText(String... pages) {
      if (isWrittenBook()) {
         WrittenBookContent base = writtenContent();
         List<Filterable<Component>> list = new ArrayList<>();
         if (pages != null) {
            for (String page : pages) { list.add(Filterable.passThrough(Component.literal(page == null ? "" : page))); }
         }
         item.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
               base.title(), base.author(), base.generation(), list, base.resolved()));
         clearLegacy("pages");
      } else if (isWritableBook()) {
         List<Filterable<String>> list = new ArrayList<>();
         if (pages != null) {
            for (String page : pages) { list.add(Filterable.passThrough(page == null ? "" : page)); }
         }
         item.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(list));
         clearLegacy("pages");
      } else {
         ListTag list = new ListTag();
         if (pages != null) {
            for (String page : pages) { list.add(StringTag.valueOf(page == null ? "" : page)); }
         }
         StackNbt.updateTag(item, tag -> tag.put("pages", list));
      }
   }

   @Override
   public boolean isBook() { return true; }

   @Override
   public int getType() { return ItemType.BOOK.get(); }

   private boolean isWrittenBook() {
      return item.has(DataComponents.WRITTEN_BOOK_CONTENT) || item.getItem() instanceof WrittenBookItem;
   }

   private boolean isWritableBook() {
      return item.has(DataComponents.WRITABLE_BOOK_CONTENT) || item.getItem() instanceof WritableBookItem;
   }

   private WrittenBookContent writtenContent() {
      WrittenBookContent content = item.get(DataComponents.WRITTEN_BOOK_CONTENT);
      if (content != null) { return content; }
      // 旧版自定义 NBT 书本升级到数据组件时保留标题 作者 页面
      var legacy = StackNbt.getTag(item);
      ListTag legacyPages = legacy.getListOrEmpty("pages");
      List<Filterable<Component>> pages = new ArrayList<>();
      for (int i = 0; i < legacyPages.size(); ++i) {
         pages.add(Filterable.passThrough(Component.literal(legacyPages.getStringOr(i, ""))));
      }
      return new WrittenBookContent(
            Filterable.passThrough(legacy.getStringOr("title", "")),
            legacy.getStringOr("author", ""),
            0, pages, true);
   }

   private void clearLegacy(String key) {
      StackNbt.updateTag(item, tag -> tag.remove(key));
   }

}
