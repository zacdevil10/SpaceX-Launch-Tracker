# R8 rules for the Wear OS app's release build.
#
# The tile, complication and Data Layer listener services are named in the manifest, which keeps
# them, and the payload from the phone is read with kotlinx.serialization, which ships its own
# rules. So only the stack trace attributes are needed here.

# Keep file names and line numbers so Play Console stack traces can be read once they are retraced
# with the mapping file. The real file names are replaced with "SourceFile".
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
