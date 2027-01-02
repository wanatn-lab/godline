# God Line web — incomplete test build

This is a partial browser port for testing. ABC, railway numbers 1–10 and 11–20, and kaiju battle have basic tracing screens and local browser storage. The Thai and vocabulary modes are not exposed in the menu. It is not yet equivalent to the Android game: speech and audio are missing, and railway and battle visuals and attacks are simplified.

ABC uses the original main kaiju. It follows the writing point; after a clean letter it moves to the scene, breathes fire from the Main release-pose mouth point, and the building collapses. The Android `TracePlay.kt` outcome timing and clean/incorrect behavior informed the web version; its art and effects are adapted, not a pixel-exact port. The number railway uses the seven curved tracks from Android. The kaiju closes the gap and attacks periodically while writing, and the cart recedes into the tunnel after a number is finished. Battle uses the Android timing for windup, impact and recoil. Browser attack graphics remain simplified. Images retain their aspect ratio. Resume data remains local to the current browser and origin.

`glyphs.json` was exported from local Android debug classes with `tools/ExportGlyphs.java`. The classes were built after the Kotlin source timestamps, but exact provenance is not verified. Regenerate from a fresh successful Android compilation before release.

Run `node --test web/*.test.mjs`. Local desktop Chrome tests covered tracing A and number 11, the battle attack, removal of Thai, reload and incorrect-stroke behavior. The published website and physical tablets require separate verification after each update. No audio or speech is present.
