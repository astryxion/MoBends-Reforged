package net.gobbob.mobends.compat.morph;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.gobbob.mobends.client.model.ModelRendererBends;
import net.gobbob.mobends.client.model.entity.ModelBendsPlayer;
import net.gobbob.mobends.util.BendsLogger;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.util.MathHelper;

/**
 * Soft Morph integration. Morph's first-person hand renderer
 * ({@code morph.client.render.RenderPlayerHand}) swaps {@code bipedRightArm} for the morphed
 * mob's plain {@link ModelRenderer}, then calls {@code setRotationAngles}. Mo' Bends casts that
 * field to {@link ModelRendererBends}. This poses only the swapped arm with the vanilla
 * right-arm formula and leaves every bent bone alone.
 */
@SideOnly(Side.CLIENT)
public final class MorphHandCompat {

   private static final String MOD_ID = "Morph";

   private static boolean resolved;
   private static boolean active;

   private MorphHandCompat() {
   }

   public static void registerIfPresent() {
      if (resolved) {
         return;
      }
      resolved = true;
      active = Loader.isModLoaded(MOD_ID);
      if (active) {
         BendsLogger.log("Morph compatibility enabled (first-person morphed arm).", BendsLogger.INFO);
      }
   }

   public static boolean isActive() {
      if (!resolved) {
         registerIfPresent();
      }
      return active;
   }

   /**
    * @return {@code true} when the right arm is not a bend part and has been posed, so the caller
    *         must not run the bend casts.
    */
   public static boolean poseSwappedRightArm(ModelBendsPlayer model, float swingTime, float swingAmount,
         float limbSway, float headYawDeg, float headPitchDeg) {
      ModelRenderer arm = model.bipedRightArm;
      if (arm == null || arm instanceof ModelRendererBends) {
         return false;
      }

      float headYaw = headYawDeg / (180F / (float) Math.PI);
      float headPitch = headPitchDeg / (180F / (float) Math.PI);

      arm.rotateAngleX = MathHelper.cos(swingTime * 0.6662F + (float) Math.PI) * 2.0F * swingAmount * 0.5F;
      arm.rotateAngleY = 0.0F;
      arm.rotateAngleZ = 0.0F;

      if (model.isRiding) {
         arm.rotateAngleX += -((float) Math.PI / 5F);
      }

      if (model.heldItemRight != 0) {
         arm.rotateAngleX = arm.rotateAngleX * 0.5F - ((float) Math.PI / 10F) * (float) model.heldItemRight;
      }

      if (model.onGround > -9990.0F) {
         float swing = model.onGround;
         float bodyYaw = MathHelper.sin(MathHelper.sqrt_float(swing) * (float) Math.PI * 2.0F) * 0.2F;
         arm.rotationPointZ = MathHelper.sin(bodyYaw) * 5.0F;
         arm.rotationPointX = -MathHelper.cos(bodyYaw) * 5.0F;
         arm.rotateAngleY += bodyYaw;
         float remain = 1.0F - model.onGround;
         remain *= remain;
         remain *= remain;
         remain = 1.0F - remain;
         float swingSin = MathHelper.sin(remain * (float) Math.PI);
         float headPull = MathHelper.sin(model.onGround * (float) Math.PI) * -(headPitch - 0.7F) * 0.75F;
         arm.rotateAngleX = (float) ((double) arm.rotateAngleX - ((double) swingSin * 1.2D + (double) headPull));
         arm.rotateAngleY += bodyYaw * 2.0F;
         arm.rotateAngleZ = MathHelper.sin(model.onGround * (float) Math.PI) * -0.4F;
      }

      if (model.isSneak) {
         arm.rotateAngleX += 0.4F;
      }

      arm.rotateAngleZ += MathHelper.cos(limbSway * 0.09F) * 0.05F + 0.05F;
      arm.rotateAngleX += MathHelper.sin(limbSway * 0.067F) * 0.05F;

      if (model.aimedBow) {
         arm.rotateAngleZ = 0.0F;
         arm.rotateAngleY = -0.1F + headYaw;
         arm.rotateAngleX = -((float) Math.PI / 2F) + headPitch;
         arm.rotateAngleZ += MathHelper.cos(limbSway * 0.09F) * 0.05F + 0.05F;
         arm.rotateAngleX += MathHelper.sin(limbSway * 0.067F) * 0.05F;
      }

      return true;
   }
}
