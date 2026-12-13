package tablekeeper.web

import tablekeeper.modules.GameModules
import tablekeeper.modules.PropsForm
import tablekeeper.modules.sortedByProp
import kotlin.test.Test
import kotlin.test.assertEquals

class OverviewTest {
    private val heart = GameModules.load(System.getProperty("modulesDir") ?: "modules").get("heart")

    @Test
    fun `columns are the type's overview props and links, then its link slots`() {
        assertEquals(listOf("Tier", "Default stress", "Domains"), Overview.columns(heart, "heart.landmark").map { it.label })
        assertEquals(listOf("Connects", "Resistance"), Overview.columns(heart, "heart.delve").map { it.label })
        assertEquals(listOf("Die", "Tags", "Location / carried by"), Overview.columns(heart, "heart.resource").map { it.label })
        assertEquals(listOf("Voice", "Appearance", "Dead", "Location"), Overview.columns(heart, "core.npc").map { it.label })
    }

    @Test
    fun `cells show display text, linked titles, and nothing for hidden props`() {
        val cols = Overview.columns(heart, "heart.equipment")
        fun fields(props: Map<String, Any?>) = PropsForm.fields(heart.propsSchema("heart.equipment"), props).associateBy { it.name }
        val kill = Overview.cells(cols, fields(mapOf("category" to "Kill", "quality" to "d8", "tags" to listOf("Brutal", "Reload")))) {
            if (it.edgeType == "carries") listOf("Ash") else emptyList()
        }
        assertEquals(listOf("Kill", "d8 Professional", "Brutal, Reload", "Ash"), kill)
        // Quality is hidden for Miscellaneous, so even a stored value doesn't show
        val misc = Overview.cells(cols, fields(mapOf("category" to "Miscellaneous", "quality" to "d8"))) { emptyList() }
        assertEquals(listOf("Miscellaneous", "", "", ""), misc)
    }

    @Test
    fun `short lists go beside the wide tables, in the order of the page`() {
        fun section(id: String, columns: Int) = OverviewSection(id, id, List(columns) { PropColumn("p$it", "P$it") }, emptyList())
        val sessions = section("sessions", 1); val landmarks = section("landmarks", 3); val factions = section("factions", 0)
        val npcs = section("npcs", 4); val facts = section("facts", 0)
        val layout = Overview.layout(listOf(sessions, landmarks, factions, npcs, facts))
        assertEquals(listOf(sessions), layout.before)
        assertEquals(listOf(landmarks, npcs), layout.main)
        assertEquals(listOf(factions, facts), layout.after)
        // Nothing to put beside: one column
        assertEquals(OverviewLayout(emptyList(), listOf(landmarks, npcs), emptyList()), Overview.layout(listOf(landmarks, npcs)))
        assertEquals(OverviewLayout(emptyList(), listOf(sessions, facts), emptyList()), Overview.layout(listOf(sessions, facts)))
    }

    @Test
    fun `sessions are listed by date, undated last`() {
        data class S(val title: String, val date: String?)
        val sessions = listOf(S("Session 3", "2026-11-20"), S("Prep", null), S("Session 1", "2026-10-30"), S("Session 2", "2026-11-06"))
        val props = { s: S -> mapOf("date" to s.date) }
        assertEquals(listOf("Session 1", "Session 2", "Session 3", "Prep"),
            sortedByProp(sessions, heart.overviewSort("core.session"), props) { it.title }.map { it.title })
        assertEquals(listOf("Session 3", "Session 2", "Session 1", "Prep"),
            sortedByProp(sessions, "date" to true, props) { it.title }.map { it.title }, "-date: newest first")
    }

    @Test
    fun `morkborg rooms are left off the campaign page`() {
        val morkborg = GameModules.load(System.getProperty("modulesDir") ?: "modules").get("morkborg")
        val c = java.util.UUID.randomUUID()
        fun node(type: String, title: String) = tablekeeper.core.Node(java.util.UUID.randomUUID(), c, type, title, title, "", emptyMap(), "gm")
        val crypt = node("mb.dungeon", "Plague crypt")
        val hall = node("mb.room", "Hall of bones")
        val sections = Overview.sections(morkborg, tablekeeper.core.CampaignGraph(listOf(crypt, hall), listOf(tablekeeper.core.EdgeRef(hall.id, crypt.id, "room_in"))))
        assertEquals(listOf("mb.dungeon"), sections.map { it.typeId })
        assertEquals(emptyList(), sections.single().rows.single().children, "not nested under the dungeon either")
    }
}
