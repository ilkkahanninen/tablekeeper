package tablekeeper.web

import io.ktor.http.ContentType
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import tablekeeper.core.BadRequest
import io.ktor.http.HttpStatusCode
import tablekeeper.core.Campaign
import tablekeeper.core.NotFound

/** The fields of one kind of page that a random table can fill. */
data class FieldGroup(val label: String, val fields: List<tablekeeper.modules.FieldOption>)

/** Under /c/{cid}/tables: the campaign's random tables; each fills chosen fields through a Random button on node pages. */
fun Route.tableRoutes(d: Deps) = with(d) {
    fun ApplicationCall.table(c: Campaign) = tables.get(c.id, uuid("tid")) ?: throw NotFound("Table")

    /** The list of tables. [errors]: why the Add form was refused, by field. */
    suspend fun ApplicationCall.tableList(errors: Map<String, String>? = null) {
        val (c, m) = game()
        val list = tables.list(c.id)
        html("tables.peb", mapOf(
            "campaign" to c, "module" to m, "tables" to list,
            "labels" to m.fillableFields().associate { it.key to it.label },
            // The game's starter tables this campaign hasn't got (by name): older campaigns, or deleted ones
            "missingSeeds" to m.tables.count { s -> list.none { it.name == s.name } },
            "errors" to errors,
        ), if (errors == null) HttpStatusCode.OK else HttpStatusCode.BadRequest)
    }

    get { call.tableList() }

    // "Add the game's tables": the module's starter tables the campaign lacks
    post("/seed") {
        val (c, m) = call.game()
        tables.seed(c.id, m.tables)
        call.respondRedirect("/c/${c.id}/tables")
    }

    post {
        val (c, _) = call.game()
        val name = call.receiveForm()["name"]?.trim().orEmpty().ifEmpty { return@post call.tableList(mapOf("name" to "Enter a name for the table")) }
        call.respondRedirect("/c/${c.id}/tables/${tables.create(c.id, name)}")
    }

    get("/{tid}") {
        val (c, m) = call.game()
        call.html("table.peb", mapOf(
            "campaign" to c, "module" to m, "table" to call.table(c),
            // The fields a table can fill, a group for each kind of page: "Character" with Title, Player and so on
            "fieldGroups" to m.fillableFields().groupBy { it.label.substringBefore(": ") }
                .map { (kind, fields) -> FieldGroup(kind, fields.map { it.copy(label = it.label.substringAfter(": ")) }) },
        ))
    }

    // Saves the whole table. From the page's autosave (the design system's) the answer is empty, or 422 with the reason
    // as text when the name was emptied. A plain post (scripts off) keeps the old name and goes back to the page.
    post("/{tid}") {
        val (c, _) = call.game()
        val t = call.table(c)
        val p = call.receiveForm()
        val autosave = p["autosave"] == "ds"
        if (autosave && p["name"]?.isBlank() == true)
            return@post call.respondText("Enter a name for the table", ContentType.Text.Plain, HttpStatusCode.UnprocessableEntity)
        val name = p["name"]?.trim().orEmpty().ifEmpty { t.name }
        tables.update(c.id, t.id, name, p["items"].orEmpty(), mix = p["mix"] != null)
        tables.setFields(c.id, t.id, p.getAll("fields").orEmpty())
        if (autosave) call.respondText("") else call.respondRedirect("/c/${c.id}/tables/${t.id}")
    }

    // The question before deleting, as a page: where the Delete button leads when the script hasn't loaded
    get("/{tid}/delete") {
        val (c, m) = call.game()
        call.html("table_delete.peb", mapOf("campaign" to c, "module" to m, "table" to call.table(c)))
    }

    // A Random button's roll; avoids repeating the field's current value
    get("/{tid}/roll") {
        val (c, _) = call.game()
        val value = tables.roll(c.id, call.table(c).id, call.request.queryParameters["avoid"]) ?: throw NotFound("Items")
        call.respondText(value, ContentType.Text.Plain)
    }

    post("/{tid}/delete") {
        val (c, _) = call.game()
        tables.delete(c.id, call.table(c).id)
        call.redirect("/c/${c.id}/tables")
    }
}
