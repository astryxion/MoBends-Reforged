package net.gobbob.mobends.animation.player;

import net.gobbob.mobends.client.model.ModelRendererBends;
import net.gobbob.mobends.client.model.entity.ModelBendsPlayer;
import net.gobbob.mobends.data.Data_Player;
import net.gobbob.mobends.util.GUtil;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;

/**
 * 1.12.2 sword poses applied in 1.7.10's native space.
 * 1.12.2 {@code orientZ(z).rotateY(y)} is the old combo's pre_rotation.Z + rotation.X slash,
 * not Euler Y (that twisted the arm instead of swinging the sword).
 */
public final class Animation_Attack_Sword {
   /** Offhand slash: same poses, written onto the left arm with Z and yaw mirrored. */
   public static boolean leftHand;
   /** Item that owns the current slash. Set for the offhand pass; null uses the main hand. */
   static ItemStack attackingItem;

   private Animation_Attack_Sword() {
   }

   static ItemStack itemInHand(EntityPlayer player) {
      if (leftHand) {
         return attackingItem;
      }
      return player.getCurrentEquippedItem();
   }

   static boolean isStillHorizontally(Data_Player data) {
      return data.motion.x == 0.0F && data.motion.z == 0.0F;
   }

   static float clamp01(float value) {
      if (value < 0.0F) {
         return 0.0F;
      }
      return GUtil.max(value, 1.0F);
   }

   static boolean holdingSword(EntityPlayer player) {
      ItemStack stack = itemInHand(player);
      return stack != null && stack.getItem() instanceof ItemSword;
   }

   /**
    * Torso uses 1.12.2 body X/Y. Head looks at the camera in that twisted space
    * ({@code look - body}), so the chest turns but you never see your own face.
    */
   static void applyBodyAndHead(ModelBendsPlayer model, float bodyX, float bodyY, float smoothness) {
      applyBodyAndHead(model, bodyX, bodyY, 0.0F, smoothness);
   }

   static void applyBodyAndHead(ModelBendsPlayer model, float bodyX, float bodyY, float headYawExtra, float smoothness) {
      if (leftHand) {
         bodyY = -bodyY;
         headYawExtra = -headYawExtra;
      }
      ((ModelRendererBends)model.bipedBody).rotation.setSmoothX(bodyX, smoothness);
      ((ModelRendererBends)model.bipedBody).rotation.setSmoothY(bodyY, smoothness);
      ((ModelRendererBends)model.bipedBody).rotation.setSmoothZ(0.0F, smoothness);
      ((ModelRendererBends)model.bipedHead).rotation.setSmoothX(model.headRotationX - bodyX, smoothness);
      ((ModelRendererBends)model.bipedHead).rotation.setSmoothY(model.headRotationY - bodyY + headYawExtra, smoothness);
      ((ModelRendererBends)model.bipedHead).rotation.setSmoothZ(0.0F, smoothness);
      ((ModelRendererBends)model.bipedHead).pre_rotation.setSmoothZero(smoothness);
   }

   /** 1.12.2 {@code orientZ(preZ).rotateY(rotX)} → raise with Z, slash with X. */
   static void setMainArm(ModelBendsPlayer model, float preZ, float rotX, float smoothness) {
      ModelRendererBends arm = attackArm(model);
      arm.pre_rotation.setSmoothX(0.0F, smoothness);
      arm.pre_rotation.setSmoothY(0.0F, smoothness);
      arm.pre_rotation.setSmoothZ(mirrorZ(preZ), smoothness);
      // Original combos used 3.0 so the 180° chop snaps; 0.9 left the sword lagging.
      arm.rotation.setSmoothX(rotX, 3.0F);
      arm.rotation.setSmoothY(0.0F, smoothness);
      arm.rotation.setSmoothZ(0.0F, smoothness);
   }

   static void setMainArmInstantX(ModelBendsPlayer model, float preZ, float rotX, float smoothness) {
      ModelRendererBends arm = attackArm(model);
      arm.pre_rotation.setSmoothX(0.0F, smoothness);
      arm.pre_rotation.setSmoothY(0.0F, smoothness);
      arm.pre_rotation.setSmoothZ(mirrorZ(preZ), smoothness);
      arm.rotation.setX(rotX);
      arm.rotation.setSmoothY(0.0F, smoothness);
      arm.rotation.setSmoothZ(0.0F, smoothness);
   }

