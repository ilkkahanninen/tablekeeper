package tablekeeper.print

import tablekeeper.core.Audience
import tablekeeper.core.Campaign
import tablekeeper.core.CampaignGraph
import tablekeeper.core.GraphService
import tablekeeper.core.HiddenFromAudience
import tablekeeper.core.Link
import tablekeeper.core.Mentions
import tablekeeper.core.Node
import tablekeeper.core.NodeRef
import tablekeeper.core.Notes
import tablekeeper.map.MapService
import tablekeeper.map.MapView
import tablekeeper.modules.FormField
import tablekeeper.modules.PacketDef
import tablekeeper.modules.SoFarDef
import tablekeeper.modules.PropsForm
import tablekeeper.modules.ResolvedModule
import tablekeeper.modules.sortedByProp
import tablekeeper.templates.Templates
import tablekeeper.views.ModuleViews
import tablekeeper.views.ViewData
import java.util.UUID

/**
 * [details]: chosen options with their "x-enumDescriptions" text, e.g. Fragile → "The resource will be destroyed…".
 * [multi]: several options can be chosen (checkboxes), so cards list them in their own section.
 * [html]: a long-text ("textarea") field as HTML, formatted like notes ([Notes.html]).
 * [items]: a "list" field's items (e.g. a delve's events) as HTML, formatted like notes ([Notes.html]); printed with a tick box each.
 * [track]: an "x-track" field's number (e.g. resistance 12), printed as that many boxes to tick off.
 */
data class PropLine(val name: String, val label: String, val value: String,
                    val details: List<PropDetail> = emptyList(), val multi: Boolean = false,
                    val items: List<String> = emptyList(), val track: Int? = null, val html: String = "")
data class PropDetail(val option: String, val text: String)
/**
 * [summary]: the type's `printSummary` as HTML (formatted like notes), e.g. "Kill d8 · Brutal, Reload"; empty if it has none.
 * [children]: what this node has, when the card's type nests it (`printNested`), e.g. a minor location's contents.
 */
data class PrintRef(val code: String, val title: String, val typeLabel: String, val summary: String = "",
                    val children: List<PrintRef> = emptyList())
data class LinkGroup(val label: String, val items: List<PrintRef>)
/** One linked node's values for a linked prop, e.g. Red Market (L1): Desolate, Occult. */
data class LinkedPropSource(val id: UUID, val type: String, val code: String, val title: String, val values: List<String>)
/** A linked prop, kept per linked node: a delve's domains shift from one landmark's to the other's. */
data class LinkedPropValue(val name: String, val label: String, val via: String, val sources: List<LinkedPropSource>)
/** [notes]: the fact's text as HTML (formatting and `[[mentions]]`, see [Notes.inline]). */
/** Values a node takes from the nodes it links one way (module `linkedProps`): a column per prop, a row per linked node. */
data class LinkedPropTable(val columns: List<String>, val rows: List<LinkedPropRow>, /** The link they come through, e.g. "connects". */ val via: String = "")
data class LinkedPropRow(val id: UUID, val type: String, val code: String, val title: String, val cells: List<String>)

/**
 * Linked props through the same link as one table each, e.g. a delve's Tier and Domains, one row per landmark.
 * A node without values for a prop gets an empty cell; a link with no linked nodes gives no table.
 */
fun linkedPropTables(linkedProps: List<LinkedPropValue>): List<LinkedPropTable> =
    linkedProps.groupBy { it.via }.values.mapNotNull { props ->
        val sources = props.flatMap { it.sources }.distinctBy { it.id }
        if (sources.isEmpty()) return@mapNotNull null
        LinkedPropTable(props.map { it.label }, sources.map { s ->
            LinkedPropRow(s.id, s.type, s.code, s.title,
                props.map { p -> p.sources.firstOrNull { it.id == s.id }?.values.orEmpty().joinToString(", ") })
        }, props.first().via)
    }

data class PrintFact(val code: String, val title: String, val body: String, val visibility: String, val notes: String = "")

/** The previous node's recap on a packet cover ("Last time"), e.g. S1's "What happened". */
data class PacketRecap(val code: String, val title: String, val text: String, val notes: String)

