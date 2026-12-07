package net.gobbob.mobends.animation.player;

import net.gobbob.mobends.animation.Animation;
import net.gobbob.mobends.client.model.entity.ModelBendsPlayer;
import net.gobbob.mobends.compat.battlegear.BattlegearOffhand;
import net.gobbob.mobends.data.Data_Player;
import net.gobbob.mobends.data.EntityData;
import net.gobbob.mobends.pack.BendsPack;
import net.gobbob.mobends.util.SmoothVector3f;
import net.minecraft.client.model.ModelBase;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import org.lwjgl.util.vector.Vector3f;

public class Animation_Attack extends Animation {
   public String getName() {
      return "attack";
   }

   public void animate(EntityLivingBase argEntity, ModelBase argModel, EntityData argData) {
      ModelBendsPlayer model = (ModelBendsPlayer)argModel;
      Data_Player data = (Data_Player)argData;
      EntityPlayer player = (EntityPlayer)argEntity;
      animateHand(player, model, data, player.getCurrentEquippedItem(), true);
      if (!data.offhandAttackActive || data.ticksAfterOffhand >= 10.0F || !BattlegearOffhand.present()) {
         return;
      }
      if (data.currentAttack != 0 && data.ticksAfterPunch < 10.0F) {
         return;
      }

      float savedTicks = data.ticksAfterPunch;
      int savedAttack = data.currentAttack;
      boolean savedFist = data.fistPunchArm;
      ItemRotSnap savedItem = ItemRotSnap.of(model.renderItemRotation);
      data.ticksAfterPunch = data.ticksAfterOffhand;
      data.currentAttack = data.currentOffhandAttack;
      data.fistPunchArm = false;
      Animation_Attack_Sword.leftHand = true;
      Animation_Attack_Sword.attackingItem = BattlegearOffhand.offhandItem(player);
      try {
         animateHand(player, model, data, Animation_Attack_Sword.attackingItem, false);
      } finally {
         Animation_Attack_Sword.leftHand = false;
         Animation_Attack_Sword.attackingItem = null;
         data.ticksAfterPunch = savedTicks;
         data.currentAttack = savedAttack;
         data.fistPunchArm = savedFist;
         savedItem.restore(model.renderItemRotation);
      }
   }

   private static void animateHand(EntityPlayer player, ModelBendsPlayer model, Data_Player data, ItemStack stack, boolean pack) {
      if (stack == null) {
         if (data.ticksAfterPunch < 10.0F) {
            Animation_Attack_Punch.animate(player, model, data);
            if (pack) {
               BendsPack.animate(model, "player", "punch");
            }
         } else if (data.ticksAfterPunch < 60.0F) {
            Animation_Attack_PunchStance.animate(player, model, data);
            if (pack) {
               BendsPack.animate(model, "player", "punch_stance");
            }
         }
      } else if (stack.getItem() instanceof ItemSword) {
         if (data.ticksAfterPunch < 10.0F) {
            if (data.currentAttack == 1) {
               Animation_Attack_Combo0.animate(player, model, data);
               if (pack) {
                  BendsPack.animate(model, "player", "attack_0");
               }
            } else if (data.currentAttack == 2) {
               Animation_Attack_Combo1.animate(player, model, data);
               if (pack) {
                  BendsPack.animate(model, "player", "attack_1");
               }
            } else if (data.currentAttack == 3) {
               Animation_Attack_Combo2.animate(player, model, data);
               if (pack) {
                  BendsPack.animate(model, "player", "attack_2");
               }
            } else if (data.currentAttack == 4) {
               Animation_Attack_Combo3.animate(player, model, data);
               if (pack) {
                  BendsPack.animate(model, "player", "attack_3");
               }
            } else if (data.currentAttack == 5) {
               Animation_Attack_Combo4.animate(player, model, data);
               if (pack) {
                  BendsPack.animate(model, "player", "attack_4");
               }
            }
         } else if (data.ticksAfterPunch < 60.0F && data.isOnGround() && (player.isSprinting() || Animation_Attack_Sword.isStillHorizontally(data))) {
            Animation_Attack_Stance.animate(player, model, data);
            if (pack) {
               BendsPack.animate(model, "player", player.isSprinting() ? "attack_stance_sprint" : "attack_stance");
            }
         }
      } else {
         Animation_Tool.animateTool(player, model, data);
         if (pack) {
            BendsPack.animate(model, "player", "tool");
         }
      }
   }

   /** renderItemRotation is the main-hand blade twist. Offhand slashes must not leave it spun. */
   private static final class ItemRotSnap {
      final Vector3f vOld;
      final Vector3f vSmooth;
      final Vector3f vFinal;
      final Vector3f smoothness;
      final Vector3f completion;

      private ItemRotSnap(SmoothVector3f source) {
         this.vOld = new Vector3f(source.vOld);
         this.vSmooth = new Vector3f(source.vSmooth);
         this.vFinal = new Vector3f(source.vFinal);
         this.smoothness = new Vector3f(source.smoothness);
         this.completion = new Vector3f(source.completion);
      }

      static ItemRotSnap of(SmoothVector3f source) {
         return new ItemRotSnap(source);
      }

      void restore(SmoothVector3f target) {
         target.vOld.set(this.vOld);
         target.vSmooth.set(this.vSmooth);
         target.vFinal.set(this.vFinal);
         target.smoothness.set(this.smoothness);
         target.completion.set(this.completion);
      }
   }

   /** True for the whole punch, not just vanilla isSwingInProgress (that flag drops mid-swing). */
   static boolean isPunching(EntityLivingBase entity, ModelBendsPlayer model, Data_Player data) {
      if (entity.isSwingInProgress || entity.swingProgress > 0.0F || model.onGround > 0.0F) {
         return true;
      }
      return data.currentAttack != 0 && data.ticksAfterPunch < 10.0F;
   }
}
