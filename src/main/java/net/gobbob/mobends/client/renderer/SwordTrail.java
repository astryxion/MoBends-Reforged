package net.gobbob.mobends.client.renderer;

import java.util.ArrayList;
import java.util.List;
import net.gobbob.mobends.animation.player.Animation_Attack_Sword;
import net.gobbob.mobends.client.ClientProxy;
import net.gobbob.mobends.client.model.ModelRendererBends;
import net.gobbob.mobends.client.model.entity.ModelBendsPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.gobbob.mobends.util.GUtil;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Vector3f;

public class SwordTrail {
   public List<TrailPart> trailPartList = new ArrayList();

   public void reset() {
      this.trailPartList.clear();
   }

   public void render(ModelBendsPlayer model) {
      Minecraft.getMinecraft().renderEngine.bindTexture(ClientProxy.texture_NULL);
      GL11.glDepthFunc(515);
      GL11.glEnable(3042);
      GL11.glBlendFunc(770, 771);
      GL11.glDisable(2884);
      GL11.glDisable(2896);
      GL11.glHint(3152, 4354);
      GL11.glShadeModel(7425);
      GL11.glPushMatrix();
      GL11.glBegin(7);

      for(int i = 0; i < this.trailPartList.size(); ++i) {
         TrailPart part = (TrailPart)this.trailPartList.get(i);
         float alpha = part.ticksExisted / 5.0F;
         alpha = GUtil.max(alpha, 1.0F);
         alpha = 1.0F - alpha;
         GL11.glColor4f(1.0F, 1.0F, 1.0F, alpha);
         Vector3f[] point = new Vector3f[]{new Vector3f(0.0F, 0.0F, -8.0F + 8.0F * alpha), new Vector3f(0.0F, 0.0F, -8.0F - 8.0F * alpha)};
         GUtil.rotateX(point, part.itemRotation.getX());
         GUtil.rotateY(point, part.itemRotation.getY());
         GUtil.rotateZ(point, part.itemRotation.getZ());
         float side = part.left ? 1.0F : -1.0F;
         GUtil.translate(point, new Vector3f(side, -6.0F, 0.0F));
         GUtil.rotateX(point, part.foreArm.rotateAngleX / (float)Math.PI * 180.0F);
         GUtil.rotateY(point, part.foreArm.rotateAngleY / (float)Math.PI * 180.0F);
         GUtil.rotateZ(point, part.foreArm.rotateAngleZ / (float)Math.PI * 180.0F);
         GUtil.rotateX(point, part.foreArm.pre_rotation.getX());
         GUtil.rotateY(point, part.foreArm.pre_rotation.getY());
         GUtil.rotateZ(point, -part.foreArm.pre_rotation.getZ());
         GUtil.translate(point, new Vector3f(0.0F, -4.0F, 0.0F));
         GUtil.rotateX(point, part.arm.rotateAngleX / (float)Math.PI * 180.0F);
         GUtil.rotateY(point, part.arm.rotateAngleY / (float)Math.PI * 180.0F);
         GUtil.rotateZ(point, part.arm.rotateAngleZ / (float)Math.PI * 180.0F);
         GUtil.rotateX(point, part.arm.pre_rotation.getX());
         GUtil.rotateY(point, part.arm.pre_rotation.getY());
         GUtil.rotateZ(point, -part.arm.pre_rotation.getZ());
         GUtil.translate(point, new Vector3f(side * 5.0F, 10.0F, 0.0F));
         GUtil.rotateX(point, part.body.rotateAngleX / (float)Math.PI * 180.0F);
         GUtil.rotateY(point, part.body.rotateAngleY / (float)Math.PI * 180.0F);
         GUtil.rotateZ(point, part.body.rotateAngleZ / (float)Math.PI * 180.0F);
         GUtil.rotateX(point, part.body.pre_rotation.getX());
         GUtil.rotateY(point, part.body.pre_rotation.getY());
         GUtil.rotateZ(point, part.body.pre_rotation.getZ());
         GUtil.translate(point, new Vector3f(0.0F, 12.0F, 0.0F));
         GUtil.rotateX(point, part.renderRotation.getX());
         GUtil.rotateY(point, part.renderRotation.getY());
         GUtil.translate(point, part.renderOffset);
         if (i > 0) {
            GL11.glVertex3f(point[1].x, point[1].y, point[1].z);
            GL11.glVertex3f(point[0].x, point[0].y, point[0].z);
            GL11.glVertex3f(point[0].x, point[0].y, point[0].z);
            GL11.glVertex3f(point[1].x, point[1].y, point[1].z);
         } else {
            GL11.glVertex3f(point[0].x, point[0].y, point[0].z);
            GL11.glVertex3f(point[1].x, point[1].y, point[1].z);
         }

         if (i == this.trailPartList.size() - 1) {
            GL11.glVertex3f(point[1].x, point[1].y, point[1].z);
            GL11.glVertex3f(point[0].x, point[0].y, point[0].z);
         }
      }

      GL11.glEnd();
      GL11.glPopMatrix();
      GL11.glEnable(3553);
      GL11.glEnable(2884);
      GL11.glEnable(2896);
   }

