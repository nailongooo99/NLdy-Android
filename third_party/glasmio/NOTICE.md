# Glasmio visual design reference
Reference: user-supplied Glasmio-main project (NEORUAA), Apache License 2.0.
The host adapter derives its semantic tokens, preset text metrics, bounded luminance
transform, navigation rest state and indicator timing from the supplied project:
- glasmio-core/.../GlassTokens.kt, GlasmioTheme.kt
- docs/design/typography.md, docs/native-materials.md
- glasmio-ui/.../GlassBottomBar.kt, IosInputs.kt, GlassButtons.kt
- glasmio-scaffold/.../GlasmioPullToRefreshBox.kt

NLdy adapts the source values to Android API 23 and its pre-existing View and
Compose architecture. The full Glasmio library, native GPU implementation,
font/illustration assets and third-party code are not bundled. See LICENSE
in this directory for the original license terms.
