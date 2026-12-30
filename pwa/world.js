/* Eye-Level Street-Perspective 2.5D/3D Action & Driving Engine for Sheru Bhai: Royal Empire */
(function () {
  'use strict';

  function clamp(v, a, b) { return v < a ? a : (v > b ? b : v); }
  function lerp(a, b, t) { return a + (b - a) * t; }

  const VEHICLE_DEFS = {
    royal_sedan: { key: 'sedan', name: 'SHERU 01 Sedan', plate: 'SHERU 01', body: '#12161f', trim: '#ffd95a', topSpeed: 280, hp: 140 },
    royal_suv: { key: 'suv', name: 'Black SUV (Thar)', plate: 'THAR 01', body: '#171b24', trim: '#ffd95a', topSpeed: 255, hp: 190 },
    golden_beast: { key: 'supercar', name: 'Golden Supercar', plate: 'GOLD 01', body: '#d89a0c', trim: '#fff3b8', topSpeed: 350, hp: 125 },
    royal_superbike: { key: 'bike', name: 'Royal Superbike', plate: 'BIKE 01', body: '#182334', trim: '#39d0ff', topSpeed: 325, hp: 95 },
    armored_boss: { key: 'suv', name: 'Armored Boss Limo', plate: 'BOSS 01', body: '#0d1016', trim: '#ffd95a', topSpeed: 265, hp: 220 }
  };

  function roundRect(ctx, x, y, w, h, r) {
    const rr = Math.min(r, Math.abs(w) / 2, Math.abs(h) / 2);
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
      scrollZ: 0,
      camX: 0,
      curve: 0,
      shake: 0,
      sprint: false,
      nitro: 100,
      speed: 0,          // world units/sec forward
      distance: 0,
      player: {
        laneX: 0,        // -1.25 .. +1.25 across wide asphalt road
        depthOffset: 0,  // -0.35 .. +0.75 forward/back on street
        z: 0,            // jump height
        vz: 0,
        hp: 100,
        maxHp: 100,
        walkPhase: 0,
        punchTimer: 0,
        fireCooldown: 0,
        muzzleTimer: 0,
        recoil: 0,
        inVehicle: false,
        vehicleId: 'royal_sedan',
        lean: 0,
        lookSide: 0
      },
      enemies: [],       // approaching face-to-face Black Panther & Tiger
      obstacles: [],     // rival cars / crates on road
      bullets: [],       // 3D bullets flying into/out of horizon
      grenades: [],      // lobbed grenades arcing forward
      pickups: [],       // cash & diamonds on street
      particles: [],     // sparks & blast smoke
      floaters: [],      // floating damage / loot popups
      props: [],         // roadside buildings, mansion, trees, streetlamps
      clouds: [],
      heli: { x: 0.34, y: 0.21, rotor: 0 },
      mission: { active: false, timeLeft: 105, kills: 0, targetKills: 10, wave: 1 },
      joyX: 0,
      joyY: 0,
      keys: {},
      spawnTimer: 1.4,
      obsTimer: 2.2
    };

    // Seed fluffy daytime clouds
    for (let i = 0; i < 6; i++) {
      state.clouds.push({ x: Math.random(), y: 0.06 + Math.random() * 0.22, s: 0.7 + Math.random() * 0.9, spd: 0.008 + Math.random() * 0.009 });
    }

    // Seed continuous roadside buildings, Sheru Mansion, Auction Hall, palms & lamps
    function seedProps() {
      state.props = [];
      const kinds = ['tower', 'mansion', 'palm', 'lamp', 'auction', 'palm', 'tower', 'garage', 'palm', 'lamp'];
      for (let i = 0; i < 24; i++) {
        const z = 1.0 + i * 1.15;
        state.props.push({ side: -1, z, kind: kinds[i % kinds.length], hue: i % 3 });
        state.props.push({ side: 1, z: z + 0.35, kind: kinds[(i + 2) % kinds.length], hue: (i + 1) % 3 });
      }
    }
    seedProps();

    function spawnEnemy(zDist, lane) {
      const isTiger = Math.random() < 0.46;
      const waveScale = state.mission.active ? (1 + (state.mission.wave - 1) * 0.25) : 1;
      const maxHp = Math.round((isTiger ? 115 : 80) * waveScale);
      state.enemies.push({
        type: isTiger ? 'tiger' : 'panther',
        name: isTiger ? 'Black Tiger' : 'Black Panther',
        x: lane !== undefined ? lane : (Math.random() - 0.5) * 1.75,
        z: zDist !== undefined ? zDist : 16 + Math.random() * 6,
        hp: maxHp,
        maxHp,
        speed: isTiger ? 1.55 : 1.95,
        fireCd: 1.5 + Math.random() * 1.6,
        walkPhase: Math.random() * 6,
        hitFlash: 0,
        stagger: 0
      });
    }

    function spawnObstacle(zDist) {
      const isCar = Math.random() < 0.65;
      const laneChoices = [-0.82, 0, 0.82];
      const lx = laneChoices[Math.floor(Math.random() * laneChoices.length)];
      state.obstacles.push({
        kind: isCar ? (Math.random() < 0.5 ? 'car' : 'suv') : 'crate',
        x: lx,
        z: zDist || 22,
        speed: isCar ? (2.2 + Math.random() * 1.8) : 0,
        color: isCar ? ['#1b2330', '#9f2a2a', '#243a5e', '#d89a0c'][Math.floor(Math.random() * 4)] : '#b07b3b',
        flash: 0
      });
    }

    // Seed initial enemies & traffic right down the sunny street!
    spawnEnemy(7.2, -0.45);
    spawnEnemy(10.5, 0.55);
    spawnEnemy(14.0, 0.0);
    spawnObstacle(12.2);

    // ===== 3D EYE-LEVEL PERSPECTIVE PROJECTION =====
    function makeProjector(cw, ch) {
      const horizonY = ch * 0.42;
      const vanishX = cw * 0.5 + state.curve * cw * 0.14 - state.camX * cw * 0.05;
      const roadBottomHalf = cw * 0.62;
      const fov = 1.45;
      return {
        horizonY,
        vanishX,
        roadBottomHalf,
        proj(wx, wz, wy) {
          const z = Math.max(0.18, wz);
          const scale = fov / (z + fov * 0.35);
          const curveShift = state.curve * Math.pow(z / 18, 2) * cw * 0.28;
          const sx = vanishX + (wx - state.camX * 0.55) * roadBottomHalf * scale + curveShift;
          const sy = horizonY + (ch - horizonY) * (1.08 * scale) - (wy || 0) * ch * 0.45 * scale;
          return { x: sx, y: sy, s: scale };
        }
      };
    }

    function spawnParticles(wx, wz, wy, count, color, spread, size, life, kind) {
      for (let i = 0; i < count; i++) {
        state.particles.push({
          x: wx, z: wz, y: wy,
          vx: (Math.random() - 0.5) * spread,
          vz: (Math.random() - 0.5) * spread * 1.4,
          vy: (kind === 'smoke' ? 0.35 : 0.6) * (0.3 + Math.random()),
          size: size * (0.7 + Math.random() * 0.6),
          color,
          life: life * (0.7 + Math.random() * 0.5),
          maxLife: life,
          kind: kind || 'spark'
        });
      }
    }

    function addFloater(wx, wz, wy, text, color) {
      state.floaters.push({ x: wx, z: wz, y: wy, text, color: color || '#ffd95a', life: 0.9, maxLife: 0.9 });
    }

    function damageEnemy(e, dmg, knockZ) {
      e.hp = Math.max(0, e.hp - dmg);
      e.hitFlash = 0.14;
      e.stagger = 0.22;
      e.z = Math.min(22, e.z + (knockZ || 0.7));
      spawnParticles(e.x, e.z, 0.42, 8, '#ffe066', 1.4, 5, 0.36, 'spark');
      addFloater(e.x, e.z, 0.78, '-' + dmg, '#ffd95a');
      if (e.hp <= 0) {
        spawnParticles(e.x, e.z, 0.35, 16, 'rgba(235,235,235,0.65)', 1.6, 22, 0.75, 'smoke');
        spawnParticles(e.x, e.z, 0.45, 14, '#ffd43b', 2.2, 6, 0.45, 'spark');
        const cash = e.type === 'tiger' ? 180 : 120;
        const dia = e.type === 'tiger' ? 15 : 8;
        state.pickups.push({ x: e.x, z: e.z, cashCr: cash, diamonds: dia, bob: 0 });
        state.mission.kills += 1;
        if (cb.onEnemyDefeated) cb.onEnemyDefeated(e, cash, dia);
        if (state.mission.active && state.mission.kills >= state.mission.targetKills) {
          state.mission.active = false;
          if (cb.onMissionComplete) cb.onMissionComplete(state.mission.wave);
        }
      }
    }

    // ===== PLAYER CONTROLS =====
    function reset() {
      state.player.laneX = 0;
      state.player.depthOffset = 0;
      state.player.z = 0; state.player.vz = 0;
      state.player.inVehicle = false;
      state.player.hp = state.player.maxHp;
      state.enemies = [];
      state.obstacles = [];
      state.bullets = [];
      state.grenades = [];
      state.pickups = [];
      state.particles = [];
      state.floaters = [];
      state.mission.active = false;
      spawnEnemy(7.5, -0.45);
      spawnEnemy(11.0, 0.52);
      spawnEnemy(14.5, 0.0);
    }

    function startRescueMission() {
      state.mission = { active: true, timeLeft: 105, kills: 0, targetKills: 8, wave: (state.mission.wave || 0) + 1 };
      state.player.inVehicle = false;
      state.player.hp = state.player.maxHp;
      state.enemies = [];
      spawnEnemy(6.5, -0.55);
      spawnEnemy(8.8, 0.55);
      spawnEnemy(11.5, 0.0);
      spawnEnemy(14.5, -0.3);
      addFloater(0, 3.2, 0.9, 'MISSION START: RESCUE WAVE!', '#ff6b6b');
    }

    function toggleVehicle(vehicleIdOpt) {
      if (vehicleIdOpt) state.player.vehicleId = vehicleIdOpt;
      state.player.inVehicle = !state.player.inVehicle;
      if (state.player.inVehicle) {
        state.nitro = Math.max(state.nitro, 60);
        state.speed = 6.5;
        spawnParticles(state.player.laneX, 1.4, 0.1, 10, '#ffd95a', 1.4, 6, 0.4, 'spark');
      } else {
        state.speed = 0;
      }
      const def = VEHICLE_DEFS[state.player.vehicleId] || VEHICLE_DEFS.royal_sedan;
      if (cb.onCarToggle) cb.onCarToggle(state.player.inVehicle, def.name);
      return state.player.inVehicle;
    }

    function setVehicleId(id) {
      if (VEHICLE_DEFS[id]) state.player.vehicleId = id;
    }

    function jump() {
      const p = state.player;
      if (p.z <= 0.01) {
        p.vz = p.inVehicle ? 1.85 : 2.55;
        spawnParticles(p.laneX, 1.25 - p.depthOffset * 0.4, 0.02, 7, 'rgba(255,245,215,0.6)', 0.9, 10, 0.35, 'smoke');
        return true;
      }
      return false;
    }

    function punch() {
      const p = state.player;
      if (p.inVehicle || p.punchTimer > 0.06) return false;
      p.punchTimer = 0.28;
      p.lookSide = 1;
      state.shake = Math.max(state.shake, 5.5);
      const hitZ = 1.65 - p.depthOffset * 0.5;
      spawnParticles(p.laneX, hitZ + 0.8, 0.45, 10, '#fff3bf', 1.2, 6, 0.26, 'spark');
      let hit = false;
      for (const e of state.enemies) {
        if (e.hp > 0 && Math.abs(e.x - p.laneX) < 0.72 && e.z < 5.6) {
          damageEnemy(e, 38 + (cb.getWeaponBonus ? cb.getWeaponBonus() : 0), 2.4);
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
      p.recoil = 1;
      p.lookSide = 1;
      state.shake = Math.max(state.shake, 3.8);

      const startZ = 1.45 - p.depthOffset * 0.4;
      // Soft auto-aim toward nearest approaching enemy along lane
      let aimX = p.laneX;
      let bestScore = 999;
      for (const e of state.enemies) {
        if (e.hp <= 0 || e.z < 1.0) continue;
        const sc = e.z * 0.6 + Math.abs(e.x - p.laneX) * 4;
        if (sc < bestScore && Math.abs(e.x - p.laneX) < 1.35) {
          bestScore = sc;
          aimX = e.x;
        }
      }
      const dx = aimX - p.laneX;
      state.bullets.push({
        x: p.laneX + 0.1,
        z: startZ,
        y: p.inVehicle ? 0.34 : 0.48 + p.z * 0.3,
        vx: dx * 2.1,
        vz: 24,
        fromPlayer: true,
        dmg: 24 + (cb.getWeaponBonus ? cb.getWeaponBonus() : 0),
        life: 0.9
      });
      spawnParticles(p.laneX + 0.1, startZ + 0.25, 0.48, 4, '#ffe066', 0.5, 5, 0.18, 'spark');
      return true;
    }

    function throwGrenade() {
      const p = state.player;
      state.grenades.push({
        x: p.laneX,
        z: 1.45 - p.depthOffset * 0.4,
        y: 0.52,
        vx: 0,
        vz: 11.5,
        vy: 1.55,
        fuse: 0.78
      });
      return true;
    }

    function explodeAt(wx, wz) {
      state.shake = Math.max(state.shake, 15);
      spawnParticles(wx, wz, 0.35, 28, '#ffd43b', 2.8, 12, 0.52, 'spark');
      spawnParticles(wx, wz, 0.4, 18, '#ff7b00', 2.4, 15, 0.44, 'spark');
      spawnParticles(wx, wz, 0.45, 22, 'rgba(225,225,225,0.62)', 2.1, 32, 0.95, 'smoke');
      for (const e of state.enemies) {
        if (e.hp > 0 && Math.abs(e.z - wz) < 5.5 && Math.abs(e.x - wx) < 1.8) {
          damageEnemy(e, 95 + (cb.getWeaponBonus ? cb.getWeaponBonus() * 2 : 0), 3.0);
        }
      }
      for (const ob of state.obstacles) {
        if (Math.abs(ob.z - wz) < 4.5 && Math.abs(ob.x - wx) < 1.4) {
          ob.flash = 0.25;
          ob.x += ob.x >= wx ? 0.65 : -0.65;
        }
      }
      if (cb.onExplosion) cb.onExplosion();
    }

    // ===== UPDATE =====
    function update(dt, opts) {
      if (opts && opts.paused) return;
      state.time += dt;
      state.shake *= Math.pow(0.025, dt);

      const p = state.player;
      if (p.fireCooldown > 0) p.fireCooldown -= dt;
      if (p.muzzleTimer > 0) p.muzzleTimer -= dt;
      if (p.recoil > 0) p.recoil = Math.max(0, p.recoil - dt * 8);
      if (p.punchTimer > 0) p.punchTimer = Math.max(0, p.punchTimer - dt);
      p.lookSide *= Math.pow(0.08, dt);

      // Combined joystick + keyboard input
      let ix = state.joyX;
      let iy = state.joyY;
      if (state.keys.left) ix -= 1;
      if (state.keys.right) ix += 1;
      if (state.keys.up) iy -= 1;
      if (state.keys.down) iy += 1;
      ix = clamp(ix, -1, 1);
      iy = clamp(iy, -1, 1);

      const boosting = !!(opts && opts.nitro) || !!state.keys.nitro;
      const gas = !!(opts && opts.gas);
      const brake = !!(opts && opts.brake);

      // Movement & forward scrolling speed
      if (p.inVehicle) {
        const def = VEHICLE_DEFS[p.vehicleId] || VEHICLE_DEFS.royal_sedan;
        const engBoost = 1 + ((cb.getEngineLevel ? cb.getEngineLevel() : 1) - 1) * 0.1;
        const boostActive = boosting && state.nitro > 4;
        if (boostActive) state.nitro = Math.max(0, state.nitro - 28 * dt);
        else state.nitro = Math.min(100, state.nitro + 12 * dt);

        const targetSpeed = brake ? 2.5 : ((gas || iy < -0.15 || boostActive) ? (boostActive ? 18.5 : 13.5) * engBoost * (def.topSpeed / 280) : 7.2);
        state.speed = lerp(state.speed, targetSpeed, Math.min(1, dt * 4.5));
        p.laneX = clamp(p.laneX + ix * 2.55 * dt, -1.08, 1.08);
        p.lean = lerp(p.lean, ix * 0.24, Math.min(1, dt * 9));

        if (boostActive) {
          spawnParticles(p.laneX - 0.14, 0.95, 0.14, 1, '#39d0ff', 0.12, 9, 0.18, 'spark');
          spawnParticles(p.laneX + 0.14, 0.95, 0.14, 1, '#ffe066', 0.12, 9, 0.18, 'spark');
        }
        if (Math.abs(ix) > 0.65 && state.speed > 9 && Math.random() < 0.5) {
          spawnParticles(p.laneX, 1.0, 0.04, 1, '#ffe066', 0.4, 4, 0.24, 'spark');
        }
      } else {
        const baseMove = state.sprint || boosting ? 6.8 : 3.2;
        const fwdInput = -iy; // push joystick UP = walk/sprint forward down street
        if (Math.abs(fwdInput) > 0.1) {
          state.speed = lerp(state.speed, fwdInput > 0 ? baseMove * fwdInput : -2.2, Math.min(1, dt * 7));
          p.depthOffset = clamp(p.depthOffset + fwdInput * 0.85 * dt, -0.25, 0.45);
          p.walkPhase += dt * (state.sprint ? 15 : 10);
        } else {
          state.speed = lerp(state.speed, state.sprint ? 2.4 : 0.0, Math.min(1, dt * 6));
          p.walkPhase += dt * (Math.abs(ix) > 0.1 ? 10 : 1.6);
        }
        p.laneX = clamp(p.laneX + ix * (state.sprint ? 2.15 : 1.6) * dt, -1.12, 1.12);
        p.lean = lerp(p.lean, ix * 0.12, Math.min(1, dt * 10));
      }

      // Smooth camera track + gentle sunny boulevard curve
      state.camX = lerp(state.camX, p.laneX * 0.65, Math.min(1, dt * 5.5));
      state.curve = Math.sin(state.time * 0.28) * 0.24;
      state.scrollZ += state.speed * dt;
      state.distance += Math.max(0, state.speed) * dt * 8;

      // Jump gravity
      if (p.z > 0 || p.vz > 0) {
        p.vz -= 6.8 * dt;
        p.z += p.vz * dt;
        if (p.z <= 0) {
          p.z = 0; p.vz = 0;
          spawnParticles(p.laneX, 1.25 - p.depthOffset * 0.4, 0.02, 7, 'rgba(240,232,205,0.55)', 0.8, 12, 0.3, 'smoke');
        }
      }

      // Recycle roadside buildings, mansion, trees & street lamps smoothly past camera!
      for (const pr of state.props) {
        pr.z -= state.speed * dt;
        if (pr.z < 0.15) pr.z += 27.6;
        if (pr.z > 27.8) pr.z -= 27.6;
      }

      // Clouds & helicopter patrol across bright sky
      for (const cl of state.clouds) {
        cl.x += cl.spd * dt;
        if (cl.x > 1.2) cl.x = -0.2;
      }
      state.heli.rotor += dt * 26;
      state.heli.x = 0.5 + Math.sin(state.time * 0.24) * 0.32;
      state.heli.y = 0.19 + Math.cos(state.time * 0.55) * 0.025;

      // Short Rescue Mission timer
      if (state.mission.active) {
        state.mission.timeLeft -= dt;
        if (state.mission.timeLeft <= 0) {
          state.mission.active = false;
          if (cb.onMissionFailed) cb.onMissionFailed('Time ran out!');
        }
      }

      // Spawn approaching enemies & street obstacles
      state.spawnTimer -= dt;
      if (state.spawnTimer <= 0 && state.enemies.length < (state.mission.active ? 5 : 4)) {
        state.spawnTimer = state.mission.active ? 1.8 : 2.9;
        spawnEnemy(17 + Math.random() * 5);
      }
      state.obsTimer -= dt;
      if (state.obsTimer <= 0 && state.obstacles.length < 3) {
        state.obsTimer = p.inVehicle ? 1.8 : 3.6;
        spawnObstacle(22);
      }

      const pZ = 1.45 - p.depthOffset * 0.4;

      // Update approaching enemies (Black Panther & Black Tiger)
      for (let i = state.enemies.length - 1; i >= 0; i--) {
        const e = state.enemies[i];
        if (e.hp <= 0) { state.enemies.splice(i, 1); continue; }
        if (e.hitFlash > 0) e.hitFlash -= dt;
        if (e.stagger > 0) e.stagger -= dt;

        e.walkPhase += dt * 8;
        if (e.stagger <= 0) {
          e.z -= (e.speed + Math.max(0, state.speed * 0.35)) * dt;
          e.x = lerp(e.x, p.laneX, Math.min(1, dt * 0.32));
        }

        // Ramming enemies with car or colliding on foot!
        if (e.z < pZ + 0.55 && e.z > pZ - 0.5 && Math.abs(e.x - p.laneX) < 0.42) {
          if (p.inVehicle && state.speed > 5) {
            damageEnemy(e, 140, 2.5);
            state.shake = Math.max(state.shake, 9);
            if (cb.onCrash) cb.onCrash();
          } else if (p.z < 0.25) {
            if (cb.onPlayerHit) cb.onPlayerHit(e.type === 'tiger' ? 9 : 6);
            e.z += 2.2;
            state.shake = Math.max(state.shake, 6);
          }
        }

        // Enemies shoot glowing tracers down the street at Sheru!
        e.fireCd -= dt;
        if (e.fireCd <= 0 && e.z > 3.2 && e.z < 15.5) {
          e.fireCd = e.type === 'tiger' ? 2.4 : 1.9;
          state.bullets.push({
            x: e.x, z: e.z - 0.25, y: 0.42,
            vx: (p.laneX - e.x) * 0.65,
            vz: -11.5,
            fromPlayer: false,
            dmg: e.type === 'tiger' ? 8 : 5,
            life: 1.5
          });
        }

        if (e.z < 0.25) state.enemies.splice(i, 1);
      }

      // Update oncoming traffic & obstacles
      for (let i = state.obstacles.length - 1; i >= 0; i--) {
        const ob = state.obstacles[i];
        if (ob.flash > 0) ob.flash -= dt;
        ob.z -= (ob.speed + state.speed * 0.8) * dt;
        if (ob.z < pZ + 0.48 && ob.z > pZ - 0.4 && Math.abs(ob.x - p.laneX) < 0.42 && p.z < 0.26) {
          ob.flash = 0.2;
          state.shake = Math.max(state.shake, 9);
          spawnParticles(ob.x, ob.z, 0.3, 12, '#ffe066', 1.8, 6, 0.35, 'spark');
          if (cb.onCrash) cb.onCrash();
          if (cb.onPlayerHit) cb.onPlayerHit(p.inVehicle ? 6 : 10);
          ob.x += ob.x >= p.laneX ? 0.9 : -0.9;
        }
        if (ob.z < 0.2) state.obstacles.splice(i, 1);
      }

      // Update 3D bullets
      for (let i = state.bullets.length - 1; i >= 0; i--) {
        const b = state.bullets[i];
        b.x += b.vx * dt;
        b.z += b.vz * dt;
        b.life -= dt;
        let hit = b.life <= 0 || b.z > 24 || b.z < 0.2;
        if (!hit && b.fromPlayer) {
          for (const e of state.enemies) {
            if (e.hp > 0 && Math.abs(e.z - b.z) < 0.85 && Math.abs(e.x - b.x) < 0.38) {
              damageEnemy(e, b.dmg, 0.8);
              if (cb.onHit) cb.onHit();
              hit = true; break;
            }
          }
        } else if (!hit && !b.fromPlayer) {
          if (Math.abs(b.z - pZ) < 0.55 && Math.abs(b.x - p.laneX) < (p.inVehicle ? 0.46 : 0.28) && p.z < 0.35) {
            if (cb.onPlayerHit) cb.onPlayerHit(p.inVehicle ? Math.max(1, Math.floor(b.dmg * 0.45)) : b.dmg);
            spawnParticles(p.laneX, pZ, 0.38, 6, '#ff922b', 0.9, 5, 0.25, 'spark');
            state.shake = Math.max(state.shake, 4.5);
            hit = true;
          }
        }
        if (hit) state.bullets.splice(i, 1);
      }

      // Update lobbed grenades
      for (let i = state.grenades.length - 1; i >= 0; i--) {
        const g = state.grenades[i];
        g.fuse -= dt;
        g.z += g.vz * dt;
        g.vy -= 4.2 * dt;
        g.y += g.vy * dt;
        if (g.y < 0.05) { g.y = 0.05; g.vy *= -0.4; g.vz *= 0.55; }
        if (g.fuse <= 0) {
          explodeAt(g.x, g.z);
          state.grenades.splice(i, 1);
        }
      }

      // Update cash/diamond pickups rolling toward player
      for (let i = state.pickups.length - 1; i >= 0; i--) {
        const pk = state.pickups[i];
        pk.bob += dt * 5;
        pk.z -= state.speed * dt * 0.65;
        if (Math.abs(pk.z - pZ) < 0.95 && Math.abs(pk.x - p.laneX) < 0.68) {
          addFloater(pk.x, pk.z, 0.5, '+₹' + pk.cashCr + ' Cr +' + pk.diamonds + '💎', '#69db7c');
          if (cb.onPickup) cb.onPickup(pk.cashCr, pk.diamonds);
          state.pickups.splice(i, 1);
        } else if (pk.z < 0.2) {
          state.pickups.splice(i, 1);
        }
      }

      // Update particles & floaters
      for (let i = state.particles.length - 1; i >= 0; i--) {
        const pt = state.particles[i];
        pt.life -= dt;
        if (pt.life <= 0) { state.particles.splice(i, 1); continue; }
        pt.x += pt.vx * dt; pt.z += pt.vz * dt; pt.y += pt.vy * dt;
        if (pt.kind === 'spark') pt.vy -= 2.2 * dt;
        if (pt.y < 0) pt.y = 0;
      }
      for (let i = state.floaters.length - 1; i >= 0; i--) {
        const f = state.floaters[i];
        f.life -= dt; f.y += 0.52 * dt;
        if (f.life <= 0) state.floaters.splice(i, 1);
      }
    }

    // ===== DRAWING HELPERS =====
    function drawRoadsideProp(ctx, pr, P) {
      const sideX = pr.side * 1.95;
      const base = P.proj(sideX, pr.z, 0);
      if (base.s <= 0.04 || base.y < P.horizonY - 20) return;
      const s = base.s;

      if (pr.kind === 'palm') {
        const h = 230 * s;
        // Shadow
        ctx.fillStyle = 'rgba(0,0,0,0.22)';
        ctx.beginPath(); ctx.ellipse(base.x - pr.side * 18 * s, base.y, 44 * s, 9 * s, 0, 0, Math.PI * 2); ctx.fill();
        // Curved trunk
        ctx.strokeStyle = '#6c492a';
        ctx.lineWidth = Math.max(2, 16 * s);
        ctx.beginPath();
        ctx.moveTo(base.x, base.y);
        ctx.quadraticCurveTo(base.x + pr.side * 12 * s, base.y - h * 0.55, base.x, base.y - h);
        ctx.stroke();
        // Lush palm fronds
        const sway = Math.sin(state.time * 2 + pr.z) * 5 * s;
        for (let i = 0; i < 6; i++) {
          const ang = (i / 6) * Math.PI * 2;
          ctx.fillStyle = i % 2 === 0 ? '#2b8a3e' : '#40c057';
          ctx.save();
          ctx.translate(base.x + sway, base.y - h);
          ctx.rotate(ang);
          ctx.beginPath(); ctx.ellipse(42 * s, 0, 52 * s, 14 * s, 0, 0, Math.PI * 2); ctx.fill();
          ctx.restore();
        }
        return;
      }

      if (pr.kind === 'lamp') {
        const h = 195 * s;
        ctx.strokeStyle = '#2b303a';
        ctx.lineWidth = Math.max(1.5, 6 * s);
        ctx.beginPath(); ctx.moveTo(base.x, base.y); ctx.lineTo(base.x, base.y - h); ctx.stroke();
        ctx.beginPath(); ctx.moveTo(base.x, base.y - h); ctx.lineTo(base.x - pr.side * 30 * s, base.y - h); ctx.stroke();
        ctx.fillStyle = '#fff5c0';
        ctx.beginPath(); ctx.arc(base.x - pr.side * 30 * s, base.y - h + 4 * s, Math.max(2, 9 * s), 0, Math.PI * 2); ctx.fill();
        return;
      }

      // 3D Extruded Building Facades (Mansion / Auction Hall / Garage / Towers)
      const bw = (pr.kind === 'mansion' || pr.kind === 'auction' ? 235 : 190) * s;
      const bh = (pr.kind === 'tower' ? 420 : (pr.kind === 'mansion' ? 280 : 250)) * s;
      const bx = pr.side < 0 ? base.x - bw : base.x;
      const by = base.y - bh;

      if (pr.kind === 'mansion') {
        ctx.fillStyle = '#f4ead2';
        ctx.fillRect(bx, by, bw, bh);
        ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = Math.max(1, 5 * s); ctx.strokeRect(bx, by, bw, bh);
        // Golden crown sign
        ctx.fillStyle = '#141820';
        ctx.fillRect(bx + bw * 0.12, by + bh * 0.14, bw * 0.76, bh * 0.22);
        ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = Math.max(1, 2.5 * s); ctx.strokeRect(bx + bw * 0.12, by + bh * 0.14, bw * 0.76, bh * 0.22);
        if (s > 0.22) {
          ctx.fillStyle = '#ffd95a';
          ctx.font = '900 ' + Math.max(7, Math.round(24 * s)) + 'px system-ui, sans-serif';
          ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
          ctx.fillText('SHERU BHAI', bx + bw * 0.5, by + bh * 0.25);
        }
        // Golden marble columns
        ctx.fillStyle = '#e5a910';
        for (let c = 0.12; c < 0.9; c += 0.24) {
          ctx.fillRect(bx + bw * c, by + bh * 0.42, bw * 0.08, bh * 0.58);
        }
        // Red carpet door
        ctx.fillStyle = '#c92a2a';
        ctx.fillRect(bx + bw * 0.38, by + bh * 0.65, bw * 0.24, bh * 0.35);
      } else if (pr.kind === 'auction') {
        ctx.fillStyle = '#1d2638';
        ctx.fillRect(bx, by, bw, bh);
        ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = Math.max(1, 4 * s); ctx.strokeRect(bx, by, bw, bh);
        if (s > 0.22) {
          ctx.fillStyle = '#ffd95a';
          ctx.font = '800 ' + Math.max(7, Math.round(20 * s)) + 'px system-ui, sans-serif';
          ctx.textAlign = 'center'; ctx.fillText('AUCTION HALL', bx + bw * 0.5, by + bh * 0.26);
        }
        ctx.fillStyle = '#39d0ff55';
        ctx.fillRect(bx + bw * 0.12, by + bh * 0.42, bw * 0.76, bh * 0.28);
      } else if (pr.kind === 'garage') {
        ctx.fillStyle = '#252e3f';
        ctx.fillRect(bx, by, bw, bh);
        ctx.strokeStyle = '#39d0ff'; ctx.lineWidth = Math.max(1, 3 * s); ctx.strokeRect(bx, by, bw, bh);
        if (s > 0.22) {
          ctx.fillStyle = '#39d0ff';
          ctx.font = '800 ' + Math.max(7, Math.round(18 * s)) + 'px system-ui, sans-serif';
          ctx.textAlign = 'center'; ctx.fillText('LUXURY GARAGE', bx + bw * 0.5, by + bh * 0.28);
        }
      } else {
        // Sunny reflective glass skyscraper
        const tones = ['#2e5278', '#3c6891', '#4d6f8a'];
        ctx.fillStyle = tones[pr.hue];
        ctx.fillRect(bx, by, bw, bh);
        ctx.fillStyle = '#ffd95a';
        ctx.fillRect(bx, by, bw, Math.max(2, 10 * s));
        ctx.fillStyle = 'rgba(180,235,255,0.42)';
        for (let r = 0.12; r < 0.9; r += 0.14) {
          for (let c = 0.1; c < 0.85; c += 0.22) {
            ctx.fillRect(bx + bw * c, by + bh * r, bw * 0.14, bh * 0.08);
          }
        }
      }
    }

    // Face-to-face approaching enemy (Black Panther / Black Tiger in black suit!)
    function drawEnemy3D(ctx, e, P) {
      const p = P.proj(e.x, e.z, 0);
      if (p.s <= 0.05) return;
      const s = p.s * 1.15;
      const stride = Math.sin(e.walkPhase) * 14 * s;
      const isTiger = e.type === 'tiger';

      ctx.save();
      ctx.translate(p.x, p.y);
      // Ground shadow
      ctx.fillStyle = 'rgba(0,0,0,0.34)';
      ctx.beginPath(); ctx.ellipse(0, 0, 32 * s, 9 * s, 0, 0, Math.PI * 2); ctx.fill();

      // Legs
      ctx.fillStyle = '#11151d';
      roundRect(ctx, -18 * s, -72 * s + stride * 0.4, 15 * s, 72 * s, 5 * s); ctx.fill();
      roundRect(ctx, 3 * s, -72 * s - stride * 0.4, 15 * s, 72 * s, 5 * s); ctx.fill();

      // Black tailored suit torso
      ctx.fillStyle = e.hitFlash > 0 ? '#fff5c0' : '#181c26';
      roundRect(ctx, -26 * s, -142 * s, 52 * s, 76 * s, 12 * s); ctx.fill();
      // White shirt V + crimson tie
      ctx.fillStyle = '#f8f9fa';
      ctx.beginPath(); ctx.moveTo(-9 * s, -140 * s); ctx.lineTo(9 * s, -140 * s); ctx.lineTo(0, -108 * s); ctx.closePath(); ctx.fill();
      ctx.fillStyle = '#e03131';
      ctx.fillRect(-3.5 * s, -138 * s, 7 * s, 32 * s);

      // Arms holding compact blaster forward
      ctx.fillStyle = '#181c26';
      roundRect(ctx, -38 * s, -134 * s, 14 * s, 52 * s, 6 * s); ctx.fill();
      roundRect(ctx, 24 * s, -134 * s, 14 * s, 52 * s, 6 * s); ctx.fill();
      ctx.fillStyle = '#333b4a';
      ctx.fillRect(-10 * s, -110 * s, 34 * s, 9 * s);

      // Panther / Tiger Head
      ctx.fillStyle = e.hitFlash > 0 ? '#ffffff' : (isTiger ? '#ea8c22' : '#0f1218');
      ctx.beginPath(); ctx.arc(0, -166 * s, 23 * s, 0, Math.PI * 2); ctx.fill();
      // Ears
      ctx.beginPath(); ctx.arc(-18 * s, -184 * s, 8 * s, 0, Math.PI * 2); ctx.fill();
      ctx.beginPath(); ctx.arc(18 * s, -184 * s, 8 * s, 0, Math.PI * 2); ctx.fill();
      if (isTiger) {
        ctx.fillStyle = '#111';
        ctx.fillRect(-20 * s, -172 * s, 10 * s, 4 * s);
        ctx.fillRect(10 * s, -172 * s, 10 * s, 4 * s);
        ctx.fillRect(-3 * s, -188 * s, 6 * s, 10 * s);
      }
      // Glowing eyes & muzzle
      ctx.fillStyle = '#ff4757';
      ctx.fillRect(-11 * s, -171 * s, 7 * s, 4 * s);
      ctx.fillRect(4 * s, -171 * s, 7 * s, 4 * s);
      ctx.fillStyle = isTiger ? '#fff3dc' : '#2a303c';
      ctx.beginPath(); ctx.ellipse(0, -157 * s, 9 * s, 6 * s, 0, 0, Math.PI * 2); ctx.fill();

      // Overhead Health Bar
      const bw = 66 * s;
      const bh = Math.max(4, 8 * s);
      ctx.fillStyle = 'rgba(8,10,16,0.9)';
      ctx.fillRect(-bw / 2, -214 * s, bw, bh);
      ctx.fillStyle = '#ff4757';
      ctx.fillRect(-bw / 2 + 1, -214 * s + 1, (bw - 2) * clamp(e.hp / e.maxHp, 0, 1), Math.max(2, bh - 2));
      ctx.restore();
    }

    // 3D Obstacle (Oncoming Car / SUV / Crate)
    function drawObstacle3D(ctx, ob, P) {
      const p = P.proj(ob.x, ob.z, 0);
      if (p.s <= 0.05) return;
      const s = p.s * 1.15;
      ctx.save();
      ctx.translate(p.x, p.y);
      ctx.fillStyle = 'rgba(0,0,0,0.32)';
      ctx.beginPath(); ctx.ellipse(0, 0, 52 * s, 11 * s, 0, 0, Math.PI * 2); ctx.fill();

      if (ob.kind === 'crate') {
        ctx.fillStyle = ob.flash > 0 ? '#fff3bf' : '#b88240';
        ctx.fillRect(-34 * s, -62 * s, 68 * s, 62 * s);
        ctx.strokeStyle = '#5c3c16'; ctx.lineWidth = Math.max(1, 3 * s); ctx.strokeRect(-34 * s, -62 * s, 68 * s, 62 * s);
      } else {
        const ch = ob.kind === 'suv' ? 92 * s : 68 * s;
        ctx.fillStyle = ob.flash > 0 ? '#ffffff' : ob.color;
        roundRect(ctx, -48 * s, -ch, 96 * s, ch - 8 * s, 12 * s); ctx.fill();
        ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = Math.max(1, 2 * s); ctx.stroke();
        // Windshield
        ctx.fillStyle = '#7ad4ffaa';
        roundRect(ctx, -38 * s, -ch + 8 * s, 76 * s, ch * 0.34, 6 * s); ctx.fill();
        // Headlights
        ctx.fillStyle = '#fffbe0';
        ctx.fillRect(-40 * s, -30 * s, 18 * s, 10 * s);
        ctx.fillRect(22 * s, -30 * s, 18 * s, 10 * s);
        // Wheels
        ctx.fillStyle = '#0e1116';
        ctx.fillRect(-44 * s, -16 * s, 18 * s, 18 * s);
        ctx.fillRect(26 * s, -16 * s, 18 * s, 18 * s);
      }
      ctx.restore();
    }

    // FULL-BODY STREET-LEVEL SHERU BHAI (Matches the 3 attached photos!)
    function drawSheruHero(ctx, P) {
      const p = state.player;
      const pZ = 1.45 - p.depthOffset * 0.4;
      const foot = P.proj(p.laneX, pZ, 0);
      const lift = p.z * P.proj(p.laneX, pZ, 0).s * 170;
      const s = clamp(foot.s * 1.25, 0.78, 1.38);

      // Ground shadow always on asphalt beneath Sheru!
      ctx.fillStyle = 'rgba(0,0,0,0.38)';
      ctx.beginPath();
      const shS = clamp(1 - p.z * 0.35, 0.45, 1);
      ctx.ellipse(foot.x, foot.y + 4, 48 * s * shS, 13 * s * shS, 0, 0, Math.PI * 2);
      ctx.fill();

      ctx.save();
      ctx.translate(foot.x, foot.y - lift);
      ctx.rotate(p.lean);

      if (p.inVehicle) {
        // REAR-VIEW 3D LUXURY VEHICLE ("SHERU 01" Sedan / Thar SUV / Golden Supercar / Superbike)
        const def = VEHICLE_DEFS[p.vehicleId] || VEHICLE_DEFS.royal_sedan;
        if (def.key === 'bike') {
          ctx.fillStyle = '#0d1016';
          roundRect(ctx, -16 * s, -54 * s, 32 * s, 54 * s, 12 * s); ctx.fill();
          ctx.fillStyle = '#182334';
          roundRect(ctx, -28 * s, -82 * s, 56 * s, 42 * s, 14 * s); ctx.fill();
          ctx.strokeStyle = '#39d0ff'; ctx.lineWidth = 3; ctx.stroke();
          // Sheru rider silhouette on bike!
          ctx.fillStyle = '#fff';
          roundRect(ctx, -24 * s, -158 * s, 48 * s, 80 * s, 14 * s); ctx.fill();
          ctx.fillStyle = '#f2f0ea';
          ctx.beginPath(); ctx.arc(0, -182 * s, 28 * s, 0, Math.PI * 2); ctx.fill();
          ctx.fillStyle = '#0d1016'; ctx.fillRect(-14 * s, -186 * s, 28 * s, 7 * s);
        } else {
          const h = def.key === 'suv' ? 130 * s : 96 * s;
          // Tires
          ctx.fillStyle = '#0b0d12';
          roundRect(ctx, -78 * s, -34 * s, 28 * s, 34 * s, 6 * s); ctx.fill();
          roundRect(ctx, 50 * s, -34 * s, 28 * s, 34 * s, 6 * s); ctx.fill();
          // Main chassis
          const cg = ctx.createLinearGradient(-84 * s, -h, 84 * s, 0);
          cg.addColorStop(0, def.body);
          cg.addColorStop(0.5, def.key === 'supercar' ? '#ffd95a' : '#262e3d');
          cg.addColorStop(1, def.body);
          ctx.fillStyle = cg;
          roundRect(ctx, -84 * s, -h, 168 * s, h - 10 * s, 16 * s); ctx.fill();
          ctx.strokeStyle = def.trim; ctx.lineWidth = 2.5; ctx.stroke();
          // Rear windshield
          ctx.fillStyle = '#4f7a9e';
          roundRect(ctx, -64 * s, -h + 10 * s, 128 * s, h * 0.34, 8 * s); ctx.fill();
          // Glowing red taillights
          ctx.fillStyle = '#ff3b4e';
          roundRect(ctx, -76 * s, -h * 0.48, 36 * s, 14 * s, 4 * s); ctx.fill();
          roundRect(ctx, 40 * s, -h * 0.48, 36 * s, 14 * s, 4 * s); ctx.fill();
          // Luxury License Plate ("SHERU 01")
          ctx.fillStyle = '#fff9e6';
          ctx.fillRect(-32 * s, -h * 0.46, 64 * s, 18 * s);
          ctx.fillStyle = '#111';
          ctx.font = '900 ' + Math.round(10 * s) + 'px system-ui, sans-serif';
          ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
          ctx.fillText(def.plate, 0, -h * 0.46 + 9 * s);
          // Spare wheel on Thar-style SUV
          if (def.key === 'suv') {
            ctx.fillStyle = '#11151d';
            ctx.beginPath(); ctx.arc(0, -h * 0.46, 28 * s, 0, Math.PI * 2); ctx.fill();
            ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = 2; ctx.stroke();
          }
          // Dual chrome exhaust tips
          ctx.fillStyle = '#d0d7de';
          ctx.beginPath(); ctx.arc(-52 * s, -16 * s, 6 * s, 0, Math.PI * 2); ctx.fill();
          ctx.beginPath(); ctx.arc(52 * s, -16 * s, 6 * s, 0, Math.PI * 2); ctx.fill();
        }
        ctx.restore();
        return;
      }

      // ON-FOOT FULL-BODY SHERU BHAI (Over-the-shoulder white suit + flowing white lion mane!)
      const stride = Math.sin(p.walkPhase) * (state.speed > 1.5 ? 16 : 6) * s;
      const punchLift = p.punchTimer > 0 ? Math.sin((p.punchTimer / 0.28) * Math.PI) * 32 * s : 0;

      // White luxury shoes with gold sole trim
      ctx.fillStyle = '#fff';
      roundRect(ctx, -26 * s, -12 * s + stride * 0.35, 22 * s, 13 * s, 5 * s); ctx.fill();
      ctx.fillStyle = '#ffd95a'; ctx.fillRect(-26 * s, -3 * s + stride * 0.35, 22 * s, 4 * s);
      ctx.fillStyle = '#fff';
      roundRect(ctx, 4 * s, -12 * s - stride * 0.35, 22 * s, 13 * s, 5 * s); ctx.fill();
      ctx.fillStyle = '#ffd95a'; ctx.fillRect(4 * s, -3 * s - stride * 0.35, 22 * s, 4 * s);

      // Tailored pure-white trousers
      ctx.fillStyle = '#f2f3f6';
      roundRect(ctx, -24 * s, -96 * s + stride * 0.25, 20 * s, 88 * s, 8 * s); ctx.fill();
      roundRect(ctx, 4 * s, -96 * s - stride * 0.25, 20 * s, 88 * s, 8 * s); ctx.fill();

      // White blazer coattail sway + torso
      const tailSway = Math.sin(p.walkPhase) * 6 * s;
      ctx.fillStyle = '#ffffff';
      ctx.strokeStyle = '#d3d7df'; ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.moveTo(-36 * s, -172 * s);
      ctx.lineTo(36 * s, -172 * s);
      ctx.lineTo(30 * s + tailSway, -88 * s);
      ctx.lineTo(-30 * s + tailSway, -88 * s);
      ctx.closePath();
      ctx.fill(); ctx.stroke();

      // Center seam + gold chain collar peek
      ctx.strokeStyle = '#c8cdd6'; ctx.lineWidth = 1.6;
      ctx.beginPath(); ctx.moveTo(0, -172 * s); ctx.lineTo(0, -92 * s); ctx.stroke();
      ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = 3 * s;
      ctx.beginPath(); ctx.arc(0, -168 * s, 18 * s, 0.2, Math.PI - 0.2); ctx.stroke();

      // Right arm firing tactical rifle / punching + gold wristwatch
      ctx.fillStyle = '#f7f8fb';
      roundRect(ctx, 28 * s, -166 * s - punchLift * 0.4, 16 * s, 60 * s, 7 * s); ctx.fill();
      roundRect(ctx, -44 * s, -166 * s + stride * 0.2, 16 * s, 60 * s, 7 * s); ctx.fill();
      ctx.fillStyle = '#ffd95a';
      ctx.fillRect(28 * s, -122 * s - punchLift * 0.4, 16 * s, 6 * s);

      // Rifle pointing straight ahead down the street
      ctx.fillStyle = '#181c24';
      ctx.fillRect(22 * s, -158 * s + p.recoil * 6 * s, 9 * s, 32 * s);
      if (p.muzzleTimer > 0) {
        const mx = 26 * s, my = -168 * s;
        const mg = ctx.createRadialGradient(mx, my, 2, mx, my, 38 * s);
        mg.addColorStop(0, '#fffbe0');
        mg.addColorStop(0.45, '#ffbe2e');
        mg.addColorStop(1, 'rgba(255,140,0,0)');
        ctx.fillStyle = mg;
        ctx.beginPath(); ctx.arc(mx, my, 38 * s, 0, Math.PI * 2); ctx.fill();
      }

      // LUXURIOUS VOLUMINOUS WHITE & SILVER-WHITE LION MANE
      ctx.fillStyle = '#ece9e0';
      for (let i = 0; i < 12; i++) {
        const a = (i / 12) * Math.PI * 2;
        ctx.beginPath();
        ctx.arc(Math.cos(a) * 26 * s, -198 * s + Math.sin(a) * 24 * s, 16 * s, 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.fillStyle = '#fcfbf7';
      ctx.beginPath(); ctx.arc(0, -198 * s, 26 * s, 0, Math.PI * 2); ctx.fill();
      // White lion ears
      ctx.fillStyle = '#f2efe6';
      ctx.beginPath(); ctx.arc(-20 * s, -220 * s, 8 * s, 0, Math.PI * 2); ctx.fill();
      ctx.beginPath(); ctx.arc(20 * s, -220 * s, 8 * s, 0, Math.PI * 2); ctx.fill();

      // Subtle side-profile aviator sunglasses peek when turning/firing
      if (p.lookSide > 0.25 || Math.abs(p.lean) > 0.04) {
        const shift = p.lookSide * 14 * s + p.lean * 60 * s;
        ctx.fillStyle = '#0d1016';
        roundRect(ctx, shift - 8 * s, -206 * s, 16 * s, 10 * s, 3 * s); ctx.fill();
        ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = 1.5; ctx.stroke();
      }

      ctx.restore();
    }

    // ===== MAIN EYE-LEVEL RENDER =====
    function render(ctx, cw, ch) {
      const P = makeProjector(cw, ch);
      const sx = state.shake > 0.3 ? (Math.random() - 0.5) * state.shake * 2 : 0;
      const sy = state.shake > 0.3 ? (Math.random() - 0.5) * state.shake * 2 : 0;

      ctx.save();
      ctx.translate(sx, sy);

      // 1. Bright Sunny Daytime Sky Gradient
      const sky = ctx.createLinearGradient(0, 0, 0, P.horizonY);
      sky.addColorStop(0, '#1e88e5');
      sky.addColorStop(0.58, '#64b5f6');
      sky.addColorStop(1, '#fff3cd');
      ctx.fillStyle = sky;
      ctx.fillRect(-30, -30, cw + 60, P.horizonY + 35);

      // Radiant Sun
      const sunX = cw * 0.78, sunY = ch * 0.14;
      const sg = ctx.createRadialGradient(sunX, sunY, 8, sunX, sunY, cw * 0.28);
      sg.addColorStop(0, '#fffce0');
      sg.addColorStop(0.2, 'rgba(255,232,140,0.85)');
      sg.addColorStop(1, 'rgba(255,210,80,0)');
      ctx.fillStyle = sg;
      ctx.fillRect(0, 0, cw, P.horizonY + 20);

      // Drifting white clouds
      ctx.fillStyle = 'rgba(255,255,255,0.88)';
      for (const cl of state.clouds) {
        const cx = cl.x * cw, cy = cl.y * ch, cs = 28 * cl.s;
        ctx.beginPath();
        ctx.arc(cx, cy, cs, 0, Math.PI * 2);
        ctx.arc(cx + cs * 0.9, cy - cs * 0.25, cs * 0.85, 0, Math.PI * 2);
        ctx.arc(cx - cs * 0.9, cy + cs * 0.1, cs * 0.72, 0, Math.PI * 2);
        ctx.fill();
      }

      // Distant city skyline silhouette along horizon
      ctx.fillStyle = '#5c7fa3';
      for (let i = 0; i < 14; i++) {
        const bx = (i / 14) * cw - 10;
        const bw = cw / 13;
        const bh = 38 + ((i * 37) % 62);
        ctx.fillRect(bx, P.horizonY - bh, bw, bh + 4);
      }

      // Hovering Black Helicopter in daytime sky!
      const hx = state.heli.x * cw, hy = state.heli.y * ch;
      ctx.save();
      ctx.translate(hx, hy);
      ctx.fillStyle = '#151923';
      roundRect(ctx, -26, -10, 42, 20, 9); ctx.fill();
      ctx.fillRect(-46, -3, 24, 6);
      ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = 1.5; ctx.stroke();
      const bladeW = Math.abs(Math.sin(state.heli.rotor)) * 44 + 8;
      ctx.strokeStyle = 'rgba(255,255,255,0.72)'; ctx.lineWidth = 3;
      ctx.beginPath(); ctx.moveTo(-bladeW, -13); ctx.lineTo(bladeW, -13); ctx.stroke();
      ctx.restore();

      // 2. Ground Plane (Sunny green lawns + 3D perspective pitch road)
      const ground = ctx.createLinearGradient(0, P.horizonY, 0, ch);
      ground.addColorStop(0, '#55a630');
      ground.addColorStop(1, '#38761d');
      ctx.fillStyle = ground;
      ctx.fillRect(-30, P.horizonY, cw + 60, ch - P.horizonY + 40);

      // Draw segmented perspective asphalt road (gives crisp speed sensation!)
      const segCount = 26;
      const offset = ((state.scrollZ % 1) + 1) % 1;
      for (let i = segCount; i >= 0; i--) {
        const z1 = 0.25 + i * 1.05 - offset;
        const z2 = z1 + 1.08;
        if (z2 < 0.2) continue;
        const alt = (Math.floor(i + Math.floor(state.scrollZ)) % 2 === 0);

        const l1 = P.proj(-1.5, z1, 0), r1 = P.proj(1.5, z1, 0);
        const l2 = P.proj(-1.5, z2, 0), r2 = P.proj(1.5, z2, 0);

        // Sidewalks
        const sl1 = P.proj(-1.95, z1, 0), sr1 = P.proj(1.95, z1, 0);
        const sl2 = P.proj(-1.95, z2, 0), sr2 = P.proj(1.95, z2, 0);
        ctx.fillStyle = alt ? '#e8e0cf' : '#d5ccb8';
        ctx.beginPath(); ctx.moveTo(sl1.x, sl1.y); ctx.lineTo(l1.x, l1.y); ctx.lineTo(l2.x, l2.y); ctx.lineTo(sl2.x, sl2.y); ctx.closePath(); ctx.fill();
        ctx.beginPath(); ctx.moveTo(r1.x, r1.y); ctx.lineTo(sr1.x, sr1.y); ctx.lineTo(sr2.x, sr2.y); ctx.lineTo(r2.x, r2.y); ctx.closePath(); ctx.fill();

        // Asphalt pitch road
        ctx.fillStyle = alt ? '#2e333d' : '#242933';
        ctx.beginPath(); ctx.moveTo(l1.x, l1.y); ctx.lineTo(r1.x, r1.y); ctx.lineTo(r2.x, r2.y); ctx.lineTo(l2.x, l2.y); ctx.closePath(); ctx.fill();

        // Golden curb trim
        ctx.strokeStyle = alt ? '#ffd95a' : '#d6c89c';
        ctx.lineWidth = Math.max(1, 3 * l1.s);
        ctx.beginPath(); ctx.moveTo(l1.x, l1.y); ctx.lineTo(l2.x, l2.y); ctx.stroke();
        ctx.beginPath(); ctx.moveTo(r1.x, r1.y); ctx.lineTo(r2.x, r2.y); ctx.stroke();

        // Dashed yellow center & lane lines
        if (alt) {
          [-0.5, 0.5].forEach((lx) => {
            const c1 = P.proj(lx, z1, 0), c2 = P.proj(lx, z2, 0);
            ctx.strokeStyle = 'rgba(255,217,90,0.8)';
            ctx.lineWidth = Math.max(1, 4.5 * c1.s);
            ctx.beginPath(); ctx.moveTo(c1.x, c1.y); ctx.lineTo(c2.x, c2.y); ctx.stroke();
          });
        }
      }

      // 3. Depth-sorted Roadside Buildings, Mansion, Palms & Lamps (far -> near)
      const sortedProps = state.props.slice().sort((a, b) => b.z - a.z);
      for (const pr of sortedProps) drawRoadsideProp(ctx, pr, P);

      // 4. Depth-sorted Road Entities (Obstacles, Enemies, Pickups)
      const drawList = [];
      for (const ob of state.obstacles) drawList.push({ z: ob.z, fn: () => drawObstacle3D(ctx, ob, P) });
      for (const e of state.enemies) drawList.push({ z: e.z, fn: () => drawEnemy3D(ctx, e, P) });
      for (const pk of state.pickups) {
        drawList.push({
          z: pk.z,
          fn: () => {
            const pp = P.proj(pk.x, pk.z, 0.16 + Math.sin(pk.bob) * 0.08);
            const r = Math.max(5, 22 * pp.s);
            ctx.fillStyle = '#ffd95a';
            ctx.beginPath(); ctx.arc(pp.x, pp.y, r, 0, Math.PI * 2); ctx.fill();
            ctx.strokeStyle = '#fff'; ctx.lineWidth = 2; ctx.stroke();
            ctx.fillStyle = '#140e02'; ctx.font = '900 ' + Math.round(r * 1.1) + 'px system-ui';
            ctx.textAlign = 'center'; ctx.textBaseline = 'middle'; ctx.fillText('₹', pp.x, pp.y);
          }
        });
      }
      drawList.sort((a, b) => b.z - a.z);
      for (const item of drawList) item.fn();

      // 5. 3D Bullet Tracers & Grenades
      for (const b of state.bullets) {
        const bp = P.proj(b.x, b.z, b.y);
        const tail = P.proj(b.x - b.vx * 0.04, b.z - b.vz * 0.04, b.y);
        ctx.strokeStyle = b.fromPlayer ? '#ffe066' : '#ff4757';
        ctx.lineWidth = Math.max(2, 6 * bp.s);
        ctx.beginPath(); ctx.moveTo(tail.x, tail.y); ctx.lineTo(bp.x, bp.y); ctx.stroke();
      }
      for (const g of state.grenades) {
        const gp = P.proj(g.x, g.z, g.y);
        const sh = P.proj(g.x, g.z, 0);
        ctx.fillStyle = 'rgba(0,0,0,0.3)';
        ctx.beginPath(); ctx.ellipse(sh.x, sh.y, 12 * sh.s, 4 * sh.s, 0, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = '#242933'; ctx.strokeStyle = '#ffd95a'; ctx.lineWidth = 2;
        ctx.beginPath(); ctx.arc(gp.x, gp.y, Math.max(4, 14 * gp.s), 0, Math.PI * 2); ctx.fill(); ctx.stroke();
      }

      // 6. Full-Body Street-Level Sheru Bhai (or SHERU 01 Car / Bike!)
      drawSheruHero(ctx, P);

      // 7. Sparks, Blast Smoke & Floating Damage Numbers
      for (const pt of state.particles) {
        const pp = P.proj(pt.x, pt.z, pt.y);
        ctx.globalAlpha = clamp(pt.life / pt.maxLife, 0, 1);
        ctx.fillStyle = pt.color;
        ctx.beginPath();
        ctx.arc(pp.x, pp.y, Math.max(1.5, pt.size * pp.s * 1.6), 0, Math.PI * 2);
        ctx.fill();
      }
      ctx.globalAlpha = 1;

      ctx.textAlign = 'center';
      for (const f of state.floaters) {
        const fp = P.proj(f.x, f.z, f.y);
        ctx.globalAlpha = clamp(f.life / f.maxLife, 0, 1);
        ctx.font = '900 ' + Math.max(12, Math.round(20 * clamp(fp.s, 0.7, 1.3))) + 'px system-ui, sans-serif';
        ctx.fillStyle = '#000'; ctx.fillText(f.text, fp.x + 1, fp.y + 1);
        ctx.fillStyle = f.color; ctx.fillText(f.text, fp.x, fp.y);
      }
      ctx.globalAlpha = 1;

      ctx.restore();
    }

    function renderMiniMap(mctx, size) {
      mctx.clearRect(0, 0, size, size);
      mctx.fillStyle = '#183321';
      mctx.fillRect(0, 0, size, size);
      // Straight boulevard road stripe
      mctx.fillStyle = '#383e4b';
      mctx.fillRect(size * 0.28, 0, size * 0.44, size);
      mctx.strokeStyle = '#ffd95a';
      mctx.setLineDash([4, 4]);
      mctx.beginPath(); mctx.moveTo(size * 0.5, 0); mctx.lineTo(size * 0.5, size); mctx.stroke();
      mctx.setLineDash([]);

      // Approaching enemies ahead
      mctx.fillStyle = '#ff4757';
      for (const e of state.enemies) {
        if (e.hp <= 0) continue;
        const mx = size * (0.5 + e.x * 0.16);
        const my = size * clamp(0.84 - (e.z / 20) * 0.8, 0.08, 0.88);
        mctx.beginPath(); mctx.arc(mx, my, 3.2, 0, Math.PI * 2); mctx.fill();
      }
      // Sheru player dot near bottom looking ahead
      mctx.fillStyle = '#39d0ff';
      mctx.beginPath(); mctx.arc(size * (0.5 + state.player.laneX * 0.16), size * 0.84, 4.2, 0, Math.PI * 2); mctx.fill();
    }

    return {
      state, update, render, renderMiniMap,
      reset, startRescueMission, toggleVehicle, setVehicleId,
      jump, punch, fireWeapon, throwGrenade
    };
  }

  window.SheruWorld = { createWorld };
})();
