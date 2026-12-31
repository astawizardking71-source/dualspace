package com.mohit.dualspace.ui

data class TargetApp(
    val displayName: String,
    val packageName: String
)

/**
 * The social apps this first version focuses on. WhatsApp uses its own
 * official Business variant (a different package, Meta's own "two
 * accounts" solution) rather than running two copies of regular WhatsApp -
 * see the note in SKILL/README about why.
 */
object TargetApps {
    val ALL = listOf(
        TargetApp("WhatsApp Business", "com.whatsapp.w4b"),
        TargetApp("Instagram", "com.instagram.android"),
        TargetApp("Snapchat", "com.snapchat.android")
    )
}
