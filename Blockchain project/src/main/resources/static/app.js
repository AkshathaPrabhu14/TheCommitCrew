(() => {
  const alertsEl = document.getElementById("alerts");
  if (!alertsEl) return;

  const makeAlert = (payload) => {
    const severity = payload?.severity || "INFO";
    const title = payload?.title || "Alert";
    const message = payload?.message || "";
    const ts = payload?.ts ? new Date(payload.ts).toLocaleString() : "";

    let cls = "alert-primary";
    if (severity === "HIGH") cls = "alert-danger";
    else if (severity === "MEDIUM") cls = "alert-warning";
    else if (severity === "LOW") cls = "alert-info";

    const wrapper = document.createElement("div");
    wrapper.className = `alert ${cls} d-flex align-items-start justify-content-between gap-2`;
    wrapper.innerHTML = `
      <div>
        <div class="fw-semibold"><i class="bi bi-bell me-1"></i>${title}</div>
        <div class="small">${message}</div>
        <div class="small text-muted mt-1">${ts}</div>
      </div>
      <button type="button" class="btn-close" aria-label="Close"></button>
    `;
    wrapper.querySelector(".btn-close").addEventListener("click", () => wrapper.remove());
    return wrapper;
  };

  try {
    const es = new EventSource("/api/alerts/stream");
    es.addEventListener("alert", (event) => {
      try {
        const payload = JSON.parse(event.data);
        const node = makeAlert(payload);
        alertsEl.prepend(node);
        // keep only latest 3
        while (alertsEl.children.length > 3) alertsEl.lastElementChild.remove();
      } catch {
        // ignore
      }
    });
  } catch {
    // ignore
  }
})();

