# The XR libraries call the headset's system XR extensions, which the device provides at runtime as
# a shared library and which are not part of any dependency. R8 can't see them, so it would
# otherwise fail the release build on the missing classes.
-dontwarn android.extensions.xr.**
-dontwarn com.android.extensions.xr.**
