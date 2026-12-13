# Tablekeeper

TTRPG prep and notes as a graph, printed to paper for the table.

You keep places, characters, NPCs, items, facts and sessions as linked notes. Before a session you tick what's likely to come up, and Tablekeeper prints one brief document to bring to the table: the map, what the players' characters want, and everything about the places they'll visit.

Games: **Heart: The City Beneath** and **MÖRK BORG**. Games are data-only modules (JSON plus print templates), so another game needs no code changes.

## Features

- **Campaign page:** one table per type (Sessions, Landmarks, Delves, Characters, NPCs, Fallouts, Equipment, Resources, Factions…), with key columns, a filter box and a **Create** button under each table. Minor locations sit under their landmark, sessions are in date order, and dead NPCs are greyed out.
- **Campaigns** are renamed by editing the name at the top of their page, and deleted with **Delete** in the **More** menu at its right (it asks first).
- **Accounts** (with `AUTH_MODE=session`): sign up, log in, and change your password or log out from the menu under your name. Everyone sees only their own campaigns.
- **Export and import:** **Export** in the campaign page's **More** menu downloads the whole campaign as one JSON file (nodes, links, random tables); **Import** on the home page makes a new campaign from such a file, so it works as a backup and as a way to copy a campaign.
- **Find:** press Ctrl or ⌘ K on any campaign page (or the **Find** button) and type part of a name or code; arrows and Enter open the node. The same box runs the page's commands, such as *Create landmark*.
- **Node pages:**
  - Fields save as you leave them, and the status line at the foot of the window says so, or why a change was refused. With scripts off each form shows a **Save** button.
  - The **More** menu at the title's right has **Print**, **Map** where the type has one, **Duplicate** (a copy without links) and **Delete** (it asks first).
  - **Notes** and every other long-text field (Haunts, Events, What happened, a fallout's description…) show formatted until you click them or press **Edit**: `**bold**`, `*italic*`, `- ` lists, and `[[Red Market]]` (or `[[L3]]`) as a link. Typing `[[` offers matching nodes; renaming a node updates its mentions. A mentioned node lists who mentions it under **Mentioned in**. Prints show the same formatting, mentions in bold.
  - **Find a page to link** finds something to link: click a result to link it (if it can be linked several ways, pick one from its menu). **Create linked page** lists the types: it creates a linked node and opens it with its name selected, to type over.
  - Dropdowns like **Location** or **Location / carried by** handle "one of these" links.
  - **Links** lists everything connected, grouped by type (*NPCs*, *Resources*…).
- **Heart:**
  - **Landmarks:** named tiers, domains and default stress.
  - **Delves:** between two landmarks; tier and domains are shown from them; a default stress die of their own. Events are separated by a blank line (a random table adds one). Prints show resistance as numbered boxes to tick off, and each event with a tick box.
  - **Minor locations** inside landmarks.
  - **Characters:** class, calling and beats, shown as "Thonal (Jori)".
  - **NPCs:** voice, appearance and dead.
  - **Adversaries:** a stat block (descriptor, motivation, difficulty, resistance as boxes to tick off, protection, domains). They're NPCs, so they have a Location, show up in session packets and the debrief, carry Resources and Equipment (added from their page) and suffer fallouts.
  - **Equipment:** category, quality die, tags and limited uses.
  - **Resources:** die and tags.
  - **Fallouts** on characters and NPCs; one can be shared (tick its characters on the fallout's page).
  - Rule-book hints on hover.
- **MÖRK BORG:** only what helps plan the next session; abilities, HP and omens stay on the players' sheets.
  - **Locations** (Galgenbeck, Sarkash…) and **Dungeons** in them, with a state from the Bedeviled Dungeons table.
  - **Rooms** inside dungeons, each with a description and the creatures and items in it. Rooms link to each other (**connects to**, both ways), and the dungeon's **Map** draws them with those passages. A dungeon prints with its room map, then its rooms and what's in them; so does its section in a session packet.
  - **Creatures:** one type for monsters and people, as in the rules: HP, morale, armor, attack, special, worth, and dead.
  - **Characters:** player, class (the book's six plus Scvmbirther's extras), terrible trait, broken body, bad habit, troubling tale, and dead.
  - **Items:** weapons, armor, scrolls and treasure, with damage, armor tier, value and effect.
  - **Generate dungeon** (in **Create**): a whole dungeon in one click, from the book's tables. It gets a name ("The Plague maze"), a state and who lurks there. Its ten rooms each have a feature, and some have a trap. They grow from the entrance (filled red on the map) in corridors and side branches, with a loop or two. Two to four creatures wait in rooms, each made by **Generate creature**.
  - **Generate creature** (in **Create**): one of the book's creatures with its whole stat block (HP, morale, armor, attack, special, worth), from the **Bestiary** table, one creature per line: `Goblin | 6 | 7 | Ropy skin -d2 | Knife/shortbow d4 | … | Head 7s, …`. Add your own monsters there in the same columns.
  - A new campaign gets the tables on its **Tables** page (an older one: **Add the game's tables**), so you can edit or extend them.
  - **Miseries:** the Calendar of Nechrubel. Add one from the session it came to pass in, pick its verse (the psalm shows on hover), and the campaign page lists them in verse order.
- **Random tables:** your own lists, with one item per line, linked to fields like *NPC: Title*.
  - A **Random** button fills the field; with several tables, it shows a menu.
  - New nodes are named by a roll.
  - Mixing the first word of one item with the last word of another turns 20 "First Last" names into 400.
- **Map:** **Map** in the campaign's navigation. An automatic, repeatable layout: landmarks sit in their tier's band (not on one line, so the map uses the page), delves between them, and minor locations around them. On screen it is cut down to its places and scrolls sideways in a narrow window, and **Print** on its page makes an A4 PDF. Some node types have a map of their own (a MÖRK BORG dungeon's rooms), under **Map** in their page's **More** menu.
- **Inspiration:** what the party wants from play. Beats by calling, the rule book's class texts, and each character's fallouts.
- **Session packet** and **debrief:** see below.
- **Print:** any node as an A4 GM sheet (as many pages as it needs).

## Session packet

Add a **Session** and tick the landmarks likely to come up and the characters taking part. **Print** then gives one landscape A4 PDF with the text in three columns:

- **Page 1:** the session's title, date and notes, and the whole map with the selected landmarks highlighted. Beside it, under **Last time**, the previous session's "What happened", then **To reveal**: the facts the session plans to reveal (link them from the session with *plans to reveal*), with tick boxes.
- **Characters:** one block per character, with calling · class, notes, beats, fallouts and their class's inspiration points (once per class).
- **Landmarks:** in tier order, with props, notes, haunts, who and what is there, minor locations with their contents, and facts with tick boxes. **Reached via** says where each delve leads ("→ Red Market (L4)").
- **Delves:** those between selected landmarks.
- **NPCs** and **Adversaries:** those at the selected landmarks, their minor locations, or in a delve between them, each with where they are under their name.
- **Factions:** those at the selected landmarks, or with an NPC in the packet as a member.

Dead NPCs and adversaries are left out, and so are other sessions ("Featured in").

A MÖRK BORG session ticks locations, dungeons and characters. Its packet has the same cover, plus **Miseries**: the Calendar of Nechrubel so far (verse and title, leaving out those of later sessions). Then the selected locations and dungeons (each dungeon with its location under its name, rooms nested with their creatures' stats and items), the characters with what they carry, the creatures at those places or in their rooms (dead ones left out), and factions.

**Print** above the campaign page's title gives the whole campaign as one such packet, as if a session had every box ticked. Its first page has the campaign's name, the map, and lists of the sessions and characters (and MÖRK BORG's miseries). The columns start with **What happened**: every session's recap, oldest first, under the session's name. Session notes aren't printed.

## Run

```sh
docker compose up --build
# open http://localhost:8080
```

- **Published image:** every push to `main` that passes the tests is built for amd64 and arm64 and published as `ghcr.io/ilkkahanninen/tablekeeper:latest` (also `:main` and `:sha-<commit>`; a `v1.2.3` tag adds `:1.2.3` and `:1.2`), then the server is told to deploy it (`.github/workflows/ci.yml`). On a server, run it with `AUTH_MODE=session`, `PUBLIC_URL` and `DATABASE_URL` (below).
- The image (about 630 MB, 300 MB to download) holds a trimmed Java runtime, the app, and Chromium's headless shell for PDFs. To keep it small it has no fallback fonts for scripts the print fonts don't cover (e.g. Chinese, emoji): such characters print as boxes.
- Data lives in the `pgdata` volume. To back up one campaign, use **Export** on its page; to back up the whole database:
  ```sh
  docker compose exec db pg_dump -U tablekeeper tablekeeper > backups/$(date +%F).sql
  ```
- **From IntelliJ:**
  1. Run `docker compose up -d db` (Postgres on `127.0.0.1:5432`).
  2. Stop the `app` container (`docker compose stop app`); both use port 8080.
  3. Run the shared **Tablekeeper** run configuration (`.run/`).
- **Without Docker:** start Postgres, then `./gradlew run`.
- Schema migrations (Flyway) run on startup.

| Env var | Default | |
|---|---|---|
| `DATABASE_URL` | `postgres://tablekeeper:tablekeeper@localhost:5432/tablekeeper` | `postgres://user:password@host:port/database`, as hosting usually provides it (percent-encode special characters in the password; query parameters such as `?sslmode=require` go to the driver). A `jdbc:postgresql://` URL works too. |
| `DATABASE_USER` / `DATABASE_PASSWORD` | | Only for a `jdbc:` URL, or to fill in a login the URL lacks |
| `AUTH_MODE` | `none` | `none` = a single implicit `local` user, no login. `session` = accounts: anyone who reaches the app can sign up, then logs in (sessions last 30 days). Campaigns made in `none` mode belong to `local` and don't appear there; move them with Export and Import. |
| `PUBLIC_URL` | | Where users reach the app (e.g. `https://tables.example.org`) when it's behind a proxy: POSTs must come from there, and `https` makes the login cookie Secure. Unset: POSTs must come from the address the request was sent to. |
| `MODULES_DIR` | `modules` | Game module folders |
| `TEMPLATE_CACHE` | `true` | `false` reloads templates on every request (module print templates included) |
| `PORT` | `8080` | |

After the session, write **What happened** on the session, and use the **Debrief** box below its form to bring the campaign up to date. Every change saves to its own node at once:

- **Characters** (the ticked ones): edit beats, press **Done** on a finished one to clear it for the next, and add, edit or remove (×) fallouts.
- **NPCs** at the session's landmarks: move them or mark them dead.
- **Equipment** and **resources** there, or carried by anyone in the packet: move them or hand them to someone.

## A quick tour

1. Create a campaign (Heart). It starts with the landmark *Derelict* and a *First Session* featuring it.
2. Pick *Landmark* under **Create** in the top bar and type "Red Market" (the new name is selected). Set tier *Tier 1* and domains Occult + Desolate.
3. On Red Market, click **NPC** under **Add new** and type "Silvia" (the new name is selected, ready to type over). Her **Location** now says Red Market.
4. Create a *Delve* the same way. Its Tier and Domains rows show Red Market's.
5. Under **Tables**, add a list of names, tick *NPC: Title*, and use **Random** on an NPC.
6. Add a **Session**, tick Red Market and a character, and click **Print**.

## How it works

Kotlin 2.1 (JDK 21), Ktor + htmx, Pebble templates, Postgres 16 (jOOQ as plain SQL, Flyway), headless Chromium (Playwright) for PDFs.

- **Data:** a generic graph, scoped by campaign, and every campaign by its owner.
  - `nodes`: `type` (e.g. `heart.landmark`), a short `code` (`L3`), `title`, `body` (notes), `props` (JSONB, validated by the module's JSON Schema) and `visibility`.
  - `edges`: links between nodes, e.g. `located_at`.
  - Random tables are campaign data in their own tables.
- **Game modules** (`modules/<id>/module.json`): node types, edge types and props schemas, plus settings for pages, print, the map and session packets.
  - Types inherit through `extends` (a Heart Landmark is a `core.place`), and modules extend other modules.
  - Templates in a module folder (`modules/heart/views/*.peb`, `modules/heart/print/*.peb`) are used without a rebuild. Cards and session packets are shared (`templates/print/_body.peb`, `session.peb`); a module only adds what's its own, like Heart's Inspiration in the packet.
  - Bad settings stop the app at startup, with a message.
- **Print:** HTML to PDF in headless Chromium, with embedded fonts (Alegreya, Alegreya Sans, Noto Sans Symbols 2), so text is kerned and any language prints. `./gradlew run` installs Chromium on first use; the Docker image has it. Multi-column pages are made by laying out one long narrow column and placing three of those pages per landscape sheet (`print/Imposition.kt`).
- **Map:** laid out on the server (`map/MapLayout.kt`), so the screen and the PDF draw the same SVG.

```
modules/                  game modules (plain files)
  core/module.json        shared types: place, pc, npc, item, faction, fact, session + edge types
  heart/                  Heart: module.json, views/ (Inspiration), print/ (Inspiration in the session packet)
  morkborg/               MÖRK BORG: module.json
src/main/kotlin/tablekeeper/
  core/                   campaigns, graph (nodes/edges, in-memory snapshot), random tables, errors
  modules/                module.json shape, resolved module, startup checks, link rules, schema -> form, text parts
  templates/              the Pebble engine (screen and print)
  views/                  module views (e.g. Inspiration)
  map/                    map layout and model
  print/                  print model, session packets, imposition
  web/                    routes by area (htmx), node page and campaign home view models
src/main/resources/       Flyway migrations, templates, static (htmx 2.0.11 vendored, app.css, ui.js)
```

## Writing a game module

A minimal module that adds a type to `core`:

```json
{
  "id": "frontier-scum",
  "name": "Frontier Scum",
  "extends": ["core"],
  "nodeTypes": [
    { "id": "fs.town", "extends": "core.place", "label": "Town", "codePrefix": "T",
      "props": { "population": { "type": "integer", "title": "Population" } },
      "quickCreate": [ { "type": "core.npc", "rel": "located_at:in" } ] }
  ],
  "edgeTypes": []
}
```

Restart the app. Town gets a generated form, the link rules it inherits from places, a print card, a place on the campaign map, and a create choice for NPCs located there. Prints need no templates: every type prints with the shared card, and a type with a `packet` with the shared session packet.

Links are written as `rel`: `<edge type>:out` (this node → the other) or `:in` (the other → this node). `modules/heart/module.json` uses nearly every setting below and is the best example.

**Node type settings** (all optional). A type inherits every setting from the type it `extends` but its `id`, `label`, `plural` and `codePrefix`; settings that are objects (`overview`, `print`, `campaignMap`…) merge key by key, so `"campaignMap": { "shape": "dot" }` keeps the inherited depth. `patchTypes` lay settings over a type the same way.

| Setting | What it does | Heart example |
|---|---|---|
| `props` | The type's fields as JSON Schema properties (the object around them is added); generates the form. A field can be a shared one from the module's `fields`: `"@stress"`, or `{ "use": "severity", "x-row": "Beat 1" }` with changes | landmark tier, `"@stress"`, `"@domains"` |
| `plural` | Heading label (default: label + "s") | `"Equipment"` |
| `linkOrder` | Order of the Links box and print list headings; `"*"` = the others in default order | landmark `["Reached via", "Resources", "Equipment", "*", "Featured in"]` |
| `icon` | Shown for the type's nodes on screen instead of their code (hover: "Landmark L1"); a name from the design system's icons (`ICONS` in `ModuleDef.kt`) | landmark `building-castle`, NPC `masks-theater` |
| `displayTitle` | How the name is shown everywhere but its own title field | `["{title}", "({player})"]` → "Thonal (Jori)" |
| `quickCreate` | Create choices in the **Link** box | landmark → Delve, NPC, Resource… |
| `linkSlots` | "One of these" links as a dropdown, with a "— Pool —" choice | Location / carried by |
| `linkLimits` | Cap links; refused when full | delve `connects:out` ≤ 2 |
| `linkedProps` | Read-only values from linked nodes | delve shows its landmarks' tier and domains |
| `context` | Where a node belongs, shown in brackets in pickers; nests it on the campaign page and map | minor location → its landmark |
| `overview` | Campaign page table: `columns` (props or `@rel`), `sort` (a prop, `-` for descending), `muted` (a boolean prop greys rows), `hidden` (not listed) | sessions by `date`, dead NPCs; MÖRK BORG rooms hidden |
| `print` | `summary` (how it's listed on other cards: `group` + parts), `subtitle` (parts shown with its title; links it names aren't listed again), `nested` (nested lists), `template` (only to replace the shared card) | equipment "Kill d8 · Brutal"; NPC subtitle `["{@located_at:out}"]` |
| `campaignMap` | On the campaign map: `shape` (`circle`, `diamond`, `dot`, or `none` to leave an inherited place off), `depth` from a prop, `between` linked places, `label: false` to draw it without its name | landmarks by tier, delves between |
| `map` | The type's own map: `{ "places": "<rel>", "shape": "circle", "highlight": "<boolean prop>" }` draws the nodes linked that way and the links between them, highlighted ones filled red; a **Map** link on the page, and on prints that include it | MÖRK BORG dungeon's rooms, entrance |
| `checklists`, `packet` | Tick lists on the page; session packet contents, and with every box ticked the campaign print (`between`, `around`, `related`, `columns`, `recap` for "Last time", `leaveOut`: a boolean prop whose ticked nodes aren't printed, `soFar`: a type listed on the cover, with a `rel` to sessions to leave out later ones) | Heart session, `"leaveOut": "dead"`; MÖRK BORG `"soFar": {"type": "mb.misery", "rel": "came_to_pass:out"}` |
| `debrief` | Lists on the page to update the packet's nodes after play: `types`, `fields` edited in place, `done` (clear an `x-row`), `slots` (Location dropdowns, and nodes located inside the packet), `links` (`rel`, `fields`, `create`, `remove`) | session: beats, fallouts, dead, Location |

**Edge type settings:** `label` / `inverseLabel`, allowed `from` / `to` types, and `groupByType`, which lists the `to` side by type: *NPCs*, *Resources*…

**Module settings:**
- `hide`: inherited types not offered for creation.
- `patchTypes`: change settings on inherited types.
- `overviewOrder`: campaign page order.
- `views`: extra pages with a template, `types`, `groupBy` and `links`. The template extends `shell.peb` and uses the design system's classes only, as every page does.
- `fields`: field schemas shared by several types' `props` (`"@name"`), inherited from the modules a game extends and overridden by name.
- `views` can add `print`: a template partial drawing the view in session packets (Heart's characters).
- `tables`: starter random tables (`name`, `items`, `mix`, `fields` as `"<type>:<field>"`), added to the game's new campaigns.
- `generators`: one-click **Generate …** entries in **Create**. Each `nodes` group makes `count` nodes (`n` or `[min, max]`) of a `type`:
  - `fill` rolls fields on the campaign's tables (an enum without one gets a random value), and `chance` fills a field only that often.
  - `first` sets values on the group's first node, `title` is a fallback pattern (`"Room {n}"`), and `link` (`rel`, `to` an earlier group, `pick` `first` or `random`) links each node.
  - `row` (`table` by name, `columns`) fills several fields from one roll on a table of `|`-separated rows, typed by the props schema; without that table the group falls back to `fill` and `title`.
  - `generator` instead of `type`: each node of the group is made by another generator, whose first node is the group's member (a dungeon's creatures).
  - `connect` links a group with a built-in `layout` (`dungeon`).

  See MÖRK BORG's dungeon and creature generators.
- `starter`: a generator (just `nodes` and `connect`) run once when a campaign of the game is created. In `first`, `body` sets the notes. Heart starts with the landmark *Derelict* (a Haven) and a *First Session* featuring it; MÖRK BORG with *Galgenbeck* and a *First Session*.

**Field options** (inside `props`), in addition to the widgets chosen by schema type (`integer` → number, `enum` → select, `array` of `enum` → checkboxes, `boolean` → checkbox, `string` → text):

| Option | Effect |
|---|---|
| `"x-widget": "textarea"` | Multi-line text |
| `"x-widget": "list"` | Items separated by a blank line, formatted like notes (bold, italic, `- ` lists, `[[mentions]]`); printed with a tick box each; **Random** adds an item |
| `"x-track": true` | On an integer: printed as that many numbered boxes to tick off (up to 40) |
| `"x-wide": true` | Full-width row |
| `"x-row": "Beat 1"` | Fields sharing a value sit on one labelled line, also on cards |
| `"x-enumLabels"` | Show an option differently from its stored value (`"d8": "d8 Professional"`) |
| `"x-enumDescriptions"` | Hover hint per option; printed on cards |
| `"x-printHints": false` | Keeps those hints off prints, for hints that only help pick (a stress die's "Tier 2-3") |
| `"x-enumNotes"` | Text per option for module views only, e.g. Heart's class inspiration (`groupBy` hint); not on forms or cards |
| `"x-hideIf"` / `"x-showIf"` | Hide or show a field depending on another field; hidden values are cleared |
| `"x-trueLabel"` | Text for a ticked checkbox (`"dead"`); printed as a tag next to the name |
| `"x-depth"` | Map depth per enum value (`"Tier 2": 2`) |

Props a `displayTitle` shows (a character's player in "Karg (Mira)") aren't printed again as rows. `print.summary`, `print.subtitle` and `displayTitle` parts use `{prop}` for the display text and `{prop.value}` for the stored value; in `print.summary` and `print.subtitle`, `{@rel}` lists the nodes linked that way ("Red Market (L4)"; on a card, leaving out the node it's listed on). A part whose values are all empty is left out.

## Development

```sh
git submodule update --init                                         # the design system, in designsystem/
./gradlew build                                                     # compile + all tests (smoke tests need Docker)
./gradlew smokeTest --tests 'tablekeeper.VisualTest'                # every screen through the design system's audit
./gradlew check -PdesignSystem=../designsystem                      # against a working copy of the design system
./gradlew test --tests 'tablekeeper.modules.GameModulesTest'        # one class
```

Unit tests (`./gradlew test`, no database) cover module loading and settings, the map layout, campaign-page tables, session packets and imposition, module views, random tables, generators, the debrief, notes and export files. Smoke tests (`./gradlew smokeTest`, needs Docker) run the whole app against a throwaway Postgres: pages, saves, links, the debrief, prints, generators, export and import, and that no one reaches another user's campaign. `./gradlew check` runs both. `CLAUDE.md` has notes for AI coding agents.

## Known gaps

- **No password reset:** with `AUTH_MODE=session` a forgotten password can only be replaced in the database (`users.password_hash`, an Argon2id string). Logged-in users change theirs from the menu under their name.
- **Player handouts:** the data model and the `…/print.pdf?audience=players` route exist, but node visibility is hidden from the UI for now.

## License

The code is released under the [MIT License](LICENSE). The screen's stylesheets, scripts, fonts (Fira Sans, Barlow) and icons (Tabler) come from the design system in `designsystem/`, a git submodule with its own licence files. The print fonts in `src/main/resources/fonts/` (Alegreya and Alegreya Sans by Huerta Tipográfica, Noto Sans Symbols 2 by Google) are under the SIL Open Font License 1.1, included next to them with their sources in `SOURCES.txt`.

**Heart: The City Beneath** is © Rowan, Rook and Decard. The game text in `modules/heart/` (class inspiration texts, equipment and resource tag descriptions, resource die descriptions and similar) comes from the rule book. It belongs to its publisher and is **not** covered by the MIT License. Tablekeeper is an unofficial fan tool, not affiliated with or endorsed by Rowan, Rook and Decard.

The MÖRK BORG module (`modules/morkborg/`) quotes the Calendar of Nechrubel and table entries from the MÖRK BORG Bare Bones Edition.

Tablekeeper is an independent production by Ilkka Hänninen and is not affiliated with Ockult Örtmästare Games or Stockholm Kartell. It is published under the MÖRK BORG Third Party License.

MÖRK BORG is copyright Ockult Örtmästare Games and Stockholm Kartell.

These notices are also in [LICENSE](LICENSE) and in the fine print on the home page.