   public void add(ModelBendsPlayer argModel) {
      TrailPart newPart = new TrailPart(argModel);
      boolean left = Animation_Attack_Sword.leftHand;
      ModelRenderer arm = left ? argModel.bipedLeftArm : argModel.bipedRightArm;
      ModelRenderer foreArm = left ? argModel.bipedLeftForeArm : argModel.bipedRightForeArm;
      newPart.left = left;
      newPart.body.sync((ModelRendererBends)argModel.bipedBody);
      newPart.body.setPosition(argModel.bipedBody.rotationPointX, argModel.bipedBody.rotationPointY, argModel.bipedBody.rotationPointZ);
      newPart.body.setOffset(argModel.bipedBody.offsetX, argModel.bipedBody.offsetY, argModel.bipedBody.offsetZ);
      newPart.arm.sync((ModelRendererBends)arm);
      newPart.arm.setPosition(arm.rotationPointX, arm.rotationPointY, arm.rotationPointZ);
      newPart.arm.setOffset(arm.offsetX, arm.offsetY, arm.offsetZ);
      newPart.foreArm.sync((ModelRendererBends)foreArm);
      newPart.foreArm.setPosition(foreArm.rotationPointX, foreArm.rotationPointY, foreArm.rotationPointZ);
      newPart.foreArm.setOffset(foreArm.offsetX, foreArm.offsetY, foreArm.offsetZ);
      newPart.renderOffset.set(argModel.renderOffset.vSmooth);
      newPart.renderRotation.set(argModel.renderRotation.vSmooth);
      newPart.itemRotation.set(argModel.renderItemRotation.vSmooth);
      this.trailPartList.add(newPart);
   }

   public void update(float argPartialTicks) {
      for(int i = 0; i < this.trailPartList.size(); ++i) {
         TrailPart var10000 = (TrailPart)this.trailPartList.get(i);
         var10000.ticksExisted += argPartialTicks;
      }

      for(int i = 0; i < this.trailPartList.size(); ++i) {
         if (((TrailPart)this.trailPartList.get(i)).ticksExisted > 20.0F) {
            this.trailPartList.remove(this.trailPartList.get(i));
         }
      }

   }

   public class TrailPart {
      public ModelRendererBends body;
      public ModelRendererBends arm;
      public ModelRendererBends foreArm;
      public Vector3f renderRotation = new Vector3f();
      public Vector3f renderOffset = new Vector3f();
      public Vector3f itemRotation = new Vector3f();
      public boolean left;
      float ticksExisted;

      public TrailPart(ModelBendsPlayer argModel) {
         this.body = new ModelRendererBends(argModel);
         this.arm = new ModelRendererBends(argModel);
         this.foreArm = new ModelRendererBends(argModel);
      }
   }
}
