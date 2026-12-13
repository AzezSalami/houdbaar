# Room, WorkManager and Compose ship their own consumer rules.
# Keep worker class names so WorkManager can recreate scheduled work after an update.
-keep class * extends androidx.work.ListenableWorker { <init>(...); }
