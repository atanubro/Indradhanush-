package com.example

import com.example.domain.icons.AppFilterParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringReader

class AppFilterParserTest {

    @Test
    fun parsesItemsShorthandActivitiesCalendarAndMaskingAssets() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <iconback img1="pack_back_1" img2="pack_back_2" />
                <iconmask img1="pack_mask" />
                <iconupon img1="pack_gloss" />
                <scale factor="0.82" />
                <item component="ComponentInfo{com.android.chrome/com.google.android.apps.chrome.Main}" drawable="ic_chrome_themed" />
                <item component="ComponentInfo{com.whatsapp/.Main}" drawable="ic_whatsapp_themed" />
                <calendar component="ComponentInfo{com.google.android.calendar/com.android.calendar.AllInOneActivity}" prefix="cal_day_" />
            </resources>
        """.trimIndent()

        val manifest = AppFilterParser.parse(StringReader(xml))

        assertTrue(manifest.hasMaskingAssets)
        assertEquals(listOf("pack_back_1", "pack_back_2"), manifest.iconBackDrawables)
        assertEquals("pack_mask", manifest.iconMaskDrawable)
        assertEquals("pack_gloss", manifest.iconUponDrawable)
        assertEquals(0.82f, manifest.scaleFactor, 0.001f)

        // Exact full component match
        assertEquals(
            "ic_chrome_themed",
            manifest.resolveDrawableName("com.android.chrome", "com.google.android.apps.chrome.Main")
        )

        // Shorthand .Main normalized to com.whatsapp.Main
        assertEquals(
            "ic_whatsapp_themed",
            manifest.resolveDrawableName("com.whatsapp", "com.whatsapp.Main")
        )

        // Package-level fallback when activity name differs
        assertEquals(
            "ic_whatsapp_themed",
            manifest.resolveDrawableName("com.whatsapp", "com.whatsapp.OtherEntryActivity")
        )

        // Dynamic calendar icon with day of month
        assertEquals(
            "cal_day_19",
            manifest.resolveDrawableName(
                "com.google.android.calendar",
                "com.android.calendar.AllInOneActivity",
                dayOfMonth = 19
            )
        )

        // Unknown package returns null so fallback masking applies
        assertNull(manifest.resolveDrawableName("com.unknown.app", "com.unknown.app.Launch"))
    }
}
