package net.gobbob.mobends.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;

/** Sprint key while flying. 1.7.10 often leaves {@code isSprinting()} false in the air. */
@SideOnly(Side.CLIENT)
public final class ClientFlySprint {

   private ClientFlySprint() {
   }

   public static boolean keyHeld() {
      Minecraft mc = Minecraft.getMinecraft();
      return mc != null && mc.gameSettings != null && mc.gameSettings.keyBindSprint.getIsKeyPressed();
   }
}
