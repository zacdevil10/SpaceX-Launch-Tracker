package uk.co.zac_h.spacex.feature.starlink

/** How [StarlinkScreen] lays itself out. */
enum class StarlinkLayout {
    /** The globe or the list, with a toggle between them. */
    Standard,

    /**
     * Just the list, with the header, speed controls and selected satellite above it, for when the
     * globe is drawn somewhere else, such as in 3D beside this panel on Android XR.
     */
    ListOnly,
}
