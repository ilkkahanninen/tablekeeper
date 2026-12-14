package tablekeeper

import com.fasterxml.jackson.module.kotlin.readValue
import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.options.FormData
import com.microsoft.playwright.options.LoadState
import com.microsoft.playwright.options.RequestOptions
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import tablekeeper.auth.SessionUserResolver
import tablekeeper.auth.UserResolver
import tablekeeper.core.CampaignImport
import tablekeeper.core.Json
import tablekeeper.web.Deps
import java.io.File
import java.nio.file.Path
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** One thing the design system's audit found on a page (designsystem/audit/audit.js). */
data class Finding(val check: String = "", val id: String = "", val rule: String = "", val element: String = "",
                   val message: String = "", val reason: String? = null)
data class AuditResult(val ok: Boolean = false, val findings: List<Finding> = emptyList(), val allowed: List<Finding> = emptyList(),
                       val summary: Map<String, Int> = emptyMap())

/**
 * A screen to audit. [enforced]: a finding fails the build. Until a screen has moved to the design system it's only
 * reported, so the report shows how far there is to go. [prepare] brings the page to the state to audit (a menu open,
 * a form sent with a mistake in it).
 */
class Screen(val name: String, val path: String, val enforced: Boolean = false, val login: Login = Login.NONE,
             val widths: List<Int> = VisualTest.WIDTHS, val prepare: (Page) -> Unit = {})

/** Which server a screen is on: users from a header (AUTH_MODE=none), or logins, seen logged out or logged in. */
enum class Login { NONE, LOGGED_OUT, LOGGED_IN }

/** The whole app on a real port, so a browser can reach it: once with the user from a header, once with logins. */
object VisualApp {
    const val USER_NAME = "visual"
    val open: String by lazy { SmokeDb.deps.let { d -> serve(d, UserResolver { call -> d.campaigns.ensureUser(call.request.headers[USER] ?: USER_NAME) }) } }
    val login: String by lazy { SmokeDb.sessionDeps.let { d -> serve(d, SessionUserResolver(d.accounts, d.sessionCookie)) } }

    private fun serve(d: Deps, resolver: UserResolver): String {
        val server = embeddedServer(Netty, port = 0, host = "127.0.0.1") { app(d, resolver) }.start(wait = false)
        Runtime.getRuntime().addShutdownHook(Thread { server.stop(0, 0) })
        return "http://127.0.0.1:${runBlocking { server.engine.resolvedConnectors().first().port }}"
    }
}

/**
 * Every screen at three window widths, one for each width class the app supports, through the design system's audit:
 * whole pixels, boxes in boxes, copy, contrast, tokens, components, targets, overflow, names and type. A screenshot of
 * each goes to build/reports/visual with a page that lists what was found (index.html). Screenshots are for looking
 * at: they aren't compared with anything.
 *
 * A finding is fixed where it comes from: in a template here, or in the design system itself when a component, token
 * or rule is missing or wrong (designsystem/integrations/README.md). Never with an override in app.css.
 */
