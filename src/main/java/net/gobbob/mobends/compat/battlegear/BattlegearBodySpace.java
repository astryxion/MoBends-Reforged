package net.gobbob.mobends.compat.battlegear;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.gobbob.mobends.client.model.ModelRendererBends;
import net.gobbob.mobends.client.model.entity.ModelBendsPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import org.lwjgl.opengl.GL11;

/**
 * Battlegear sheathes and quivers call {@code bipedBody.postRender} and then move
 * a full block down, which lands on the hip when the body pivot is the shoulder.
 * Mo' Bends pivots that box at the hips, so the same offset drops the item to the
 * feet. For the specials pass, report the shoulder again, after the posed torso.
 */
@SideOnly(Side.CLIENT)
public final class BattlegearBodySpace {

   private static boolean active;
   private static ModelBiped main;
   private static ModelBiped chest;
   private static ModelBiped legs;
   private static ModelRenderer savedMain;
   private static ModelRenderer savedChest;
   private static ModelRenderer savedLegs;

   private BattlegearBodySpace() {
   }

   public static void begin(RenderPlayer renderer) {
      if (active || renderer == null || !(renderer.modelBipedMain instanceof ModelBendsPlayer)) {
         return;
      }
      if (!(renderer.modelBipedMain.bipedBody instanceof ModelRendererBends)) {
         return;
      }
      ModelBendsPlayer posed = (ModelBendsPlayer) renderer.modelBipedMain;
      ModelRendererBends pose = (ModelRendererBends) posed.bipedBody;
      ShoulderBody space = new ShoulderBody(posed, pose);
      main = renderer.modelBipedMain;
      chest = renderer.modelArmorChestplate;
      legs = renderer.modelArmor;
      savedMain = main.bipedBody;
      savedChest = chest == null ? null : chest.bipedBody;
      savedLegs = legs == null ? null : legs.bipedBody;
      main.bipedBody = space;
      if (chest != null) {
         chest.bipedBody = space;
      }
      if (legs != null) {
         legs.bipedBody = space;
      }
      active = true;
   }

   public static void end() {
      if (!active) {
         return;
      }
      main.bipedBody = savedMain;
      if (chest != null) {
         chest.bipedBody = savedChest;
      }
      if (legs != null) {
         legs.bipedBody = savedLegs;
      }
      active = false;
      main = null;
      chest = null;
      legs = null;
      savedMain = null;
      savedChest = null;
      savedLegs = null;
   }

   private static final class ShoulderBody extends ModelRenderer {
      private final ModelRendererBends real;

      ShoulderBody(ModelBendsPlayer model, ModelRendererBends real) {
         super(model);
         this.real = real;
         this.showModel = true;
      }

      public void render(float scale) {
         this.real.render(scale);
      }

      public void postRender(float scale) {
         this.real.postRenderSelf(scale);
         GL11.glTranslatef(0.0F, -12.0F * scale, 0.0F);
      }
   }
}
