# Preserve generic signatures, inner-class metadata, and stack-trace line numbers.
-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Gson-serialized DTOs and entity models (profile, config, routing, subscription, etc.).
-keep class com.v2ray.ang.dto.** { *; }

# Enums serialized by Gson or resolved by name / values() / valueOf().
-keep enum com.v2ray.ang.enums.** { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# MMKV JNI classes and recovery/logging callbacks.
-keep class com.tencent.mmkv.** { *; }

# Reorderable list library used by profile and routing lists.
-keep class sh.calvin.reorderable.** { *; }
