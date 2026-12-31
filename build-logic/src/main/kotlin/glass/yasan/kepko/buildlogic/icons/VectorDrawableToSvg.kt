package glass.yasan.kepko.buildlogic.icons

import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.math.BigDecimal
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Converts the subset of Android vector drawables used by Kepko icons into SVG so the same
 * checked-in paths can feed targets that consume SVG (currently SwiftUI asset catalogs).
 * Every generated SVG has a 24x24 size; drawables whose intrinsic dimensions have a different
 * aspect ratio keep it through SVG's default `preserveAspectRatio` letterboxing.
 */
internal object VectorDrawableToSvg {

    private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
    private const val SVG_SIZE = 24

    fun convert(xml: String, name: String): String {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }
        val root = factory.newDocumentBuilder().parse(InputSource(StringReader(xml))).documentElement
        require(root.localName == "vector") { "$name: expected <vector>, got <${root.localName}>" }

        val viewportWidth = root.androidNumber("viewportWidth") ?: error("$name: missing viewportWidth")
        val viewportHeight = root.androidNumber("viewportHeight") ?: error("$name: missing viewportHeight")

        val context = Context()
        val body = renderChildren(root, context, "  ")

        return buildString {
            appendLine("""<svg xmlns="http://www.w3.org/2000/svg" width="$SVG_SIZE" height="$SVG_SIZE" """)
            appendLine("""     viewBox="0 0 ${viewportWidth.format()} ${viewportHeight.format()}">""")
            if (context.defs.isNotEmpty()) {
                appendLine("  <defs>")
                context.defs.forEach { appendLine("    $it") }
                appendLine("  </defs>")
            }
            append(body)
            appendLine("</svg>")
        }
    }

    private fun renderChildren(parent: Element, context: Context, indent: String): String {
        val clipId = registerClipPath(parent, context)
        val children = parent.childElements().filter { it.localName != "clip-path" }
        val body = buildString {
            children.forEach { child ->
                when (child.localName) {
                    "path" -> append(renderPath(child, indent))
                    "group" -> append(renderGroup(child, context, indent))
                    else -> error("Unsupported vector element <${child.localName}> in ${parent.tagName}")
                }
            }
        }
        if (clipId == null) return body
        return buildString {
            appendLine("""$indent<g clip-path="url(#$clipId)">""")
            append(body)
            appendLine("$indent</g>")
        }
    }

    private fun renderGroup(group: Element, context: Context, indent: String): String {
        val innerIndent = "$indent  "
        val clipId = registerClipPath(group, context)
        val body = buildString {
            group.childElements().filter { it.localName != "clip-path" }.forEach { child ->
                when (child.localName) {
                    "path" -> append(renderPath(child, innerIndent))
                    "group" -> append(renderGroup(child, context, innerIndent))
                    else -> error("Unsupported vector element <${child.localName}> in group")
                }
            }
        }
        val attributes = buildString {
            groupTransform(group)?.let { append(""" transform="$it"""") }
            clipId?.let { append(""" clip-path="url(#$it)"""") }
        }
        if (attributes.isEmpty()) return body
        return buildString {
            appendLine("$indent<g$attributes>")
            append(body)
            appendLine("$indent</g>")
        }
    }

    private fun registerClipPath(parent: Element, context: Context): String? {
        val clips = parent.childElements().filter { it.localName == "clip-path" }
        if (clips.isEmpty()) return null
        val id = "clip${context.defs.size}"
        val paths = clips.joinToString("\n") { clip ->
            val data = clip.androidAttr("pathData") ?: error("clip-path without pathData")
            """      <path d="${escape(data)}"/>"""
        }
        context.defs += """<clipPath id="$id">
$paths
    </clipPath>"""
        return id
    }

    private fun renderPath(path: Element, indent: String): String {
        val data = path.androidAttr("pathData") ?: error("path without pathData")
        val attributes = buildString {
            append("""d="${escape(data)}"""")
            val fill = path.androidColor("fillColor")
            val stroke = path.androidColor("strokeColor")
            val fillAlpha = (fill?.second ?: 0f) * (path.androidNumber("fillAlpha") ?: 1f)
            val strokeAlpha = (stroke?.second ?: 0f) * (path.androidNumber("strokeAlpha") ?: 1f)
            val strokeWidth = path.androidNumber("strokeWidth") ?: 0f
            if (fill != null && fillAlpha > 0f) {
                append(""" fill="${fill.first}"""")
                if (fillAlpha != 1f) append(""" fill-opacity="${fillAlpha.format()}"""")
            } else {
                append(""" fill="none"""")
            }
            if (stroke != null && strokeAlpha > 0f && strokeWidth > 0f) {
                append(""" stroke="${stroke.first}"""")
                append(""" stroke-width="${strokeWidth.format()}"""")
                if (strokeAlpha != 1f) append(""" stroke-opacity="${strokeAlpha.format()}"""")
            }
            if (path.androidAttr("fillType") == "evenOdd") append(""" fill-rule="evenodd"""")
        }
        return "$indent<path $attributes/>\n"
    }

    private fun groupTransform(group: Element): String? {
        val translateX = group.androidNumber("translateX") ?: 0f
        val translateY = group.androidNumber("translateY") ?: 0f
        val scaleX = group.androidNumber("scaleX") ?: 1f
        val scaleY = group.androidNumber("scaleY") ?: 1f
        val rotation = group.androidNumber("rotation") ?: 0f
        val pivotX = group.androidNumber("pivotX") ?: 0f
        val pivotY = group.androidNumber("pivotY") ?: 0f
        if (translateX == 0f && translateY == 0f && scaleX == 1f && scaleY == 1f &&
            rotation == 0f && pivotX == 0f && pivotY == 0f
        ) {
            return null
        }
        return buildList {
            if (translateX + pivotX != 0f || translateY + pivotY != 0f) {
                add("translate(${(translateX + pivotX).format()} ${(translateY + pivotY).format()})")
            }
            if (rotation != 0f) add("rotate(${rotation.format()})")
            if (scaleX != 1f || scaleY != 1f) add("scale(${scaleX.format()} ${scaleY.format()})")
            if (pivotX != 0f || pivotY != 0f) add("translate(${(-pivotX).format()} ${(-pivotY).format()})")
        }.joinToString(" ")
    }

    /** Returns the SVG color and alpha from an Android `#RRGGBB` or `#AARRGGBB` color. */
    private fun Element.androidColor(name: String): Pair<String, Float>? {
        val value = androidAttr(name) ?: return null
        val hex = value.removePrefix("#")
        return when (hex.length) {
            6 -> "#$hex" to 1f
            8 -> {
                val alpha = hex.substring(0, 2).toInt(16) / 255f
                "#${hex.substring(2)}" to alpha
            }
            else -> error("Unsupported color '$value'")
        }
    }

    private fun Element.androidNumber(name: String): Float? = androidAttr(name)?.toFloatOrNull()

    private fun Element.androidAttr(name: String): String? =
        if (hasAttributeNS(ANDROID_NAMESPACE, name)) getAttributeNS(ANDROID_NAMESPACE, name) else null

    private fun Element.childElements(): List<Element> =
        (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }

    private fun Float.format(): String = BigDecimal(toString()).stripTrailingZeros().toPlainString()

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    private class Context {
        val defs: MutableList<String> = mutableListOf()
    }
}
