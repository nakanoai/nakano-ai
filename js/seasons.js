export function createSeasonCanvasController(canvas) {
  const ctx = canvas.getContext("2d");
  let seasonId = "SPRING";
  let isDark = false;
  let particles = [];
  let rafId = null;

  function makeParticle(randomY = false) {
    const w = canvas.width || window.innerWidth;
    const h = canvas.height || window.innerHeight;
    return {
      x: Math.random() * w,
      y: randomY ? Math.random() * h : -20,
      size: 4 + Math.random() * 6,
      speedY: seasonId === "SUMMER" ? -(0.2 + Math.random() * 0.45) : 0.35 + Math.random() * 0.85,
      speedX: (Math.random() - 0.5) * 0.5,
      phase: Math.random() * Math.PI * 2,
      rot: Math.random() * Math.PI * 2,
      alpha: 0.25 + Math.random() * 0.45,
    };
  }

  function resize() {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = window.innerWidth * dpr;
    canvas.height = window.innerHeight * dpr;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    if (particles.length === 0) {
      particles = Array.from({ length: 28 }, () => makeParticle(true));
    }
  }

  function drawParticle(p, t) {
    const w = window.innerWidth;
    const h = window.innerHeight;
    p.x += p.speedX + Math.sin(t * 0.001 + p.phase) * 0.3;
    p.y += p.speedY;
    p.rot += 0.012;

    if (seasonId === "SUMMER") {
      if (p.y < -20) {
        p.y = h + 15;
        p.x = Math.random() * w;
      }
    } else if (p.y > h + 20) {
      p.y = -20;
      p.x = Math.random() * w;
    }
    if (p.x < -30) p.x = w + 20;
    if (p.x > w + 30) p.x = -20;

    ctx.save();
    ctx.translate(p.x, p.y);
    ctx.rotate(p.rot);

    if (seasonId === "SPRING") {
      ctx.fillStyle = isDark ? `rgba(255, 193, 214, ${p.alpha})` : `rgba(246, 165, 192, ${p.alpha + 0.15})`;
      ctx.beginPath();
      ctx.ellipse(0, 0, p.size * 0.9, p.size * 0.45, 0, 0, Math.PI * 2);
      ctx.fill();
    } else if (seasonId === "SUMMER") {
      const pulse = 0.4 + 0.6 * Math.abs(Math.sin(t * 0.002 + p.phase));
      const color = isDark ? `rgba(255, 216, 115, ${p.alpha * pulse})` : `rgba(245, 184, 65, ${p.alpha * pulse})`;
      ctx.fillStyle = color;
      ctx.shadowColor = color;
      ctx.shadowBlur = 10;
      ctx.beginPath();
      ctx.arc(0, 0, p.size * 0.45, 0, Math.PI * 2);
      ctx.fill();
    } else if (seasonId === "AUTUMN") {
      ctx.fillStyle =
        p.phase > 3
          ? `rgba(230, 138, 62, ${p.alpha + 0.1})`
          : `rgba(201, 74, 56, ${p.alpha + 0.1})`;
      ctx.beginPath();
      ctx.moveTo(0, -p.size);
      ctx.lineTo(p.size * 0.65, 0);
      ctx.lineTo(0, p.size);
      ctx.lineTo(-p.size * 0.65, 0);
      ctx.closePath();
      ctx.fill();
    } else {
      ctx.fillStyle = isDark ? `rgba(214, 234, 255, ${p.alpha})` : `rgba(147, 188, 224, ${p.alpha + 0.15})`;
      ctx.beginPath();
      ctx.arc(0, 0, p.size * 0.5, 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.restore();
  }

  function frame(t) {
    ctx.clearRect(0, 0, window.innerWidth, window.innerHeight);
    for (const p of particles) {
      drawParticle(p, t);
    }
    rafId = requestAnimationFrame(frame);
  }

  window.addEventListener("resize", resize);
  resize();
  rafId = requestAnimationFrame(frame);

  return {
    update(nextSeasonId, nextDark) {
      seasonId = nextSeasonId;
      isDark = nextDark;
    },
    destroy() {
      if (rafId) cancelAnimationFrame(rafId);
      window.removeEventListener("resize", resize);
    },
  };
}
