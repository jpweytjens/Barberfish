// Sets every screenshot to one scale: full Karoo screens (480x800, 3:5) go in a drawn Karoo body,
// other captures get their pixel width as --px for the CSS scale. Framed screens outside the hero
// open at full size on click; a crop of a single field is small enough as it is.
(function () {
  const SCREEN = 480 / 800;

  function place(img) {
    if (img.closest(".bf-zoom, .karoo") || !img.naturalWidth) return;
    let inner = img;
    if (Math.abs(img.naturalWidth / img.naturalHeight - SCREEN) <= 0.01) {
      inner = document.createElement("span");
      inner.className = "karoo";
    } else {
      img.classList.add("bf-crop");
      img.style.setProperty("--px", img.naturalWidth);
    }
    // The hero keeps its own size and is not a link, nor is a crop.
    const outer = img.closest(".bf-hero") || inner === img ? inner : document.createElement("a");
    if (outer !== inner) {
      outer.className = "bf-zoom";
      outer.href = img.src;
      outer.target = "_blank";
    }
    img.replaceWith(outer);
    if (inner !== img) inner.appendChild(img);
    if (outer !== inner) outer.appendChild(inner);
  }

  function placeAll() {
    document.querySelectorAll(".md-typeset img[src*='screenshots/']").forEach((img) => {
      if (img.complete) place(img);
      else img.addEventListener("load", () => place(img), { once: true });
    });
  }

  // A clip plays once when most of it is in view and rests on its last frame; a tap replays it.
  // With reduced motion asked for, it waits for the tap.
  const still = matchMedia("(prefers-reduced-motion: reduce)").matches;
  function wireClips() {
    const seen = new IntersectionObserver((entries) => entries.forEach((entry) => {
      if (!entry.isIntersecting) return;
      seen.unobserve(entry.target);
      entry.target.play();
    }), { threshold: 0.6 });
    document.querySelectorAll(".md-typeset video.bf-clip").forEach((video) => {
      video.addEventListener("click", () => { video.currentTime = 0; video.play(); });
      if (!still) seen.observe(video);
    });
  }

  function start() { placeAll(); wireClips(); }
  if (typeof document$ !== "undefined") document$.subscribe(start);
  else document.addEventListener("DOMContentLoaded", start);
})();
