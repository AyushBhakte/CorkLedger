import { useEffect, useRef, useState } from 'react';

const reduced = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches;

/** Rolls a number up to its value; also rolls from the old value when data changes. */
export function CountUp({ value, format = (n) => Math.round(n), duration = 1100 }) {
  const target = Number(value) || 0;
  const [shown, setShown] = useState(() => (reduced() ? target : 0));
  const from = useRef(shown);

  useEffect(() => {
    if (reduced()) {
      setShown(target);
      return undefined;
    }
    const start = performance.now();
    const begin = from.current;
    let frame;
    const tick = (now) => {
      const t = Math.min(1, (now - start) / duration);
      const next = t === 1 ? target : begin + (target - begin) * (1 - (1 - t) ** 3);
      from.current = next;
      setShown(next);
      if (t < 1) frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [target, duration]);

  return <>{format(shown)}</>;
}

/** The shop name set huge behind the bottles, each letter flipping up into place. */
export function GiantName({ name }) {
  return (
    <div className="giant" aria-hidden="true" style={{ '--len': Math.max(name.length, 4) }}>
      {[...name].map((letter, i) => (
        <span key={`${name}-${i}`} style={{ animationDelay: `${100 + i * 70}ms` }}>
          {letter}
        </span>
      ))}
    </div>
  );
}

/** Drawn tick with a burst of dots, shown once when a sale completes. */
export function SaleBurst() {
  const colors = ['#0f766e', '#1f9d74', '#8fb45a', '#4cc79a'];
  return (
    <span className="burst" aria-hidden="true">
      <svg viewBox="0 0 52 52">
        <circle cx="26" cy="26" r="23" />
        <path d="M15 27l8 8 15-17" />
      </svg>
      {Array.from({ length: 16 }, (_, i) => (
        <b key={i} style={{ '--a': `${i * 22.5}deg`, '--d': `${48 + (i % 3) * 18}px`, background: colors[i % 4] }} />
      ))}
    </span>
  );
}

/** Cards tilt towards the mouse and glow under it; buttons ripple from the click point. */
export function usePointerEffects() {
  useEffect(() => {
    let tilted = null;
    const place = (selector, e) => {
      const el = e.target.closest?.(selector);
      if (!el) return null;
      const box = el.getBoundingClientRect();
      const x = e.clientX - box.left;
      const y = e.clientY - box.top;
      el.style.setProperty('--mx', `${x}px`);
      el.style.setProperty('--my', `${y}px`);
      return { el, px: x / box.width - 0.5, py: y / box.height - 0.5 };
    };
    const move = (e) => {
      const hit = place('.kpi-card', e);
      if (tilted && tilted !== hit?.el) {
        tilted.style.removeProperty('--rx');
        tilted.style.removeProperty('--ry');
      }
      tilted = hit?.el ?? null;
      if (hit && !reduced()) {
        hit.el.style.setProperty('--rx', `${-hit.py * 12}deg`);
        hit.el.style.setProperty('--ry', `${hit.px * 12}deg`);
      }
    };
    const down = (e) => place('.btn', e);
    document.addEventListener('pointermove', move, { passive: true });
    document.addEventListener('pointerdown', down, { passive: true });
    return () => {
      document.removeEventListener('pointermove', move);
      document.removeEventListener('pointerdown', down);
    };
  }, []);
}
