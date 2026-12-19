package com.smokingtracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WidgetShapeGeometryTest {

    private val shapeFiles = listOf(
        "bg_widget_shape_cookie9.xml",
        "bg_widget_shape_cookie12.xml",
        "bg_widget_shape_circle.xml",
        "bg_widget_shape_squircle.xml",
        "bg_widget_shape_sunny.xml",
        "bg_widget_preview_cookie.xml",
    )

    @Test
    fun `all widget shape vectors are symmetric 1to1 and centered inside 48x48 viewport`() {
        val baseDir = listOf(
            File("src/main/res/drawable"),
            File("app/src/main/res/drawable"),
        ).firstOrNull { it.exists() }
            ?: error("Could not locate res/drawable directory")

        val coordRegex = Regex("""(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)""")
        val pathRegex = Regex("""android:pathData="([^"]+)"""")

        for (name in shapeFiles) {
            val file = File(baseDir, name)
            assertTrue("Missing vector drawable: ${file.absolutePath}", file.exists())
            val xml = file.readText()
            val match = pathRegex.find(xml) ?: error("No pathData in $name")
            val points = coordRegex.findAll(match.groupValues[1]).map { m ->
                m.groupValues[1].toDouble() to m.groupValues[2].toDouble()
            }.toList()
            assertTrue("Too few coordinates in $name", points.size >= 10)

            val minX = points.minOf { it.first }
            val maxX = points.maxOf { it.first }
            val minY = points.minOf { it.second }
            val maxY = points.maxOf { it.second }
            val width = maxX - minX
            val height = maxY - minY
            val aspect = width / height
            val cx = (minX + maxX) / 2.0
            val cy = (minY + maxY) / 2.0

            assertTrue("$name bounds out of [0..48]: x=[$minX,$maxX], y=[$minY,$maxY]", minX >= 0.0 && maxX <= 48.0 && minY >= 0.0 && maxY <= 48.0)
            assertEquals("$name aspect ratio must be ~1:1 (was $aspect)", 1.0, aspect, 0.04)
            assertEquals("$name center X must be ~24 (was $cx)", 24.0, cx, 0.5)
            assertEquals("$name center Y must be ~24 (was $cy)", 24.0, cy, 0.5)
        }
    }
}
