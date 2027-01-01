package ir.baios.toolbox.businesssearch

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.Locale

/** Navigation hand-off to Balad / Neshan. BAIOS never reads, stores or sends
 * the customer's location: the chosen map app routes from its own current
 * location to the destination we pass. Demo businesses have no real address
 * yet, so the destination is the approximate centre of their Hamedan
 * neighbourhood and is labelled as such in the UI. */
enum class NavigationApp(val titleFa: String, val packages: List<String>) {
    BALAD("بلد", listOf("ir.balad", "com.baladmaps")),
    NESHAN("نشان", listOf("org.rajman.neshan.traffic.tehran.navigator"))
}

data class NavigationDestination(
    val latitude: Double,
    val longitude: Double,
    val labelFa: String,
    val isApproximateDemo: Boolean = true
)

object BusinessNavigationOps {
    // Approximate neighbourhood centres in Hamedan (demo destinations only,
    // until a real verified address/coordinate is registered per business).
    private val neighborhoodCenters = mapOf(
        "bouali" to (34.7990 to 48.5140),
        "emam" to (34.7983 to 48.5150),
        "saeidieh" to (34.8010 to 48.4900),
        "ostadan" to (34.8100 to 48.5000),
        "shariati" to (34.8000 to 48.5300),
        "mahdieh" to (34.7850 to 48.5200),
        "etemadieh" to (34.7900 to 48.5400),
        "madani" to (34.8200 to 48.4700)
    )

    fun destinationFor(business: LocalBusiness): NavigationDestination {
        val latitude = business.latitude
        val longitude = business.longitude
        if (latitude != null && longitude != null) {
            return NavigationDestination(
                latitude = latitude,
                longitude = longitude,
                labelFa = business.addressLabelFa ?: "${business.nameFa}، ${business.neighborhoodNameFa}، همدان",
                isApproximateDemo = false
            )
        }
        val center = neighborhoodCenters[business.neighborhoodId] ?: (34.7983 to 48.5148)
        return NavigationDestination(
            latitude = center.first,
            longitude = center.second,
            labelFa = "${business.neighborhoodNameFa}، همدان"
        )
    }

    private fun coords(d: NavigationDestination): String =
        String.format(Locale.US, "%.6f,%.6f", d.latitude, d.longitude)

    /** App deep link (package-targeted when installed). */
    fun appUrl(app: NavigationApp, d: NavigationDestination): String = when (app) {
        NavigationApp.BALAD -> "https://balad.ir/directions/driving?destination=${coords(d)}"
        NavigationApp.NESHAN -> "https://nshn.ir/?destination=${coords(d)}"
    }

    /** Web fallback when the map app is not installed. */
    fun webUrl(app: NavigationApp, d: NavigationDestination): String = when (app) {
        NavigationApp.BALAD -> "https://balad.ir/directions/driving?destination=${coords(d)}"
        NavigationApp.NESHAN -> "https://neshan.org/maps/share/${coords(d)}"
    }

    /** Returns true when a map app or its web version was opened. */
    fun open(context: Context, app: NavigationApp, business: LocalBusiness): Boolean {
        val destination = destinationFor(business)
        for (pkg in app.packages) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(appUrl(app, destination)))
                        .setPackage(pkg)
                )
                return true
            } catch (_: ActivityNotFoundException) {
                // try next known package, then web fallback
            }
        }
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl(app, destination))))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
