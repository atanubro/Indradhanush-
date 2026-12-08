package com.example.domain.icons

import org.w3c.dom.Element
import org.xml.sax.InputSource
import org.xmlpull.v1.XmlPullParser
import java.io.Reader
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parsed metadata extracted from a third-party Android icon pack's `appfilter.xml`.
 */
data class ParsedIconPackManifest(
    val componentToDrawable: Map<String, String> = emptyMap(),
    val packageToDrawable: Map<String, String> = emptyMap(),
    val calendarPrefixes: Map<String, String> = emptyMap(),
    val iconBackDrawables: List<String> = emptyList(),
    val iconMaskDrawable: String? = null,
    val iconUponDrawable: String? = null,
    val scaleFactor: Float = 1.0f
) {
    val hasMaskingAssets: Boolean
        get() = iconBackDrawables.isNotEmpty() || !iconMaskDrawable.isNullOrBlank() || !iconUponDrawable.isNullOrBlank()

    /**
     * Resolves the best drawable resource name for a given component and optional [dayOfMonth] (1..31).
     */
    fun resolveDrawableName(
        packageName: String,
        activityName: String,
        dayOfMonth: Int? = null
    ): String? {
        val normalizedKey = AppFilterParser.normalizeComponentKey(packageName, activityName)

        // 1. Dynamic calendar icon support (e.g. calendar_1..calendar_31)
        if (dayOfMonth != null && dayOfMonth in 1..31) {
            val calendarPrefix = calendarPrefixes[normalizedKey]
                ?: calendarPrefixes[packageName]
            if (!calendarPrefix.isNullOrBlank()) {
                return "$calendarPrefix$dayOfMonth"
            }
        }

        // 2. Exact ComponentInfo{pkg/activity} match
        componentToDrawable[normalizedKey]?.let { return it }

        // 3. Package-level fallback match from appfilter.xml
        return packageToDrawable[packageName]
    }
}

/**
 * Pure XML parser for standard Android icon pack `appfilter.xml` definitions
 * (ADW, Nova, Apex, GO, Lawnchair, and Sony Xperia formats).
 */
object AppFilterParser {

    fun parse(reader: Reader): ParsedIconPackManifest {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val doc = factory.newDocumentBuilder().parse(InputSource(reader))
        val componentMap = LinkedHashMap<String, String>()
        val packageMap = LinkedHashMap<String, String>()
        val calendarMap = LinkedHashMap<String, String>()
        val iconBacks = mutableListOf<String>()
        var iconMask: String? = null
        var iconUpon: String? = null
        var scaleFactor = 1.0f

        val allNodes = doc.getElementsByTagName("*")
        for (idx in 0 until allNodes.length) {
            val elem = allNodes.item(idx) as? Element ?: continue
            when (elem.tagName.lowercase()) {
                "item" -> {
                    val rawComponent = elem.getAttribute("component")
                    val drawable = elem.getAttribute("drawable").trim()
                    if (rawComponent.isNotBlank() && drawable.isNotBlank()) {
                        parseComponentInfo(rawComponent)?.let { (pkg, fullActivity) ->
                            val key = normalizeComponentKey(pkg, fullActivity)
                            componentMap[key] = drawable
                            if (!packageMap.containsKey(pkg)) {
                                packageMap[pkg] = drawable
                            }
                        }
                    }
                }

                "calendar" -> {
                    val rawComponent = elem.getAttribute("component")
                    val prefix = elem.getAttribute("prefix").trim()
                    if (rawComponent.isNotBlank() && prefix.isNotBlank()) {
                        parseComponentInfo(rawComponent)?.let { (pkg, fullActivity) ->
                            val key = normalizeComponentKey(pkg, fullActivity)
                            calendarMap[key] = prefix
                            if (!calendarMap.containsKey(pkg)) {
                                calendarMap[pkg] = prefix
                            }
                        }
                    }
                }

                "iconback" -> {
                    val attrs = elem.attributes
                    for (i in 0 until attrs.length) {
                        val attr = attrs.item(i)
                        if (attr.nodeName.lowercase().startsWith("img") && attr.nodeValue.isNotBlank()) {
                            iconBacks.add(attr.nodeValue.trim())
                        }
                    }
                }

                "iconmask" -> {
                    val img1 = elem.getAttribute("img1").trim()
                    if (img1.isNotBlank()) {
                        iconMask = img1
                    } else {
                        val attrs = elem.attributes
                        for (i in 0 until attrs.length) {
                            val attr = attrs.item(i)
                            if (attr.nodeName.lowercase().startsWith("img") && attr.nodeValue.isNotBlank()) {
                                iconMask = attr.nodeValue.trim()
                                break
                            }
                        }
                    }
                }

                "iconupon" -> {
                    val img1 = elem.getAttribute("img1").trim()
                    if (img1.isNotBlank()) {
                        iconUpon = img1
                    } else {
                        val attrs = elem.attributes
                        for (i in 0 until attrs.length) {
                            val attr = attrs.item(i)
                            if (attr.nodeName.lowercase().startsWith("img") && attr.nodeValue.isNotBlank()) {
                                iconUpon = attr.nodeValue.trim()
                                break
                            }
                        }
                    }
                }

                "scale" -> {
                    val rawFactor = elem.getAttribute("factor").toFloatOrNull()
                    if (rawFactor != null && rawFactor in 0.4f..1.4f) {
                        scaleFactor = rawFactor
                    }
                }
            }
        }

        return ParsedIconPackManifest(
            componentToDrawable = componentMap,
            packageToDrawable = packageMap,
            calendarPrefixes = calendarMap,
            iconBackDrawables = iconBacks,
            iconMaskDrawable = iconMask,
            iconUponDrawable = iconUpon,
            scaleFactor = scaleFactor
        )
    }