/** A session packet's extra template variables (the type's `packet` setting). */
/**
 * [viewHeadings]: a heading per view id, its type's plural ("Characters" for Heart's Inspiration), as the PDF's column bands.
 * [story]: on the campaign's print, every session's recap (packet "recap") oldest first, headed [storyHeading] ("What happened").
 * [roster]: on the campaign's print's cover, its sessions and the nodes of its checklists' types the map doesn't draw (characters).
 */
data class PacketModel(val map: MapView, val views: List<ViewData>, val sections: List<PacketSection>, val previous: PacketRecap? = null,
                       val viewHeadings: Map<String, String> = emptyMap(), val soFar: SoFar? = null,
                       val story: List<PacketRecap> = emptyList(), val storyHeading: String = "", val roster: List<SoFar> = emptyList())

/** A packet cover's list of the campaign's nodes of a type so far (`packet.soFar`), e.g. "Miseries": 1:1 The sun dims. */
data class SoFar(val label: String, val items: List<PrintRef>)

/**
 * Everything a print template may use, already filtered for the audience. Section items in a packet are these too,
 * so templates read `item.props`, `item.groups`…; a node's own print gets them as top-level variables ([asMap]).
 * [flags]: ticked checkboxes with an "x-trueLabel" (e.g. "dead"), shown next to the title instead of as rows.
 * [notes]: the node's notes as HTML: formatting, and `[[mentions]]` of nodes the audience may see in bold ([Notes.html]).
 * [nodeMap]: the node's own map (its type's `map`, e.g. a dungeon's rooms), when it has places; `map` is a packet's campaign map.
 * [subtitle]: its type's `print.subtitle`, shown with the title (e.g. where an NPC is); those links aren't in [groups].
 */
data class PrintModel(
    val campaign: Campaign,
    val node: Node,
    val typeLabel: String,
    val displayTitle: String,
    val props: List<PropLine>,
    val flags: List<String>,
    val linkedProps: List<LinkedPropValue>,
    val groups: List<LinkGroup>,
    val facts: List<PrintFact>,
    val audience: String,
    val notes: String = "",
    val packet: PacketModel? = null,
    val nodeMap: MapView? = null,
    val subtitle: String = "",
) {
    /** [linkedProps] as tables: a row per linked node, a column per prop (e.g. a delve's landmarks with Tier and Domains). */
    val linkedPropTables: List<LinkedPropTable> get() = linkedPropTables(linkedProps)

    fun asMap(): Map<String, Any?> = mapOf(
        "campaign" to campaign, "node" to node, "typeLabel" to typeLabel, "displayTitle" to displayTitle,
        "props" to props, "flags" to flags, "linkedProps" to linkedProps, "linkedPropTables" to linkedPropTables,
        "groups" to groups, "facts" to facts,
        "audience" to audience, "notes" to notes, "nodeMap" to nodeMap, "subtitle" to subtitle,
    ) + packet?.let { mapOf("map" to it.map, "views" to it.views, "sections" to it.sections, "previous" to it.previous, "viewHeadings" to it.viewHeadings,
        "soFar" to it.soFar, "story" to it.story, "storyHeading" to it.storyHeading, "roster" to it.roster) }.orEmpty()
}

/** Larger "x-track" values print as a plain number: a row that long wouldn't fit a card. */
private const val MAX_TRACK = 40

class PrintService(private val graph: GraphService, private val templates: Templates, private val renderer: HtmlToPdf) {

    /**
     * Everything a print template may use. Audience filtering happens HERE,
     * so templates can't accidentally leak GM-only material onto player handouts.
     */
    fun model(campaign: Campaign, module: ResolvedModule, node: Node, audience: Audience, allTicked: Boolean = false): PrintModel =
        model(campaign, module, node, audience, graph.snapshot(campaign.id), withPacket = true, allTicked)

    /**
     * The node the campaign's print is made from: an unsaved one of [ResolvedModule.campaignPacketType] named after the
     * campaign, printed with `allTicked`, so it's a session packet of everything its checklists offer. Null = no such type.
     */
    fun campaignPacket(campaign: Campaign, module: ResolvedModule): Node? = module.campaignPacketType?.let {
        Node(UUID(0, 0), campaign.id, it, "", campaign.name, "", emptyMap(), "players")
    }

