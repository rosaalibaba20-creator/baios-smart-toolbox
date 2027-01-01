# Third-party code and notices — BAIOS Toolbox 0.5.0

Sources verified and pinned before import:

- OmniTools: https://github.com/iib0011/omni-tools/tree/18e02bac593b7b3d91a8932b5b23d9a409033529 — MIT, Copyright (c) 2024 Ibrahima Gaye Coulibaly. Selected service algorithms ported to Kotlin, simplified to local bounded inputs, with original native BAIOS UI. The imported/adapted entry register identifies each originating service. License bundled at tools/everyday-suite/src/main/assets/third-party/omni-tools-LICENSE.txt.
- DevToys Android: https://github.com/Cir0cuit/devtoys-android/tree/28862c8083a0d4a943acf28292b0859ab12a893d — Apache-2.0. Pure portions of UnitConverterTool.kt and TextStatsTool.kt, and ColorMath.kt and DateMath.kt, relocated to the BAIOS suite package; upstream UI excluded. Original license bundled at tools/everyday-suite/src/main/assets/third-party/devtoys-android-LICENSE.txt. Other DevToys-linked entries are feature references or independent adaptations, not claims of a direct copy.
- ZXing: https://github.com/zxing/zxing/tree/zxing-3.5.3 — Apache-2.0 dependency core:3.5.3 for local QR generation. Original license and notice bundled in tools/everyday-suite/src/main/assets/third-party/zxing-LICENSE.txt and zxing-NOTICE.txt.
- Toolz: https://github.com/freroxx/toolz — GPL-3.0, examined for feature research only. No code/assets imported.
- IT-Tools: https://github.com/CorentinTh/it-tools — GPL-3.0, examined for comparison only. No code/assets imported.

This does not set a license for original BAIOS-owned code. The individual third-party portions retain their respective licenses. No private BAIOS Voice Assistant code imported.

Wave 0.4.0: image/PDF capabilities independently implemented using Android framework APIs, OmniTools as a feature reference only. ZXing core 3.5.3 additionally decodes barcodes from selected images; existing ZXing license and notice maintained in the app package. Productivity tools and vector icons are original BAIOS implementations. No additional third-party source copied.

Wave 0.5.0: 69 added implementations use original BAIOS code and Android framework APIs (WAV PCM, MediaExtractor/MediaMuxer, PdfRenderer/PdfDocument, device sensors, Android ICU, JAXP). No additional third-party code or dependency was copied. Earlier OmniTools MIT, DevToys Apache-2.0, and ZXing notices remain bundled.
