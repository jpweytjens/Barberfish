// The config screen's sign-off, on the site: a grey fin above the footer bar's waterline that leaps
// when tapped. A tap while the fish is in the air is ignored.
(function () {
  const WAVE = "M0 8 Q 25 2 50 8 T 100 8 T 150 8 T 200 8 T 250 8 T 300 8 T 350 8 T 400 8";

  function addPond() {
    const footer = document.querySelector(".md-footer-meta");
    if (!footer || document.querySelector(".bf-pond")) return;
    const logo = document.querySelector(".bf-home img");
    const pond = document.createElement("div");
    pond.className = "bf-pond";
    pond.setAttribute("aria-hidden", "true");
    pond.innerHTML =
      `<img class="bf-fish" src="${logo ? logo.src : ""}" alt="">` +
      `<svg class="bf-water" viewBox="0 0 400 24" preserveAspectRatio="none">` +
      `<path class="fill" d="${WAVE} V24 H0 Z"/><path class="line" d="${WAVE}"/></svg>`;
    pond.querySelector(".bf-fish").addEventListener("click", () => {
      if (pond.classList.contains("leaping")) return;
      pond.classList.add("leaping");
      pond.querySelector(".bf-fish").addEventListener(
        "animationend", () => pond.classList.remove("leaping"), { once: true });
    });
    footer.prepend(pond);
  }

  if (typeof document$ !== "undefined") document$.subscribe(addPond);
  else document.addEventListener("DOMContentLoaded", addPond);
})();