    private fun model(campaign: Campaign, module: ResolvedModule, node: Node, audience: Audience,
                      all: CampaignGraph, withPacket: Boolean, allTicked: Boolean = false): PrintModel {
        if (!audience.canSee(node.visibility)) throw HiddenFromAudience()
        // Names as shown everywhere, e.g. "Thonal (Jori)"
        val names = module.displayTitles(all.nodes)
        val mentions = Mentions.of(all.nodes.filter { audience.canSee(it.visibility) }, module::displayTitle)

        // Not repeated as rows: what the title already shows ("Karg (Mira)" needs no Player row)
        val fields = PropsForm.fields(module.propsSchema(node.type), node.props).filterNot { it.hidden || it.name in module.displayTitleProps(node.type) }
        val (flagFields, rowFields) = fields.partition { it.kind == "bool" && it.trueLabel != null }
        val props = PropsForm.rows(rowFields).flatMap { row ->
            if (row.label == null) row.fields.mapNotNull { propLine(it, mentions) }
            // "x-row" fields print as one line, e.g. "Beat 1: Major · Find the ledger"
            else listOfNotNull(row.fields.map { it.text }.filter { it.isNotBlank() }.takeIf { it.isNotEmpty() }
                ?.let { PropLine(row.fields.first().name, row.label, it.joinToString(" · ")) })
        }

        val links = graph.links(campaign.id, node.id).filter { audience.canSee(it.other.visibility) }
        // What the audience may see, for the nodes linked to listed ones (a delve's far end, "→ Red Market (L4)")
        val visible = all.filter { audience.canSee(it.visibility) }
        val (factLinks, otherLinks) = links.partition { module.isA(it.other.type, "core.fact") }
        val subtitleRels = module.subtitleRels(node.type)
        val groups = module.groupLinks(node.type, otherLinks.filter { it.key !in subtitleRels }).map { (label, ls) ->
            LinkGroup(label, ls.map { link ->
                ref(module, visible, link.other, names, mentions, from = node.id)
                    .copy(children = nested(campaign, module, visible, node, link, audience, names, mentions))
            }.distinctBy { it.code })
        }
        val facts = factLinks.map { it.other }.distinctBy { it.id }.mapNotNull { all.byId[it.id] }
            .map { PrintFact(it.code, names[it.id] ?: it.title, it.body, it.visibility, Notes.inline(it.body, mentions)) }

        return PrintModel(
            campaign, node, module.label(node.type), module.displayTitle(node),
            props = props,
            flags = flagFields.filter { it.value == true }.map { it.text },
            linkedProps = linkedProps(module, node, links, all, names).filter { it.sources.isNotEmpty() },
            groups = groups,
            facts = facts,
            audience = audience.name.lowercase(),
            notes = Notes.html(node.body, mentions),
            packet = module.packet(node.type)?.takeIf { withPacket }?.let { packet(campaign, module, node, it, audience, all, allTicked) },
            nodeMap = MapService.nodeView(visible, module, node)?.takeIf { it.places.isNotEmpty() },
            subtitle = module.subtitle(node.type, node.props) { rel -> links.filter { it.key == rel }.map { "${names[it.other.id] ?: it.other.title} (${it.other.code})" } },
        )
    }

