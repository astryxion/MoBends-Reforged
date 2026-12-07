package net.gobbob.mobends.compat.battlegear;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/**
 * Battlegear swings the offhand on its own timer. Vanilla {@code swingProgress}
 * stays at 0, so Mo' Bends never starts an attack pose for that hand.
 */
@SideOnly(Side.CLIENT)
public final class BattlegearOffhand {

   private static final Field SWING_PROGRESS = findField(EntityPlayer.class, "offHandSwingProgress");
   private static Method offhandItem;
   private static boolean lookedUpItem;

   private BattlegearOffhand() {
   }

   public static boolean present() {
      return SWING_PROGRESS != null;
   }

   public static float swingProgress(EntityPlayer player) {
      if (SWING_PROGRESS == null || player == null) {
         return 0.0F;
      }
      try {
         return SWING_PROGRESS.getFloat(player);
      } catch (IllegalAccessException e) {
         return 0.0F;
      }
   }

   public static ItemStack offhandItem(EntityPlayer player) {
      if (player == null || player.inventory == null) {
         return null;
      }
      Method method = offhandGetter(player);
      if (method == null) {
         return null;
      }
      try {
         return (ItemStack)method.invoke(player.inventory);
      } catch (Exception e) {
         return null;
      }
   }

   private static Method offhandGetter(EntityPlayer player) {
      if (lookedUpItem) {
         return offhandItem;
      }
      lookedUpItem = true;
      Class<?> type = player.inventory.getClass();
      while (type != null && offhandItem == null) {
         offhandItem = findMethod(type, "getCurrentOffhandWeapon");
         if (offhandItem == null) {
            offhandItem = findMethod(type, "battlegear2$getCurrentOffhandWeapon");
         }
         if (offhandItem == null) {
            Class<?>[] interfaces = type.getInterfaces();
            for (int i = 0; i < interfaces.length && offhandItem == null; i++) {
               offhandItem = findMethod(interfaces[i], "getCurrentOffhandWeapon");
               if (offhandItem == null) {
                  offhandItem = findMethod(interfaces[i], "battlegear2$getCurrentOffhandWeapon");
               }
            }
         }
         type = type.getSuperclass();
      }
      return offhandItem;
   }

   private static Field findField(Class<?> type, String name) {
      try {
         Field field = type.getDeclaredField(name);
         field.setAccessible(true);
         return field;
      } catch (NoSuchFieldException e) {
         return null;
      }
   }

   private static Method findMethod(Class<?> type, String name) {
      try {
         Method method = type.getDeclaredMethod(name);
         method.setAccessible(true);
         return method;
      } catch (NoSuchMethodException e) {
         return null;
      }
   }
}
