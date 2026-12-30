/* Real Playable 2.5D Daytime Open-World Action-Survival Engine for Sheru Bhai: Royal Empire */
(function () {
  'use strict';

  const WORLD_W = 2800;
  const WORLD_H = 2200;

  // Road grid constants
  const ROAD_W = 190;
  const H_ROADS = [520, 1220, 1860];
  const V_ROADS = [520, 1400, 2240];

  // Off-road dirt track loop (south-east desert/rally zone)
  const DIRT_ZONES = [
    { x: 1580, y: 1380, w: 540, h: 360, r: 90 },
    { x: 670, y: 1370, w: 560, h: 340, r: 70 }
  ];

  const RAMPS = [
    { x: 1840, y: 1520, w: 96, h: 48 },
    { x: 960, y: 1520, w: 96, h: 48 }
  ];

  // Interactive world buildings (2.5D extruded facades with golden roofs!)
  const BUILDINGS = [
    { id: 'mansion', name: 'SHERU ROYAL MANSION', x: 740, y: 120, w: 460, h: 250, wall: '#f2e8cf', roof: '#d4a11c', trim: '#ffd95a', kind: 'mansion' },
    { id: 'auction', name: 'ROYAL AUCTION HALL', x: 1580, y: 140, w: 430, h: 240, wall: '#1f293d', roof: '#c8920a', trim: '#ffd95a', kind: 'auction' },
    { id: 'garage', name: 'LUXURY GARAGE', x: 140, y: 690, w: 280, h: 260, wall: '#283142', roof: '#3d4c66', trim: '#39d0ff', kind: 'garage' },
    { id: 'tower1', name: 'EMPIRE TOWER', x: 1580, y: 690, w: 260, h: 280, wall: '#324864', roof: '#213044', trim: '#ffd95a', kind: 'tower' },
    { id: 'tower2', name: 'CROWN PLAZA', x: 1920, y: 690, w: 220, h: 260, wall: '#3d5575', roof: '#263952', trim: '#9fd8ff', kind: 'tower' },
    { id: 'villa1', name: 'PALM VILLA', x: 120, y: 1380, w: 290, h: 230, wall: '#efe5cc', roof: '#b36b2c', trim: '#ffd95a', kind: 'villa' },
    { id: 'villa2', name: 'GOLD CLUB', x: 2420, y: 690, w: 260, h: 290, wall: '#262133', roof: '#9f6f06', trim: '#ffd95a', kind: 'villa' },
    { id: 'bank', name: 'ROYAL VAULT', x: 760, y: 690, w: 340, h: 260, wall: '#dcd4c0', roof: '#b58d22', trim: '#ffd95a', kind: 'tower' },
    { id: 'shop', name: 'DIAMOND MARKET', x: 2420, y: 1380, w: 260, h: 280, wall: '#2e3e52', roof: '#1e2c3d', trim: '#39d0ff', kind: 'tower' }
  ];

  // Interactive zone triggers on ground
  const ZONES = [
    { id: 'auction', label: '🔨 ENTER AUCTION HALL', x: 1795, y: 425, r: 58, color: '#ffd95a' },
    { id: 'garage', label: '🏎 OPEN LUXURY GARAGE', x: 425, y: 820, r: 56, color: '#39d0ff' },
    { id: 'mission', label: '⚔️ RESCUE MISSION START', x: 970, y: 425, r: 58, color: '#ff6b6b' }
  ];

  // Decorative palm trees & greenery
  const TREES = [];
  (function seedTrees() {
    const spots = [
      [140, 260], [260, 180], [360, 320], [660, 220], [660, 380],
      [1270, 220], [1270, 380], [1510, 260], [2100, 260], [2160, 390],
      [2460, 240], [2600, 360], [240, 1080], [380, 1090], [680, 1080],
      [1240, 1080], [1560, 1090], [2100, 1080], [2480, 1100], [2620, 1060],
      [200, 1730], [380, 1720], [720, 1760], [1160, 1760], [1660, 1770],
      [2080, 1760], [2480, 1750], [2620, 1720], [700, 2060], [1100, 2060],
      [1580, 2060], [1980, 2060], [2420, 2060], [320, 2060]
    ];
    for (let i = 0; i < spots.length; i++) {
      TREES.push({ x: spots[i][0], y: spots[i][1], r: 22 + (i % 3) * 5, phase: i * 0.7 });
    }
  })();

  const VEHICLE_SPECS = {
    suv: { label: 'Black SUV (Thar)', w: 46, h: 86, color: '#14171f', accent: '#ffd95a', topSpeed: 410, accel: 380, offroad: 1.0, hp: 180 },
    sedan: { label: 'SHERU 01 Sedan', w: 44, h: 88, color: '#0d1018', accent: '#d8b44a', topSpeed: 470, accel: 430, offroad: 0.76, hp: 140 },
    supercar: { label: 'Golden Supercar', w: 46, h: 90, color: '#e5a910', accent: '#fff2b0', topSpeed: 575, accel: 540, offroad: 0.7, hp: 120 },
    bike: { label: 'Royal Superbike', w: 22, h: 58, color: '#1e2638', accent: '#39d0ff', topSpeed: 540, accel: 590, offroad: 0.9, hp: 85 }
  };

  function clamp(v, min, max) { return v < min ? min : (v > max ? max : v); }
  function dist(ax, ay, bx, by) { return Math.hypot(bx - ax, by - ay); }
  function normAng(a) { while (a > Math.PI) a -= Math.PI * 2; while (a < -Math.PI) a += Math.PI * 2; return a; }

  function isOffroad(x, y) {
    for (const d of DIRT_ZONES) {
      if (x >= d.x && x <= d.x + d.w && y >= d.y && y <= d.y + d.h) return true;
    }
    return false;
  }

  function isOnRoad(x, y) {
    for (const ry of H_ROADS) {
      if (Math.abs(y - ry) < ROAD_W / 2) return true;
    }
    for (const rx of V_ROADS) {
      if (Math.abs(x - rx) < ROAD_W / 2) return true;
    }
    return false;
  }

  function hitBuilding(x, y, radius) {
    for (const b of BUILDINGS) {
      if (x + radius > b.x && x - radius < b.x + b.w && y + radius > b.y && y - radius < b.y + b.h) {
        return b;
      }
    }
    return null;
  }

  function roundRect(ctx, x, y, w, h, r) {
    const rr = Math.min(r, w / 2, h / 2);
    ctx.beginPath();
    ctx.moveTo(x + rr, y);
    ctx.arcTo(x + w, y, x + w, y + h, rr);
    ctx.arcTo(x + w, y + h, x, y + h, rr);
    ctx.arcTo(x, y + h, x, y, rr);
    ctx.arcTo(x, y, x + w, y, rr);
    ctx.closePath();
  }

  function createWorld(callbacks) {
    const cb = callbacks || {};
    const state = {
      time: 0,
      camX: 960,
      camY: 500,
      shake: 0,
      player: {
        x: 970,
        y: 520,
        z: 0,
        vz: 0,
        vx: 0,
        vy: 0,
        angle: Math.PI / 2,
        walkPhase: 0,
        punchTimer: 0,
        fireCooldown: 0,
        recoil: 0,
        muzzleTimer: 0,
        hp: 100,
        maxHp: 100,
        inVehicle: null,
        nitro: 100,
        sprint: false
      },
      vehicles: [],
      enemies: [],
      bullets: [],
      grenades: [],
      particles: [],
      skids: [],
      pickups: [],
      floaters: [],
      helicopter: { x: 400, y: 360, angle: 0.4, rotor: 0 },
      nearbyVehicle: null,
      nearbyZone: null,
      waveKills: 0,
      waveTarget: 5,
      waveNum: 1,
      enemySpawnTimer: 4,
      joyX: 0,
      joyY: 0,
      keys: {}
    };

    function spawnVehicle(type, x, y, angle, aiMode, laneAxis, laneCoord, dirSign) {
      const spec = VEHICLE_SPECS[type] || VEHICLE_SPECS.sedan;
      state.vehicles.push({
        id: 'v_' + Math.random().toString(36).slice(2, 8),
        type, spec,
        x, y, z: 0, vz: 0,
        angle,
        speed: aiMode ? 135 : 0,
        steerVisual: 0,
        hp: spec.hp,
        maxHp: spec.hp,
        ai: !!aiMode,
        laneAxis: laneAxis || 'h',
        laneCoord: laneCoord || y,
        dirSign: dirSign || 1,
        flash: 0
      });
    }

    function spawnInitialFleet() {
      state.vehicles = [];
      // Parked Royal Fleet in front of Sheru Mansion & Garage
      spawnVehicle('sedan', 850, 470, 0, false);
      spawnVehicle('suv', 1090, 470, 0, false);
      spawnVehicle('supercar', 460, 745, Math.PI / 2, false);
      spawnVehicle('bike', 460, 885, Math.PI / 2, false);
      spawnVehicle('suv', 1780, 1520, 0, false); // Rally SUV on off-road track!

      // Moving NPC traffic cars along the sunny avenues
      spawnVehicle('supercar', 700, H_ROADS[0] + 45, 0, true, 'h', H_ROADS[0] + 45, 1);
      spawnVehicle('suv', 1800, H_ROADS[1] - 45, Math.PI, true, 'h', H_ROADS[1] - 45, -1);
      spawnVehicle('sedan', 1100, H_ROADS[1] + 45, 0, true, 'h', H_ROADS[1] + 45, 1);
      spawnVehicle('bike', 520 + 45, 900, Math.PI / 2, true, 'v', 520 + 45, 1);
      spawnVehicle('supercar', 1400 - 45, 1600, -Math.PI / 2, true, 'v', 1400 - 45, -1);
      spawnVehicle('suv', 2240 + 45, 700, Math.PI / 2, true, 'v', 2240 + 45, 1);
      spawnVehicle('sedan', 1600, H_ROADS[2] - 45, Math.PI, true, 'h', H_ROADS[2] - 45, -1);
    }

    function spawnEnemy(type, x, y, provoked) {
      const isTiger = type === 'tiger';
      const maxHp = isTiger ? 120 : 85;
      state.enemies.push({
        id: 'e_' + Math.random().toString(36).slice(2, 8),
        type,
        name: isTiger ? 'Black Tiger' : 'Black Panther',
        x, y,
        vx: 0, vy: 0,
        angle: Math.random() * Math.PI * 2,
        hp: maxHp,
        maxHp,
        speed: isTiger ? 112 : 138,
        provoked: !!provoked,
        patrolAngle: Math.random() * Math.PI * 2,
        patrolTimer: 1.5 + Math.random() * 2,
        attackCooldown: 1 + Math.random(),
        walkPhase: Math.random() * 6,
        hitFlash: 0,
        stun: 0
      });
    }

    function seedEnemies() {
      state.enemies = [];
      const spots = [
        ['panther', 1290, 560], ['tiger', 1520, 560],
        ['panther', 840, 1210], ['tiger', 1240, 1260],
        ['panther', 1940, 1210], ['tiger', 1760, 1640],
        ['panther', 920, 1640], ['tiger', 2180, 1520]
      ];
      spots.forEach((s) => spawnEnemy(s[0], s[1], s[2], false));
    }

    function spawnParticles(x, y, count, color, speed, size, life, kind, gravity) {
      for (let i = 0; i < count; i++) {
        const a = Math.random() * Math.PI * 2;
        const sp = speed * (0.3 + Math.random() * 0.85);
        state.particles.push({
          x, y, z: 4,
          vx: Math.cos(a) * sp,
          vy: Math.sin(a) * sp,
          vz: kind === 'smoke' ? 40 + Math.random() * 40 : (60 + Math.random() * 140),
          size: size * (0.65 + Math.random() * 0.65),
          color,
          life: life * (0.7 + Math.random() * 0.5),
          maxLife: life,
          kind: kind || 'spark',
          gravity: gravity !== undefined ? gravity : 360
        });
      }
    }

    function addFloater(x, y, text, color) {
      state.floaters.push({ x, y, text, color: color || '#ffd95a', life: 0.9, maxLife: 0.9 });
    }

    function spawnPickup(x, y, cashCr, diamonds) {
      state.pickups.push({ x, y, cashCr, diamonds, bob: Math.random() * Math.PI * 2, life: 22 });
    }

    function damageEnemy(e, dmg, knockX, knockY) {
      e.hp = Math.max(0, e.hp - dmg);
      e.provoked = true;
      e.hitFlash = 0.14;
      e.stun = 0.18;
      e.vx += knockX;
      e.vy += knockY;
      spawnParticles(e.x, e.y, 8, '#ffe066', 180, 3.5, 0.35, 'spark');
      addFloater(e.x, e.y - 42, '-' + dmg, '#ffd95a');
      if (e.hp <= 0) {
        spawnParticles(e.x, e.y, 16, 'rgba(235,235,235,0.65)', 95, 18, 0.75, 'smoke', 0);
        spawnParticles(e.x, e.y, 14, '#ffd43b', 220, 4.5, 0.45, 'spark');
        const cash = e.type === 'tiger' ? 180 : 120;
        const dia = e.type === 'tiger' ? 15 : 8;
        spawnPickup(e.x, e.y, cash, dia);
        state.waveKills += 1;
        if (cb.onEnemyDefeated) cb.onEnemyDefeated(e, cash, dia);
      }
    }

    function spawnPlayerVehicle(typeKey) {
      const map = { royal_suv: 'suv', royal_sedan: 'sedan', royal_superbike: 'bike', golden_beast: 'supercar', armored_boss: 'suv' };
      const t = map[typeKey] || 'sedan';
      const p = state.player;
      const sx = p.x + Math.cos(p.angle) * 76;
      const sy = p.y + Math.sin(p.angle) * 76;
      spawnVehicle(t, clamp(sx, 120, WORLD_W - 120), clamp(sy, 120, WORLD_H - 120), p.angle, false);
      const created = state.vehicles[state.vehicles.length - 1];
      if (!p.inVehicle) {
        p.inVehicle = created;
        created.ai = false;
      }
    }

    function findNearestEnemy(maxRange) {
      let best = null, bd = maxRange;
      for (const e of state.enemies) {
        if (e.hp <= 0) continue;
        const d = dist(state.player.x, state.player.y, e.x, e.y);
        if (d < bd) { bd = d; best = e; }
      }
      return best;
    }

    // ===== PUBLIC PLAYER ACTIONS =====
    function reset() {
      state.player.x = 970;
      state.player.y = 520;
      state.player.z = 0; state.player.vz = 0;
      state.player.inVehicle = null;
      state.player.hp = state.player.maxHp;
      state.player.nitro = 100;
      state.bullets = [];
      state.grenades = [];
      state.particles = [];
      state.skids = [];
      state.pickups = [];
      state.floaters = [];
      spawnInitialFleet();
      seedEnemies();
    }

    function startRescueWave() {
      const p = state.player;
      p.inVehicle = null;
      p.x = 970;
      p.y = 520;
      state.enemies = [];
      for (let i = 0; i < 6; i++) {
        const ang = (i / 6) * Math.PI * 2;
        const r = 210 + (i % 2) * 70;
        spawnEnemy(i % 2 === 0 ? 'panther' : 'tiger', clamp(p.x + Math.cos(ang) * r, 150, WORLD_W - 150), clamp(p.y + Math.sin(ang) * r, 460, WORLD_H - 150), true);
      }
      state.waveKills = 0;
      addFloater(p.x, p.y - 60, 'WAVE ENGAGED!', '#ff6b6b');
    }

    function toggleVehicle() {
      const p = state.player;
      if (p.inVehicle) {
        const v = p.inVehicle;
        p.inVehicle = null;
        p.x = v.x - Math.sin(v.angle) * 58;
        p.y = v.y + Math.cos(v.angle) * 58;
        p.z = 0;
        v.speed *= 0.25;
        if (cb.onCarToggle) cb.onCarToggle(false, v.spec.label);
        return true;
      }
      if (state.nearbyVehicle) {
        const v = state.nearbyVehicle;
        v.ai = false;
        p.inVehicle = v;
        p.x = v.x;
        p.y = v.y;
        p.angle = v.angle;
        if (cb.onCarToggle) cb.onCarToggle(true, v.spec.label);
        return true;
      }
      return false;
    }

    function jump() {
      const p = state.player;
      if (p.inVehicle) {
        if (p.inVehicle.z <= 1) {
          p.inVehicle.vz = 260;
          return true;
        }
        return false;
      }
      if (p.z <= 1) {
        p.vz = 340;
        spawnParticles(p.x, p.y, 7, 'rgba(255,245,215,0.65)', 85, 6, 0.35, 'smoke', 0);
        return true;
      }
      return false;
    }

    function punch() {
      const p = state.player;
      if (p.inVehicle || p.punchTimer > 0.05) return false;
      p.punchTimer = 0.28;
      const target = findNearestEnemy(110);
      if (target) {
        p.angle = Math.atan2(target.y - p.y, target.x - p.x);
      }
      const px = p.x + Math.cos(p.angle) * 44;
      const py = p.y + Math.sin(p.angle) * 44;
      spawnParticles(px, py, 10, '#fff3bf', 180, 5, 0.25, 'spark');
      state.shake = Math.max(state.shake, 5);
      let hit = false;
      for (const e of state.enemies) {
        if (e.hp <= 0) continue;
        if (dist(px, py, e.x, e.y) < 58) {
          const ang = Math.atan2(e.y - p.y, e.x - p.x);
          damageEnemy(e, 34 + (cb.getWeaponBonus ? cb.getWeaponBonus() : 0), Math.cos(ang) * 280, Math.sin(ang) * 280);
          hit = true;
        }
      }
      return { hit };
    }

    function fireWeapon() {
      const p = state.player;
      if (p.fireCooldown > 0) return false;
      p.fireCooldown = 0.14;
      p.muzzleTimer = 0.09;
      p.recoil = 7;

      const target = findNearestEnemy(460);
      let ang = p.angle;
      if (target) {
        ang = Math.atan2(target.y - p.y, target.x - p.x);
        if (!p.inVehicle) p.angle = ang;
      }
      const mx = p.x + Math.cos(ang) * (p.inVehicle ? 46 : 30);
      const my = p.y + Math.sin(ang) * (p.inVehicle ? 46 : 30);
      const spd = 880;
      const dmg = 22 + (cb.getWeaponBonus ? cb.getWeaponBonus() : 0);
      state.bullets.push({
        x: mx, y: my,
        vx: Math.cos(ang) * spd,
        vy: Math.sin(ang) * spd,
        fromPlayer: true,
        dmg,
        life: 0.72
      });
      spawnParticles(mx, my, 4, '#ffe066', 140, 3, 0.18, 'spark');
      state.shake = Math.max(state.shake, 3.2);
      return true;
    }

    function throwGrenade() {
      const p = state.player;
      const target = findNearestEnemy(420);
      let tx, ty;
      if (target) {
        tx = target.x; ty = target.y;
        if (!p.inVehicle) p.angle = Math.atan2(ty - p.y, tx - p.x);
      } else {
        tx = p.x + Math.cos(p.angle) * 210;
        ty = p.y + Math.sin(p.angle) * 210;
      }
      state.grenades.push({
        x: p.x, y: p.y, z: 18,
        vx: (tx - p.x) * 1.45,
        vy: (ty - p.y) * 1.45,
        vz: 240,
        fuse: 0.95
      });
      return true;
    }

    function explodeAt(x, y, radius, dmg) {
      state.shake = Math.max(state.shake, 14);
      spawnParticles(x, y, 28, '#ffd43b', 310, 6.5, 0.55, 'spark');
      spawnParticles(x, y, 16, '#ff7b00', 220, 8, 0.45, 'spark');
      spawnParticles(x, y, 20, 'rgba(220,220,220,0.58)', 130, 26, 1.0, 'smoke', -25);
      for (const e of state.enemies) {
        if (e.hp <= 0) continue;
        const d = dist(x, y, e.x, e.y);
        if (d < radius) {
          const ang = Math.atan2(e.y - y, e.x - x);
          damageEnemy(e, dmg, Math.cos(ang) * 340, Math.sin(ang) * 340);
        }
      }
      for (const v of state.vehicles) {
        const d = dist(x, y, v.x, v.y);
        if (d < radius && v !== state.player.inVehicle) {
          v.flash = 0.25;
          const ang = Math.atan2(v.y - y, v.x - x);
          v.x += Math.cos(ang) * 30;
          v.y += Math.sin(ang) * 30;
        }
      }
      if (cb.onExplosion) cb.onExplosion();
    }

    // ===== UPDATE TICK =====
    function update(dt, opts) {
      if (opts && opts.paused) return;
      state.time += dt;
      state.shake *= Math.pow(0.03, dt);

      const p = state.player;
      if (p.fireCooldown > 0) p.fireCooldown -= dt;
      if (p.muzzleTimer > 0) p.muzzleTimer -= dt;
      if (p.recoil > 0) p.recoil = Math.max(0, p.recoil - dt * 40);
      if (p.punchTimer > 0) p.punchTimer = Math.max(0, p.punchTimer - dt);

      // Combine touch joystick + keyboard directional input
      let ix = state.joyX;
      let iy = state.joyY;
      if (state.keys.left) ix -= 1;
      if (state.keys.right) ix += 1;
      if (state.keys.up) iy -= 1;
      if (state.keys.down) iy += 1;
      const mag = Math.hypot(ix, iy);
      if (mag > 1) { ix /= mag; iy /= mag; }

      const wantNitro = !!(opts && opts.nitro) || !!state.keys.nitro;
      const wantSprint = p.sprint || !!(opts && opts.sprint) || !!state.keys.nitro;
      const wantGas = !!(opts && opts.gas);
      const wantBrake = !!(opts && opts.brake);

      if (p.inVehicle) {
        const v = p.inVehicle;
        const engBonus = 1 + ((cb.getEngineLevel ? cb.getEngineLevel() : 1) - 1) * 0.1;
        const onDirt = isOffroad(v.x, v.y);
        const surfMult = onDirt ? v.spec.offroad : 1.0;
        const boosting = wantNitro && p.nitro > 4;
        if (boosting) p.nitro = Math.max(0, p.nitro - 28 * dt);
        else p.nitro = Math.min(100, p.nitro + 12 * dt);

        const maxSpd = v.spec.topSpeed * engBonus * surfMult * (boosting ? 1.32 : 1.0);

        // Smooth driving: accepts EITHER directional joystick OR dedicated gas/brake buttons
        let throttle = (wantGas ? 1 : 0) - (wantBrake ? 1 : 0);
        let steer = 0;
        if (mag > 0.12 && !wantGas && !wantBrake) {
          const targetAng = Math.atan2(iy, ix);
          const diff = normAng(targetAng - v.angle);
          steer = clamp(diff * 2.2, -1, 1);
          throttle = mag * (Math.abs(diff) > 2.2 ? -0.45 : 1.0);
        } else {
          steer = ix;
        }

        if (throttle > 0.05) v.speed += v.spec.accel * engBonus * throttle * (boosting ? 1.55 : 1) * dt;
        else if (throttle < -0.05) v.speed += v.spec.accel * 1.1 * throttle * dt;
        else v.speed *= Math.pow(0.18, dt);

        v.speed = clamp(v.speed, -190, maxSpd);
        v.steerVisual += (steer - v.steerVisual) * Math.min(1, dt * 10);

        const turnFactor = clamp(Math.abs(v.speed) / 140, 0, 1) * (v.speed >= 0 ? 1 : -1);
        v.angle += steer * (v.type === 'bike' ? 3.2 : 2.55) * turnFactor * dt;

        const prevX = v.x, prevY = v.y;
        v.x = clamp(v.x + Math.cos(v.angle) * v.speed * dt, 70, WORLD_W - 70);
        v.y = clamp(v.y + Math.sin(v.angle) * v.speed * dt, 70, WORLD_H - 70);

        const bHit = hitBuilding(v.x, v.y, 34);
        if (bHit) {
          v.x = prevX; v.y = prevY;
          if (Math.abs(v.speed) > 90) {
            state.shake = Math.max(state.shake, 7);
            spawnParticles(v.x + Math.cos(v.angle) * 32, v.y + Math.sin(v.angle) * 32, 9, '#ffd95a', 170, 3.5, 0.3, 'spark');
            if (cb.onCrash) cb.onCrash();
          }
          v.speed *= -0.35;
        }

        // Off-road dirt puffs, drift skid marks & nitro flames
        if (Math.abs(v.speed) > 120 && (Math.abs(steer) > 0.55 || onDirt)) {
          state.skids.push({ x: v.x, y: v.y, angle: v.angle, color: onDirt ? 'rgba(138,104,60,0.45)' : 'rgba(20,20,24,0.38)', life: 4.5 });
          if (state.skids.length > 160) state.skids.shift();
          if (Math.random() < 0.55) {
            spawnParticles(v.x - Math.cos(v.angle) * 32, v.y - Math.sin(v.angle) * 32, 1, onDirt ? '#c8a26a' : '#ffe066', 75, onDirt ? 10 : 3.2, 0.35, onDirt ? 'smoke' : 'spark', 0);
          }
        }
        if (boosting && Math.abs(v.speed) > 40) {
          spawnParticles(v.x - Math.cos(v.angle) * 44, v.y - Math.sin(v.angle) * 44, 2, '#39d0ff', 140, 6, 0.22, 'spark', 0);
        }

        // Check off-road ramps
        for (const r of RAMPS) {
          if (v.z <= 2 && Math.abs(v.speed) > 160 && v.x > r.x && v.x < r.x + r.w && v.y > r.y && v.y < r.y + r.h) {
            v.vz = 290;
            addFloater(v.x, v.y - 45, 'AIR JUMP!', '#39d0ff');
          }
        }
        if (v.z > 0 || v.vz > 0) {
          v.vz -= 680 * dt;
          v.z += v.vz * dt;
          if (v.z <= 0) { v.z = 0; v.vz = 0; spawnParticles(v.x, v.y, 10, 'rgba(210,185,140,0.5)', 110, 10, 0.4, 'smoke', 0); }
        }

        // Bump rival cars & enemies!
        for (const other of state.vehicles) {
          if (other === v) continue;
          const d = dist(v.x, v.y, other.x, other.y);
          if (d < 56 && d > 0.1) {
            const ang = Math.atan2(other.y - v.y, other.x - v.x);
            const push = (56 - d) * 0.6;
            other.x += Math.cos(ang) * push;
            other.y += Math.sin(ang) * push;
            v.x -= Math.cos(ang) * push * 0.35;
            v.y -= Math.sin(ang) * push * 0.35;
            if (Math.abs(v.speed) > 100) {
              other.flash = 0.2;
              state.shake = Math.max(state.shake, 6);
              spawnParticles((v.x + other.x) / 2, (v.y + other.y) / 2, 10, '#ffe066', 180, 3.5, 0.32, 'spark');
              if (cb.onCrash) cb.onCrash();
            }
          }
        }
        for (const e of state.enemies) {
          if (e.hp <= 0) continue;
          if (dist(v.x, v.y, e.x, e.y) < 48 && Math.abs(v.speed) > 110) {
            const ang = Math.atan2(e.y - v.y, e.x - v.x);
            damageEnemy(e, 45, Math.cos(ang) * 320, Math.sin(ang) * 320);
          }
        }

        p.x = v.x; p.y = v.y; p.angle = v.angle; p.z = v.z;
      } else {
        // On-foot Sheru Bhai walking / sprinting / jumping
        const spd = wantSprint ? 268 : 172;
        if (mag > 0.08) {
          p.angle = Math.atan2(iy, ix);
          const nx = clamp(p.x + ix * spd * dt, 50, WORLD_W - 50);
          const ny = clamp(p.y + iy * spd * dt, 50, WORLD_H - 50);
          if (!hitBuilding(nx, p.y, 18)) p.x = nx;
          if (!hitBuilding(p.x, ny, 18)) p.y = ny;
          p.walkPhase += dt * (wantSprint ? 16 : 10);
          if (wantSprint && Math.random() < 0.28) {
            spawnParticles(p.x, p.y, 1, 'rgba(255,244,210,0.45)', 35, 6, 0.28, 'smoke', 0);
          }
        } else {
          p.walkPhase += dt * 1.8;
        }
        if (p.z > 0 || p.vz > 0) {
          p.vz -= 820 * dt;
          p.z += p.vz * dt;
          if (p.z <= 0) { p.z = 0; p.vz = 0; spawnParticles(p.x, p.y, 6, 'rgba(240,230,200,0.55)', 70, 6, 0.28, 'smoke', 0); }
        }
      }

      // Check nearby vehicle for "STEAL / DRIVE"
      state.nearbyVehicle = null;
      if (!p.inVehicle) {
        let bestD = 96;
        for (const v of state.vehicles) {
          const d = dist(p.x, p.y, v.x, v.y);
          if (d < bestD) { bestD = d; state.nearbyVehicle = v; }
        }
      }

      // Check interactive zones (Auction Hall / Garage / Rescue)
      state.nearbyZone = null;
      for (const z of ZONES) {
        if (dist(p.x, p.y, z.x, z.y) < z.r) {
          state.nearbyZone = z;
          break;
        }
      }

      // Update moving AI traffic cars
      for (const v of state.vehicles) {
        if (v.flash > 0) v.flash -= dt;
        if (!v.ai || v === p.inVehicle) continue;
        v.x += Math.cos(v.angle) * v.speed * dt;
        v.y += Math.sin(v.angle) * v.speed * dt;
        if (v.x > WORLD_W + 60) v.x = -50;
        if (v.x < -60) v.x = WORLD_W + 50;
        if (v.y > WORLD_H + 60) v.y = -50;
        if (v.y < -60) v.y = WORLD_H + 50;
      }

      // Update enemies (patrol + chase + fire)
      for (let i = state.enemies.length - 1; i >= 0; i--) {
        const e = state.enemies[i];
        if (e.hp <= 0) {
          state.enemies.splice(i, 1);
          continue;
        }
        if (e.hitFlash > 0) e.hitFlash -= dt;
        if (e.stun > 0) e.stun -= dt;

        const dToP = dist(e.x, e.y, p.x, p.y);
        if (dToP < 340) e.provoked = true;

        if (e.stun <= 0) {
          if (e.provoked && dToP < 560) {
            e.angle = Math.atan2(p.y - e.y, p.x - e.x);
            if (dToP > 130) {
              const mx = Math.cos(e.angle) * e.speed * dt;
              const my = Math.sin(e.angle) * e.speed * dt;
              if (!hitBuilding(e.x + mx, e.y, 16)) e.x += mx;
              if (!hitBuilding(e.x, e.y + my, 16)) e.y += my;
              e.walkPhase += dt * 9;
            }
            e.attackCooldown -= dt;
            if (e.attackCooldown <= 0 && dToP < 360) {
              e.attackCooldown = e.type === 'tiger' ? 1.85 : 1.45;
              state.bullets.push({
                x: e.x + Math.cos(e.angle) * 20,
                y: e.y + Math.sin(e.angle) * 20,
                vx: Math.cos(e.angle) * 440,
                vy: Math.sin(e.angle) * 440,
                fromPlayer: false,
                dmg: e.type === 'tiger' ? 8 : 5,
                life: 0.9
              });
            }
          } else {
            e.patrolTimer -= dt;
            if (e.patrolTimer <= 0) {
              e.patrolTimer = 2.0 + Math.random() * 2.5;
              e.patrolAngle = Math.random() * Math.PI * 2;
            }
            const mx = Math.cos(e.patrolAngle) * 45 * dt;
            const my = Math.sin(e.patrolAngle) * 45 * dt;
            if (!hitBuilding(e.x + mx, e.y, 16)) e.x = clamp(e.x + mx, 80, WORLD_W - 80);
            if (!hitBuilding(e.x, e.y + my, 16)) e.y = clamp(e.y + my, 80, WORLD_H - 80);
            e.angle = e.patrolAngle;
            e.walkPhase += dt * 4;
          }
        }
        // Apply knockback velocity decay
        if (Math.hypot(e.vx, e.vy) > 4) {
          const nx = clamp(e.x + e.vx * dt, 60, WORLD_W - 60);
          const ny = clamp(e.y + e.vy * dt, 60, WORLD_H - 60);
          if (!hitBuilding(nx, e.y, 16)) e.x = nx;
          if (!hitBuilding(e.x, ny, 16)) e.y = ny;
          e.vx *= Math.pow(0.015, dt);
          e.vy *= Math.pow(0.015, dt);
        }
      }

      // Respawn guards occasionally so world stays lively
      state.enemySpawnTimer -= dt;
      if (state.enemySpawnTimer <= 0 && state.enemies.length < 7) {
        state.enemySpawnTimer = 6.5;
        const ang = Math.random() * Math.PI * 2;
        const rx = clamp(p.x + Math.cos(ang) * 560, 140, WORLD_W - 140);
        const ry = clamp(p.y + Math.sin(ang) * 460, 440, WORLD_H - 140);
        if (!hitBuilding(rx, ry, 24)) spawnEnemy(Math.random() < 0.45 ? 'tiger' : 'panther', rx, ry, false);
      }

      // Update bullets
      for (let i = state.bullets.length - 1; i >= 0; i--) {
        const b = state.bullets[i];
        b.x += b.vx * dt;
        b.y += b.vy * dt;
        b.life -= dt;
        let dead = b.life <= 0 || hitBuilding(b.x, b.y, 4);
        if (!dead && b.fromPlayer) {
          for (const e of state.enemies) {
            if (e.hp > 0 && dist(b.x, b.y, e.x, e.y) < 26) {
              const ang = Math.atan2(b.vy, b.vx);
              damageEnemy(e, b.dmg, Math.cos(ang) * 95, Math.sin(ang) * 95);
              if (cb.onHit) cb.onHit();
              dead = true;
              break;
            }
          }
          if (!dead) {
            for (const v of state.vehicles) {
              if (v !== p.inVehicle && dist(b.x, b.y, v.x, v.y) < 34) {
                v.flash = 0.14;
                spawnParticles(b.x, b.y, 5, '#ffe066', 140, 2.8, 0.22, 'spark');
                dead = true;
                break;
              }
            }
          }
        } else if (!dead && !b.fromPlayer) {
          if (dist(b.x, b.y, p.x, p.y) < (p.inVehicle ? 34 : 20)) {
            const dmg = p.inVehicle ? Math.max(1, Math.floor(b.dmg * 0.45)) : b.dmg;
            if (cb.onPlayerHit) cb.onPlayerHit(dmg);
            state.shake = Math.max(state.shake, 4.5);
            spawnParticles(p.x, p.y, 5, '#ff922b', 120, 3, 0.24, 'spark');
            dead = true;
          }
        }
        if (dead) state.bullets.splice(i, 1);
      }

      // Update grenades
      for (let i = state.grenades.length - 1; i >= 0; i--) {
        const g = state.grenades[i];
        g.fuse -= dt;
        g.x += g.vx * dt;
        g.y += g.vy * dt;
        g.vz -= 680 * dt;
        g.z += g.vz * dt;
        if (g.z < 0) { g.z = 0; g.vz *= -0.45; g.vx *= 0.65; g.vy *= 0.65; }
        if (g.fuse <= 0) {
          explodeAt(g.x, g.y, 175, 95 + (cb.getWeaponBonus ? cb.getWeaponBonus() * 2 : 0));
          state.grenades.splice(i, 1);
        }
      }

      // Update pickups
      for (let i = state.pickups.length - 1; i >= 0; i--) {
        const pk = state.pickups[i];
        pk.bob += dt * 4;
        pk.life -= dt;
        if (dist(p.x, p.y, pk.x, pk.y) < (p.inVehicle ? 64 : 46)) {
          addFloater(pk.x, pk.y - 26, '+₹' + pk.cashCr + ' Cr +' + pk.diamonds + '💎', '#69db7c');
          if (cb.onPickup) cb.onPickup(pk.cashCr, pk.diamonds);
          state.pickups.splice(i, 1);
        } else if (pk.life <= 0) {
          state.pickups.splice(i, 1);
        }
      }

      // Update helicopter overhead
      state.helicopter.rotor += dt * 28;
      state.helicopter.x = 1280 + Math.cos(state.time * 0.22) * 760;
      state.helicopter.y = 580 + Math.sin(state.time * 0.34) * 320;
      state.helicopter.angle = Math.atan2(Math.cos(state.time * 0.34) * 320 * 0.34, -Math.sin(state.time * 0.22) * 760 * 0.22);

      // Update particles, skids, floaters
      for (let i = state.particles.length - 1; i >= 0; i--) {
        const pt = state.particles[i];
        pt.life -= dt;
        if (pt.life <= 0) { state.particles.splice(i, 1); continue; }
        pt.x += pt.vx * dt; pt.y += pt.vy * dt;
        pt.vz -= pt.gravity * dt;
        pt.z = Math.max(0, pt.z + pt.vz * dt);
      }
      for (let i = state.skids.length - 1; i >= 0; i--) {
        state.skids[i].life -= dt;
        if (state.skids[i].life <= 0) state.skids.splice(i, 1);
      }
      for (let i = state.floaters.length - 1; i >= 0; i--) {
        const f = state.floaters[i];
        f.life -= dt;
        f.y -= 34 * dt;
        if (f.life <= 0) state.floaters.splice(i, 1);
      }

      // Smooth camera follow (slightly ahead in driving direction!)
      const lookX = p.inVehicle ? Math.cos(p.angle) * clamp(p.inVehicle.speed * 0.28, -40, 110) : 0;
      const lookY = p.inVehicle ? Math.sin(p.angle) * clamp(p.inVehicle.speed * 0.28, -40, 110) : 0;
      state.camX += (p.x + lookX - state.camX) * Math.min(1, dt * 6.5);
      state.camY += (p.y + lookY - state.camY) * Math.min(1, dt * 6.5);
    }

    // ===== RENDERERS =====
    function drawVehicle(ctx, v) {
      ctx.save();
      ctx.translate(v.x, v.y);

      // Ground shadow shrinks when airborne
      const sScale = clamp(1 - v.z / 300, 0.55, 1);
      ctx.save();
      ctx.translate(6 + v.z * 0.14, 10 + v.z * 0.25);
      ctx.rotate(v.angle);
      ctx.fillStyle = 'rgba(0,0,0,0.34)';
      roundRect(ctx, -v.spec.h / 2 * sScale, -v.spec.w / 2 * sScale, v.spec.h * sScale, v.spec.w * sScale, 10);
      ctx.fill();
      ctx.restore();

      ctx.translate(0, -v.z * 0.65);
      ctx.rotate(v.angle);

      const L = v.spec.h;
      const W = v.spec.w;

      // Wheels
      ctx.fillStyle = '#0e1116';
      if (v.type === 'bike') {
        roundRect(ctx, -L * 0.44, -4, 18, 8, 3); ctx.fill();
        roundRect(ctx, L * 0.24, -4, 18, 8, 3); ctx.fill();
      } else {
        [[-L * 0.3, -W * 0.52], [-L * 0.3, W * 0.36], [L * 0.16, -W * 0.52], [L * 0.16, W * 0.36]].forEach((wh) => {
          roundRect(ctx, wh[0], wh[1], 18, 7, 2); ctx.fill();
        });
      }

      // Body paint
      const grad = ctx.createLinearGradient(-L / 2, -W / 2, L / 2, W / 2);
      grad.addColorStop(0, v.flash > 0 ? '#fff5c0' : v.spec.color);
      grad.addColorStop(0.5, v.flash > 0 ? '#ffffff' : (v.type === 'supercar' ? '#ffd95a' : '#2a3347'));
      grad.addColorStop(1, v.flash > 0 ? '#ffe066' : v.spec.color);
      ctx.fillStyle = grad;
      roundRect(ctx, -L / 2, -W / 2, L, W, v.type === 'bike' ? 9 : 11);
      ctx.fill();
      ctx.lineWidth = 2;
      ctx.strokeStyle = v.spec.accent;
      ctx.stroke();

      if (v.type === 'bike') {
        // Bike seat + handlebars + rider Sheru silhouette if driven
        ctx.fillStyle = '#39d0ff';
        roundRect(ctx, L * 0.14, -W * 0.42, 7, W * 0.84, 3); ctx.fill();
        if (v === state.player.inVehicle) {
          ctx.fillStyle = '#ffffff';
          ctx.beginPath(); ctx.arc(-4, 0, 10, 0, Math.PI * 2); ctx.fill();
          ctx.fillStyle = '#111'; ctx.fillRect(1, -5, 4, 10);
        }
      } else {
        // Windshield & rear glass
        ctx.fillStyle = '#7ad4ff';
        ctx.globalAlpha = 0.65;
        roundRect(ctx, L * 0.04, -W * 0.38, 16, W * 0.76, 4); ctx.fill();
        roundRect(ctx, -L * 0.34, -W * 0.35, 11, W * 0.7, 3); ctx.fill();
        ctx.globalAlpha = 1;

        // Roof panel
        ctx.fillStyle = v.type === 'suv' ? '#1e2430' : (v.type === 'supercar' ? '#c8920a' : '#121824');
        roundRect(ctx, -L * 0.22, -W * 0.34, 24, W * 0.68, 5); ctx.fill();

        // Gold racing stripe on supercar
        if (v.type === 'supercar') {
          ctx.fillStyle = '#fff5c0';
          ctx.fillRect(-L * 0.45, -3, L * 0.9, 6);
        }
        // Headlights + Taillights
        ctx.fillStyle = '#fffbe0';
        ctx.fillRect(L / 2 - 4, -W * 0.38, 4, 9);
        ctx.fillRect(L / 2 - 4, W * 0.38 - 9, 4, 9);
        ctx.fillStyle = '#ff4757';
        ctx.fillRect(-L / 2, -W * 0.38, 3.5, 9);
        ctx.fillRect(-L / 2, W * 0.38 - 9, 3.5, 9);
      }
      ctx.restore();

      // Highlight prompt ring if player is nearby on foot
      if (v === state.nearbyVehicle && !state.player.inVehicle) {
        ctx.save();
        ctx.strokeStyle = '#ffd95a';
        ctx.lineWidth = 3;
        ctx.setLineDash([8, 6]);
        ctx.beginPath();
        ctx.arc(v.x, v.y, 48 + Math.sin(state.time * 7) * 4, 0, Math.PI * 2);
        ctx.stroke();
        ctx.restore();
      }
    }

    function drawSheru(ctx, p) {
      if (p.inVehicle) return;
      ctx.save();
      ctx.translate(p.x, p.y);

      // Ground shadow
      const shScale = clamp(1 - p.z / 260, 0.45, 1);
      ctx.fillStyle = 'rgba(0,0,0,0.34)';
      ctx.beginPath();
      ctx.ellipse(3, 10, 18 * shScale, 10 * shScale, 0, 0, Math.PI * 2);
      ctx.fill();

      ctx.translate(0, -p.z * 0.72);
      ctx.rotate(p.angle);

      const swing = Math.sin(p.walkPhase) * 9;
      const punchExt = p.punchTimer > 0 ? Math.sin((p.punchTimer / 0.28) * Math.PI) * 16 : 0;

      // White luxury shoes stepping
      ctx.fillStyle = '#f8f9fa';
      ctx.strokeStyle = '#ffd95a';
      ctx.lineWidth = 1.5;
      roundRect(ctx, -6 + swing, -12, 13, 7, 3); ctx.fill(); ctx.stroke();
      roundRect(ctx, -6 - swing, 5, 13, 7, 3); ctx.fill(); ctx.stroke();

      // Tailored pure-white 3-piece blazer torso
      ctx.fillStyle = '#ffffff';
      ctx.strokeStyle = '#d6d9df';
      ctx.lineWidth = 1.5;
      roundRect(ctx, -12, -16, 22, 32, 9);
      ctx.fill(); ctx.stroke();

      // Heavy layered gold chains glinting on chest
      ctx.strokeStyle = '#ffd95a';
      ctx.lineWidth = 2.4;
      ctx.beginPath(); ctx.arc(4, 0, 9, -1.0, 1.0); ctx.stroke();
      ctx.lineWidth = 1.5;
      ctx.beginPath(); ctx.arc(2, 0, 12, -0.8, 0.8); ctx.stroke();

      // Arms + punch / gun
      ctx.fillStyle = '#f5f6f8';
      roundRect(ctx, -2 + punchExt, 11, 16, 7, 3.5); ctx.fill();
      roundRect(ctx, -2 - swing * 0.5, -18, 16, 7, 3.5); ctx.fill();
      // Gold wristwatch
      ctx.fillStyle = '#ffd95a';
      ctx.fillRect(6 + punchExt, 11, 3, 7);

      // Compact tactical rifle silhouette
      ctx.fillStyle = '#1b2029';
      ctx.fillRect(10 - p.recoil, -15, 22, 5);
      if (p.muzzleTimer > 0) {
        const g = ctx.createRadialGradient(34, -12.5, 2, 34, -12.5, 18);
        g.addColorStop(0, '#fffbe0');
        g.addColorStop(0.45, '#ffbe2e');
        g.addColorStop(1, 'rgba(255,140,0,0)');
        ctx.fillStyle = g;
        ctx.beginPath(); ctx.arc(34, -12.5, 18, 0, Math.PI * 2); ctx.fill();
      }

      // Thick luxurious flowing WHITE lion mane
      ctx.fillStyle = '#f0efe9';
      for (let i = 0; i < 10; i++) {
        const a = (i / 10) * Math.PI * 2;
        ctx.beginPath();
        ctx.arc(Math.cos(a) * 10 - 2, Math.sin(a) * 10, 7.5, 0, Math.PI * 2);
        ctx.fill();
      }
      // Ivory white lion head
      ctx.fillStyle = '#fffdf8';
      ctx.beginPath(); ctx.arc(0, 0, 11.5, 0, Math.PI * 2); ctx.fill();
      // Lion ears
      ctx.fillStyle = '#edeae0';
      ctx.beginPath(); ctx.arc(-4, -11, 3.6, 0, Math.PI * 2); ctx.fill();
      ctx.beginPath(); ctx.arc(-4, 11, 3.6, 0, Math.PI * 2); ctx.fill();
      // Iconic black aviator sunglasses!
      ctx.fillStyle = '#0d1016';
      roundRect(ctx, 5, -8, 5, 7, 2); ctx.fill();
      roundRect(ctx, 5, 1, 5, 7, 2); ctx.fill();
      ctx.fillStyle = '#ffd95a';
      ctx.fillRect(7, -1, 1.5, 2);
      // White muzzle nose tip
      ctx.fillStyle = '#2d2520';
      ctx.beginPath(); ctx.arc(11, 0, 2.2, 0, Math.PI * 2); ctx.fill();

      ctx.restore();
    }

    function drawEnemy(ctx, e) {
      ctx.save();
      ctx.translate(e.x, e.y);

      ctx.fillStyle = 'rgba(0,0,0,0.3)';
      ctx.beginPath(); ctx.ellipse(2, 9, 16, 9, 0, 0, Math.PI * 2); ctx.fill();

      ctx.rotate(e.angle);
      const isTiger = e.type === 'tiger';
      // Black syndicate suit
      ctx.fillStyle = e.hitFlash > 0 ? '#fff3bf' : '#181c24';
      roundRect(ctx, -10, -14, 20, 28, 7);
      ctx.fill();
      // Crimson tie
      ctx.fillStyle = '#e03131';
      ctx.fillRect(5, -2.5, 7, 5);
      // Head
      ctx.fillStyle = e.hitFlash > 0 ? '#ffffff' : (isTiger ? '#e88b26' : '#101318');
      ctx.beginPath(); ctx.arc(0, 0, 10.5, 0, Math.PI * 2); ctx.fill();
      if (isTiger) {
        ctx.fillStyle = '#111';
        ctx.fillRect(-5, -8, 2.5, 16);
        ctx.fillRect(1, -9, 2, 18);
      }
      // Ears
      ctx.beginPath(); ctx.arc(-4, -9.5, 3, 0, Math.PI * 2); ctx.fill();
      ctx.beginPath(); ctx.arc(-4, 9.5, 3, 0, Math.PI * 2); ctx.fill();
      // Glowing eyes
      ctx.fillStyle = e.provoked ? '#ff4757' : '#ffd95a';
      ctx.fillRect(5, -5, 3, 2.5);
      ctx.fillRect(5, 2.5, 3, 2.5);
      ctx.restore();

      // Overhead health bar
      const bw = 46;
      ctx.fillStyle = 'rgba(8,10,16,0.88)';
      ctx.fillRect(e.x - bw / 2, e.y - 34, bw, 7);
      ctx.fillStyle = e.provoked ? '#ff4757' : '#e5a910';
      ctx.fillRect(e.x - bw / 2 + 1, e.y - 33, (bw - 2) * clamp(e.hp / e.maxHp, 0, 1), 5);
    }

    function drawBuilding(ctx, b) {
      // Drop shadow on ground
      ctx.fillStyle = 'rgba(0,0,0,0.28)';
      roundRect(ctx, b.x + 18, b.y + 24, b.w, b.h, 12);
      ctx.fill();

      // Front wall facade (2.5D south extrusion)
      ctx.fillStyle = b.wall;
      roundRect(ctx, b.x, b.y + 38, b.w, b.h - 38, 8);
      ctx.fill();

      // Roof top
      ctx.fillStyle = b.roof;
      roundRect(ctx, b.x, b.y, b.w, b.h - 46, 10);
      ctx.fill();
      ctx.lineWidth = 3;
      ctx.strokeStyle = b.trim;
      ctx.stroke();

      // Mansion golden columns & red carpet
      if (b.kind === 'mansion') {
        ctx.fillStyle = '#c92a2a';
        ctx.fillRect(b.x + b.w / 2 - 42, b.y + b.h - 48, 84, 52);
        ctx.fillStyle = '#ffd95a';
        for (let cx = b.x + 36; cx < b.x + b.w - 20; cx += 56) {
          ctx.fillRect(cx, b.y + b.h - 44, 12, 42);
        }
      }

      // Windows along roof band
      ctx.fillStyle = 'rgba(135, 212, 255, 0.55)';
      for (let wx = b.x + 28; wx < b.x + b.w - 42; wx += 44) {
        ctx.fillRect(wx, b.y + 26, 26, 22);
      }

      // Sign plate
      ctx.fillStyle = 'rgba(10,14,22,0.88)';
      roundRect(ctx, b.x + b.w / 2 - 108, b.y + b.h / 2 - 34, 216, 30, 8);
      ctx.fill();
      ctx.strokeStyle = b.trim;
      ctx.lineWidth = 1.6;
      ctx.stroke();
      ctx.fillStyle = b.trim;
      ctx.font = '800 12px system-ui, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(b.name, b.x + b.w / 2, b.y + b.h / 2 - 19);
    }

    function drawTree(ctx, tr) {
      const sway = Math.sin(state.time * 1.9 + tr.phase) * 3;
      ctx.fillStyle = 'rgba(0,0,0,0.22)';
      ctx.beginPath(); ctx.ellipse(tr.x + 8, tr.y + 10, tr.r * 0.95, tr.r * 0.72, 0, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = '#6c4d2d';
      ctx.beginPath(); ctx.arc(tr.x, tr.y, 7, 0, Math.PI * 2); ctx.fill();

      for (let i = 0; i < 6; i++) {
        const a = (i / 6) * Math.PI * 2 + sway * 0.04;
        ctx.save();
        ctx.translate(tr.x + sway * 0.5, tr.y);
        ctx.rotate(a);
        ctx.fillStyle = i % 2 === 0 ? '#2f9e44' : '#40c057';
        ctx.beginPath(); ctx.ellipse(tr.r * 0.58, 0, tr.r * 0.65, tr.r * 0.28, 0, 0, Math.PI * 2); ctx.fill();
        ctx.restore();
      }
      ctx.fillStyle = '#2b8a3e';
      ctx.beginPath(); ctx.arc(tr.x + sway * 0.5, tr.y, 6, 0, Math.PI * 2); ctx.fill();
    }

    function render(ctx, cw, ch) {
      // Bright sunny daytime sky/lawn base
      ctx.fillStyle = '#6ab04c';
      ctx.fillRect(0, 0, cw, ch);

      const sx = state.shake > 0.3 ? (Math.random() - 0.5) * state.shake * 2 : 0;
      const sy = state.shake > 0.3 ? (Math.random() - 0.5) * state.shake * 2 : 0;

      ctx.save();
      ctx.translate(Math.round(cw / 2 - state.camX + sx), Math.round(ch / 2 - state.camY + sy));

      // Sunlit grass texture grid
      ctx.fillStyle = '#73ba55';
      for (let gx = 0; gx < WORLD_W; gx += 180) {
        for (let gy = 0; gy < WORLD_H; gy += 180) {
          if (((gx + gy) / 180) % 2 === 0) ctx.fillRect(gx, gy, 180, 180);
        }
      }

      // Off-road rally dirt tracks
      for (const d of DIRT_ZONES) {
        ctx.fillStyle = '#c8a165';
        roundRect(ctx, d.x, d.y, d.w, d.h, d.r);
        ctx.fill();
        ctx.strokeStyle = '#9c7840';
        ctx.lineWidth = 6;
        ctx.stroke();
        ctx.strokeStyle = 'rgba(255,240,200,0.28)';
        ctx.setLineDash([18, 18]);
        roundRect(ctx, d.x + 28, d.y + 28, d.w - 56, d.h - 56, d.r * 0.7);
        ctx.stroke();
        ctx.setLineDash([]);
      }

      // Off-road jump ramps
      for (const r of RAMPS) {
        ctx.fillStyle = '#e5a910';
        roundRect(ctx, r.x, r.y, r.w, r.h, 6);
        ctx.fill();
        ctx.fillStyle = '#181d26';
        for (let sx2 = r.x + 12; sx2 < r.x + r.w - 10; sx2 += 24) {
          ctx.fillRect(sx2, r.y + 6, 12, r.h - 12);
        }
      }

      // Asphalt pitch roads + sidewalks
      ctx.fillStyle = '#d4d0c5';
      for (const ry of H_ROADS) ctx.fillRect(0, ry - ROAD_W / 2 - 16, WORLD_W, ROAD_W + 32);
      for (const rx of V_ROADS) ctx.fillRect(rx - ROAD_W / 2 - 16, 0, ROAD_W + 32, WORLD_H);

      ctx.fillStyle = '#2c313b';
      for (const ry of H_ROADS) ctx.fillRect(0, ry - ROAD_W / 2, WORLD_W, ROAD_W);
      for (const rx of V_ROADS) ctx.fillRect(rx - ROAD_W / 2, 0, ROAD_W, WORLD_H);

      // Dashed yellow road centerlines
      ctx.strokeStyle = '#ffd95a';
      ctx.lineWidth = 5;
      ctx.setLineDash([28, 24]);
      for (const ry of H_ROADS) {
        ctx.beginPath(); ctx.moveTo(0, ry); ctx.lineTo(WORLD_W, ry); ctx.stroke();
      }
      for (const rx of V_ROADS) {
        ctx.beginPath(); ctx.moveTo(rx, 0); ctx.lineTo(rx, WORLD_H); ctx.stroke();
      }
      ctx.setLineDash([]);

      // Drift tire skid marks
      for (const sk of state.skids) {
        ctx.save();
        ctx.translate(sk.x, sk.y);
        ctx.rotate(sk.angle);
        ctx.fillStyle = sk.color;
        ctx.globalAlpha = clamp(sk.life / 4.5, 0, 1);
        ctx.fillRect(-10, -14, 14, 5);
        ctx.fillRect(-10, 9, 14, 5);
        ctx.restore();
      }
      ctx.globalAlpha = 1;

      // Glowing interactive city zones
      for (const z of ZONES) {
        const pulse = 1 + Math.sin(state.time * 4) * 0.08;
        ctx.strokeStyle = z.color;
        ctx.lineWidth = 3.5;
        ctx.beginPath(); ctx.arc(z.x, z.y, z.r * pulse, 0, Math.PI * 2); ctx.stroke();
        ctx.fillStyle = z.color + '28';
        ctx.fill();
        ctx.fillStyle = '#111';
        roundRect(ctx, z.x - 86, z.y - 12, 172, 24, 10);
        ctx.fill();
        ctx.fillStyle = z.color;
        ctx.font = '800 10.5px system-ui, sans-serif';
        ctx.textAlign = 'center';
        ctx.textBaseline = 'middle';
        ctx.fillText(z.label, z.x, z.y);
      }

      // Cash & Diamond pickups
      for (const pk of state.pickups) {
        const bob = Math.sin(pk.bob) * 5;
        ctx.fillStyle = 'rgba(0,0,0,0.28)';
        ctx.beginPath(); ctx.ellipse(pk.x, pk.y + 8, 12, 6, 0, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#ffd95a';
        ctx.beginPath(); ctx.arc(pk.x, pk.y + bob, 13, 0, Math.PI * 2); ctx.fill();
        ctx.strokeStyle = '#fff'; ctx.lineWidth = 2; ctx.stroke();
        ctx.fillStyle = '#1a1101'; ctx.font = '900 12px system-ui'; ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
        ctx.fillText('₹', pk.x, pk.y + bob);
      }

      // Buildings
      for (const b of BUILDINGS) drawBuilding(ctx, b);

      // Vehicles
      for (const v of state.vehicles) drawVehicle(ctx, v);

      // Enemies
      for (const e of state.enemies) drawEnemy(ctx, e);

      // Sheru Bhai
      drawSheru(ctx, state.player);

      // Palm trees
      for (const tr of TREES) drawTree(ctx, tr);

      // Bullets / tracers
      for (const b of state.bullets) {
        ctx.strokeStyle = b.fromPlayer ? '#ffe066' : '#ff5959';
        ctx.lineWidth = b.fromPlayer ? 4 : 3.5;
        ctx.beginPath();
        ctx.moveTo(b.x, b.y);
        ctx.lineTo(b.x - b.vx * 0.032, b.y - b.vy * 0.032);
        ctx.stroke();
      }

      // Grenades arcing through air
      for (const g of state.grenades) {
        ctx.fillStyle = 'rgba(0,0,0,0.32)';
        ctx.beginPath(); ctx.arc(g.x, g.y, 6, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#2b303a';
        ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = 2;
        ctx.beginPath(); ctx.arc(g.x, g.y - g.z * 0.6, 8, 0, Math.PI * 2); ctx.fill(); ctx.stroke();
      }

      // Sparks & blast smoke
      for (const pt of state.particles) {
        const a = clamp(pt.life / pt.maxLife, 0, 1);
        ctx.globalAlpha = a;
        ctx.fillStyle = pt.color;
        ctx.beginPath();
        ctx.arc(pt.x, pt.y - pt.z * 0.45, pt.kind === 'smoke' ? pt.size * (1.35 - a * 0.4) : pt.size, 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.globalAlpha = 1;

      // Floating damage/loot popups
      ctx.font = '800 14px system-ui, sans-serif';
      ctx.textAlign = 'center';
      for (const f of state.floaters) {
        ctx.globalAlpha = clamp(f.life / f.maxLife, 0, 1);
        ctx.fillStyle = '#000'; ctx.fillText(f.text, f.x + 1, f.y + 1);
        ctx.fillStyle = f.color; ctx.fillText(f.text, f.x, f.y);
      }
      ctx.globalAlpha = 1;

      // Royal Helicopter flying overhead with spinning rotors + ground shadow!
      const h = state.helicopter;
      ctx.save();
      ctx.translate(h.x + 70, h.y + 95);
      ctx.rotate(h.angle);
      ctx.fillStyle = 'rgba(0,0,0,0.16)';
      ctx.beginPath(); ctx.ellipse(0, 0, 42, 16, 0, 0, Math.PI * 2); ctx.fill();
      ctx.restore();

      ctx.save();
      ctx.translate(h.x, h.y);
      ctx.rotate(h.angle);
      ctx.fillStyle = '#141923';
      roundRect(ctx, -38, -14, 56, 28, 12); ctx.fill();
      ctx.fillRect(-62, -4, 30, 8);
      ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = 2; ctx.stroke();
      ctx.rotate(h.rotor);
      ctx.strokeStyle = 'rgba(255,255,255,0.65)';
      ctx.lineWidth = 4;
      ctx.beginPath(); ctx.moveTo(-48, 0); ctx.lineTo(48, 0); ctx.moveTo(0, -48); ctx.lineTo(0, 48); ctx.stroke();
      ctx.restore();

      ctx.restore();

      // Subtle warm golden sunlight lens flare in upper-right corner
      const sg = ctx.createRadialGradient(cw * 0.88, ch * 0.08, 10, cw * 0.88, ch * 0.08, Math.max(cw, ch) * 0.36);
      sg.addColorStop(0, 'rgba(255, 240, 170, 0.28)');
      sg.addColorStop(1, 'rgba(255, 210, 80, 0)');
      ctx.fillStyle = sg;
      ctx.fillRect(0, 0, cw, ch);
    }

    function renderMiniMap(mctx, size) {
      mctx.clearRect(0, 0, size, size);
      mctx.fillStyle = '#112217';
      mctx.fillRect(0, 0, size, size);
      const sx = size / WORLD_W;
      const sy = size / WORLD_H;

      mctx.fillStyle = '#a07e4a';
      for (const d of DIRT_ZONES) mctx.fillRect(d.x * sx, d.y * sy, d.w * sx, d.h * sy);

      mctx.fillStyle = '#404856';
      for (const ry of H_ROADS) mctx.fillRect(0, (ry - ROAD_W / 2) * sy, size, ROAD_W * sy);
      for (const rx of V_ROADS) mctx.fillRect((rx - ROAD_W / 2) * sx, 0, ROAD_W * sx, size);

      mctx.fillStyle = '#ffd95a';
      for (const z of ZONES) {
        mctx.beginPath(); mctx.arc(z.x * sx, z.y * sy, 3.2, 0, Math.PI * 2); mctx.fill();
      }
      mctx.fillStyle = '#ff4757';
      for (const e of state.enemies) {
        if (e.hp > 0) mctx.fillRect(e.x * sx - 1.5, e.y * sy - 1.5, 3, 3);
      }
      mctx.fillStyle = '#39d0ff';
      mctx.beginPath(); mctx.arc(state.player.x * sx, state.player.y * sy, 3.8, 0, Math.PI * 2); mctx.fill();
    }

    // Seed world immediately
    spawnInitialFleet();
    seedEnemies();

    return {
      state,
      update,
      render,
      renderMiniMap,
      reset,
      startRescueWave,
      toggleVehicle,
      jump,
      punch,
      fireWeapon,
      throwGrenade,
      spawnPlayerVehicle
    };
  }

  window.SheruWorld = { createWorld };
})();
