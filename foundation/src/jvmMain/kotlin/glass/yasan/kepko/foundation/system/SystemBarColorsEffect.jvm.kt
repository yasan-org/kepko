package glass.yasan.kepko.foundation.system

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.awt.LocalAwtWindow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import glass.yasan.kepko.foundation.color.isDark
import io.github.kdroidfilter.platformtools.darkmodedetector.mac.setMacOsAdaptiveTitleBar
import javax.swing.BorderFactory
import javax.swing.JRootPane
import javax.swing.RootPaneContainer
import java.awt.Color as AwtColor

/**
 * Makes macOS title bars follow the system appearance. Call before `application { ... }`.
 * Other desktop platforms need no startup configuration.
 */
public fun enableAdaptiveTitleBar() {
    setMacOsAdaptiveTitleBar()
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
public actual fun StatusBarColorEffect(backgroundColor: Color) {
    if (!System.getProperty("os.name").startsWith("Mac", ignoreCase = true)) return
    val window = LocalAwtWindow.current ?: return
    val root = (window as? RootPaneContainer)?.rootPane ?: return
    if (!window.isOpaque) return
    // Measure before extending the content under the native title and traffic lights.
    val titleHeight = remember(window) { window.insets.top }
    if (titleHeight <= 0) return

    TransparentTitleBarEffect(root)
    TitleBarAppearanceEffect(root, backgroundColor)
    TitleBarBackgroundEffect(root, titleHeight, backgroundColor)
}

@Composable
public actual fun NavigationBarColorEffect(backgroundColor: Color) {
    /* No-op */
}

@Composable
private fun TransparentTitleBarEffect(root: JRootPane) {
    DisposableEffect(root) {
        // macOS reads both properties with value.toString(), even during disposal.
        val previousFullContent = root.getClientProperty(FULL_WINDOW_CONTENT) ?: false
        val previousTransparency = root.getClientProperty(TRANSPARENT_TITLE_BAR) ?: false
        root.putClientProperty(TRANSPARENT_TITLE_BAR, true)
        root.putClientProperty(FULL_WINDOW_CONTENT, true)
        onDispose {
            root.putClientProperty(FULL_WINDOW_CONTENT, previousFullContent)
            root.putClientProperty(TRANSPARENT_TITLE_BAR, previousTransparency)
        }
    }
}

@Composable
private fun TitleBarAppearanceEffect(root: JRootPane, backgroundColor: Color) {
    // JetBrains Runtime lets macOS choose contrasting native title text per window.
    val appearance = if (backgroundColor.isDark()) "NSAppearanceNameDarkAqua" else "NSAppearanceNameAqua"
    DisposableEffect(root, appearance) {
        val previousAppearance = root.getClientProperty(WINDOW_APPEARANCE)
        root.putClientProperty(WINDOW_APPEARANCE, appearance)
        onDispose { root.putClientProperty(WINDOW_APPEARANCE, previousAppearance) }
    }
}

@Composable
private fun TitleBarBackgroundEffect(root: JRootPane, titleHeight: Int, backgroundColor: Color) {
    DisposableEffect(root, titleHeight, backgroundColor) {
        val previousBorder = root.border
        // hasalpha: keep a translucent background translucent instead of painting it opaque.
        val title = BorderFactory.createMatteBorder(titleHeight, 0, 0, 0, AwtColor(backgroundColor.toArgb(), true))
        root.border = BorderFactory.createCompoundBorder(title, previousBorder)
        onDispose { root.border = previousBorder }
    }
}

private const val FULL_WINDOW_CONTENT = "apple.awt.fullWindowContent"
private const val WINDOW_APPEARANCE = "apple.awt.windowAppearance"
private const val TRANSPARENT_TITLE_BAR = "apple.awt.transparentTitleBar"
