package ir.baios.toolbox.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.annotation.RawRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import ir.baios.toolbox.catalogui.R

/**
 * Original, bundled, offline BAIOS Aurora illustrations.
 *
 * Each artwork is stored byte-for-byte as Base64 text in a `tb_aurora_*`
 * raw resource (the module resource prefix is `tb_`) and decoded on device.
 */
enum class AuroraArt(@RawRes val raw: Int) {
    NAVA(R.raw.tb_aurora_nava), MIC(R.raw.tb_aurora_mic),
    TOOLBOX(R.raw.tb_aurora_toolbox), CALENDAR(R.raw.tb_aurora_calendar),
    WALLET(R.raw.tb_aurora_wallet), HEART(R.raw.tb_aurora_heart),
    HOME(R.raw.tb_aurora_home), EDUCATION(R.raw.tb_aurora_education),
    RADAR(R.raw.tb_aurora_radar), FAMILY(R.raw.tb_aurora_family),
    BUSINESS(R.raw.tb_aurora_business), SUPPORT(R.raw.tb_aurora_support),
    BAKERY(R.raw.tb_aurora_bakery), GROCERY(R.raw.tb_aurora_grocery),
    RULER(R.raw.tb_aurora_ruler), CHECKLIST(R.raw.tb_aurora_checklist)
}

@Composable
fun AuroraIllustration(art: AuroraArt, modifier: Modifier = Modifier, description: String? = null) {
    val context = LocalContext.current
    val bitmap = remember(art) {
        runCatching {
            val encoded = context.resources.openRawResource(art.raw)
                .bufferedReader().use { it.readText() }
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
    if (bitmap != null) {
        // Rosa's approved artwork is shown whole, at its original aspect
        // ratio: no zoom, no crop, no stretch and no rounded clipping
        // (2026-12-28 — Crop zoomed and deformed the icons on her phone).
        Image(
            bitmap.asImageBitmap(),
            contentDescription = description,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        Box(modifier)
    }
}
