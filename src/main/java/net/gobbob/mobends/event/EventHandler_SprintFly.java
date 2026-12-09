package net.gobbob.mobends.event;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.gobbob.mobends.settings.SettingsBoolean;
import net.gobbob.mobends.settings.SettingsNode;
import net.minecraft.entity.player.EntityPlayer;

import java.lang.reflect.Method;

/**
 * Backport of 1.8+ creative flight.
 * <p>
 * 1.7.10 always flies at {@code flySpeed} (0.05) and, while sneaking, feeds movement a 0.3 input.
 * From 1.8 on, sprinting doubles horizontal flight and sneaking no longer slows it (Shift only descends).
 * Changing {@code flySpeed} does not survive this tick: {@code moveEntityWithHeading} copies it into
 * {@code jumpMovementFactor} and other mods overwrite that. The missing acceleration is applied to
 * motion after vanilla movement, with the same 0.91 air drag.
 */
public class EventHandler_SprintFly {

   /** Vanilla {@code getFlySpeed()} when nothing else has changed it. */
   private static final float VANILLA_FLY_SPEED = 0.05F;
   /** 1.12 / 1.16 / 1.20: {@code jumpMovementFactor = flySpeed * (sprinting ? 2 : 1)}. */
   private static final float SPRINT_MULTIPLIER = 2.0F;
   /** MovementInputFromOptions multiplies strafe/forward by this while Shift is held. */
   private static final float SNEAK_INPUT = 0.3F;
   private static final float AIR_DRAG = 0.91F;

   @SubscribeEvent
   public void onPlayerTick(TickEvent.PlayerTickEvent event) {
      if (event.phase != TickEvent.Phase.END || event.player == null) {
         return;
      }

      EntityPlayer player = event.player;
      if (player.worldObj == null || !player.worldObj.isRemote || player.ridingEntity != null) {
         return;
      }
      if (!player.capabilities.isFlying) {
         return;
      }

      SettingsBoolean setting = (SettingsBoolean) SettingsNode.getSetting("sprintFlyBoost");
      if (setting != null && !setting.data) {
         return;
      }

      boolean sprinting = player.isSprinting() || sprintKeyHeld();
      boolean sneaking = player.isSneaking();
      // Share of a full input vanilla already applied this tick.
      float had = sneaking ? SNEAK_INPUT : 1.0F;
      // 1.8+: sneak does not scale flight input; sprint doubles it.
      float want = sprinting ? SPRINT_MULTIPLIER : 1.0F;
      float missing = want - had;
      if (missing <= 0.01F) {
         return;
      }
      if (Math.abs(player.moveForward) < 1.0E-4F && Math.abs(player.moveStrafing) < 1.0E-4F) {
         return;
      }

      float flySpeed = player.capabilities.getFlySpeed();
      if (Float.isNaN(flySpeed) || Float.isInfinite(flySpeed) || flySpeed <= 0.0F) {
         flySpeed = VANILLA_FLY_SPEED;
      }

      // moveFlying treats inputs shorter than 1 as a fraction of `friction`, so passing the
      // already-shrunk sneak input with a larger friction adds exactly the missing share.
      addDraggedFlying(player, player.moveStrafing, player.moveForward, flySpeed * (missing / had));
   }

   private static void addDraggedFlying(EntityPlayer player, float strafe, float forward, float friction) {
      double previousX = player.motionX;
      double previousZ = player.motionZ;
      player.moveFlying(strafe, forward, friction);
      player.motionX = previousX + (player.motionX - previousX) * (double) AIR_DRAG;
      player.motionZ = previousZ + (player.motionZ - previousZ) * (double) AIR_DRAG;
   }

   private static boolean sprintKeyHeld() {
      try {
         Class type = Class.forName("net.gobbob.mobends.client.ClientFlySprint");
         Method keyHeld = type.getMethod("keyHeld");
         return Boolean.TRUE.equals(keyHeld.invoke(null));
      } catch (Throwable t) {
         return false;
      }
   }
}