   /** 1.12.2 {@code orientZ(preZ)} on the off hand. */
   static void setOffArm(ModelBendsPlayer model, float preZ, float smoothness) {
      ModelRendererBends arm = freeArm(model);
      arm.pre_rotation.setSmoothX(0.0F, smoothness);
      arm.pre_rotation.setSmoothY(0.0F, smoothness);
      arm.pre_rotation.setSmoothZ(mirrorZ(preZ), smoothness);
      arm.rotation.setSmoothX(0.0F, smoothness);
      arm.rotation.setSmoothY(0.0F, smoothness);
      arm.rotation.setSmoothZ(0.0F, smoothness);
   }

   static void setForeArms(ModelBendsPlayer model, float rightX, float leftX, float smoothness) {
      ModelRendererBends leadArm = (ModelRendererBends)(leftHand ? model.bipedLeftForeArm : model.bipedRightForeArm);
      ModelRendererBends freeFore = (ModelRendererBends)(leftHand ? model.bipedRightForeArm : model.bipedLeftForeArm);
      leadArm.rotation.setSmoothX(rightX, smoothness);
      leadArm.rotation.setSmoothY(0.0F, smoothness);
      leadArm.rotation.setSmoothZ(0.0F, smoothness);
      freeFore.rotation.setSmoothX(leftX, smoothness);
      freeFore.rotation.setSmoothY(0.0F, smoothness);
      freeFore.rotation.setSmoothZ(0.0F, smoothness);
   }

   static void applyStillKneelLegs(ModelBendsPlayer model, float smoothness) {
      ModelRendererBends right = (ModelRendererBends)model.bipedRightLeg;
      ModelRendererBends left = (ModelRendererBends)model.bipedLeftLeg;
      right.rotation.setSmoothX(-30.0F, smoothness);
      left.rotation.setSmoothX(-30.0F, smoothness);
      if (leftHand) {
         right.rotation.setSmoothY(25.0F, smoothness);
         right.rotation.setSmoothZ(10.0F, smoothness);
         left.rotation.setSmoothY(0.0F, smoothness);
         left.rotation.setSmoothZ(-10.0F, smoothness);
      } else {
         right.rotation.setSmoothY(0.0F, smoothness);
         right.rotation.setSmoothZ(10.0F, smoothness);
         left.rotation.setSmoothY(-25.0F, smoothness);
         left.rotation.setSmoothZ(-10.0F, smoothness);
      }
      ((ModelRendererBends)model.bipedRightForeLeg).rotation.setSmoothX(30.0F, smoothness);
      ((ModelRendererBends)model.bipedLeftForeLeg).rotation.setSmoothX(30.0F, smoothness);
   }

   /** Step-in used by the cross slashes. Lead leg follows the swinging arm. */
   static void poseSlashStepLegs(ModelBendsPlayer model) {
      ModelRendererBends lead = (ModelRendererBends)(leftHand ? model.bipedLeftLeg : model.bipedRightLeg);
      ModelRendererBends trail = (ModelRendererBends)(leftHand ? model.bipedRightLeg : model.bipedLeftLeg);
      ModelRendererBends leadFore = (ModelRendererBends)(leftHand ? model.bipedLeftForeLeg : model.bipedRightForeLeg);
      float yaw = leftHand ? -15.0F : 15.0F;
      float roll = leftHand ? -5.0F : 5.0F;
      lead.rotation.setSmoothX(-20.0F, 0.9F);
      lead.rotation.setSmoothY(yaw, 0.9F);
      lead.rotation.setSmoothZ(roll, 0.9F);
      trail.rotation.setSmoothX(-20.0F, 0.9F);
      trail.rotation.setSmoothY(-yaw, 0.9F);
      trail.rotation.setSmoothZ(-roll, 0.9F);
      leadFore.rotation.setSmoothX(25.0F, 0.9F);
   }

   private static ModelRendererBends attackArm(ModelBendsPlayer model) {
      return (ModelRendererBends)(leftHand ? model.bipedLeftArm : model.bipedRightArm);
   }

   private static ModelRendererBends freeArm(ModelBendsPlayer model) {
      return (ModelRendererBends)(leftHand ? model.bipedRightArm : model.bipedLeftArm);
   }

   private static float mirrorZ(float z) {
      return leftHand ? -z : z;
   }
}
