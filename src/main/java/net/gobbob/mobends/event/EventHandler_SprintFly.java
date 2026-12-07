package net.gobbob.mobends.event;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.gobbob.mobends.settings.SettingsBoolean;
import net.gobbob.mobends.settings.SettingsNode;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.PlayerCapabilities;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * 1.8+ / 1.12.2 creative flight speeds up while sprinting ({@code Ctrl}).
 * 1.7.10 does not, and its sprint flag often stays off in the air, so the boost
 * also watches the sprint key. The stored base speed is applied as a multiple
 * once — it is never read back and multiplied again.
 */
public class EventHandler_SprintFly {

   private static final float VANILLA_FLY_SPEED = 0.05F;
   /** 4× vanilla. 2× still felt like a walk in creative flight. */
   private static final float SPRINT_MULTIPLIER = 4.0F;
   private static final float SPRINT_FLY_SPEED = VANILLA_FLY_SPEED * SPRINT_MULTIPLIER;

   private static Field flySpeedField;
   private static boolean fieldResolved;

   /** Base fly speed captured when a boost starts (identity keys — client vs server are separate). */
   private static final Map baseSpeed = new IdentityHashMap();

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase != TickEvent.Phase.START || event.player == null) {
         return;
      }

      EntityPlayer player = event.player;
      PlayerCapabilities caps = player.capabilities;
      if (caps == null) {
         return;
      }

      float current = caps.getFlySpeed();
      if (Float.isNaN(current) || Float.isInfinite(current) || current < 0.0F) {
         setFlySpeed(caps, VANILLA_FLY_SPEED);
         baseSpeed.remove(player);
         current = VANILLA_FLY_SPEED;
      }

      SettingsBoolean setting = (SettingsBoolean) SettingsNode.getSetting("sprintFlyBoost");
      boolean enabled = setting == null || setting.data;
      boolean sprinting = player.isSprinting() || sprintKeyHeld(player);
      if (sprinting && caps.isFlying && player.worldObj != null && player.worldObj.isRemote && !player.isSprinting()) {
         player.setSprinting(true);
      }
      boolean shouldBoost = enabled && caps.isFlying && sprinting;

      if (shouldBoost) {
         Float base = (Float) baseSpeed.get(player);
         if (base == null) {
            float captured = current;
            // 2× or 4× vanilla is a boost this handler wrote, not the player's base speed.
            if (captured <= 0.0F
                  || Math.abs(captured - VANILLA_FLY_SPEED * 2.0F) < 0.001F
                  || Math.abs(captured - SPRINT_FLY_SPEED) < 0.001F) {
               captured = VANILLA_FLY_SPEED;
            }
            base = Float.valueOf(captured);
            baseSpeed.put(player, base);
         }
         float boostedSpeed = base.floatValue() * SPRINT_MULTIPLIER;
         if (boostedSpeed < SPRINT_FLY_SPEED) {
            boostedSpeed = SPRINT_FLY_SPEED;
         }
         if (Float.isNaN(boostedSpeed) || Float.isInfinite(boostedSpeed) || boostedSpeed < 0.0F) {
            boostedSpeed = SPRINT_FLY_SPEED;
         }
         if (Math.abs(current - boostedSpeed) > 0.0001F) {
            setFlySpeed(caps, boostedSpeed);
         }
      } else {
         Float base = (Float) baseSpeed.remove(player);
         if (base != null) {
            float boostedSpeed = base.floatValue() * SPRINT_MULTIPLIER;
            if (boostedSpeed < SPRINT_FLY_SPEED) {
               boostedSpeed = SPRINT_FLY_SPEED;
            }
            if (Math.abs(current - boostedSpeed) < 0.001F) {
               setFlySpeed(caps, base.floatValue());
            }
         }
      }
   }

   private static boolean sprintKeyHeld(EntityPlayer player) {
      if (player == null || player.worldObj == null || !player.worldObj.isRemote) {
         return false;
      }
      try {
         Class<?> type = Class.forName("net.gobbob.mobends.client.ClientFlySprint");
         Method keyHeld = type.getMethod("keyHeld");
         return Boolean.TRUE.equals(keyHeld.invoke(null));
      } catch (Throwable t) {
         return false;
      }
   }

   private static void setFlySpeed(PlayerCapabilities capabilities, float speed) {
      if (capabilities == null) {
         return;
      }
      // setFlySpeed is @SideOnly(CLIENT) in 1.7.10 — set the field on both sides via reflection.
      try {
         if (!fieldResolved) {
            fieldResolved = true;
            try {
               flySpeedField = PlayerCapabilities.class.getDeclaredField("flySpeed");
            } catch (NoSuchFieldException e) {
               flySpeedField = PlayerCapabilities.class.getDeclaredField("field_75096_f");
            }
            flySpeedField.setAccessible(true);
         }
         if (flySpeedField != null) {
            flySpeedField.setFloat(capabilities, speed);
         }
      } catch (Throwable t) {
         try {
            capabilities.setFlySpeed(speed);
         } catch (Throwable ignored) {
         }
      }
   }
}
