package net.gobbob.mobends.compat.adventurebackpack;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import net.gobbob.mobends.client.model.ModelRendererBends;
import net.gobbob.mobends.util.BendsLogger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Adventure Backpack draws from {@code RenderPlayerEvent.Specials.Pre} by copying
 * {@code bipedBody.rotateAngle}, then {@code ModelBiped.setRotationAngles} clears pitch.
 * What remains spins around the vanilla shoulder joint. Mo' Bends pitches and rolls the
 * torso around the hips, so the pack keeps the body's yaw but lifts off the back —
 * idle breathing never moves it, and from above the gap is obvious.
 *
 * <p>While Mo' Bends is posing the player, the stock draw is skipped and the same mesh is
 * painted in the body bone's space, shifted up to the shoulder origin those models were
 * built for.
 */
@SideOnly(Side.CLIENT)
public final class AdventureBackpackRender {

   private static final String MOD_ID = "adventurebackpack";
   private static final String PROPERTY_CLASS = "com.darkona.adventurebackpack.playerProperties.BackpackProperty";
   /** 1.0.x keeps the interface on the item package. 1.1.0 (Crazy Craft) moved it to the API package. */
   private static final String[] WEARABLE_CLASSES = new String[] {
      "adventurebackpack.api.IBackWearableItem",
      "com.darkona.adventurebackpack.item.IBackWearableItem"
   };
   private static final String PROPERTY_KEY = "abp.property";
   private static final float SCALE = 0.0625F;
   /** Vanilla body origin (shoulders). Mo' Bends pivots the same box at the hips, 12px lower. */
   private static final float SHOULDER_FROM_HIPS = -12.0F;
   /** {@code ModelBackpackArmor} renders at {@code 0.0625 * 0.9}. Copter and jetpack use full scale. */
   private static final float BACKPACK_MESH_SCALE = SCALE * 0.9F;
   /** Main backpack box starts at local z=-3. With the 0.4 block offset removed, this seats that face on the back. */
   private static final float BACKPACK_FRONT_LOCAL_Z = -3.0F;
   private static final float BACKPACK_SEAT_Z =
         (2.15F * SCALE) - (BACKPACK_FRONT_LOCAL_Z * BACKPACK_MESH_SCALE);

   private static final String[] MESH_METHODS = {
      "renderBackpack",
      "renderCopterPack",
      "renderCoalJetpack",
      "renderSteamJetpack",
      "renderJetpack"
   };

   private static boolean resolved;
   private static boolean active;
   private static boolean loggedFailure;
   private static Method propertyGet;
   private static Method getWearable;
   private static Method setWearable;
   private static Method getWearableModel;
   private static Method getWearableTexture;
   private static final Map<Class<?>, Method> meshByClass = new HashMap<Class<?>, Method>();

   private AdventureBackpackRender() {
   }

   public static void registerIfPresent() {
      if (resolved) {
         return;
      }
      resolved = true;
      if (!Loader.isModLoaded(MOD_ID)) {
         active = false;
         return;
      }
      try {
         Class<?> propertyClass = Class.forName(PROPERTY_CLASS);
         Class<?> wearableClass = null;
         for (int i = 0; i < WEARABLE_CLASSES.length && wearableClass == null; ++i) {
            try {
               wearableClass = Class.forName(WEARABLE_CLASSES[i]);
            } catch (ClassNotFoundException ignored) {
            }
         }
         if (wearableClass == null) {
            throw new ClassNotFoundException(WEARABLE_CLASSES[0]);
         }
         propertyGet = propertyClass.getMethod("get", EntityPlayer.class);
         getWearable = propertyClass.getMethod("getWearable");
         setWearable = propertyClass.getMethod("setWearable", ItemStack.class);
         getWearableModel = wearableClass.getMethod("getWearableModel", ItemStack.class);
         getWearableTexture = wearableClass.getMethod("getWearableTexture", ItemStack.class);
         active = true;
         BendsLogger.log("Adventure Backpack compatibility enabled (" + wearableClass.getName() + ").", BendsLogger.INFO);
      } catch (Throwable t) {
         active = false;
         BendsLogger.log("Adventure Backpack compatibility failed: " + t.getMessage(), BendsLogger.INFO);
      }
   }

