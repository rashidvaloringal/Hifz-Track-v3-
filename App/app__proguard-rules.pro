# Keep Room entities & Kotlinx Serialization backup models
-keepclassmembers class com.alhalaqah.hifz.data.model.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepclassmembers class * implements kotlinx.serialization.KSerializer {
    public static final ** INSTANCE;
}