    /**
     * A session packet (the type's `packet` setting): the whole map with the selected places highlighted, module views
     * over the selected nodes (e.g. Inspiration for the selected characters), and print models of the other selected
     * nodes plus the `between` ones (delves between selected landmarks), grouped by type in the campaign-home order.
     */
    private fun packet(campaign: Campaign, module: ResolvedModule, node: Node, def: PacketDef, audience: Audience, all: CampaignGraph,
                       allTicked: Boolean): PacketModel {
        val g = all.filter { audience.canSee(it.visibility) }
        val selection = Packet.select(module, node, def, g, allTicked)
        val selected = selection.selected
        val views = module.views.map { ModuleViews.build(module, it, selected, g) }.filter { it.nodes.isNotEmpty() }
        val inViews = views.flatMap { v -> v.nodes.map { it.node.id } }.toSet()
        // Left out of the packet: the module's leaveOut (dead NPCs), and other sessions where entries list them ("Featured in")
        val leftOut = def.leaveOut?.let { p -> g.nodes.filter { it.props[p] == true }.map { it.code }.toSet() }.orEmpty()
        val sameType = g.nodes.filter { it.type == node.type }.map { it.code }.toSet()
        fun keep(ref: PrintRef) = ref.code !in leftOut && ref.code !in sameType
        val sections = selection.all.filter { it.id !in inViews && it.code !in leftOut }
            .groupBy { it.type }.entries
            .sortedWith(compareBy({ module.overviewRank(it.key) }, { module.label(it.key) }))
            .map { (type, ofType) ->
                // Deepest last, e.g. landmarks by tier (the way down to the Heart); ones without a depth (Rogue) after; then by title
                val ordered = ofType.sortedWith(compareBy({ module.depthOf(type, it.props)?.depth ?: Double.MAX_VALUE }, { it.title }))
                PacketSection(type, module.plural(type), ordered.map { place ->
                    val m = model(campaign, module, place, audience, all, withPacket = false)
                    // A list whose nodes the linked props already name (a delve's landmarks, in its Tier and Domains rows) repeats them
                    val shown = m.linkedProps.flatMap { lp -> lp.sources.map { it.code } }.toSet()
                    m.copy(groups = m.groups
                        .map { grp -> grp.copy(items = grp.items.filter(::keep).map { it.copy(children = it.children.filter(::keep)) }) }
                        .filter { grp -> grp.items.isNotEmpty() && !grp.items.all { it.code in shown } })
                })
            }
        return PacketModel(MapService.view(all, module, highlight = selected.map { it.id }.toSet()), views, sections,
            previous = def.recap?.let { previousRecap(module, node, it, g) },
            viewHeadings = views.associate { it.view.id to module.plural(it.view.types.first()) },
            soFar = def.soFar?.let { soFar(module, node, it, g) },
            story = def.recap?.takeIf { allTicked }?.let { p -> inOrder(module, node, g).mapNotNull { recap(module, it, p, g) } }.orEmpty(),
            storyHeading = def.recap?.let { p -> module.fields(node.type, emptyMap())[p]?.label }.orEmpty(),
            roster = if (allTicked) roster(module, node, g, leftOut) else emptyList())
    }

    /** The nodes of [node]'s type in its `overviewSort` order read oldest first (sessions by date). */
    private fun inOrder(module: ResolvedModule, node: Node, g: CampaignGraph): List<Node> =
        sortedByProp(g.nodes.filter { it.type == node.type }, module.overviewSort(node.type)?.let { it.first to false }, { it.props }, { it.title })

    /**
     * The [prop] text (e.g. "recap") of the node of [node]'s type just before it ([inOrder]); null if there's none or
     * it's empty.
     */
    private fun previousRecap(module: ResolvedModule, node: Node, prop: String, g: CampaignGraph): PacketRecap? {
        val ordered = inOrder(module, node, g)
        return ordered.getOrNull(ordered.indexOfFirst { it.id == node.id } - 1)?.let { recap(module, it, prop, g) }
    }

    /** [node]'s [prop] text as a recap; null if it's empty. */
    private fun recap(module: ResolvedModule, node: Node, prop: String, g: CampaignGraph): PacketRecap? {
        val text = node.props[prop]?.toString()?.trim().orEmpty().ifEmpty { return null }
        return PacketRecap(node.code, module.displayTitle(node), text, Notes.html(text, Mentions.of(g.nodes, module::displayTitle)))
    }

    /**
     * The cover's [def] list: the campaign's nodes of its type, but those linked (via its rel) to a node after [node]
     * (none after the campaign's print, whose node isn't stored).
     */
    private fun soFar(module: ResolvedModule, node: Node, def: SoFarDef, g: CampaignGraph): SoFar? {
        val ordered = inOrder(module, node, g)
        val at = ordered.indexOfFirst { it.id == node.id }
        val later = (if (at < 0) emptyList() else ordered.drop(at + 1)).map { it.id }.toSet()
        val via = def.rel?.let { module.linkOption(def.type, it) }
        val nodes = g.nodes.filter { module.isA(it.type, def.type) }
            .filter { n -> via == null || g.linkedNodes(n.id, via.edgeType, via.direction).none { it.id in later } }
        if (nodes.isEmpty()) return null
        return refs(module, module.plural(def.type), sortedByProp(nodes, module.overviewSort(def.type), { it.props }, { it.title }), node, g)
    }

