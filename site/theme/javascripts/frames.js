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
    // One shot of a day/night pair: its frame hides with it in the other scheme.
    const mode = ["bf-day", "bf-night"].find((c) => img.classList.contains(c));
    if (mode) outer.classList.add(mode);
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

  // A clip plays once when most of it is in view and rests on its last frame, with a Replay button
  // over it. With reduced motion asked for, it waits for a tap on Play.
  const still = matchMedia("(prefers-reduced-motion: reduce)").matches;
  // The button is the icon alone, like the zoom badge; its label names what a tap does.
  const icons = {
    Play: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M8 5v14l11-7z"/></svg>',
    Replay: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5V1L7 6l5 5V7a6 6 0 1 1-6 6H4a8 8 0 1 0 8-8z"/></svg>',
  };
  const show = (button, action) => { button.innerHTML = icons[action]; button.setAttribute("aria-label", action); };
  function wireClips() {
    const seen = new IntersectionObserver((entries) => entries.forEach((entry) => {
      if (!entry.isIntersecting) return;
      seen.unobserve(entry.target);
      // A browser that refuses autoplay gets the Play button instead of a still.
      entry.target.play().catch(() => {
        const frame = entry.target.closest(".karoo");
        show(frame.querySelector(".bf-replay"), "Play");
        frame.classList.add("bf-ended");
      });
    }), { threshold: 0.6 });
    document.querySelectorAll(".md-typeset video.bf-clip").forEach((video) => {
      const frame = video.closest(".karoo");
      if (frame.querySelector(".bf-replay")) return;
      // Over the screen once the clip has ended, or before it starts when it waits for a tap.
      const button = document.createElement("button");
      button.type = "button";
      button.className = "bf-replay";
      show(button, still ? "Play" : "Replay");
      frame.appendChild(button);
      const play = () => { frame.classList.remove("bf-ended"); video.currentTime = 0; video.play(); };
      button.addEventListener("click", (event) => { event.preventDefault(); play(); show(button, "Replay"); });
      video.addEventListener("click", play);
      video.addEventListener("ended", () => frame.classList.add("bf-ended"));
      if (still) frame.classList.add("bf-ended");
      else seen.observe(video);
    });
  }

  function start() { placeAll(); wireClips(); }
  if (typeof document$ !== "undefined") document$.subscribe(start);
  else document.addEventListener("DOMContentLoaded", start);
})();
