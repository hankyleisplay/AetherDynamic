# Aether Dynamic ProGuard 規則
# 服務 / 監聽器 / 接收器由 AndroidManifest 以類別名引用，保留不被混淆移除
-keep class com.aether.dynamic.island.IslandService { *; }
-keep class com.aether.dynamic.island.IslandAccessibilityService { *; }
-keep class com.aether.dynamic.notify.DynamicNotificationListener { *; }
-keep class com.aether.dynamic.island.BootReceiver { *; }
-keepclassmembers enum com.aether.dynamic.island.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
