package ir.baios.toolbox.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import ir.baios.toolbox.catalogui.R

/** Original, bundled, offline BAIOS Aurora illustrations. */
enum class AuroraArt(@DrawableRes val drawable: Int) {
    NAVA(R.drawable.aurora_nava), MIC(R.drawable.aurora_mic),
    TOOLBOX(R.drawable.aurora_toolbox), CALENDAR(R.drawable.aurora_calendar),
    WALLET(R.drawable.aurora_wallet), HEART(R.drawable.aurora_heart),
    HOME(R.drawable.aurora_home), EDUCATION(R.drawable.aurora_education),
    RADAR(R.drawable.aurora_radar), FAMILY(R.drawable.aurora_family),
    BUSINESS(R.drawable.aurora_business), SUPPORT(R.drawable.aurora_support),
    BAKERY(R.drawable.aurora_bakery), GROCERY(R.drawable.aurora_grocery),
    RULER(R.drawable.aurora_ruler), CHECKLIST(R.drawable.aurora_checklist)
}

@Composable
fun AuroraIllustration(art: AuroraArt, modifier: Modifier = Modifier, description: String? = null) {
    Image(painterResource(art.drawable), contentDescription = description, modifier = modifier, contentScale = ContentScale.Fit)
}
