# Studia — study slot tracker (v1)

Native Android app (Kotlin + Jetpack Compose) with Firebase (anonymous auth + Firestore).

## Features
- **Weekly slots**: any number per day, add to several days at once, edit, delete. Slots past midnight (10 PM – 12 AM) are fine.
- **Daily logging per slot**: ✓ Studied (one tap), "Didn't follow the slot" → enter the time you actually studied, or "Can't study this slot" with a reason (Traveling, Unwell, Busy with work, Family time, Event / outing, Rest day, or your own; custom reasons can be saved). "Whole day off" marks every slot that day.
- **Reminders**: 30, 20 and 10 minutes before each slot, plus one at start time. Slots already logged or marked off are skipped. Survives reboots.
- **Progress**: hours per day (bar chart), weekly hours, current and best streak, slots kept %, and a 12-week heatmap. Days with no slots, or with every slot marked off, don't break a streak.

## Build
```
./gradlew assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease    # signed with the debug key, for sideloading
```
SDK path is in `local.properties` (not committed).

## Firebase
Project `studia-tracker`. Data lives under `users/{uid}/…`. Rules allow each signed-in user only their own subtree.
