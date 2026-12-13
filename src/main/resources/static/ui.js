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
