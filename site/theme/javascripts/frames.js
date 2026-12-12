// Puts every full Karoo screen (480x800, 3:5) in a drawn Karoo body; crops stay as they are.
(function () {
  const SCREEN = 480 / 800;

  function frame(img) {
    if (img.closest(".karoo") || !img.naturalWidth) return;
    if (Math.abs(img.naturalWidth / img.naturalHeight - SCREEN) > 0.01) return;
    const body = document.createElement("span");
    body.className = "karoo";
    img.replaceWith(body);
    body.appendChild(img);
  }

  function frameAll() {
    document.querySelectorAll(".md-typeset img[src*='screenshots/']").forEach((img) => {
      if (img.complete) frame(img);
      else img.addEventListener("load", () => frame(img), { once: true });
    });
  }

  if (typeof document$ !== "undefined") document$.subscribe(frameAll);
  else document.addEventListener("DOMContentLoaded", frameAll);
})();