    /** The campaign print's cover lists: its sessions in order, then e.g. its characters (not the places, the map has them). */
    private fun roster(module: ResolvedModule, node: Node, g: CampaignGraph, leftOut: Set<String>): List<SoFar> {
        val types = module.checklists(node.type).flatMap { it.first.types }.filter { module.mapShape(it) == null }.distinct()
        return (listOf(node.type to inOrder(module, node, g)) + types.map { t ->
            t to sortedByProp(g.nodes.filter { module.isA(it.type, t) && it.code !in leftOut }, module.overviewSort(t), { it.props }, { it.title })
        }).filter { it.second.isNotEmpty() }.map { (t, nodes) -> refs(module, module.plural(t), nodes, node, g) }
    }

    /** [nodes] as a cover list headed [label]. */
    private fun refs(module: ResolvedModule, label: String, nodes: List<Node>, from: Node, g: CampaignGraph): SoFar {
        val names = module.displayTitles(g.nodes)
        val mentions = Mentions.of(g.nodes, module::displayTitle)
        return SoFar(label, nodes.map { ref(module, g, NodeRef(it.id, it.type, it.code, it.title, it.visibility), names, mentions, from = from.id) })
    }

    /** Module `linkedProps` for [node], for its page: a prop's values per linked node, as the GM sees them. */
    fun linkedProps(campaign: Campaign, module: ResolvedModule, node: Node): List<LinkedPropValue> {
        if (module.linkedProps(node.type).isEmpty()) return emptyList()
        val all = graph.snapshot(campaign.id)
        return linkedProps(module, node, graph.links(campaign.id, node.id), all, module.displayTitles(all.nodes))
    }

    /** Module `linkedProps` for [node] from its (audience-filtered) [links]: a prop's values per linked node. */
    private fun linkedProps(module: ResolvedModule, node: Node, links: List<Link>, all: CampaignGraph, names: Map<UUID, String>): List<LinkedPropValue> =
        module.linkedProps(node.type).map { rule ->
            val sources = links.filter { rule.option.matches(it) }.distinctBy { it.other.id }.map { link ->
                val raw = all.byId[link.other.id]?.props?.get(rule.prop)
                val values = (if (raw is List<*>) raw else listOf(raw)).mapNotNull { it?.toString()?.takeIf(String::isNotBlank) }
                LinkedPropSource(link.other.id, link.other.type, link.other.code, names[link.other.id] ?: link.other.title, values)
            }
            LinkedPropValue(rule.prop, rule.label, rule.option.label, sources)
        }

    fun html(campaign: Campaign, module: ResolvedModule, node: Node, audience: Audience, allTicked: Boolean = false): String =
        templates.render(template(module, node), model(campaign, module, node, audience, allTicked).asMap())

    /**
     * A node's print as PDF. A packet with `columns` > 1 renders its template in parts: `part = "cover"` as is
     * (e.g. the map page), then `part = "columns"` once per section (`only` = "story", "view:<id>" or "section:<type>", whose
     * heading the template leaves out) as one long column on narrow pages. [Imposition] places those side by side on
     * landscape sheets, each section from a new column, under `print/sheets.peb`'s headings across their columns.
     */
    fun pdf(campaign: Campaign, module: ResolvedModule, node: Node, audience: Audience, allTicked: Boolean = false): ByteArray {
        val columns = module.packet(node.type)?.columns ?: 1
        if (columns <= 1) return pdf(html(campaign, module, node, audience, allTicked))
        val model = model(campaign, module, node, audience, allTicked)
        val vars = model.asMap()
        val template = template(module, node)
        val cover = pdf(templates.render(template, vars + ("part" to "cover")))
        val pageCss = "@page { size: ${Imposition.columnWidthMm(columns)}mm ${Imposition.columnHeightMm()}mm; margin: 0; }"
        // Views are headed by their type's plural ("Characters" for Inspiration), sections by theirs
        val sections = model.packet?.let { p ->
            listOfNotNull(("story" to p.storyHeading).takeIf { p.story.isNotEmpty() }) +
                p.views.map { "view:${it.view.id}" to p.viewHeadings.getValue(it.view.id) } + p.sections.map { "section:${it.typeId}" to it.label }
        }.orEmpty()
        val parts = sections.map { (key, heading) ->
            Imposition.Part(heading, pdf(templates.render(template, vars + ("part" to "columns") + ("only" to key)), pageCss))
        }
        return Imposition.columns(cover, parts, columns) { sheets -> pdf(templates.render("print/sheets.peb", mapOf("sheets" to sheets))) }
    }