class VisualTest {
    @TestFactory
    fun `every screen passes the design system's audit`(): List<DynamicTest> {
        val heart = import("v2-heart.json")
        val morkborg = import("v2-morkborg.json")
        // A campaign as the app makes it, with the game's starter nodes and random tables
        val fresh = created("Fresh dungeon", "morkborg")
        val freshHeart = created("Fresh city", "heart")
        // A campaign the size of a real one: six to fourteen rows in each table, names of real length, a party of four.
        // Balance and rhythm are judged on these pages, in the wide window too. One row in each table shows neither.
        val full = import(javaClass.getResource("/visual/heart-full.json")!!.readBytes())
        val screens = buildList {
            add(Screen("login", "/login", enforced = true, login = Login.LOGGED_OUT))
            add(Screen("login-error", "/login", enforced = true, login = Login.LOGGED_OUT) { p ->
                p.fill("#username", "nobody"); p.fill("#password", "not the password"); p.sent()
            })
            add(Screen("signup", "/signup", enforced = true, login = Login.LOGGED_OUT))
            add(Screen("signup-error", "/signup", enforced = true, login = Login.LOGGED_OUT) { p ->
                p.fill("#username", "x"); p.fill("#password", "short"); p.sent()
            })
            add(Screen("account", "/account", enforced = true, login = Login.LOGGED_IN))
            add(Screen("account-error", "/account", enforced = true, login = Login.LOGGED_IN) { p ->
                p.fill("#current", "not the password"); p.fill("#password", "short"); p.sent()
            })
            add(Screen("account-menu", "/account", enforced = true, login = Login.LOGGED_IN) { p ->
                p.click("button[aria-controls=user-menu]"); p.waitForSelector("#user-menu:popover-open")
            })
            add(Screen("home", "/", enforced = true, widths = WIDE))
            add(Screen("home-error", "/", enforced = true) { p -> p.click("form[action='/campaigns'] button[type=submit]"); p.waitForLoadState(LoadState.NETWORKIDLE) })
            add(Screen("home-import-error", "/", enforced = true) { p -> p.click("form[action='/campaigns/import'] button[type=submit]"); p.waitForLoadState(LoadState.NETWORKIDLE) })
            add(Screen("campaign-heart", "/c/$heart", enforced = true))
            add(Screen("campaign-morkborg", "/c/$morkborg", enforced = true))
            add(Screen("campaign-create-menu", "/c/$heart", enforced = true) { p ->
                p.click("button[aria-controls=create-menu]"); p.waitForSelector("#create-menu:popover-open")
            })
            add(Screen("campaign-find", "/c/$morkborg", enforced = true) { p ->
                p.click("[data-ds-palette-open]"); p.fill("dialog[data-ds-palette] input", "a"); p.waitForSelector("dialog[data-ds-palette] li[role=presentation] >> text=Pages")
            })
            add(Screen("campaign-menu", "/c/$heart", enforced = true) { p ->
                p.click("button[aria-controls=campaign-menu]"); p.waitForSelector("#campaign-menu:popover-open")
            })
            add(Screen("campaign-delete-dialog", "/c/$heart", enforced = true) { p ->
                p.click("button[aria-controls=campaign-menu]"); p.click("#campaign-menu [data-ds-dialog]"); p.waitForSelector("dialog#delete-campaign[open]")
            })
            add(Screen("campaign-delete-page", "/c/$fresh/delete", enforced = true))
            add(Screen("campaign-filter", "/c/$heart", enforced = true) { p ->
                p.fill("#filter", "a"); p.waitForSelector("#filter-count:not([hidden])")
            })
            // The name autosaves: once saved (the name gains or loses " II", so each width has a change to make), once refused
            add(Screen("campaign-name-saved", "/c/$fresh", enforced = true) { p ->
                val name = p.inputValue("input[name=name]")
                p.fill("input[name=name]", if (name.endsWith(" II")) name.removeSuffix(" II") else "$name II"); p.press("input[name=name]", "Tab")
                p.waitForSelector("[data-ds-status] [role=status] >> text=Name saved.")
            })
            add(Screen("campaign-name-refused", "/c/$fresh", enforced = true) { p ->
                p.fill("input[name=name]", ""); p.press("input[name=name]", "Tab")
                p.waitForSelector("[data-ds-status] [role=alert] >> text=Not saved")
            })
            // A page of each type. A session's page holds the debrief.
            for (cid in listOf(heart, morkborg)) for (n in SmokeDb.deps.graph.listNodesWithProps(cid).distinctBy { it.type }.sortedBy { it.type })
                add(Screen("node-${n.type}", "/c/$cid/n/${n.id}", enforced = true))
            // One page in its states: a landmark, which has notes, links and things to create
            val landmark = "/c/$heart/n/${SmokeDb.deps.graph.listNodesWithProps(heart).first { it.type == "heart.landmark" }.id}"
            add(Screen("node-menu", landmark, enforced = true) { p ->
                p.click("button[aria-controls=node-menu]"); p.waitForSelector("#node-menu:popover-open")
            })
            add(Screen("node-delete-dialog", landmark, enforced = true) { p ->
                p.click("button[aria-controls=node-menu]"); p.click("#node-menu [data-ds-dialog]"); p.waitForSelector("dialog#delete-node[open]")
            })
            add(Screen("node-delete-page", "$landmark/delete", enforced = true))
            add(Screen("node-notes-editing", landmark, enforced = true) { p ->
                p.click("[data-ds-inplace]:has(#input-body) [data-ds-inplace-edit]"); p.waitForSelector("#input-body:focus")
            })
            add(Screen("node-mention", landmark, enforced = true) { p ->
                p.click("[data-ds-inplace]:has(#input-body) [data-ds-inplace-edit]"); p.waitForSelector("#input-body:focus")
                p.keyboard().type(" [[S")
                p.waitForSelector("[popover]:popover-open [role=option]")
            })
            add(Screen("node-link-search", landmark, enforced = true) { p ->
                p.fill("#link-q", "s"); p.waitForSelector("#link-results li > :first-child")
            })
            add(Screen("node-create-linked", landmark, enforced = true) { p ->
                p.click("button[aria-controls=create-linked]"); p.waitForSelector("#create-linked:popover-open")
            })
            // The notes autosave: the text gains or loses a last word, so each width has a change to make. The formatted
            // view comes back with the new text once the save has answered.
            add(Screen("node-notes-saved", landmark, enforced = true) { p ->
                p.click("[data-ds-inplace]:has(#input-body) [data-ds-inplace-edit]"); p.waitForSelector("#input-body:focus")
                val text = p.inputValue("#input-body")
                val next = if (text.endsWith(" Again.")) text.removeSuffix(" Again.") else "$text Again."
                p.fill("#input-body", next); p.press("#input-body", "Tab")
                p.waitForSelector("[data-ds-status] [role=status] >> text=Changes saved.")
                p.waitForSelector("#view-body:not([hidden])")
                check(next.endsWith(" Again.") == (p.textContent("#view-body") ?: "").contains("Again.")) { "The formatted notes don't show the saved text: ${p.textContent("#view-body")}" }
                check(p.isHidden("#input-body")) { "The notes' text box is still showing after the save" }
            })
            add(Screen("node-title-refused", landmark, enforced = true) { p ->
                p.fill("input[name=title]", ""); p.press("input[name=title]", "Tab")
                p.waitForSelector("[data-ds-status] [role=alert] >> text=Not saved")
            })
            add(Screen("view-inspiration", "/c/$heart/v/inspiration", enforced = true))
            add(Screen("view-inspiration-empty", "/c/$freshHeart/v/inspiration", enforced = true))
            // The maps: a campaign's, cut down to its places, a place with the keyboard's focus, a campaign with nothing
            // to draw, and a node's own map (a dungeon's rooms).
            add(Screen("map-heart", "/c/$heart/map", enforced = true))
            add(Screen("map-morkborg", "/c/$morkborg/map", enforced = true))
            add(Screen("map-focus", "/c/$heart/map", enforced = true) { p -> p.focus(".tk-map a"); p.waitForSelector(".tk-map a:focus") })
            add(Screen("map-fresh", "/c/$fresh/map", enforced = true))
            add(Screen("map-fresh-heart", "/c/$freshHeart/map", enforced = true))
            SmokeDb.deps.graph.listNodesWithProps(morkborg).firstOrNull { SmokeDb.deps.modules.get("morkborg").nodeMap(it.type) != null }
                ?.let { add(Screen("map-node", "/c/$morkborg/n/${it.id}/map", enforced = true)) }
            add(Screen("tables", "/c/$fresh/tables", enforced = true, widths = WIDE))
            add(Screen("tables-error", "/c/$fresh/tables", enforced = true) { p -> p.click("form[action$='/tables'] button[type=submit]"); p.waitForLoadState(LoadState.NETWORKIDLE) })
            add(Screen("tables-create-menu", "/c/$fresh/tables", enforced = true) { p ->
                p.click("button[aria-controls=create-menu]"); p.waitForSelector("#create-menu:popover-open")
            })
            add(Screen("tables-find", "/c/$morkborg/tables", enforced = true) { p ->
                p.click("[data-ds-palette-open]"); p.fill("dialog[data-ds-palette] input", "a"); p.waitForSelector("dialog[data-ds-palette] li[role=presentation] >> text=Pages")
            })
            // A table's page, its Delete question as a dialog and as a page, and a name the server refuses
            SmokeDb.deps.tables.list(fresh).firstOrNull()?.let { t ->
                val table = "/c/$fresh/tables/${t.id}"
                add(Screen("table", table, enforced = true))
                add(Screen("table-delete-dialog", table, enforced = true) { p -> p.click("[data-ds-dialog=delete-table]"); p.waitForSelector("dialog#delete-table[open]") })
                add(Screen("table-delete-page", "$table/delete", enforced = true))
                add(Screen("table-name-refused", table, enforced = true) { p ->
                    p.fill("input[name=name]", ""); p.press("input[name=name]", "Tab")
                    p.waitForSelector("[data-ds-status] [role=alert] >> text=Not saved: Enter a name for the table")
                })
                // A change saves, and the page says so
                add(Screen("table-saved", table, enforced = true) { p ->
                    p.check("input[name=mix]"); p.waitForSelector("[data-ds-status] [role=status] >> text=Table saved.")
                    p.uncheck("input[name=mix]"); p.waitForSelector("[data-ds-status] [role=status] >> text=Table saved.")
                })
            }
            add(Screen("tables-empty", "/c/$heart/tables", enforced = true))
            add(Screen("campaign-full", "/c/$full", enforced = true, widths = WIDE))
            add(Screen("view-inspiration-full", "/c/$full/v/inspiration", enforced = true, widths = WIDE))
            SmokeDb.deps.graph.listNodesWithProps(full).first { it.title == "Derelict" }
                .let { add(Screen("node-full", "/c/$full/n/${it.id}", enforced = true, widths = WIDE)) }
        }
        val only = System.getProperty("visualOnly")
        return screens.filter { only == null || only in it.name }.map { screen -> dynamicTest(screen.name) { check(screen) } }
    }

    /** Sends the page's form and waits for the answer. */
    private fun Page.sent() {
        click("main form button[type=submit]")
        waitForLoadState(LoadState.NETWORKIDLE)
    }

    private fun check(screen: Screen) {
        val problems = mutableListOf<String>()
        for (width in screen.widths) {
            val result = context(screen.login, width).use { context ->
                val page = context.newPage()
                val errors = mutableListOf<String>()
                page.onPageError { errors += it }
                page.navigate((if (screen.login == Login.NONE) VisualApp.open else VisualApp.login) + screen.path)
                page.waitForLoadState(LoadState.NETWORKIDLE)
                screen.prepare(page)
                page.evaluate("document.fonts.ready")
                page.addScriptTag(Page.AddScriptTagOptions().setPath(AUDIT).setType("module"))
                page.waitForFunction("() => globalThis.dsAudit")
                val result: AuditResult = Json.mapper.readValue(page.evaluate("JSON.stringify(dsAudit.audit({ allow: $ALLOW }))") as String)
                // The screenshot shows the whole page in a window as tall as the page, so a bar that sticks to the bottom of
                // the window (the status line, the navigation) sits under the content and hides none of it.
                // With a menu or dialog open the window stays as it is: resizing closes a menu, and the open layer is in view.
                val layered = page.evaluate("Boolean(document.querySelector(':popover-open, dialog[open]'))") as Boolean
                val height = (page.evaluate("document.documentElement.scrollHeight") as Number).toInt()
                if (!layered && height > 800) page.setViewportSize(width, height)
                page.screenshot(Page.ScreenshotOptions().setPath(REPORT.resolve("${screen.name}-$width.png").toPath()).setFullPage(!layered))
                result.copy(findings = result.findings + errors.map { Finding("script", message = "an error on the page: $it") })
            }
            results += Shot(screen, width, result)
            if (result.findings.isNotEmpty()) problems += "at $width px:\n" + result.findings.joinToString("\n") { "  ${it.line()}" }
        }
        if (screen.enforced) assertTrue(problems.isEmpty(), "${screen.name} (${screen.path})\n" + problems.joinToString("\n"))
    }

    /** A browser window [width] px wide. With [Login.LOGGED_IN], one that has signed up. */
    /**
     * With scripts off nothing saves by itself: each autosave form shows its Save button, and pressing it stores the
     * change and comes back to the page. With scripts on the button is not shown.
     */
    @Test
    fun `a table and a page can be saved with scripts off`() {
        val tables = created("No scripts dungeon", "morkborg")
        val table = SmokeDb.deps.tables.list(tables).first()
        val cid = created("No scripts city", "heart")
        val node = SmokeDb.deps.graph.listNodesWithProps(cid).first { it.type == "heart.landmark" }
        val headers = mapOf(USER to VisualApp.USER_NAME)
        browser.newContext(Browser.NewContextOptions().setViewportSize(900, 800).setJavaScriptEnabled(false).setExtraHTTPHeaders(headers)).use { context ->
            val page = context.newPage()
            page.navigate("${VisualApp.open}/c/$tables/tables/${table.id}")
            assertTrue(page.isVisible("#table-form [data-ds-autosave-save]"), "The table's Save button doesn't show with scripts off")
            page.fill("input[name=name]", "Renamed without scripts")
            page.click("#table-form [data-ds-autosave-save]")
            page.waitForLoadState(LoadState.NETWORKIDLE)
            assertTrue(page.url().endsWith("/tables/${table.id}"), "After the save the browser is at ${page.url()}")
            assertEquals("Renamed without scripts", SmokeDb.deps.tables.get(tables, table.id)?.name)
            assertEquals(table.items, SmokeDb.deps.tables.get(tables, table.id)?.items, "Saving with the button changed the table's items")

            page.navigate("${VisualApp.open}/c/$cid/n/${node.id}")
            assertTrue(page.isVisible("#title-form [data-ds-autosave-save]"), "The title's Save button doesn't show with scripts off")
            page.fill("input[name=title]", "Titled without scripts")
            page.click("#title-form [data-ds-autosave-save]")
            page.waitForLoadState(LoadState.NETWORKIDLE)
            assertEquals("Titled without scripts", SmokeDb.deps.graph.getNode(cid, node.id)?.title)
            assertEquals(node.props, SmokeDb.deps.graph.getNode(cid, node.id)?.props, "Saving the title alone changed the page's fields")
        }
        browser.newContext(Browser.NewContextOptions().setViewportSize(900, 800).setExtraHTTPHeaders(headers)).use { context ->
            val page = context.newPage()
            page.navigate("${VisualApp.open}/c/$tables/tables/${table.id}")
            assertTrue(page.isHidden("#table-form [data-ds-autosave-save]"), "The table's Save button shows though scripts are on")
        }
    }

    private fun context(login: Login, width: Int): BrowserContext {
        val options = Browser.NewContextOptions().setViewportSize(width, 800)
        if (login == Login.NONE) return browser.newContext(options.setExtraHTTPHeaders(mapOf(USER to VisualApp.USER_NAME)))
        if (login == Login.LOGGED_OUT) return browser.newContext(options)
        return browser.newContext(options).also { context ->
            val form = FormData.create().set("username", "v" + UUID.randomUUID().toString().take(8)).set("password", "a long enough password")
            context.request().post(VisualApp.login + "/signup", RequestOptions.create().setForm(form).setHeader("Origin", VisualApp.login).setMaxRedirects(0))
        }
    }

    /** The saved export [file] as a campaign of the visual tests' user; its id. */
    private fun import(file: String): UUID = import(File(EXPORTS, file).readBytes())

    private fun import(export: ByteArray): UUID = SmokeDb.deps.let { d ->
        d.transfer.import(d.campaigns.ensureUser(VisualApp.USER_NAME), CampaignImport.parse(export))
    }

    /** A campaign made with the home page's form; its id. */
    private fun created(name: String, module: String): UUID = browser.newContext().use { context ->
        val form = FormData.create().set("name", name).set("module", module)
        val response = context.request().post(VisualApp.open + "/campaigns", RequestOptions.create().setForm(form)
            .setHeader("Origin", VisualApp.open).setHeader(USER, VisualApp.USER_NAME).setMaxRedirects(0))
        campaignId(response.headers()["location"] ?: error("No campaign: ${response.status()} ${response.text().take(200)}"))
    }

    class Shot(val screen: Screen, val width: Int, val result: AuditResult)

    companion object {
        /** One width in each of the compact, medium and expanded-or-wider width classes (the design system's P7.13). */
        val WIDTHS = listOf(500, 900, 1300)
        /** For the pages of a full campaign: the medium, large and extra-large classes, where a page has room to be unbalanced. */
        val WIDE = listOf(900, 1300, 1700)
        /** What the audit leaves alone, each with its reason: text that is not the interface's own. */
        private const val ALLOW = """[
            { check: "copy", selector: "[data-ds-inplace-view], [data-ds-inplace-view] *", reason: "the user's own text, formatted" },
            { check: "copy", selector: "#node-form [title]", reason: "a game's rule text, as its book words it" },
            { check: "copy", selector: "[data-rule-text], [data-rule-text] *", reason: "a game's rule text, as its book words it" }
        ]"""
        private val EXPORTS = System.getProperty("exportsDir") ?: "src/test/resources/exports"
        private val AUDIT: Path = File(System.getProperty("designSystemDir") ?: "designsystem", "audit/audit.js").toPath()
        private val REPORT = File(System.getProperty("visualReportDir") ?: "build/reports/visual").apply { deleteRecursively(); mkdirs() }
        private val playwright: Playwright by lazy { Playwright.create(Playwright.CreateOptions().setEnv(mapOf("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD" to "1"))) }
        private val browser: Browser by lazy { playwright.chromium().launch() }
        private val results = mutableListOf<Shot>()

        private fun Finding.line() = listOf(check, id, rule, element).filter { it.isNotEmpty() }.joinToString(" ") + ": " + message
        private fun String.html() = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

        /** The report: every screen at every width, what was found on it, and its screenshot. */
        @JvmStatic
        @AfterAll
        fun report() {
            runCatching { browser.close(); playwright.close() }
            val byScreen = results.groupBy { it.screen }
            val total = results.sumOf { it.result.findings.size }
            val enforced = byScreen.keys.count { it.enforced }
            val byCheck = results.flatMap { it.result.findings }.groupingBy { it.check }.eachCount().toSortedMap()
            val text = StringBuilder("Visual report: ${byScreen.size} screens at ${results.map { it.width }.distinct().sorted().joinToString()} px, $enforced enforced, $total findings\n")
            byCheck.forEach { (check, n) -> text.append("  $check: $n\n") }
            val page = StringBuilder("""<!doctype html><html lang="en"><meta charset="utf-8"><title>Visual report</title>
<style>body{font:14px/1.5 system-ui,sans-serif;margin:24px;max-width:1400px}h2{margin:32px 0 4px}img{max-width:100%;border:1px solid #ccc}
.shots{display:grid;grid-template-columns:5fr 9fr 13fr;gap:16px;align-items:start}pre{white-space:pre-wrap;font-size:12px;margin:4px 0 12px}</style>
<h1>Visual report</h1><p>${byScreen.size} screens at ${results.map { it.width }.distinct().sorted().joinToString()} px. $enforced enforced. $total findings: ${byCheck.entries.joinToString { "${it.key} ${it.value}" }.html()}.</p>""")
            for ((screen, shots) in byScreen) {
                val n = shots.sumOf { it.result.findings.size }
                text.append("\n${screen.name} (${if (screen.enforced) "enforced" else "report only"}): $n findings\n")
                page.append("<h2>${screen.name.html()}</h2><p>${screen.path.html()}. ${if (screen.enforced) "Enforced" else "Report only"}. $n findings.</p><div class=\"shots\">")
                for (shot in shots) {
                    val lines = shot.result.findings.groupBy { it.line() }.map { (line, same) -> if (same.size > 1) "$line (${same.size} times)" else line }
                    if (lines.isNotEmpty()) text.append("  at ${shot.width} px:\n" + lines.joinToString("") { "    $it\n" })
                    val allowed = shot.result.allowed.joinToString("") { "allowed: ${it.line()} (${it.reason})\n" }
                    page.append("<div><a href=\"${screen.name}-${shot.width}.png\"><img loading=\"lazy\" src=\"${screen.name}-${shot.width}.png\" alt=\"${screen.name.html()} at ${shot.width} px\"></a>" +
                        "<pre>${shot.width} px: ${shot.result.findings.size} findings\n${(lines.take(40).joinToString("\n") + (if (lines.size > 40) "\nand ${lines.size - 40} more" else "") + "\n" + allowed).html()}</pre></div>")
                }
                page.append("</div>")
            }
            File(REPORT, "findings.txt").writeText(text.toString())
            File(REPORT, "index.html").writeText(page.append("</html>").toString())
            println(text.lines().take(1 + byCheck.size).joinToString("\n") + "\nSee ${File(REPORT, "index.html")}")
        }
    }
}
