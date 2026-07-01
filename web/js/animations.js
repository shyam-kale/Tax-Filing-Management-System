/**
 * TFMS — Premium 3D Animation System
 * Single file, Three.js powered, senior UI/UX quality
 * Auto-detects current page and renders appropriate 3D scene
 */
(function () {
  'use strict';

  /* ─────────────────────────────────────────────────────────────
     SHARED UTILITIES
  ───────────────────────────────────────────────────────────── */
  const lerp = (a, b, t) => a + (b - a) * t;
  const clamp = (v, min, max) => Math.max(min, Math.min(max, v));
  const rand = (a, b) => Math.random() * (b - a) + a;
  const randInt = (a, b) => Math.floor(rand(a, b + 1));

  const BRAND = {
    primary:   0x2563eb,
    accent:    0x06b6d4,
    success:   0x10b981,
    warning:   0xf59e0b,
    danger:    0xef4444,
    dark:      0x0f172a,
    white:     0xffffff,
    gold:      0xfbbf24,
    purple:    0x7c3aed,
  };

  /* ─────────────────────────────────────────────────────────────
     CANVAS INJECTION — inject a canvas behind page content
  ───────────────────────────────────────────────────────────── */
  function createCanvas(id, zIndex = -1, opacity = 1) {
    const existing = document.getElementById(id);
    if (existing) return existing;
    const canvas = document.createElement('canvas');
    canvas.id = id;
    Object.assign(canvas.style, {
      position: 'fixed', top: 0, left: 0,
      width: '100vw', height: '100vh',
      zIndex: String(zIndex),
      opacity: String(opacity),
      pointerEvents: 'none',
      display: 'block',
    });
    document.body.insertBefore(canvas, document.body.firstChild);
    return canvas;
  }

  /* ─────────────────────────────────────────────────────────────
     BASE SCENE — shared renderer/camera boilerplate
  ───────────────────────────────────────────────────────────── */
  function createScene(canvas) {
    const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, alpha: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    renderer.setSize(window.innerWidth, window.innerHeight);
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.2;

    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(60, window.innerWidth / window.innerHeight, 0.1, 1000);
    camera.position.set(0, 0, 18);

    window.addEventListener('resize', () => {
      camera.aspect = window.innerWidth / window.innerHeight;
      camera.updateProjectionMatrix();
      renderer.setSize(window.innerWidth, window.innerHeight);
    });
    return { renderer, scene, camera };
  }

  /* ─────────────────────────────────────────────────────────────
     MOUSE TRACKER — smooth parallax for all scenes
  ───────────────────────────────────────────────────────────── */
  const mouse = { x: 0, y: 0, smoothX: 0, smoothY: 0 };
  window.addEventListener('mousemove', e => {
    mouse.x = (e.clientX / window.innerWidth  - 0.5) * 2;
    mouse.y = (e.clientY / window.innerHeight - 0.5) * 2;
  });
  function smoothMouse() {
    mouse.smoothX = lerp(mouse.smoothX, mouse.x, 0.06);
    mouse.smoothY = lerp(mouse.smoothY, mouse.y, 0.06);
  }

  /* ═════════════════════════════════════════════════════════════
     SCENE 1 — LOGIN PAGE
     Immersive 3D financial universe: spinning globe with
     orbit rings, floating holographic coins, DNA-helix
     data streams, particle nebula background.
  ═════════════════════════════════════════════════════════════ */
  function initLoginScene() {
    const canvas = createCanvas('tfms-login-canvas', -1, 1);
    const { renderer, scene, camera } = createScene(canvas);

    // Dark gradient fog
    scene.fog = new THREE.FogExp2(0x020818, 0.018);
    scene.background = new THREE.Color(0x020818);

    // ── Ambient + directional light ──────────────────────────
    scene.add(new THREE.AmbientLight(0x1a2a4a, 2));
    const sun = new THREE.DirectionalLight(0x4488ff, 3);
    sun.position.set(10, 15, 10);
    sun.castShadow = true;
    scene.add(sun);
    const rim = new THREE.DirectionalLight(0x00ffcc, 1.5);
    rim.position.set(-10, -5, -10);
    scene.add(rim);
    const point1 = new THREE.PointLight(BRAND.primary, 4, 30);
    point1.position.set(5, 5, 5);
    scene.add(point1);
    const point2 = new THREE.PointLight(BRAND.accent, 3, 25);
    point2.position.set(-5, -5, 8);
    scene.add(point2);

    // ── EARTH-LIKE GLOBE ─────────────────────────────────────
    const globeGeo = new THREE.SphereGeometry(3.5, 64, 64);
    const globeMat = new THREE.MeshPhongMaterial({
      color: 0x0a2a6e, emissive: 0x0a1a3e, emissiveIntensity: 0.4,
      shininess: 80, transparent: true, opacity: 0.92,
      wireframe: false,
    });
    const globe = new THREE.Mesh(globeGeo, globeMat);
    globe.castShadow = true;
    scene.add(globe);

    // Globe wireframe overlay
    const wfMat = new THREE.MeshBasicMaterial({
      color: 0x2563eb, wireframe: true, transparent: true, opacity: 0.12,
    });
    const wireGlobe = new THREE.Mesh(new THREE.SphereGeometry(3.52, 32, 32), wfMat);
    scene.add(wireGlobe);

    // Globe glow halo
    const glowGeo = new THREE.SphereGeometry(4.2, 32, 32);
    const glowMat = new THREE.MeshBasicMaterial({
      color: 0x1a4aff, transparent: true, opacity: 0.06, side: THREE.BackSide,
    });
    scene.add(new THREE.Mesh(glowGeo, glowMat));

    // ── ORBIT RINGS ──────────────────────────────────────────
    const rings = [];
    const ringDefs = [
      { radius: 5.5, tube: 0.025, color: 0x2563eb, opacity: 0.6, tiltX: 0.4, tiltZ: 0.2, speed: 0.004 },
      { radius: 7.0, tube: 0.018, color: 0x06b6d4, opacity: 0.45, tiltX: -0.6, tiltZ: 0.5, speed: -0.003 },
      { radius: 8.8, tube: 0.012, color: 0x7c3aed, opacity: 0.35, tiltX: 1.1, tiltZ: -0.3, speed: 0.002 },
    ];
    ringDefs.forEach(def => {
      const geo = new THREE.TorusGeometry(def.radius, def.tube, 16, 180);
      const mat = new THREE.MeshBasicMaterial({ color: def.color, transparent: true, opacity: def.opacity });
      const ring = new THREE.Mesh(geo, mat);
      ring.rotation.x = def.tiltX;
      ring.rotation.z = def.tiltZ;
      ring.userData.speed = def.speed;
      scene.add(ring);
      rings.push(ring);
    });

    // ── ORBITING SATELLITES (coin-like discs) ────────────────
    const satellites = [];
    const satColors = [BRAND.gold, BRAND.primary, BRAND.accent, BRAND.success, BRAND.warning];
    for (let i = 0; i < 12; i++) {
      const r = rand(5.3, 9.0);
      const geo = new THREE.CylinderGeometry(0.18, 0.18, 0.06, 16);
      const mat = new THREE.MeshPhongMaterial({
        color: satColors[i % satColors.length], emissive: satColors[i % satColors.length],
        emissiveIntensity: 0.5, shininess: 200,
      });
      const sat = new THREE.Mesh(geo, mat);
      sat.userData = {
        orbitR: r, angle: rand(0, Math.PI * 2),
        speed: rand(0.008, 0.025) * (Math.random() > 0.5 ? 1 : -1),
        tiltX: rand(-1.2, 1.2), tiltZ: rand(-0.6, 0.6), bobSpeed: rand(1, 3), bobAmp: rand(0.1, 0.3),
      };
      scene.add(sat);
      satellites.push(sat);
    }

    // ── PARTICLE NEBULA ──────────────────────────────────────
    const PARTICLE_COUNT = 2200;
    const positions = new Float32Array(PARTICLE_COUNT * 3);
    const pColors   = new Float32Array(PARTICLE_COUNT * 3);
    const pSizes    = new Float32Array(PARTICLE_COUNT);
    const pColors3  = [new THREE.Color(0x2563eb), new THREE.Color(0x06b6d4), new THREE.Color(0x7c3aed), new THREE.Color(0xfbbf24)];
    for (let i = 0; i < PARTICLE_COUNT; i++) {
      const theta = rand(0, Math.PI * 2), phi = rand(0, Math.PI);
      const r = rand(9, 45);
      positions[i*3]   = r * Math.sin(phi) * Math.cos(theta);
      positions[i*3+1] = r * Math.sin(phi) * Math.sin(theta);
      positions[i*3+2] = r * Math.cos(phi);
      const c = pColors3[i % pColors3.length];
      pColors[i*3] = c.r; pColors[i*3+1] = c.g; pColors[i*3+2] = c.b;
      pSizes[i] = rand(0.5, 2.5);
    }
    const pGeo = new THREE.BufferGeometry();
    pGeo.setAttribute('position', new THREE.BufferAttribute(positions, 3));
    pGeo.setAttribute('color',    new THREE.BufferAttribute(pColors, 3));
    pGeo.setAttribute('size',     new THREE.BufferAttribute(pSizes, 1));
    const pMat = new THREE.PointsMaterial({
      size: 0.08, vertexColors: true, transparent: true,
      opacity: 0.85, sizeAttenuation: true,
    });
    const particles = new THREE.Points(pGeo, pMat);
    scene.add(particles);

    // ── FLOATING HOLOGRAPHIC DATA CARDS ─────────────────────
    const floatCards = [];
    const cardGeo = new THREE.BoxGeometry(1.4, 0.8, 0.04);
    const cardColors = [0x1e3a5f, 0x0a2a4a, 0x1a0a3a];
    for (let i = 0; i < 8; i++) {
      const mat = new THREE.MeshPhongMaterial({
        color: cardColors[i % 3], emissive: 0x0a1a2a,
        transparent: true, opacity: 0.75, shininess: 120,
      });
      const card = new THREE.Mesh(cardGeo, mat);
      card.position.set(rand(-12, 12), rand(-7, 7), rand(-8, 2));
      card.rotation.set(rand(-0.3, 0.3), rand(-0.5, 0.5), rand(-0.2, 0.2));
      card.userData = {
        floatSpeed: rand(0.4, 1.2), floatAmp: rand(0.3, 0.8),
        rotSpeed: rand(0.001, 0.004) * (Math.random() > 0.5 ? 1 : -1),
        originY: card.position.y, originX: card.position.x,
      };
      scene.add(card);
      floatCards.push(card);
    }

    // ── ENERGY BEAMS (line segments) ────────────────────────
    const beams = [];
    for (let i = 0; i < 6; i++) {
      const points = [];
      const startR = rand(4.5, 5.5);
      const startA = rand(0, Math.PI * 2);
      points.push(new THREE.Vector3(startR * Math.cos(startA), startR * Math.sin(startA), rand(-1,1)));
      points.push(new THREE.Vector3(rand(-9, 9), rand(-6, 6), rand(-3, 3)));
      const geo = new THREE.BufferGeometry().setFromPoints(points);
      const mat = new THREE.LineBasicMaterial({
        color: [BRAND.primary, BRAND.accent, BRAND.success][i % 3],
        transparent: true, opacity: rand(0.3, 0.6),
      });
      const beam = new THREE.Line(geo, mat);
      beam.userData = { pulseSpeed: rand(1, 2.5), phase: rand(0, Math.PI * 2) };
      scene.add(beam);
      beams.push(beam);
    }

    // ── ICOSAHEDRON CORE ─────────────────────────────────────
    const coreGeo = new THREE.IcosahedronGeometry(1.2, 1);
    const coreMat = new THREE.MeshPhongMaterial({
      color: 0x1a3a8f, emissive: 0x0a1a5f, emissiveIntensity: 0.8,
      wireframe: false, transparent: true, opacity: 0.9, shininess: 200,
    });
    const core = new THREE.Mesh(coreGeo, coreMat);
    const coreWf = new THREE.Mesh(
      new THREE.IcosahedronGeometry(1.22, 1),
      new THREE.MeshBasicMaterial({ color: 0x4488ff, wireframe: true, transparent: true, opacity: 0.4 })
    );
    scene.add(core); scene.add(coreWf);

    // ── CLOCK / ANIMATE ─────────────────────────────────────
    let t = 0;
    function animateLogin() {
      requestAnimationFrame(animateLogin);
      t += 0.01;
      smoothMouse();

      // Globe slow rotation + mouse parallax
      globe.rotation.y += 0.003;
      wireGlobe.rotation.y += 0.003;
      globe.rotation.x = mouse.smoothY * 0.08;
      globe.rotation.z = mouse.smoothX * 0.05;

      // Core pulsing + spin
      const pulse = 1 + Math.sin(t * 2.5) * 0.06;
      core.scale.setScalar(pulse);
      coreWf.scale.setScalar(pulse * 1.02);
      core.rotation.x += 0.008; core.rotation.y += 0.012;
      coreWf.rotation.x -= 0.006; coreWf.rotation.z += 0.009;

      // Rings orbit
      rings.forEach(r => { r.rotation.y += r.userData.speed; r.rotation.x += r.userData.speed * 0.3; });

      // Satellites orbit
      satellites.forEach(s => {
        s.userData.angle += s.userData.speed;
        const a = s.userData.angle, r = s.userData.orbitR;
        s.position.x = r * Math.cos(a) * Math.cos(s.userData.tiltZ);
        s.position.y = r * Math.sin(a) + Math.sin(t * s.userData.bobSpeed) * s.userData.bobAmp;
        s.position.z = r * Math.sin(a) * Math.sin(s.userData.tiltX);
        s.rotation.y += 0.03;
      });

      // Particles slow drift
      particles.rotation.y += 0.0003; particles.rotation.x += 0.0001;

      // Floating cards
      floatCards.forEach(c => {
        c.position.y = c.userData.originY + Math.sin(t * c.userData.floatSpeed) * c.userData.floatAmp;
        c.rotation.y += c.userData.rotSpeed;
        c.rotation.z = Math.sin(t * 0.5) * 0.05;
      });

      // Energy beams pulse opacity
      beams.forEach(b => {
        b.material.opacity = 0.2 + Math.abs(Math.sin(t * b.userData.pulseSpeed + b.userData.phase)) * 0.5;
      });

      // Point lights animate
      point1.position.x = Math.sin(t * 0.7) * 8;
      point1.position.y = Math.cos(t * 0.5) * 5;
      point2.position.x = Math.cos(t * 0.6) * -7;
      point2.position.y = Math.sin(t * 0.8) * 4;

      // Camera gentle drift + mouse parallax
      camera.position.x = lerp(camera.position.x, mouse.smoothX * 2.5, 0.04);
      camera.position.y = lerp(camera.position.y, -mouse.smoothY * 1.8, 0.04);
      camera.lookAt(0, 0, 0);

      renderer.render(scene, camera);
    }
    animateLogin();
  }

  /* ═════════════════════════════════════════════════════════════
     SCENE 2 — DASHBOARD / APP PAGES
     Subtle premium background: floating geometric crystal
     lattice, flowing data streams, pulsing grid floor,
     reactive to mouse movement.
  ═════════════════════════════════════════════════════════════ */
  function initDashboardScene() {
    const canvas = createCanvas('tfms-dash-canvas', -1, 0.55);
    const { renderer, scene, camera } = createScene(canvas);
    scene.background = null;
    camera.position.set(0, 8, 22);
    camera.lookAt(0, 0, 0);

    // Minimal ambient
    scene.add(new THREE.AmbientLight(0x0a0a1a, 3));
    const dLight = new THREE.DirectionalLight(0x2244aa, 2.5);
    dLight.position.set(8, 12, 8);
    scene.add(dLight);
    const pLight = new THREE.PointLight(BRAND.accent, 3, 30);
    pLight.position.set(-6, 4, 6);
    scene.add(pLight);
    const pLight2 = new THREE.PointLight(BRAND.primary, 2.5, 25);
    pLight2.position.set(6, -4, 4);
    scene.add(pLight2);

    // ── GRID FLOOR ───────────────────────────────────────────
    const gridHelper = new THREE.GridHelper(50, 40, 0x1a2a5a, 0x0d1a3a);
    gridHelper.position.y = -6;
    gridHelper.material.transparent = true;
    gridHelper.material.opacity = 0.5;
    scene.add(gridHelper);

    // ── CRYSTAL LATTICE NODES ────────────────────────────────
    const nodes = [], nodeGeos = [
      new THREE.OctahedronGeometry(0.18, 0),
      new THREE.TetrahedronGeometry(0.2, 0),
      new THREE.IcosahedronGeometry(0.15, 0),
      new THREE.DodecahedronGeometry(0.15, 0),
    ];
    const nodeCols = [BRAND.primary, BRAND.accent, BRAND.purple, BRAND.success, BRAND.warning];
    for (let i = 0; i < 55; i++) {
      const geo = nodeGeos[i % nodeGeos.length];
      const mat = new THREE.MeshPhongMaterial({
        color: nodeCols[i % nodeCols.length],
        emissive: nodeCols[i % nodeCols.length], emissiveIntensity: 0.6,
        transparent: true, opacity: rand(0.55, 0.85), shininess: 150,
      });
      const node = new THREE.Mesh(geo, mat);
      node.position.set(rand(-18, 18), rand(-5, 8), rand(-12, 2));
      node.userData = {
        floatSpeed: rand(0.3, 1.1), floatAmp: rand(0.15, 0.55),
        rotSpeedX: rand(0.005, 0.02), rotSpeedY: rand(0.005, 0.02),
        originY: node.position.y, phase: rand(0, Math.PI * 2),
        pulseSpeed: rand(0.8, 2.0),
      };
      scene.add(node);
      nodes.push(node);
    }

    // ── LATTICE CONNECTIONS (edges between nodes) ────────────
    const edges = [];
    for (let i = 0; i < nodes.length; i++) {
      for (let j = i + 1; j < nodes.length; j++) {
        const d = nodes[i].position.distanceTo(nodes[j].position);
        if (d < 7.5 && edges.length < 80) {
          const pts = [nodes[i].position.clone(), nodes[j].position.clone()];
          const geo = new THREE.BufferGeometry().setFromPoints(pts);
          const mat = new THREE.LineBasicMaterial({
            color: 0x1a3a7a, transparent: true, opacity: clamp(1 - d / 7.5, 0.05, 0.35),
          });
          const edge = new THREE.Line(geo, mat);
          edge.userData = { ni: i, nj: j };
          scene.add(edge);
          edges.push(edge);
        }
      }
    }

    // ── FLOATING TORUS RINGS ─────────────────────────────────
    const torusRings = [];
    for (let i = 0; i < 5; i++) {
      const geo = new THREE.TorusGeometry(rand(1.2, 2.8), 0.03, 16, 80);
      const mat = new THREE.MeshBasicMaterial({
        color: [BRAND.primary, BRAND.accent, BRAND.purple][i % 3],
        transparent: true, opacity: rand(0.2, 0.45),
      });
      const torus = new THREE.Mesh(geo, mat);
      torus.position.set(rand(-12, 12), rand(-3, 6), rand(-8, 0));
      torus.userData = {
        rotX: rand(0.003, 0.009), rotY: rand(0.003, 0.009),
        floatSpeed: rand(0.3, 0.8), floatAmp: rand(0.2, 0.6), originY: torus.position.y,
      };
      scene.add(torus);
      torusRings.push(torus);
    }

    // ── DATA STREAM PARTICLES ────────────────────────────────
    const STREAM_COUNT = 800;
    const sPos = new Float32Array(STREAM_COUNT * 3);
    const sCols = new Float32Array(STREAM_COUNT * 3);
    const streamColors = [new THREE.Color(BRAND.primary), new THREE.Color(BRAND.accent), new THREE.Color(BRAND.purple)];
    for (let i = 0; i < STREAM_COUNT; i++) {
      sPos[i*3]   = rand(-22, 22);
      sPos[i*3+1] = rand(-8, 10);
      sPos[i*3+2] = rand(-15, 0);
      const c = streamColors[i % 3];
      sCols[i*3] = c.r; sCols[i*3+1] = c.g; sCols[i*3+2] = c.b;
    }
    const sGeo = new THREE.BufferGeometry();
    sGeo.setAttribute('position', new THREE.BufferAttribute(sPos, 3));
    sGeo.setAttribute('color',    new THREE.BufferAttribute(sCols, 3));
    const sMat = new THREE.PointsMaterial({ size: 0.055, vertexColors: true, transparent: true, opacity: 0.6 });
    const streamPts = new THREE.Points(sGeo, sMat);
    scene.add(streamPts);

    // ── ANIMATE ──────────────────────────────────────────────
    let t = 0;
    function animateDash() {
      requestAnimationFrame(animateDash);
      t += 0.008;
      smoothMouse();

      // Nodes float + rotate + pulse emissive
      nodes.forEach((n, i) => {
        n.position.y = n.userData.originY + Math.sin(t * n.userData.floatSpeed + n.userData.phase) * n.userData.floatAmp;
        n.rotation.x += n.userData.rotSpeedX;
        n.rotation.y += n.userData.rotSpeedY;
        const ei = 0.4 + Math.abs(Math.sin(t * n.userData.pulseSpeed + n.userData.phase)) * 0.6;
        n.material.emissiveIntensity = ei;
      });

      // Update lattice edges to follow nodes
      edges.forEach(e => {
        const pts = [nodes[e.userData.ni].position.clone(), nodes[e.userData.nj].position.clone()];
        e.geometry.setFromPoints(pts);
        e.geometry.computeBoundingSphere();
      });

      // Torus rings
      torusRings.forEach(r => {
        r.rotation.x += r.userData.rotX;
        r.rotation.y += r.userData.rotY;
        r.position.y = r.userData.originY + Math.sin(t * r.userData.floatSpeed) * r.userData.floatAmp;
      });

      // Data stream — particles drift right and wrap
      const sp = sGeo.attributes.position.array;
      for (let i = 0; i < STREAM_COUNT; i++) {
        sp[i*3] += 0.018;
        if (sp[i*3] > 22) { sp[i*3] = -22; sp[i*3+1] = rand(-8, 10); }
      }
      sGeo.attributes.position.needsUpdate = true;

      // Lights animate
      pLight.position.x  = Math.sin(t * 0.5) * 10;
      pLight.position.z  = Math.cos(t * 0.5) * 8;
      pLight2.position.x = Math.cos(t * 0.4) * 9;
      pLight2.position.y = Math.sin(t * 0.6) * 5;

      // Camera parallax
      camera.position.x = lerp(camera.position.x, mouse.smoothX * 1.5, 0.03);
      camera.position.y = lerp(camera.position.y, 8 - mouse.smoothY * 1.2, 0.03);
      camera.lookAt(0, 0, 0);

      renderer.render(scene, camera);
    }
    animateDash();
  }

  /* ═════════════════════════════════════════════════════════════
     CSS ANIMATIONS — injected globally for page transitions,
     counter animations, card hovers, loading effects
  ═════════════════════════════════════════════════════════════ */
  function injectGlobalCSS() {
    const style = document.createElement('style');
    style.textContent = `
      /* ── Page entrance ── */
      .page-content { animation: pageSlideIn 0.55s cubic-bezier(0.16,1,0.3,1) both; }
      @keyframes pageSlideIn {
        from { opacity:0; transform: translateY(22px); }
        to   { opacity:1; transform: translateY(0); }
      }

      /* ── Sidebar nav items stagger in ── */
      .nav-item { opacity:0; animation: navFadeIn 0.4s cubic-bezier(0.16,1,0.3,1) forwards; }
      @keyframes navFadeIn {
        from { opacity:0; transform: translateX(-16px); }
        to   { opacity:1; transform: translateX(0); }
      }

      /* ── KPI cards pop in ── */
      .kpi-card {
        opacity:0;
        animation: kpiPop 0.5s cubic-bezier(0.34,1.56,0.64,1) forwards;
        transform-origin: bottom center;
      }
      @keyframes kpiPop {
        from { opacity:0; transform: scale(0.82) translateY(18px); }
        to   { opacity:1; transform: scale(1) translateY(0); }
      }

      /* ── Card hover lift ── */
      .card { transition: transform 0.28s cubic-bezier(0.34,1.56,0.64,1), box-shadow 0.28s ease; }
      .card:hover { transform: translateY(-5px) scale(1.012); box-shadow: 0 20px 40px rgba(37,99,235,0.18); }

      /* ── Table row entrance ── */
      tbody tr {
        opacity:0;
        animation: rowSlide 0.35s ease forwards;
      }
      @keyframes rowSlide {
        from { opacity:0; transform: translateX(-12px); }
        to   { opacity:1; transform: translateX(0); }
      }

      /* ── Modal entrance ── */
      @keyframes modalIn {
        from { opacity:0; transform: translateY(-24px) scale(0.94); }
        to   { opacity:1; transform: none; }
      }

      /* ── Button click ripple ── */
      .btn { position: relative; overflow: hidden; }
      .btn::after {
        content:''; position:absolute; inset:0;
        background: rgba(255,255,255,0.15);
        transform: scale(0); border-radius: inherit;
        transition: transform 0.35s ease, opacity 0.35s ease;
        opacity:0;
      }
      .btn:active::after { transform: scale(2.5); opacity:1; transition-duration:0.05s; }

      /* ── Sidebar active glow ── */
      .nav-item.active {
        box-shadow: inset 3px 0 12px rgba(37,99,235,0.35);
        position: relative;
      }
      .nav-item.active::before {
        content:''; position:absolute; left:0; top:0; bottom:0;
        width:3px; background: linear-gradient(180deg, #60a5fa, #2563eb);
        border-radius:0 3px 3px 0;
      }

      /* ── Topbar shimmer on load ── */
      .topbar { animation: topbarSlide 0.4s ease both; }
      @keyframes topbarSlide {
        from { transform: translateY(-100%); opacity:0; }
        to   { transform: none; opacity:1; }
      }

      /* ── Status badge pulse ── */
      .badge-danger  { animation: badgePulse 2s ease-in-out infinite; }
      @keyframes badgePulse {
        0%,100% { box-shadow: 0 0 0 0 rgba(239,68,68,0.4); }
        50%     { box-shadow: 0 0 0 6px rgba(239,68,68,0); }
      }

      /* ── Toast slide in ── */
      .toast { animation: toastSlide 0.3s cubic-bezier(0.16,1,0.3,1) both; }
      @keyframes toastSlide {
        from { opacity:0; transform: translateX(60px) scale(0.9); }
        to   { opacity:1; transform: none; }
      }

      /* ── Sidebar logo pulse ── */
      .logo-icon {
        animation: logoPulse 3s ease-in-out infinite;
      }
      @keyframes logoPulse {
        0%,100% { box-shadow: 0 0 0 0 rgba(37,99,235,0.5); }
        50%     { box-shadow: 0 0 0 10px rgba(37,99,235,0); }
      }

      /* ── KPI value counter glow ── */
      .kpi-value { transition: color 0.3s ease; }

      /* ── Spinner pulse ── */
      .spinner { animation: spin 0.7s linear infinite, spinPulse 1.4s ease-in-out infinite; }
      @keyframes spinPulse {
        0%,100% { opacity:1; } 50% { opacity:0.4; }
      }

      /* ── Login card entrance ── */
      .login-card {
        animation: loginCardIn 0.7s cubic-bezier(0.16,1,0.3,1) both;
        backdrop-filter: blur(8px);
        background: rgba(255,255,255,0.97);
      }
      @keyframes loginCardIn {
        from { opacity:0; transform: translateY(40px) scale(0.92); }
        to   { opacity:1; transform: none; }
      }

      /* ── Input focus glow ── */
      input:focus, select:focus, textarea:focus {
        box-shadow: 0 0 0 3px rgba(37,99,235,0.18), 0 0 12px rgba(37,99,235,0.12);
      }

      /* ── Number counter animation ── */
      @keyframes countUp { from { opacity:0; transform: translateY(8px); } to { opacity:1; transform:none; } }
      .kpi-value.counting { animation: countUp 0.4s ease both; }
    `;
    document.head.appendChild(style);

    // Stagger nav items
    setTimeout(() => {
      document.querySelectorAll('.nav-item').forEach((el, i) => {
        el.style.animationDelay = (i * 0.045) + 's';
      });
    }, 100);

    // Stagger KPI cards
    setTimeout(() => {
      document.querySelectorAll('.kpi-card').forEach((el, i) => {
        el.style.animationDelay = (0.1 + i * 0.08) + 's';
      });
    }, 100);

    // Stagger table rows (MutationObserver to catch dynamically inserted rows)
    const tableObserver = new MutationObserver(() => {
      document.querySelectorAll('tbody tr').forEach((tr, i) => {
        if (!tr.dataset.animated) {
          tr.style.animationDelay = (i * 0.04) + 's';
          tr.dataset.animated = '1';
        }
      });
    });
    tableObserver.observe(document.body, { childList: true, subtree: true });
  }

  /* ═════════════════════════════════════════════════════════════
     KPI COUNTER — animated number roll-up
  ═════════════════════════════════════════════════════════════ */
  function animateCounter(el, target, prefix, decimals, duration) {
    if (!el) return;
    const start = performance.now();
    const from = 0;
    function step(now) {
      const p = clamp((now - start) / duration, 0, 1);
      const ease = 1 - Math.pow(1 - p, 4);
      const val = from + (target - from) * ease;
      const formatted = val.toLocaleString('en-IN', {
        minimumFractionDigits: decimals, maximumFractionDigits: decimals
      });
      el.textContent = prefix + formatted;
      if (p < 1) requestAnimationFrame(step);
    }
    requestAnimationFrame(step);
  }

  // Patch Fmt.currency for counter animation on dashboard
  function patchDashboardCounters() {
    const observer = new MutationObserver(() => {
      ['kpi-revenue','kpi-pending','kpi-payments'].forEach(id => {
        const el = document.getElementById(id);
        if (el && el.textContent.includes('₹') && !el.dataset.counted) {
          el.dataset.counted = '1';
          const raw = parseFloat(el.textContent.replace(/[₹,]/g, '')) || 0;
          animateCounter(el, raw, '₹', 2, 1400);
        }
      });
      ['kpi-invoices','kpi-overdue','kpi-returns'].forEach(id => {
        const el = document.getElementById(id);
        if (el && el.textContent !== '—' && !el.dataset.counted && !isNaN(el.textContent)) {
          el.dataset.counted = '1';
          const raw = parseFloat(el.textContent) || 0;
          animateCounter(el, raw, '', 0, 1200);
        }
      });
    });
    observer.observe(document.body, { childList: true, subtree: true, characterData: true });
  }

  /* ═════════════════════════════════════════════════════════════
     PAGE DETECTION & BOOT
  ═════════════════════════════════════════════════════════════ */
  function boot() {
    // Always inject CSS animations on all app pages
    injectGlobalCSS();

    const path = window.location.pathname;
    const isLogin     = path.includes('login') || path === '/' || path === '';
    const isDashboard = path.includes('dashboard');
    const isApp       = !isLogin;

    if (isLogin) {
      initLoginScene();
    } else {
      initDashboardScene();
      if (isDashboard) patchDashboardCounters();
    }
  }

  // Wait for THREE to load then boot
  if (typeof THREE !== 'undefined') {
    if (document.readyState === 'loading') {
      document.addEventListener('DOMContentLoaded', boot);
    } else {
      boot();
    }
  } else {
    // Fallback: CSS-only animations still work
    if (document.readyState === 'loading') {
      document.addEventListener('DOMContentLoaded', injectGlobalCSS);
    } else {
      injectGlobalCSS();
    }
  }

})();
