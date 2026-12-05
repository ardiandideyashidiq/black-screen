# Keep Android components declared in AndroidManifest.xml (automatically handled by AAPT2,
# plus safe rules for ViewModel constructors if needed)
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}

# Keep Shizuku UserService and AIDL interfaces
-keep class com.rdndds.blackscreen.shizuku.DisplayPowerUserService { *; }
-keep class com.rdndds.blackscreen.shizuku.IDisplayPowerService { *; }
-keep class com.rdndds.blackscreen.shizuku.IDisplayPowerService$* { *; }
-keep class rikka.shizuku.** { *; }
