package ps.wisal.admin

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import ps.wisal.admin.ui.theme.DarkColors
import ps.wisal.admin.ui.theme.LightColors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ContrastTest {
    private fun luminance(color: Color): Double {
        fun channel(v: Float): Double {
            val c = v.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun check(name: String, pairs: List<Triple<String, Color, Color>>) {
        val failures = pairs.mapNotNull { (label, fg, bg) ->
            val r = ratio(fg, bg)
            if (r < 4.5) "$name/$label = ${"%.2f".format(r)}" else null
        }
        assertTrue("Low contrast: ${failures.joinToString()}", failures.isEmpty())
    }

    @Test
    fun lightThemePairsMeetWcagAa() {
        val c = LightColors
        check(
            "light",
            listOf(
                Triple("onBackground/background", c.onBackground, c.background),
                Triple("onSurface/surface", c.onSurface, c.surface),
                Triple("onSurfaceVariant/surface", c.onSurfaceVariant, c.surface),
                Triple("onSurface/surfaceContainer", c.onSurface, c.surfaceContainer),
                Triple("onSurfaceVariant/surfaceContainer", c.onSurfaceVariant, c.surfaceContainer),
                Triple("onSurface/surfaceContainerHigh", c.onSurface, c.surfaceContainerHigh),
                Triple("onSurfaceVariant/surfaceContainerHigh", c.onSurfaceVariant, c.surfaceContainerHigh),
                Triple("onPrimary/primary", c.onPrimary, c.primary),
                Triple("primary/background", c.primary, c.background),
                Triple("primary/surface", c.primary, c.surface),
                Triple("onPrimaryContainer/primaryContainer", c.onPrimaryContainer, c.primaryContainer),
                Triple("onSecondaryContainer/secondaryContainer", c.onSecondaryContainer, c.secondaryContainer),
                Triple("onError/error", c.onError, c.error),
                Triple("onErrorContainer/errorContainer", c.onErrorContainer, c.errorContainer),
                Triple("error/surface", c.error, c.surface),
            ),
        )
    }

    @Test
    fun darkThemeTonalRampPairsMeetWcagAa() {
        val c = DarkColors
        check(
            "dark",
            listOf(
                Triple("onBackground/background", c.onBackground, c.background),
                Triple("onSurface/surface", c.onSurface, c.surface),
                Triple("onSurfaceVariant/surface", c.onSurfaceVariant, c.surface),
                Triple("onSurface/surfaceContainer", c.onSurface, c.surfaceContainer),
                Triple("onSurfaceVariant/surfaceContainer", c.onSurfaceVariant, c.surfaceContainer),
                Triple("onSurface/surfaceContainerHigh", c.onSurface, c.surfaceContainerHigh),
                Triple("onSurfaceVariant/surfaceContainerHigh", c.onSurfaceVariant, c.surfaceContainerHigh),
                Triple("onPrimary/primary", c.onPrimary, c.primary),
                Triple("primary/background", c.primary, c.background),
                Triple("primary/surface", c.primary, c.surface),
                Triple("onPrimaryContainer/primaryContainer", c.onPrimaryContainer, c.primaryContainer),
                Triple("onSecondaryContainer/secondaryContainer", c.onSecondaryContainer, c.secondaryContainer),
                Triple("onError/error", c.onError, c.error),
                Triple("onErrorContainer/errorContainer", c.onErrorContainer, c.errorContainer),
                Triple("error/surface", c.error, c.surface),
            ),
        )
    }
}
