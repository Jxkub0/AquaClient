# Aqua Client production obfuscation rules.
# Rename internal UI/config/addon-browser classes; keep everything Fabric,
# Mixin or Gson needs to find by exact name.

-dontoptimize
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile
-adaptclassstrings dev.aqua.**

# --- Fabric entrypoints: Loader looks these up by the exact name in fabric.mod.json ---
-keep class dev.aqua.AquaClient {
    public <init>();
    public void onInitializeClient();
}
-keep class * implements net.fabricmc.api.ModInitializer
-keep class * implements net.fabricmc.api.ClientModInitializer
-keep class * extends meteordevelopment.meteorclient.addons.MeteorAddon { <init>(); }

# --- Mixins: classes, targets and injected members must keep their real names ---
-keep class dev.aqua.mixin.** { *; }
-keep @org.spongepowered.asm.mixin.Mixin class * { *; }
-keepclassmembers class * {
    @org.spongepowered.asm.mixin.Shadow *;
    @org.spongepowered.asm.mixin.injection.Inject *;
    @org.spongepowered.asm.mixin.injection.Redirect *;
    @org.spongepowered.asm.mixin.Overwrite *;
    @org.spongepowered.asm.mixin.injection.ModifyArg *;
}

# --- Visuals: Meteor's event bus finds the handlers by annotation, its enum settings call values() by name ---
-keepclassmembers,allowobfuscation class dev.aqua.** {
    @meteordevelopment.orbit.EventHandler <methods>;
}
-keepclassmembers enum dev.aqua.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# --- Config: Gson serializes these fields/enum constants by their Java name ---
-keep class dev.aqua.Config { *; }
-keep class dev.aqua.Config$* { *; }

# --- External libraries present at runtime but not bundled: don't warn, don't touch ---
-dontwarn meteordevelopment.**
-dontwarn net.minecraft.**
-dontwarn net.fabricmc.**
-dontwarn com.mojang.**
-dontwarn org.spongepowered.**
-dontwarn com.llamalad7.**
-dontwarn com.google.gson.**
-dontwarn com.sun.jna.**
-dontwarn org.joml.**
-dontwarn javax.annotation.**
-dontwarn org.jetbrains.annotations.**
