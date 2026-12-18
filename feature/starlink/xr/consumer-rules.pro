# The Android XR platform library (com.android.extensions.xr) is part of the system image on XR
# devices, not of the app. The Jetpack XR runtime refers to it, and only loads those classes on a
# headset, so R8 can't find them when it shrinks the app and must not treat that as an error.
-dontwarn com.android.extensions.xr.**
-dontwarn android.extensions.xr.**
