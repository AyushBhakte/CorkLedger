import { useEffect, useRef, useState } from 'react';
import * as THREE from 'three';
import { RoomEnvironment } from 'three/examples/jsm/environments/RoomEnvironment.js';
import still from '../assets/bottles.png';

const INK = '#12362f';

function makeLabel(name) {
  const canvas = document.createElement('canvas');
  canvas.width = 1024;
  canvas.height = 384;
  const g = canvas.getContext('2d');
  g.fillStyle = '#f6f5ee';
  g.fillRect(0, 0, 1024, 384);
  g.strokeStyle = INK;
  g.fillStyle = INK;
  g.lineWidth = 5;
  g.textAlign = 'center';
  for (const x of [0, 512]) {
    g.strokeRect(x + 48, 34, 416, 316);
    g.font = "700 58px 'Bricolage Grotesque Variable', sans-serif";
    g.fillText(name, x + 256, 182, 310);
    g.font = "500 32px 'Figtree Variable', sans-serif";
    g.fillText('Reserve · 750 ml', x + 256, 248);
  }
  const texture = new THREE.CanvasTexture(canvas);
  texture.colorSpace = THREE.SRGBColorSpace;
  texture.anisotropy = 8;
  return texture;
}

function makeBottle(glass, cap, label) {
  const group = new THREE.Group();
  const outline = [
    [0, -2.6], [0.78, -2.6], [0.86, -2.48], [0.86, 0.55], [0.8, 0.95], [0.55, 1.35],
    [0.34, 1.65], [0.3, 1.9], [0.3, 2.75], [0.35, 2.8], [0.35, 2.92], [0, 2.92],
  ].map(([x, y]) => new THREE.Vector2(x, y));
  group.add(
    new THREE.Mesh(
      new THREE.LatheGeometry(outline, 72),
      new THREE.MeshPhysicalMaterial({ color: glass, roughness: 0.14, metalness: 0.15, clearcoat: 1, clearcoatRoughness: 0.08 })
    )
  );
  const top = new THREE.Mesh(
    new THREE.CylinderGeometry(0.362, 0.362, 0.62, 48),
    new THREE.MeshStandardMaterial({ color: cap, roughness: 0.35, metalness: 0.6 })
  );
  top.position.y = 2.68;
  const band = new THREE.Mesh(
    new THREE.CylinderGeometry(0.868, 0.868, 1.55, 72, 1, true),
    new THREE.MeshStandardMaterial({ map: label, roughness: 0.75 })
  );
  band.position.y = -0.8;
  group.add(top, band);
  return group;
}

/** Two turning bottles for the login page. Shows a still picture if 3D is not available. */
export default function Bottles3D({ name }) {
  const host = useRef(null);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    const el = host.current;
    let renderer;
    try {
      renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true });
    } catch {
      setFailed(true);
      return undefined;
    }
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 1.75));
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.05;
    el.appendChild(renderer.domElement);

    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(30, 1, 0.1, 100);
    const pmrem = new THREE.PMREMGenerator(renderer);
    const environment = pmrem.fromScene(new RoomEnvironment());
    scene.environment = environment.texture;
    const light = new THREE.DirectionalLight(0xffffff, 1.6);
    light.position.set(-4, 6, 6);
    scene.add(light);

    const label = makeLabel(name);
    const bottles = [
      { mesh: makeBottle(0x0f6b5e, 0xcfe0da, label), x: -1.35, y: -1.55, z: 1.4, tilt: 0.22, spin: 0.75, size: 0.92 },
      { mesh: makeBottle(0x6b8f3a, 0xe8e4d6, label), x: 0.75, y: -1.75, z: 0.2, tilt: -0.2, spin: -0.6, size: 0.9 },
    ];
    bottles.forEach((b) => scene.add(b.mesh));
    let disposed = false;
    document.fonts.ready.then(() => {
      if (disposed) return;
      const updated = makeLabel(name);
      label.image = updated.image;
      label.needsUpdate = true;
      updated.dispose();
    });

    let compact = false;
    const resize = () => {
      const { clientWidth: w, clientHeight: h } = el;
      if (!w || !h) return;
      renderer.setSize(w, h);
      camera.aspect = w / h;
      compact = h < 420;
      camera.position.z = compact ? 13 : 14;
      camera.updateProjectionMatrix();
    };
    const observer = new ResizeObserver(resize);
    observer.observe(el);
    resize();

    const pointer = { x: 0, y: 0 };
    const move = (e) => {
      pointer.x = e.clientX / window.innerWidth - 0.5;
      pointer.y = e.clientY / window.innerHeight - 0.5;
    };
    window.addEventListener('pointermove', move, { passive: true });

    const still3d = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const start = performance.now();
    let frame;
    const draw = (now) => {
      const t = still3d ? 3 : (now - start) / 1000;
      const fit = compact ? 0.62 : Math.min(1, camera.aspect / 1.78);
      camera.position.x += (pointer.x * 1.6 - camera.position.x) * 0.05;
      camera.position.y += (-pointer.y * 0.8 - camera.position.y) * 0.05;
      camera.lookAt(0, 0, 0);
      for (const b of bottles) {
        const k = 1 - (1 - Math.min(1, t / 1.6)) ** 3;
        b.mesh.position.set(b.x * fit, (compact ? 0 : b.y) - (1 - k) * 8 + Math.sin(t * 1.4 + b.x) * 0.14, b.z);
        b.mesh.rotation.set(
          0.12 * Math.sin(t + b.x),
          -Math.PI / 2 + Math.sin(t * b.spin) * 0.55 + (1 - k) * 5,
          b.tilt * k + (1 - k) * 0.9
        );
        b.mesh.scale.setScalar(b.size * fit);
      }
      renderer.render(scene, camera);
      if (!still3d) frame = requestAnimationFrame(draw);
    };
    frame = requestAnimationFrame(draw);

    return () => {
      disposed = true;
      cancelAnimationFrame(frame);
      observer.disconnect();
      window.removeEventListener('pointermove', move);
      scene.traverse((o) => {
        o.geometry?.dispose();
        o.material?.dispose();
      });
      label.dispose();
      environment.dispose();
      pmrem.dispose();
      renderer.dispose();
      renderer.forceContextLoss();
      renderer.domElement.remove();
    };
  }, [name]);

  return (
    <div className="bottle-stage" ref={host} aria-hidden="true">
      {failed && <img src={still} alt="" />}
    </div>
  );
}
