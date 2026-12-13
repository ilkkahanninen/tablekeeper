// Tablekeeper's own behaviour on the pages that have moved to the design system (shell.peb). Everything a component does
// is the design system's (/static/ds/components). app.js is for the pages that haven't moved, and goes with them.

// Campaign page filter: hide the rows that don't hold the typed text, and the sections left empty. The count under the box
// says how many are shown, and is spoken when the typing stops.
const filter = document.querySelector("[data-filter-rows]");
if (filter) {
  const count = document.getElementById(filter.getAttribute("aria-describedby"));
  let spoken = 0;
  filter.addEventListener("input", () => {
    const q = filter.value.trim().toLowerCase();
    let shown = 0, all = 0;
    for (const section of document.querySelectorAll("[data-filter-section]")) {
      let here = 0;
      for (const row of section.querySelectorAll("[data-filter-row]")) {
        row.hidden = q !== "" && !row.textContent.toLowerCase().includes(q);
        all++;
        if (!row.hidden) here++;
      }
      section.hidden = q !== "" && here === 0;
      shown += here;
    }
    count.hidden = q === "";
    count.textContent = q === "" ? "" : `Showing ${shown} of ${all} pages. Clear the box to show all.`;
    clearTimeout(spoken);
    if (q !== "") spoken = setTimeout(() => document.dispatchEvent(new CustomEvent("ds:announce", { detail: { message: `${shown} of ${all} pages shown.` } })), 600);
  });
}

// Node page: show or hide the fields declared with "x-hideIf" / "x-showIf" as the fields they depend on change.
// The server renders the first state and drops hidden fields on save. This only keeps the form in step.
document.addEventListener("change", (e) => {
  const form = e.target.closest?.("#node-form");
  if (!form) return;
  // Does any field named in the condition now have one of its listed values?
  const matches = (condition) => Object.entries(condition).some(([field, values]) =>
    [...form.querySelectorAll(`[name="prop.${field}"]`)]
      .filter((i) => i.type !== "checkbox" || i.checked)
      .some((i) => values.includes(i.value)));
  form.querySelectorAll("[data-conditions]").forEach((el) => {
    const { hideIf, showIf } = JSON.parse(el.dataset.conditions);
    el.hidden = matches(hideIf) || (Object.keys(showIf).length > 0 && !matches(showIf));
  });
});

// Random button: fill its field with a roll from the server (a different value when possible). The field's change
// autosaves. On a "list" field (data-append, e.g. a delve's events) the roll is added as a new item, after a blank line.
// The roll (with its mixing of lines) happens on the server, the same code that names new pages.
document.addEventListener("click", (e) => {
  const button = e.target.closest?.("[data-roll]");
  if (!button) return;
  const field = (button.form ?? button.closest("form"))?.querySelector(`[name="${button.dataset.randomFor}"]`);
  if (!field) return;
  fetch(`${button.dataset.roll}?avoid=${encodeURIComponent(field.value)}`)
    .then((r) => (r.ok ? r.text() : Promise.reject(r.status)))
    .then((value) => {
      field.value = "append" in button.dataset && field.value.trim() !== "" ? `${field.value.trimEnd()}\n\n${value}` : value;
      field.dispatchEvent(new Event("input", { bubbles: true }));
      field.dispatchEvent(new Event("change", { bubbles: true }));
    })
    .catch(() => document.dispatchEvent(new CustomEvent("ds:announce", { detail: { message: "No roll. The server can’t be reached.", level: "alert" } })));
});

// A page just created (?new=1) opens with its title selected, so typing replaces the generated name. The marker is
// dropped from the address, so a reload doesn't select it again.
const autoselect = document.querySelector("[data-autoselect]");
if (autoselect) {
  autoselect.focus();
  autoselect.select();
  history.replaceState(null, "", location.pathname);
}

// Removing a link redraws the list, and the button that had the focus is gone: the list takes it, so the keyboard
// stays where the user was working. The same when a session's debrief is redrawn.
document.addEventListener("htmx:afterSwap", (e) => {
  const id = e.detail.target?.id;
  if (id !== "linked" && id !== "debrief") return;
  if (document.activeElement === document.body) document.getElementById(id)?.focus();
});
