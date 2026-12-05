# Room SQLite entities, DAOs, and generated database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }
-keep class com.agrolestari.gudang.data.local.** { *; }
-dontwarn androidx.room.paging.**

# Preserve AndroidViewModel constructor used by viewModel()
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(android.app.Application);
}

# Preserve WorkManager workers and BootReceiver for background notifications
-keep class com.agrolestari.gudang.worker.** { *; }

# Kotlin & Annotation attributes
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
