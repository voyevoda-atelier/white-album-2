package com.wa2port.android

/**
 * Build-time switches of this fork. Both features below need network access; the manifest no longer
 * requests `INTERNET` or `REQUEST_INSTALL_PACKAGES`, so they stay off and their entry points are hidden.
 */
object Features {
    /** Japanese-learning AI overlays (Gemini / Vertex / downloadable offline pack) and the notebook. */
    const val AI = false

    /**
     * Chinese / Japanese / side-by-side display switch of the upstream CK-GAL build. This fork shows one
     * text stream (the English patch when `en.pak` is present, else Japanese), so the switch is hidden.
     */
    const val BILINGUAL = false

    /** In-app self-update that downloads and installs APKs from the upstream GitHub releases. */
    const val UPDATES = false
}
