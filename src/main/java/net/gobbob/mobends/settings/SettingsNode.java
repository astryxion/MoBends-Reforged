package net.gobbob.mobends.settings;

public abstract class SettingsNode {
   public static SettingsNode[] settings = new SettingsNode[]{
         (new SettingsBoolean("swordTrail", "Sword Trail")).setupDefault(true),
         (new SettingsBoolean("arrowTrail", "Arrow Trail")).setupDefault(true),
         (new SettingsBoolean("sprintFlyBoost", "Sprint Fly Boost")).setupDefault(true),
         (new SettingsBoolean("sprintSwimBoost", "Sprint Swim Boost")).setupDefault(true),
         (new SettingsBoolean("spinAttack", "Spin Attack")).setupDefault(true),
         (new SettingsBoolean("cape", "Cape")).setupDefault(true)
   };
   public String id;
   public String displayName;

   public SettingsNode() {
      this.id = "NULL";
      this.displayName = "NULL";
   }

   public SettingsNode(String argID, String argDisplayName) {
      this.id = argID;
      this.displayName = argDisplayName;
   }

   public static SettingsNode getSetting(String argID) {
      for(int i = 0; i < settings.length; ++i) {
         if (settings[i].id.equalsIgnoreCase(argID)) {
            return settings[i];
         }
      }

      return null;
   }
}
