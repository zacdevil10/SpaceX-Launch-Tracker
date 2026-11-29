# R8 rules that any app using :network needs. They are applied to the app's release build.
#
# Retrofit and kotlinx.serialization ship rules that keep the service interfaces and the generated
# serializers. What they don't cover is R8 full mode dropping generic signatures from classes it
# has no rule for. The converter resolves LaunchLibraryPaginatedResponse<LaunchDto> and friends
# from those signatures, so keep them on the response wrappers and the DTOs. The classes may still
# be renamed, and are still removed when nothing uses them.
-keep,allowobfuscation,allowshrinking class uk.co.zac_h.spacex.network.dto.**
-keep,allowobfuscation,allowshrinking class uk.co.zac_h.spacex.network.launchlibrary.model.**
