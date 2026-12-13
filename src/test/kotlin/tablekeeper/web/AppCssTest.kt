package tablekeeper.web

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `static/app.css` is layout glue on top of the design system: where things sit and how much room they take. It never
 * restyles a design system component, and every colour, font, size of text, radius and gap in it is one of the design
 * system's tokens. What a page needs beyond that is added to the design system, not here.
 */
class AppCssTest {
    private val css = File("src/main/resources/static/app.css").readText().replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
    private val rules = Regex("([^{}]+)\\{([^{}]*)\\}").findAll(css).map { it.groupValues[1].trim() to it.groupValues[2] }.toList()
    private val declarations = rules.flatMap { (selector, body) ->
        body.split(";").map { it.trim() }.filter { it.isNotEmpty() }.map { Triple(selector, it.substringBefore(":").trim(), it.substringAfter(":").trim()) }
    }

    /** Properties whose value is the design system's to give. */
    private val themed = setOf("color", "background", "background-color", "fill", "stroke", "border-color", "outline-color", "box-shadow",
        "font-family", "font-size", "font-weight", "line-height", "border-radius")
    private val spacing = setOf("gap", "row-gap", "column-gap", "margin", "padding", "inset")
    private val token = Regex("var\\(--ds-[a-z0-9-]+\\)")
    private val plain = setOf("0", "none", "inherit", "currentColor", "transparent", "auto")

    @Test
    fun `the stylesheet has rules to check`() = assertTrue(rules.size >= 5, "Found ${rules.size} rules in app.css")

    @Test
    fun `no rule restyles a design system component`() =
        assertEquals(emptyList(), rules.map { it.first }.filter { ".ds-" in it }, "Selectors that reach into the design system")

    @Test
    fun `colours, type and radii are tokens`() =
        assertEquals(emptyList(), declarations.filter { (_, property, value) -> property in themed && !token.matches(value) && value !in plain }
            .map { (selector, property, value) -> "$selector { $property: $value }" })

    @Test
    fun `gaps, margins and padding are tokens`() =
        assertEquals(emptyList(), declarations.filter { (_, property, _) -> spacing.any { property == it || property.startsWith("$it-") } }
            .filter { (_, _, value) -> !value.split(" ").all { token.matches(it) || it in plain } }
            .map { (selector, property, value) -> "$selector { $property: $value }" })

    @Test
    fun `no colour is written out, and every variable is the design system's`() {
        val values = declarations.map { it.third }
        assertEquals(emptyList(), values.filter { Regex("#[0-9a-fA-F]{3,8}\\b|\\b(rgba?|hsla?|oklch|oklab|lab|lch|color-mix|color)\\(").containsMatchIn(it) })
        assertEquals(emptyList(), values.flatMap { Regex("var\\((--[a-z0-9-]+)").findAll(it).map { m -> m.groupValues[1] } }.filter { !it.startsWith("--ds-") })
    }
}
