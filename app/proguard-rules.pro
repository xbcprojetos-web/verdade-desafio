# Add project specific ProGuard rules here.

-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn okhttp3.internal.platform.**
-dontwarn javax.annotation.**

# Keep models and entities
-keep class com.example.data.** { *; }