    fun parse(parser: XmlPullParser): ParsedIconPackManifest {
        val componentMap = LinkedHashMap<String, String>()
        val packageMap = LinkedHashMap<String, String>()
        val calendarMap = LinkedHashMap<String, String>()
        val iconBacks = mutableListOf<String>()
        var iconMask: String? = null
        var iconUpon: String? = null
        var scaleFactor = 1.0f

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name.lowercase()) {
                    "item" -> {
                        val rawComponent = parser.getAttributeValue(null, "component")
                        val drawable = parser.getAttributeValue(null, "drawable")?.trim()
                        if (!rawComponent.isNullOrBlank() && !drawable.isNullOrBlank()) {
                            parseComponentInfo(rawComponent)?.let { (pkg, fullActivity) ->
                                val key = normalizeComponentKey(pkg, fullActivity)
                                componentMap[key] = drawable
                                if (!packageMap.containsKey(pkg)) {
                                    packageMap[pkg] = drawable
                                }
                            }
                        }
                    }

                    "calendar" -> {
                        val rawComponent = parser.getAttributeValue(null, "component")
                        val prefix = parser.getAttributeValue(null, "prefix")?.trim()
                        if (!rawComponent.isNullOrBlank() && !prefix.isNullOrBlank()) {
                            parseComponentInfo(rawComponent)?.let { (pkg, fullActivity) ->
                                val key = normalizeComponentKey(pkg, fullActivity)
                                calendarMap[key] = prefix
                                if (!calendarMap.containsKey(pkg)) {
                                    calendarMap[pkg] = prefix
                                }
                            }
                        }
                    }

                    "iconback" -> {
                        for (i in 0 until parser.attributeCount) {
                            val attrName = parser.getAttributeName(i).lowercase()
                            val value = parser.getAttributeValue(i)?.trim()
                            if (attrName.startsWith("img") && !value.isNullOrBlank()) {
                                iconBacks.add(value)
                            }
                        }
                    }

                    "iconmask" -> {
                        val mask = parser.getAttributeValue(null, "img1")?.trim()
                            ?: (0 until parser.attributeCount)
                                .firstOrNull { parser.getAttributeName(it).lowercase().startsWith("img") }
                                ?.let { parser.getAttributeValue(it)?.trim() }
                        if (!mask.isNullOrBlank()) {
                            iconMask = mask
                        }
                    }

                    "iconupon" -> {
                        val upon = parser.getAttributeValue(null, "img1")?.trim()
                            ?: (0 until parser.attributeCount)
                                .firstOrNull { parser.getAttributeName(it).lowercase().startsWith("img") }
                                ?.let { parser.getAttributeValue(it)?.trim() }
                        if (!upon.isNullOrBlank()) {
                            iconUpon = upon
                        }
                    }

                    "scale" -> {
                        val rawFactor = parser.getAttributeValue(null, "factor")?.toFloatOrNull()
                        if (rawFactor != null && rawFactor in 0.4f..1.4f) {
                            scaleFactor = rawFactor
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        return ParsedIconPackManifest(
            componentToDrawable = componentMap,
            packageToDrawable = packageMap,
            calendarPrefixes = calendarMap,
            iconBackDrawables = iconBacks,
            iconMaskDrawable = iconMask,
            iconUponDrawable = iconUpon,
            scaleFactor = scaleFactor
        )
    }

    /**
     * Parses `ComponentInfo{com.pkg/com.pkg.MainActivity}` or shorthand `ComponentInfo{com.pkg/.MainActivity}`
     * into `(packageName, fullActivityName)`.
     */
    fun parseComponentInfo(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        val inner = if (trimmed.startsWith("ComponentInfo{") && trimmed.endsWith("}")) {
            trimmed.substring("ComponentInfo{".length, trimmed.length - 1)
        } else {
            trimmed
        }
        val slash = inner.indexOf('/')
        if (slash <= 0 || slash >= inner.lastIndex) return null
        val pkg = inner.substring(0, slash).trim()
        val rawAct = inner.substring(slash + 1).trim()
        if (pkg.isBlank() || rawAct.isBlank()) return null
        val fullAct = if (rawAct.startsWith(".")) "$pkg$rawAct" else rawAct
        return pkg to fullAct
    }

    fun normalizeComponentKey(packageName: String, activityName: String): String {
        val fullActivity = if (activityName.startsWith(".")) "$packageName$activityName" else activityName
        return "ComponentInfo{$packageName/$fullActivity}"
    }
}
