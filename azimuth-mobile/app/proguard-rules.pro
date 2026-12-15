# Правила R8/ProGuard для release-сборки Azimuth.

# Сохраняем метаданные, нужные рефлексии, Retrofit, Gson и сериализации.
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*, SourceFile, LineNumberTable

# Имена исходных файлов не раскрываем в стектрейсах.
-renamesourcefileattribute SourceFile

# --- Gson: DTO ---
# Поля DTO читаются и пишутся Gson по именам, поэтому классы и их члены
# нельзя переименовывать или удалять.
-keep class com.example.azimuth_mobile.data.remote.dto.** { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-dontwarn sun.misc.**

# --- Retrofit ---
# Retrofit генерирует реализации интерфейсов из аннотаций @GET/@POST и т. д.
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn retrofit2.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**

# --- OkHttp ---
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- Room ---
# Сгенерированные реализации базы данных наследуют RoomDatabase.
-keep class * extends androidx.room.RoomDatabase

# --- MapLibre ---
-dontwarn org.maplibre.**
