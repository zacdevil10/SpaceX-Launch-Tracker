# R8 rules for the phone and TV app's release build.
#
# Most libraries (kotlinx.serialization, Retrofit, OkHttp, Hilt, Room, WorkManager, Firebase) ship
# their own rules, so only what is specific to this app belongs here. Rules for code in a library
# module go in that module's consumer-rules.pro instead, where :app picks them up automatically.

# Keep file names and line numbers so Crashlytics and Play Console stack traces can be read once
# they are retraced with the mapping file. The real file names are replaced with "SourceFile".
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Navigation 3 saves each back stack by writing the class name of every key, and looks the class
# up by that name when the state is restored. Saved state can outlive an app update, so the names
# must not change from one release to the next. The serializers themselves are kept by
# kotlinx.serialization's own rules.
-keepnames class * implements androidx.navigation3.runtime.NavKey