    /** A map (the campaign's, or a node's own) as a one-page PDF headed "[title] · Map". */
    fun mapPdf(campaign: Campaign, title: String, map: MapView): ByteArray =
        pdf(templates.render("print/map.peb", mapOf("campaign" to campaign, "title" to title, "map" to map)))

    /** The type's own print template, else the session packet for a type with a `packet`, else the generic card. */
    private fun template(module: ResolvedModule, node: Node) =
        module.printTemplate(node.type) ?: if (module.packet(node.type) != null) "print/session.peb" else "print/generic.peb"

    /** HTML -> PDF; [pageCss] comes last, so it overrides the template's own `@page` (used for narrow column pages). */
    private fun pdf(html: String, pageCss: String? = null): ByteArray =
        renderer.pdf(if (pageCss == null) html else "$html<style>$pageCss</style>")

    /** Nodes linked to [link]'s far end via the card type's `printNested` "show" rel, e.g. a minor location's contents. */
    private fun nested(campaign: Campaign, module: ResolvedModule, all: CampaignGraph, node: Node, link: Link,
                       audience: Audience, names: Map<UUID, String>, mentions: Mentions): List<PrintRef> {
        val shows = module.printNested(node.type).filter { it.rel == link.key }.map { it.show }
        if (shows.isEmpty()) return emptyList()
        return graph.links(campaign.id, link.other.id)
            .filter { it.key in shows && it.other.id != node.id && audience.canSee(it.other.visibility) }
            .map { ref(module, all, it.other, names, mentions, from = link.other.id) }
            .distinctBy { it.code }
    }

    private fun propLine(f: FormField, mentions: Mentions): PropLine? {
        val chosen = (f.value as? List<*>)?.map { it.toString() } ?: listOf(f.value.toString())
        val details = if (!f.printHints) emptyList() else chosen.mapNotNull { o -> f.hints[o]?.let { PropDetail(o, it) } }
        return f.text.takeIf { it.isNotBlank() }?.let {
            PropLine(f.name, f.label, it, details, multi = f.kind == "multi", items = f.items.map { item -> Notes.html(item, mentions) },
                html = if (f.kind == "textarea") Notes.html(f.value.toString(), mentions) else "",
                track = if (f.track) it.toIntOrNull()?.takeIf { n -> n in 1..MAX_TRACK } else null)
        }
    }

    /**
     * How a linked node is listed; its summary as HTML, formatted like notes (e.g. a fallout's description). A summary's
     * `{@rel}` names the nodes [n] links to that way, except [from] (the node it's listed on): a delve's other end.
     */
    private fun ref(module: ResolvedModule, g: CampaignGraph, n: NodeRef, names: Map<UUID, String>, mentions: Mentions, from: UUID): PrintRef {
        val linked = { rel: String ->
            module.linkOption(n.type, rel)?.let { o -> g.linkedNodes(n.id, o.edgeType, o.direction) }.orEmpty()
                .filter { it.id != from }.map { "${names[it.id] ?: it.title} (${it.code})" }
        }
        return PrintRef(n.code, names[n.id] ?: n.title, module.label(n.type),
            g.byId[n.id]?.let { Notes.inline(module.summary(n.type, it.props, linked), mentions) }.orEmpty())
    }
}