   public static boolean isActive() {
      if (!resolved) {
         registerIfPresent();
      }
      return active;
   }

   /**
    * Removes the worn stack for the stock specials pass so Adventure Backpack's handler
    * draws nothing. The returned stack is what {@link #renderWorn} should paint, and what
    * {@link #showWorn} puts back.
    */
   public static ItemStack hideWorn(EntityPlayer player) {
      if (!isActive() || player == null) {
         return null;
      }
      try {
         Object property = property(player);
         if (property == null) {
            return null;
         }
         ItemStack worn = (ItemStack) getWearable.invoke(property);
         if (worn == null || worn.getItem() == null) {
            return null;
         }
         setWearable.invoke(property, new Object[] { null });
         return worn;
      } catch (Throwable t) {
         logFailure(t);
         return null;
      }
   }

   public static void showWorn(EntityPlayer player, ItemStack worn) {
      if (!active || player == null || worn == null) {
         return;
      }
      try {
         Object property = property(player);
         if (property != null) {
            setWearable.invoke(property, worn);
         }
      } catch (Throwable t) {
         logFailure(t);
      }
   }

   public static void renderWorn(EntityPlayer player, ItemStack worn, ModelBiped bends) {
      if (!active || player == null || worn == null || worn.getItem() == null || bends == null || bends.bipedBody == null) {
         return;
      }
      boolean invisible = player.isInvisible();
      if (invisible && player.isInvisibleToPlayer(Minecraft.getMinecraft().thePlayer)) {
         return;
      }

      boolean pushed = false;
      boolean faded = false;
      try {
         ModelBiped model = (ModelBiped) getWearableModel.invoke(worn.getItem(), worn);
         ResourceLocation texture = (ResourceLocation) getWearableTexture.invoke(worn.getItem(), worn);
         if (model == null || model.bipedBody == null || texture == null) {
            return;
         }

         GL11.glPushMatrix();
         pushed = true;
         GL11.glEnable(GL12.GL_RESCALE_NORMAL);
         if (invisible) {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 0.15F);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.003921569F);
            faded = true;
         } else {
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
         }

         if (bends.bipedBody instanceof ModelRendererBends) {
            ((ModelRendererBends) bends.bipedBody).postRenderSelf(SCALE);
         } else {
            bends.bipedBody.postRender(SCALE);
         }
         GL11.glTranslatef(0.0F, SHOULDER_FROM_HIPS * SCALE, 0.0F);
         Method mesh = meshMethod(model.getClass());
         boolean seatBackpack = mesh != null && "renderBackpack".equals(mesh.getName());
         float[] savedOffsetZ = null;
         if (seatBackpack) {
            savedOffsetZ = zeroChildOffsetZ(model.bipedBody);
            GL11.glTranslatef(0.0F, 0.0F, BACKPACK_SEAT_Z);
         }

         try {
            Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
            if (!invokeMesh(model, player, mesh)) {
               drawWithIdentityBody(model, player);
            }
         } finally {
            restoreChildOffsetZ(model.bipedBody, savedOffsetZ);
         }

         OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
         GL11.glEnable(GL11.GL_TEXTURE_2D);
         OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
      } catch (Throwable t) {
         logFailure(t);
      } finally {
         if (faded) {
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GL11.glDepthMask(true);
         }
         GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
         if (pushed) {
            GL11.glPopMatrix();
         }
      }
   }

   private static Object property(EntityPlayer player) throws Exception {
      Object property = propertyGet.invoke(null, player);
      if (property == null) {
         property = player.getExtendedProperties(PROPERTY_KEY);
      }
      return property;
   }

   private static boolean invokeMesh(ModelBiped model, EntityPlayer player, Method mesh) throws Exception {
      if (mesh == null) {
         return false;
      }
      Class<?>[] params = mesh.getParameterTypes();
      Object[] args = new Object[params.length];
      float meshScale = "renderBackpack".equals(mesh.getName()) ? BACKPACK_MESH_SCALE : SCALE;
      for (int i = 0; i < params.length; ++i) {
         Class<?> param = params[i];
         if (param == Float.class || param == Float.TYPE) {
            args[i] = Float.valueOf(meshScale);
         } else if (Entity.class.isAssignableFrom(param)) {
            args[i] = player;
         } else if (ItemStack.class.isAssignableFrom(param)) {
            args[i] = null;
         } else {
            return false;
         }
      }
      mesh.invoke(model, args);
      return true;
   }

   private static Method meshMethod(Class<?> type) {
      if (meshByClass.containsKey(type)) {
         return meshByClass.get(type);
      }
      Method found = null;
      for (int n = 0; n < MESH_METHODS.length && found == null; ++n) {
         for (Class<?> cls = type; cls != null && cls != ModelBiped.class; cls = cls.getSuperclass()) {
            Method[] methods = cls.getDeclaredMethods();
            for (int i = 0; i < methods.length; ++i) {
               if (MESH_METHODS[n].equals(methods[i].getName())) {
                  found = methods[i];
                  found.setAccessible(true);
                  break;
               }
            }
            if (found != null) {
               break;
            }
         }
      }
      meshByClass.put(type, found);
      return found;
   }

   /**
    * Older packs inline the mesh in {@code ModelBiped.render}. That path re-applies sneak
    * pitch around the shoulders, so sneak is cleared for the call and the body angles are zeroed.
    * The Mo' Bends lean is already on the matrix.
    */
   private static void drawWithIdentityBody(ModelBiped model, EntityPlayer player) {
      ModelRenderer body = model.bipedBody;
      body.rotateAngleX = 0.0F;
      body.rotateAngleY = 0.0F;
      body.rotateAngleZ = 0.0F;

      boolean restoreInput = false;
      boolean restoreSneak = false;
      if (player instanceof EntityPlayerSP) {
         EntityPlayerSP local = (EntityPlayerSP) player;
         if (local.movementInput != null && local.movementInput.sneak) {
            local.movementInput.sneak = false;
            restoreInput = true;
         }
      } else if (player.isSneaking()) {
         player.setSneaking(false);
         restoreSneak = true;
      }
      try {
         model.render(player, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, SCALE);
      } finally {
         if (restoreInput) {
            ((EntityPlayerSP) player).movementInput.sneak = true;
         }
         if (restoreSneak) {
            player.setSneaking(true);
         }
      }
   }

   /** Drops the 0.4-block shove {@code ModelBackpackArmor} bakes into each worn part. */
   private static float[] zeroChildOffsetZ(ModelRenderer body) {
      if (body.childModels == null) {
         return null;
      }
      int count = body.childModels.size();
      float[] saved = new float[count];
      for (int i = 0; i < count; ++i) {
         ModelRenderer part = (ModelRenderer) body.childModels.get(i);
         saved[i] = part.offsetZ;
         part.offsetZ = 0.0F;
      }
      return saved;
   }

   private static void restoreChildOffsetZ(ModelRenderer body, float[] saved) {
      if (saved == null || body.childModels == null) {
         return;
      }
      int count = Math.min(saved.length, body.childModels.size());
      for (int i = 0; i < count; ++i) {
         ((ModelRenderer) body.childModels.get(i)).offsetZ = saved[i];
      }
   }

   private static void logFailure(Throwable t) {
      if (!loggedFailure) {
         loggedFailure = true;
         BendsLogger.log("Adventure Backpack render failed: " + t.getMessage(), BendsLogger.ERROR);
      }
   }
}
