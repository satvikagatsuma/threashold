# Preserve Room database & entities
-keep class com.threshold.gatekeeper.data.db.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
