/* Sheru Bhai: Royal Empire — Standalone Web/PWA Engine (zero build step, zero external deps) */
(function () {
  'use strict';

  const SAVE_KEY = 'sheru_royal_empire_pwa_v1';
  const DATA = window.SHERU_DATA;
  const SFX = window.SheruAudio;

  const DEFAULT_SAVE = {
    cashCr: 2500,
    diamonds: 250,
    rep: 620,
    hpMax: 100,
    ownedVehicles: ['royal_suv', 'royal_sedan'],
    selectedVehicle: 'royal_sedan',
    upgrades: { engine: 1, armor: 1, weapon: 1 },
    completedMissions: [],
    lastDailyDate: '',
    streak: 0,
    sfx: true,
    subtitles: true,
    tts: false
  };

  function loadSave() {
    try {
      const raw = localStorage.getItem(SAVE_KEY);
      if (!raw) return Object.assign({}, DEFAULT_SAVE, { upgrades: Object.assign({}, DEFAULT_SAVE.upgrades), ownedVehicles: DEFAULT_SAVE.ownedVehicles.slice(), completedMissions: [] });
      const parsed = JSON.parse(raw);
      return Object.assign({}, DEFAULT_SAVE, parsed, {
        upgrades: Object.assign({}, DEFAULT_SAVE.upgrades, parsed.upgrades || {}),
        ownedVehicles: Array.isArray(parsed.ownedVehicles) ? parsed.ownedVehicles : DEFAULT_SAVE.ownedVehicles.slice(),
        completedMissions: Array.isArray(parsed.completedMissions) ? parsed.completedMissions : []
      });
    } catch (e) {
      return Object.assign({}, DEFAULT_SAVE, { upgrades: Object.assign({}, DEFAULT_SAVE.upgrades), ownedVehicles: DEFAULT_SAVE.ownedVehicles.slice(), completedMissions: [] });
    }
  }

  let save = loadSave();
  function persist() {
    try { localStorage.setItem(SAVE_KEY, JSON.stringify(save)); } catch (e) {}
  }

  // ===== GLOBAL RUNTIME STATE =====
  let currentScreen = 'lobby';
  let playerHp = save.hpMax;
  let grenades = 5;
  let aimActive = false;
  let sprintActive = false;
  let joyX = 0, joyY = 0;
  let fireHoldTimer = null;
  let shakeAmp = 0;
  let shayariTimer = null;
  let toastTimer = null;
  let paused = false;

  // Action mission state
  let activeMission = DATA.missions[0];
  let actionWave = 1;
  let actionTimeLeft = 120;
  let actionRunning = false;
  let actionTickAcc = 0;
  let enemyFireAcc = 0;
  let targetedIdx = 0;
  let enemies = [];

  // Drive state
  let driveSpeed = 0;
  let driveNitro = 100;
  let driveDist = 0;
  let driveSteer = 0;
  let driveInput = { gas: false, brake: false, left: false, right: false, nitro: false };
  let driveCheckpoint = 1;
  let driveRevAcc = 0;

  // Auction state
  let lotIdx = 0;
  let aucCurrentBid = 200;
  let aucLeader = 'Opening Bid';
  let aucPlayerLeads = false;
  let aucTimer = 12.0;
  let aucRivalCooldown = 2.6;
  let aucActive = false;
  let aucLog = [];

  // Canvas VFX state
  const canvas = document.getElementById('vfx-canvas');
  const ctx = canvas.getContext('2d');
  let cw = 1, ch = 1, dpr = 1;
  let particles = [];
  let tracers = [];
  let shockwaves = [];
  let floaters = [];
  let dust = [];
  let muzzleFlash = 0;

  function resizeCanvas() {
    const stage = document.getElementById('stage');
    if (!stage) return;
    dpr = Math.min(2, window.devicePixelRatio || 1);
    cw = Math.max(1, stage.clientWidth);
    ch = Math.max(1, stage.clientHeight);
    canvas.width = Math.floor(cw * dpr);
    canvas.height = Math.floor(ch * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  function initDust() {
    dust = [];
    for (let i = 0; i < 24; i++) {
      dust.push({
        x: Math.random() * cw,
        y: Math.random() * ch,
        r: 1 + Math.random() * 2.2,
        vx: 8 + Math.random() * 14,
        vy: -5 + Math.random() * 10,
        a: 0.2 + Math.random() * 0.45
      });
    }
  }

  // ===== HELPERS =====
  function formatCr(n) {
    return '₹ ' + Math.round(n).toLocaleString('en-IN') + ' Cr';
  }

  function getRankInfo() {
    let cur = DATA.ranks[0];
    for (const r of DATA.ranks) {
      if (save.rep >= r.minRep) cur = r;
    }
    const lvl = Math.max(1, cur.lvlBase + Math.floor((save.rep - cur.minRep) / 120));
    return { title: cur.title, lvl };
  }

  function todayStr() {
    const d = new Date();
    return d.getFullYear() + '-' + (d.getMonth() + 1) + '-' + d.getDate();
  }

  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('show'), 2200);
  }

  function showShayari(idx) {
    if (!save.subtitles) return;
    const item = DATA.shayari[(typeof idx === 'number' ? idx : Math.floor(Math.random() * DATA.shayari.length)) % DATA.shayari.length];
    document.getElementById('shayari-hi').textContent = item.hi;
    document.getElementById('shayari-en').textContent = item.en;
    const banner = document.getElementById('shayari-banner');
    banner.classList.add('visible');
    SFX.speakShayari(item.hi, save.tts);
    clearTimeout(shayariTimer);
    shayariTimer = setTimeout(() => banner.classList.remove('visible'), 4600);
  }

  function triggerFlash(opacity) {
    const fl = document.getElementById('screen-flash');
    fl.style.opacity = String(opacity);
    setTimeout(() => { fl.style.opacity = '0'; }, 120);
  }

  function openModal(id) {
    document.getElementById(id).classList.add('open');
  }
  function closeModal(id) {
    document.getElementById(id).classList.remove('open');
    if (id === 'modal-pause') paused = false;
  }

  function updateHud() {
    const info = getRankInfo();
    document.getElementById('hud-lvl').textContent = 'Lv. ' + info.lvl;
    document.getElementById('hud-rank').textContent = info.title;
    document.getElementById('hud-cash').textContent = formatCr(save.cashCr);
    document.getElementById('hud-diamonds').textContent = Math.round(save.diamonds).toLocaleString('en-IN');

    const maxHp = save.hpMax + (save.upgrades.armor - 1) * 20;
    playerHp = Math.min(playerHp, maxHp);
    const pct = Math.max(0, Math.min(100, (playerHp / maxHp) * 100));
    document.getElementById('hud-hp-fill').style.width = pct + '%';
    document.getElementById('hud-hp-text').textContent = Math.round(playerHp) + ' / ' + maxHp;

    document.getElementById('lobby-ammo').textContent = grenades;
    document.getElementById('action-ammo').textContent = grenades;

    const dot = document.getElementById('daily-dot');
    dot.style.display = save.lastDailyDate === todayStr() ? 'none' : 'block';
  }

  // ===== VFX SPAWNERS (FAMILY-FRIENDLY: ZERO BLOOD/GORE) =====
  function spawnTracer(tx, ty) {
    const sx = cw * 0.44;
    const sy = ch * 0.46;
    tracers.push({ sx, sy, tx, ty, life: 0.14, max: 0.14 });
    muzzleFlash = 0.12;
    for (let i = 0; i < 14; i++) {
      const ang = Math.random() * Math.PI * 2;
      const spd = 80 + Math.random() * 220;
      particles.push({
        x: tx, y: ty,
        vx: Math.cos(ang) * spd,
        vy: Math.sin(ang) * spd - 40,
        life: 0.25 + Math.random() * 0.25,
        max: 0.5,
        size: 2 + Math.random() * 3.5,
        color: i % 2 === 0 ? '#ffe066' : '#ff922b',
        kind: 'spark'
      });
    }
  }

  function spawnGrenadeBlast(bx, by) {
    shockwaves.push({ x: bx, y: by, r: 12, maxR: Math.max(cw, ch) * 0.28, life: 0.48, max: 0.48 });
    for (let i = 0; i < 28; i++) {
      const ang = Math.random() * Math.PI * 2;
      const spd = 60 + Math.random() * 240;
      particles.push({
        x: bx, y: by,
        vx: Math.cos(ang) * spd,
        vy: Math.sin(ang) * spd - 35,
        life: 0.45 + Math.random() * 0.4,
        max: 0.85,
        size: 4 + Math.random() * 6,
        color: i % 3 === 0 ? '#fff3bf' : (i % 3 === 1 ? '#ffd43b' : '#ff7b00'),
        kind: 'spark'
      });
    }
    for (let i = 0; i < 18; i++) {
      const ang = Math.random() * Math.PI * 2;
      const spd = 25 + Math.random() * 90;
      particles.push({
        x: bx, y: by,
        vx: Math.cos(ang) * spd,
        vy: Math.sin(ang) * spd - 50,
        life: 0.75 + Math.random() * 0.55,
        max: 1.3,
        size: 22 + Math.random() * 26,
        color: 'rgba(215, 215, 215, 0.42)',
        kind: 'smoke'
      });
    }
  }

  function spawnFloater(x, y, text, color) {
    floaters.push({ x, y, text, color: color || '#ffd95a', life: 0.75, max: 0.75 });
  }

  // ===== SCREEN SWITCHING =====
  function switchScreen(name, missionOpt) {
    SFX.playClick();
    currentScreen = name;
    paused = false;
    aimActive = false;
    document.getElementById('aim-reticle').classList.remove('active');
    stopAutoFire();

    document.querySelectorAll('.screen-layer').forEach((s) => s.classList.remove('active'));
    const target = document.getElementById('screen-' + name);
    if (target) target.classList.add('active');

    const img = document.getElementById('backdrop-img');
    img.className = 'scene-backdrop-img';
    if (name === 'lobby') {
      img.src = './assets/lobby.jpg';
      actionRunning = false;
      aucActive = false;
    } else if (name === 'action') {
      img.src = './assets/action.jpg';
      img.classList.add('mode-action');
      aucActive = false;
      startActionMission(missionOpt || DATA.missions[0]);
    } else if (name === 'drive') {
      const v = DATA.vehicles.find((x) => x.id === save.selectedVehicle) || DATA.vehicles[0];
      img.src = v.image;
      img.classList.add('mode-drive');
      actionRunning = false;
      aucActive = false;
      renderDriveVehicles();
    } else if (name === 'auction') {
      img.src = './assets/auction.jpg';
      img.classList.add('mode-auction');
      actionRunning = false;
      startAuctionLot(lotIdx);
    } else if (name === 'garage') {
      const v = DATA.vehicles.find((x) => x.id === save.selectedVehicle) || DATA.vehicles[0];
      img.src = v.image;
      actionRunning = false;
      aucActive = false;
      renderGarage();
    } else if (name === 'story') {
      img.src = './assets/palace.jpg';
      actionRunning = false;
      aucActive = false;
      renderStory();
    }

    updateHud();
  }

  // ===== ACTION / RESCUE WAVE SYSTEM =====
  function spawnWave(waveNum) {
    const scale = 1 + (waveNum - 1) * 0.35;
    enemies = [
      { id: 'panther', name: 'Black Panther', hp: Math.round(110 * scale), maxHp: Math.round(110 * scale), xPct: 62, yPct: 44 },
      { id: 'guard', name: 'Syndicate Guard', hp: Math.round(90 * scale), maxHp: Math.round(90 * scale), xPct: 76, yPct: 47 },
      { id: 'tiger', name: 'Black Tiger', hp: Math.round(135 * scale), maxHp: Math.round(135 * scale), xPct: 90, yPct: 44 }
    ];
    targetedIdx = 0;
    renderEnemies();
  }

  function startActionMission(mission) {
    activeMission = mission || DATA.missions[0];
    actionWave = 1;
    actionTimeLeft = activeMission.timeSec || 120;
    grenades = 5;
    playerHp = save.hpMax + (save.upgrades.armor - 1) * 20;
    actionRunning = true;
    actionTickAcc = 0;
    enemyFireAcc = 0;
    spawnWave(1);
    updateActionHeader();
    updateHud();
    showShayari(0);
  }

  function updateActionHeader() {
    const m = Math.floor(actionTimeLeft / 60);
    const s = Math.max(0, Math.floor(actionTimeLeft % 60));
    const mm = String(m).padStart(2, '0');
    const ss = String(s).padStart(2, '0');
    document.getElementById('act-mission-title').textContent = activeMission.title;
    const meta = document.getElementById('act-mission-meta');
    meta.textContent = '⏱ ' + mm + ':' + ss + ' • Wave ' + actionWave + '/' + activeMission.waves;
    meta.classList.toggle('urgent', actionTimeLeft < 20);
  }

  function renderEnemies() {
    const layer = document.getElementById('enemies-layer');
    layer.replaceChildren();
    enemies.forEach((e, idx) => {
      const node = document.createElement('div');
      node.className = 'enemy-node' + (idx === targetedIdx ? ' targeted' : '') + (e.hp <= 0 ? ' defeated' : '');
      node.style.left = e.xPct + '%';
      node.style.top = e.yPct + '%';

      const card = document.createElement('div');
      card.className = 'enemy-hp-card';
      const name = document.createElement('div');
      name.className = 'enemy-name';
      name.textContent = e.name;
      const track = document.createElement('div');
      track.className = 'enemy-hp-track';
      const fill = document.createElement('div');
      fill.className = 'enemy-hp-fill';
      fill.style.width = Math.max(0, (e.hp / e.maxHp) * 100) + '%';
      track.appendChild(fill);
      card.appendChild(name);
      card.appendChild(track);

      const ring = document.createElement('div');
      ring.className = 'enemy-ring';

      node.appendChild(card);
      node.appendChild(ring);
      node.addEventListener('pointerdown', (ev) => {
        ev.stopPropagation();
        if (e.hp > 0) {
          targetedIdx = idx;
          renderEnemies();
          fireAction();
        }
      });
      layer.appendChild(node);
    });
  }

  function pickNextAliveEnemy() {
    if (enemies[targetedIdx] && enemies[targetedIdx].hp > 0) return targetedIdx;
    const found = enemies.findIndex((e) => e.hp > 0);
    if (found >= 0) targetedIdx = found;
    return found;
  }

  function fireAction() {
    SFX.unlock();
    SFX.playGunshot();
    shakeAmp = Math.max(shakeAmp, 6);

    if (currentScreen === 'lobby') {
      const tx = cw * (0.72 + (Math.random() - 0.5) * 0.16);
      const ty = ch * (0.44 + (Math.random() - 0.5) * 0.14);
      spawnTracer(tx, ty);
      spawnFloater(tx, ty - 14, 'CRACK!', '#ffe066');
      return;
    }

    if (currentScreen === 'drive') {
      const tx = cw * (0.5 + driveSteer * 0.16);
      const ty = ch * 0.34;
      spawnTracer(tx, ty);
      spawnFloater(tx, ty - 16, 'BOOM!', '#ffd95a');
      return;
    }

    if (currentScreen !== 'action' || !actionRunning) return;
    const idx = pickNextAliveEnemy();
    if (idx < 0) return;

    const e = enemies[idx];
    const tx = cw * (e.xPct / 100);
    const ty = ch * (e.yPct / 100);
    const baseDmg = 18 + (save.upgrades.weapon - 1) * 7;
    const crit = aimActive ? 1.55 : (Math.random() < 0.22 ? 1.35 : 1);
    const dmg = Math.round(baseDmg * crit);
    e.hp = Math.max(0, e.hp - dmg);

    spawnTracer(tx, ty);
    SFX.playHitSpark();
    spawnFloater(tx + (Math.random() - 0.5) * 20, ty - 26, (crit > 1.2 ? 'CRIT ' : '') + '-' + dmg, crit > 1.2 ? '#fff3bf' : '#ffd95a');

    if (e.hp === 0) {
      save.cashCr += 120;
      save.rep += 25;
      spawnFloater(tx, ty - 48, '+₹120 Cr', '#69db7c');
      persist();
      updateHud();
    }

    renderEnemies();
    checkWaveClear();
  }

  function throwGrenade() {
    SFX.unlock();
    if (grenades <= 0) {
      showToast('No Blast Grenades left!');
      return;
    }
    grenades -= 1;
    SFX.playExplosion();
    shakeAmp = 14;
    triggerFlash(0.62);

    const bx = currentScreen === 'action' ? cw * 0.74 : cw * 0.68;
    const by = ch * 0.45;
    spawnGrenadeBlast(bx, by);

    if (currentScreen === 'action' && actionRunning) {
      const dmg = 55 + (save.upgrades.weapon - 1) * 14;
      enemies.forEach((e) => {
        if (e.hp > 0) {
          e.hp = Math.max(0, e.hp - dmg);
          spawnFloater(cw * (e.xPct / 100), ch * (e.yPct / 100) - 34, 'BLAST -' + dmg, '#ff922b');
          if (e.hp === 0) {
            save.cashCr += 120;
            save.rep += 25;
          }
        }
      });
      renderEnemies();
      persist();
      checkWaveClear();
    }
    updateHud();
  }

  function checkWaveClear() {
    if (!enemies.every((e) => e.hp <= 0)) return;
    if (actionWave < activeMission.waves) {
      actionWave += 1;
      grenades = Math.min(7, grenades + 1);
      showToast('Wave ' + (actionWave - 1) + ' Cleared! Incoming Wave ' + actionWave);
      showShayari();
      setTimeout(() => {
        if (actionRunning) {
          spawnWave(actionWave);
          updateActionHeader();
        }
      }, 650);
    } else {
      actionRunning = false;
      save.cashCr += activeMission.rewardCr;
      save.diamonds += activeMission.rewardDiamonds;
      save.rep += activeMission.rep;
      if (!save.completedMissions.includes(activeMission.id)) {
        save.completedMissions.push(activeMission.id);
      }
      persist();
      updateHud();
      SFX.playVictory();
      showShayari(2);
      document.getElementById('res-title').textContent = '👑 Mission Complete!';
      document.getElementById('res-body').textContent =
        'You conquered "' + activeMission.title + '"! Reward: ' +
        formatCr(activeMission.rewardCr) + ', +' + activeMission.rewardDiamonds + ' Diamonds, +' + activeMission.rep + ' Don REP.';
      openModal('modal-result');
    }
  }

  function failMission(reason) {
    actionRunning = false;
    document.getElementById('res-title').textContent = '⚠️ Mission Failed';
    document.getElementById('res-body').textContent = reason + ' Upgrade armor or weapons in the Luxury Garage and strike back!';
    openModal('modal-result');
  }

  function startAutoFire() {
    if (fireHoldTimer) return;
    fireAction();
    fireHoldTimer = setInterval(fireAction, 165);
  }
  function stopAutoFire() {
    clearInterval(fireHoldTimer);
    fireHoldTimer = null;
  }

  // ===== DRIVE MODE =====
  function renderDriveVehicles() {
    const strip = document.getElementById('drive-vehicle-strip');
    strip.replaceChildren();
    DATA.vehicles.forEach((v) => {
      if (!save.ownedVehicles.includes(v.id)) return;
      const b = document.createElement('button');
      b.className = 'mode-pill' + (v.id === save.selectedVehicle ? ' primary' : '');
      b.textContent = v.name.split(' ')[0] + ' ' + (v.name.split(' ')[1] || '');
      b.addEventListener('click', () => {
        save.selectedVehicle = v.id;
        persist();
        document.getElementById('backdrop-img').src = v.image;
        SFX.playEngineRev(0.5);
        renderDriveVehicles();
      });
      strip.appendChild(b);
    });
  }

  // ===== AUCTION HALL =====
  function startAuctionLot(index) {
    lotIdx = index % DATA.auctionLots.length;
    const lot = DATA.auctionLots[lotIdx];
    aucCurrentBid = lot.startCr;
    aucLeader = 'Opening Floor Bid';
    aucPlayerLeads = false;
    aucTimer = 12.0;
    aucRivalCooldown = 2.2;
    aucActive = true;
    aucLog = ['Auctioneer: Opening lot "' + lot.name + '" at ' + formatCr(lot.startCr)];
    renderAuction();
  }

  function placeBid(kind) {
    SFX.unlock();
    if (!aucActive) {
      startAuctionLot(lotIdx + 1);
      return;
    }
    const lot = DATA.auctionLots[lotIdx];
    let add = 100;
    let label = '+100 Cr';
    if (kind === '100') { add = 100; label = '+100 Cr'; }
    else if (kind === '1000') { add = 1000; label = '+1 Arab-Kharab'; }
    else if (kind === '5000') { add = 5000; label = '+1 Trillion $'; }
    else if (kind === 'allin') { add = Math.max(lot.rivalMax - aucCurrentBid + 500, 10000); label = 'ALL-IN!'; }

    aucCurrentBid += add;
    aucLeader = 'Sheru Bhai (YOU)';
    aucPlayerLeads = true;
    aucTimer = Math.max(6.5, 11.0 - (aucCurrentBid > lot.rivalMax ? 2 : 0));
    aucRivalCooldown = 2.1 + Math.random() * 1.4;
    SFX.playGavel();
    shakeAmp = Math.max(shakeAmp, kind === 'allin' ? 11 : 6);
    triggerFlash(kind === 'allin' ? 0.5 : 0.2);
    aucLog.unshift('Sheru Bhai roared ' + label + ' → ' + formatCr(aucCurrentBid));
    if (aucLog.length > 8) aucLog.pop();
    if (kind === 'allin') showShayari(4);
    renderAuction();
  }

  function resolveAuction() {
    aucActive = false;
    const lot = DATA.auctionLots[lotIdx];
    SFX.playGavel();
    if (aucPlayerLeads) {
      save.cashCr += lot.rewardCr;
      save.diamonds += lot.rewardDiamonds;
      save.rep += lot.rep;
      persist();
      updateHud();
      SFX.playVictory();
      aucLog.unshift('SOLD to SHERU BHAI! Won ' + formatCr(lot.rewardCr) + ' & +' + lot.rewardDiamonds + '💎!');
      showToast('WON! +' + formatCr(lot.rewardCr) + ' & +' + lot.rewardDiamonds + '💎');
      showShayari(1);
    } else {
      aucLog.unshift('Hammer fell to ' + aucLeader + '. Tap Next Lot to reclaim!');
      showToast('Outbid! Tap Next Lot to fight back.');
    }
    renderAuction();
  }

  function renderAuction() {
    const lot = DATA.auctionLots[lotIdx];
    document.getElementById('auc-lot-name').textContent = lot.name;
    document.getElementById('auc-current-bid').textContent = formatCr(aucCurrentBid);
    const ld = document.getElementById('auc-leader');
    ld.textContent = aucActive ? ('Highest: ' + aucLeader) : (aucPlayerLeads ? 'SOLD TO SHERU BHAI 👑' : 'Sold to ' + aucLeader);
    ld.className = 'auction-leader' + (!aucPlayerLeads && aucActive && aucLeader !== 'Opening Floor Bid' ? ' rival' : '');
    document.getElementById('auc-timer-fill').style.width = Math.max(0, Math.min(100, (aucTimer / 12) * 100)) + '%';
    document.getElementById('auc-timer-label').textContent = aucActive ? ('Hammer drops in ' + aucTimer.toFixed(1) + 's') : 'Auction Complete';

    const feed = document.getElementById('auc-feed');
    feed.replaceChildren();
    aucLog.forEach((line) => {
      const div = document.createElement('div');
      div.textContent = line;
      feed.appendChild(div);
    });
  }

  // ===== GARAGE =====
  function renderGarage() {
    const upCard = document.getElementById('garage-upgrades-card');
    upCard.replaceChildren();
    const h = document.createElement('div');
    h.style.cssText = 'font-size:12px;font-weight:800;color:#ffd95a;margin-bottom:8px;';
    h.textContent = '⚙️ ROYAL UPGRADES (Saves Offline)';
    upCard.appendChild(h);

    const row = document.createElement('div');
    row.className = 'btn-row';
    [
      { key: 'engine', label: 'Engine', cost: 350 * save.upgrades.engine },
      { key: 'armor', label: 'Armor', cost: 300 * save.upgrades.armor },
      { key: 'weapon', label: 'Weapon', cost: 400 * save.upgrades.weapon }
    ].forEach((u) => {
      const b = document.createElement('button');
      b.className = 'outline-btn';
      b.textContent = u.label + ' Lv.' + save.upgrades[u.key] + ' (' + u.cost + ' Cr)';
      b.addEventListener('click', () => {
        if (save.cashCr < u.cost) {
          showToast('Need ' + formatCr(u.cost) + '!');
          return;
        }
        save.cashCr -= u.cost;
        save.upgrades[u.key] += 1;
        save.rep += 45;
        playerHp = save.hpMax + (save.upgrades.armor - 1) * 20;
        SFX.playCoin();
        persist();
        updateHud();
        renderGarage();
        showToast(u.label + ' upgraded to Lv.' + save.upgrades[u.key] + '!');
      });
      row.appendChild(b);
    });
    upCard.appendChild(row);

    const grid = document.getElementById('garage-vehicles-grid');
    grid.replaceChildren();
    DATA.vehicles.forEach((v) => {
      const owned = save.ownedVehicles.includes(v.id);
      const equipped = save.selectedVehicle === v.id;
      const card = document.createElement('div');
      card.className = 'luxury-card';

      const top = document.createElement('div');
      top.className = 'vehicle-card-top';
      const title = document.createElement('div');
      title.style.cssText = 'font-weight:800;font-size:14px;color:#fff;';
      title.textContent = v.name;
      const tag = document.createElement('span');
      tag.style.cssText = 'font-size:10px;color:#ffd95a;font-weight:700;';
      tag.textContent = equipped ? 'EQUIPPED' : v.tag;
      top.appendChild(title);
      top.appendChild(tag);

      const s1 = document.createElement('div');
      s1.className = 'stat-row';
      s1.innerHTML = ''; // kept empty, building via DOM nodes below
      const s1Lbl = document.createElement('span');
      s1Lbl.textContent = 'Speed';
      const s1Tr = document.createElement('div');
      s1Tr.className = 'stat-track';
      const s1Fl = document.createElement('div');
      s1Fl.className = 'stat-fill';
      s1Fl.style.width = Math.min(100, (v.topSpeed / 380) * 100) + '%';
      s1Tr.appendChild(s1Fl);
      const s1Val = document.createElement('span');
      s1Val.textContent = v.topSpeed + '';
      s1.append(s1Lbl, s1Tr, s1Val);

      const s2 = document.createElement('div');
      s2.className = 'stat-row';
      const s2Lbl = document.createElement('span');
      s2Lbl.textContent = 'Armor';
      const s2Tr = document.createElement('div');
      s2Tr.className = 'stat-track';
      const s2Fl = document.createElement('div');
      s2Fl.className = 'stat-fill';
      s2Fl.style.width = Math.min(100, v.armor) + '%';
      s2Tr.appendChild(s2Fl);
      const s2Val = document.createElement('span');
      s2Val.textContent = v.armor + '';
      s2.append(s2Lbl, s2Tr, s2Val);

      const br = document.createElement('div');
      br.className = 'btn-row';
      const btn = document.createElement('button');
      btn.className = equipped ? 'outline-btn' : 'gold-btn';
      btn.textContent = owned ? (equipped ? 'Active Ride' : 'Select Ride') : ('Buy • ' + formatCr(v.priceCr));
      btn.addEventListener('click', () => {
        if (!owned) {
          if (save.cashCr < v.priceCr) { showToast('Need ' + formatCr(v.priceCr)); return; }
          save.cashCr -= v.priceCr;
          save.ownedVehicles.push(v.id);
          save.selectedVehicle = v.id;
          SFX.playCoin();
          showToast('Unlocked ' + v.name + '!');
        } else {
          save.selectedVehicle = v.id;
          SFX.playClick();
          showToast('Selected ' + v.name);
        }
        document.getElementById('backdrop-img').src = v.image;
        persist();
        updateHud();
        renderGarage();
      });
      br.appendChild(btn);

      card.append(top, s1, s2, br);
      grid.appendChild(card);
    });
  }

  // ===== STORY & SHAYARI =====
  function renderStory() {
    const grid = document.getElementById('story-missions-grid');
    grid.replaceChildren();
    DATA.missions.forEach((m) => {
      const done = save.completedMissions.includes(m.id);
      const card = document.createElement('div');
      card.className = 'luxury-card';

      const chp = document.createElement('div');
      chp.style.cssText = 'font-size:10px;color:#ffd95a;font-weight:800;letter-spacing:0.6px;';
      chp.textContent = m.chapter + (done ? ' • ✓ CLEARED' : '');

      const title = document.createElement('div');
      title.style.cssText = 'font-size:15px;font-weight:800;color:#fff;margin-top:3px;';
      title.textContent = m.title;

      const desc = document.createElement('div');
      desc.style.cssText = 'font-size:11.5px;color:#c8cfd9;margin-top:4px;';
      desc.textContent = m.desc;

      const rew = document.createElement('div');
      rew.style.cssText = 'font-size:11px;color:#ffd95a;font-weight:700;margin-top:6px;';
      rew.textContent = 'Reward: ' + formatCr(m.rewardCr) + ' • ' + m.rewardDiamonds + '💎 • +' + m.rep + ' REP';

      const br = document.createElement('div');
      br.className = 'btn-row';
      const play = document.createElement('button');
      play.className = 'gold-btn';
      play.textContent = 'Play Mission';
      play.addEventListener('click', () => switchScreen(m.mode, m));
      br.appendChild(play);

      card.append(chp, title, desc, rew, br);
      grid.appendChild(card);
    });
  }

  // ===== LEADERBOARD & DAILY BONUS =====
  function renderLeaderboard() {
    const list = document.getElementById('leaderboard-list');
    list.replaceChildren();
    const info = getRankInfo();
    const rows = DATA.leaderboardRivals.map((r) => ({ name: r.name, netWorthCr: r.netWorthCr, rank: r.rank, you: false }));
    rows.push({ name: 'Sheru Bhai (YOU)', netWorthCr: save.cashCr, rank: info.title, you: true });
    rows.sort((a, b) => b.netWorthCr - a.netWorthCr);

    rows.forEach((r, i) => {
      const div = document.createElement('div');
      div.className = 'leader-row' + (r.you ? ' you' : '');
      const left = document.createElement('span');
      left.textContent = '#' + (i + 1) + '  ' + r.name + ' • ' + r.rank;
      const right = document.createElement('span');
      right.style.cssText = 'font-weight:800;color:#ffd95a;';
      right.textContent = formatCr(r.netWorthCr);
      div.append(left, right);
      list.appendChild(div);
    });
  }

  function openDailyModal() {
    const claimed = save.lastDailyDate === todayStr();
    const desc = document.getElementById('daily-desc');
    const btn = document.getElementById('btn-claim-daily');
    if (claimed) {
      desc.textContent = 'Today’s Royal Bonus is already claimed! Streak: ' + save.streak + ' day(s). Come back tomorrow for more!';
      btn.disabled = true;
      btn.textContent = 'Claimed Today ✓';
    } else {
      const cashBonus = 500 + (save.streak % 7) * 150;
      const diaBonus = 50 + (save.streak % 7) * 15;
      desc.textContent = 'Claim today’s Royal Tribute: ' + formatCr(cashBonus) + ' and +' + diaBonus + ' Diamonds!';
      btn.disabled = false;
      btn.textContent = 'Claim Reward';
    }
    openModal('modal-daily');
  }

  // ===== JOYSTICK BINDING =====
  function bindJoystick(padId, knobId) {
    const pad = document.getElementById(padId);
    const knob = document.getElementById(knobId);
    if (!pad || !knob) return;
    let activeId = null;

    function updateFromClient(cx, cy) {
      const rect = pad.getBoundingClientRect();
      const rx = rect.left + rect.width / 2;
      const ry = rect.top + rect.height / 2;
      const maxR = rect.width * 0.34;
      let dx = cx - rx;
      let dy = cy - ry;
      const dist = Math.hypot(dx, dy);
      if (dist > maxR) {
        dx = (dx / dist) * maxR;
        dy = (dy / dist) * maxR;
      }
      knob.style.transform = 'translate(' + dx + 'px,' + dy + 'px)';
      joyX = dx / maxR;
      joyY = dy / maxR;
      if (currentScreen === 'action') {
        if (joyX < -0.45 && targetedIdx !== 0) { targetedIdx = 0; renderEnemies(); }
        else if (joyX > 0.45 && targetedIdx !== 2) { targetedIdx = 2; renderEnemies(); }
        else if (Math.abs(joyX) < 0.22 && targetedIdx !== 1) { targetedIdx = 1; renderEnemies(); }
      }
    }

    function reset() {
      activeId = null;
      joyX = 0; joyY = 0;
      knob.style.transform = 'translate(0px,0px)';
    }

    pad.addEventListener('pointerdown', (e) => {
      SFX.unlock();
      activeId = e.pointerId;
      pad.setPointerCapture(e.pointerId);
      updateFromClient(e.clientX, e.clientY);
    });
    pad.addEventListener('pointermove', (e) => {
      if (e.pointerId !== activeId) return;
      updateFromClient(e.clientX, e.clientY);
    });
    pad.addEventListener('pointerup', (e) => { if (e.pointerId === activeId) reset(); });
    pad.addEventListener('pointercancel', (e) => { if (e.pointerId === activeId) reset(); });
  }

  function bindHoldButton(id, onDown, onUp) {
    const el = document.getElementById(id);
    if (!el) return;
    el.addEventListener('pointerdown', (e) => {
      e.preventDefault();
      SFX.unlock();
      onDown();
    });
    ['pointerup', 'pointercancel', 'pointerleave'].forEach((ev) => {
      el.addEventListener(ev, () => onUp && onUp());
    });
  }

  // ===== WIRE EVENTS =====
  function wireEvents() {
    document.querySelectorAll('[data-go]').forEach((btn) => {
      btn.addEventListener('click', () => switchScreen(btn.getAttribute('data-go')));
    });

    document.querySelectorAll('[data-close]').forEach((btn) => {
      btn.addEventListener('click', () => closeModal(btn.getAttribute('data-close')));
    });

    document.getElementById('lobby-minimap').addEventListener('click', () => switchScreen('action', DATA.missions[0]));
    document.getElementById('lobby-mission-card').addEventListener('click', () => switchScreen('auction'));
    document.getElementById('btn-lobby-drive').addEventListener('click', () => switchScreen('drive'));
    document.getElementById('btn-action-drive').addEventListener('click', () => switchScreen('drive'));
    document.getElementById('btn-act-shayari').addEventListener('click', () => showShayari());
    document.getElementById('btn-story-shayari').addEventListener('click', () => showShayari());

    // Aim & Sprint toggles
    ['btn-lobby-aim', 'btn-action-aim'].forEach((id) => {
      document.getElementById(id).addEventListener('click', () => {
        aimActive = !aimActive;
        document.getElementById('aim-reticle').classList.toggle('active', aimActive);
        document.getElementById('btn-lobby-aim').classList.toggle('toggled', aimActive);
        document.getElementById('btn-action-aim').classList.toggle('toggled', aimActive);
        SFX.playClick();
      });
    });

    ['btn-lobby-sprint', 'btn-action-sprint'].forEach((id) => {
      document.getElementById(id).addEventListener('click', () => {
        sprintActive = !sprintActive;
        document.getElementById('btn-lobby-sprint').classList.toggle('toggled', sprintActive);
        document.getElementById('btn-action-sprint').classList.toggle('toggled', sprintActive);
        showToast(sprintActive ? 'Sprint Mode ON' : 'Walk Mode');
        SFX.playClick();
      });
    });

    // Fire & Grenade
    bindHoldButton('btn-lobby-fire', startAutoFire, stopAutoFire);
    bindHoldButton('btn-action-fire', startAutoFire, stopAutoFire);
    document.getElementById('btn-lobby-grenade').addEventListener('click', throwGrenade);
    document.getElementById('btn-action-grenade').addEventListener('click', throwGrenade);

    // Joysticks
    bindJoystick('lobby-joy', 'lobby-joy-knob');
    bindJoystick('action-joy', 'action-joy-knob');

    // Drive controls
    bindHoldButton('btn-gas', () => { driveInput.gas = true; }, () => { driveInput.gas = false; });
    bindHoldButton('btn-brake', () => { driveInput.brake = true; }, () => { driveInput.brake = false; });
    bindHoldButton('btn-steer-left', () => { driveInput.left = true; }, () => { driveInput.left = false; });
    bindHoldButton('btn-steer-right', () => { driveInput.right = true; }, () => { driveInput.right = false; });
    bindHoldButton('btn-nitro', () => { driveInput.nitro = true; SFX.playNitro(); }, () => { driveInput.nitro = false; });
    document.getElementById('btn-horn').addEventListener('click', () => { SFX.unlock(); SFX.playHorn(); });
    document.getElementById('btn-drive-fire').addEventListener('click', fireAction);

    // Auction controls
    document.querySelectorAll('[data-bid]').forEach((b) => {
      b.addEventListener('click', () => placeBid(b.getAttribute('data-bid')));
    });
    document.getElementById('btn-auction-next').addEventListener('click', () => startAuctionLot(lotIdx + 1));

    // Top bar actions
    document.getElementById('btn-profile').addEventListener('click', () => {
      renderLeaderboard();
      openModal('modal-leaderboard');
    });
    document.getElementById('btn-cash-plus').addEventListener('click', () => switchScreen('auction'));
    document.getElementById('btn-diamond-plus').addEventListener('click', openDailyModal);
    document.getElementById('btn-daily').addEventListener('click', openDailyModal);
    document.getElementById('btn-leaderboard').addEventListener('click', () => {
      renderLeaderboard();
      openModal('modal-leaderboard');
    });
    document.getElementById('btn-settings').addEventListener('click', () => {
      syncSettingsButtons();
      openModal('modal-settings');
    });
    document.getElementById('btn-pause').addEventListener('click', () => {
      paused = true;
      openModal('modal-pause');
    });
    document.getElementById('btn-pause-lobby').addEventListener('click', () => {
      closeModal('modal-pause');
      switchScreen('lobby');
    });

    // Daily Claim
    document.getElementById('btn-claim-daily').addEventListener('click', () => {
      if (save.lastDailyDate === todayStr()) return;
      const cashBonus = 500 + (save.streak % 7) * 150;
      const diaBonus = 50 + (save.streak % 7) * 15;
      save.cashCr += cashBonus;
      save.diamonds += diaBonus;
      save.streak += 1;
      save.lastDailyDate = todayStr();
      save.rep += 40;
      persist();
      updateHud();
      SFX.playVictory();
      showToast('Claimed ' + formatCr(cashBonus) + ' & +' + diaBonus + '💎!');
      closeModal('modal-daily');
    });

    // Settings
    document.getElementById('tog-sfx').addEventListener('click', () => {
      save.sfx = !save.sfx;
      SFX.setEnabled(save.sfx);
      persist(); syncSettingsButtons();
    });
    document.getElementById('tog-subs').addEventListener('click', () => {
      save.subtitles = !save.subtitles;
      persist(); syncSettingsButtons();
    });
    document.getElementById('tog-tts').addEventListener('click', () => {
      save.tts = !save.tts;
      persist(); syncSettingsButtons();
    });
    document.getElementById('btn-reset-save').addEventListener('click', () => {
      localStorage.removeItem(SAVE_KEY);
      save = loadSave();
      playerHp = save.hpMax;
      persist();
      updateHud();
      showToast('Progress reset!');
      closeModal('modal-settings');
      switchScreen('lobby');
    });

    // Result modal
    document.getElementById('btn-res-replay').addEventListener('click', () => {
      closeModal('modal-result');
      switchScreen('action', activeMission);
    });
    document.getElementById('btn-res-lobby').addEventListener('click', () => {
      closeModal('modal-result');
      switchScreen('lobby');
    });

    // Desktop keyboard shortcuts
    window.addEventListener('keydown', (e) => {
      if (e.code === 'Space') { e.preventDefault(); fireAction(); }
      else if (e.key === 'g' || e.key === 'G') throwGrenade();
      else if (e.key === 'ArrowLeft' || e.key === 'a' || e.key === 'A') driveInput.left = true;
      else if (e.key === 'ArrowRight' || e.key === 'd' || e.key === 'D') driveInput.right = true;
      else if (e.key === 'ArrowUp' || e.key === 'w' || e.key === 'W') driveInput.gas = true;
      else if (e.key === 'ArrowDown' || e.key === 's' || e.key === 'S') driveInput.brake = true;
      else if (e.key === 'Shift') driveInput.nitro = true;
    });
    window.addEventListener('keyup', (e) => {
      if (e.key === 'ArrowLeft' || e.key === 'a' || e.key === 'A') driveInput.left = false;
      else if (e.key === 'ArrowRight' || e.key === 'd' || e.key === 'D') driveInput.right = false;
      else if (e.key === 'ArrowUp' || e.key === 'w' || e.key === 'W') driveInput.gas = false;
      else if (e.key === 'ArrowDown' || e.key === 's' || e.key === 'S') driveInput.brake = false;
      else if (e.key === 'Shift') driveInput.nitro = false;
    });
  }

  function syncSettingsButtons() {
    document.getElementById('tog-sfx').textContent = save.sfx ? 'ON' : 'OFF';
    document.getElementById('tog-subs').textContent = save.subtitles ? 'ON' : 'OFF';
    document.getElementById('tog-tts').textContent = save.tts ? 'ON' : 'OFF';
  }

  // ===== MAIN LOOP (60FPS PARALLAX, CANVAS VFX, TIMERS, AI) =====
  let lastTs = performance.now();
  let tElapsed = 0;

  function frame(ts) {
    const dt = Math.min(0.05, Math.max(0.001, (ts - lastTs) / 1000));
    lastTs = ts;
    tElapsed += dt;

    if (!paused) {
      // Parallax, breathing zoom, shake
      const wrap = document.getElementById('backdrop-wrap');
      const breathe = (aimActive ? 1.12 : 1.03) + Math.sin(tElapsed * 0.9) * 0.015;
      const sx = shakeAmp > 0.2 ? (Math.random() - 0.5) * shakeAmp * 2 : 0;
      const sy = shakeAmp > 0.2 ? (Math.random() - 0.5) * shakeAmp * 2 : 0;
      shakeAmp *= Math.pow(0.06, dt);

      const px = -joyX * (sprintActive ? 22 : 14) - driveSteer * 18 + Math.sin(tElapsed * 0.55) * 8;
      const py = -joyY * (sprintActive ? 12 : 8) + Math.cos(tElapsed * 0.45) * 5;
      wrap.style.transform = 'translate3d(' + (px + sx).toFixed(1) + 'px,' + (py + sy).toFixed(1) + 'px,0) scale(' + breathe.toFixed(3) + ')';

      // Action mission timers & enemy fireback
      if (currentScreen === 'action' && actionRunning) {
        actionTickAcc += dt;
        if (actionTickAcc >= 0.25) {
          actionTimeLeft = Math.max(0, actionTimeLeft - actionTickAcc);
          actionTickAcc = 0;
          updateActionHeader();
          if (actionTimeLeft <= 0) {
            failMission('Time ran out before clearing the wave.');
          }
        }
        enemyFireAcc += dt;
        const alive = enemies.filter((e) => e.hp > 0);
        if (alive.length > 0 && enemyFireAcc >= 2.2) {
          enemyFireAcc = 0;
          const shooter = alive[Math.floor(Math.random() * alive.length)];
          const dmg = sprintActive ? 2 : (4 + actionWave);
          playerHp = Math.max(0, playerHp - dmg);
          shakeAmp = Math.max(shakeAmp, 5);
          spawnFloater(cw * 0.36, ch * 0.46, '-' + dmg, '#ff6b6b');
          updateHud();
          if (playerHp <= 0) {
            failMission('Your health reached zero.');
          }
        }
      }

      // Drive simulation
      if (currentScreen === 'drive') {
        const veh = DATA.vehicles.find((x) => x.id === save.selectedVehicle) || DATA.vehicles[0];
        const maxSpd = veh.topSpeed + (save.upgrades.engine - 1) * 18;
        if (driveInput.gas) driveSpeed += (driveInput.nitro && driveNitro > 4 ? 170 : 95) * dt;
        else if (driveInput.brake) driveSpeed -= 210 * dt;
        else driveSpeed -= 48 * dt;

        if (driveInput.nitro && driveNitro > 0) {
          driveNitro = Math.max(0, driveNitro - 32 * dt);
          driveSpeed += 90 * dt;
        } else {
          driveNitro = Math.min(100, driveNitro + 14 * dt);
        }

        const cap = driveInput.nitro && driveNitro > 4 ? maxSpd * 1.25 : maxSpd;
        driveSpeed = Math.max(0, Math.min(cap, driveSpeed));
        const steerTarget = (driveInput.right ? 1 : 0) - (driveInput.left ? 1 : 0);
        driveSteer += (steerTarget - driveSteer) * Math.min(1, dt * 7);
        driveDist += (driveSpeed / 3.6) * dt;

        if (driveSpeed > 30) {
          driveRevAcc += dt;
          if (driveRevAcc > 0.32) {
            driveRevAcc = 0;
            SFX.playEngineRev(driveSpeed / maxSpd);
          }
        }

        if (driveDist >= driveCheckpoint * 450) {
          driveCheckpoint += 1;
          save.cashCr += 150;
          save.diamonds += 10;
          save.rep += 30;
          persist();
          updateHud();
          SFX.playCoin();
          showToast('Checkpoint ' + (driveCheckpoint - 1) + '! +₹150 Cr & +10💎');
        }

        document.getElementById('drive-speed').textContent = Math.round(driveSpeed);
        document.getElementById('drive-nitro-fill').style.width = Math.round(driveNitro) + '%';
        document.getElementById('drive-status').textContent = 'Distance: ' + Math.round(driveDist) + ' m • Checkpoint ' + driveCheckpoint;
      }

      // Auction timer & rival AI
      if (currentScreen === 'auction' && aucActive) {
        aucTimer -= dt;
        aucRivalCooldown -= dt;
        const lot = DATA.auctionLots[lotIdx];
        if (aucRivalCooldown <= 0 && aucCurrentBid < lot.rivalMax) {
          const rivals = ['Black Panther', 'Chhote Boss', 'Golden Jackal'];
          const rv = rivals[Math.floor(Math.random() * rivals.length)];
          const inc = 100 + Math.floor(Math.random() * 3) * 150;
          aucCurrentBid += inc;
          aucLeader = rv;
          aucPlayerLeads = false;
          aucTimer = Math.max(aucTimer, 6.0);
          aucRivalCooldown = 2.6 + Math.random() * 1.8;
          SFX.playClick();
          aucLog.unshift(rv + ' countered +' + inc + ' Cr → ' + formatCr(aucCurrentBid));
          if (aucLog.length > 8) aucLog.pop();
        }
        if (aucTimer <= 0) {
          resolveAuction();
        } else {
          renderAuction();
        }
      }
    }

    // Draw Canvas VFX
    ctx.clearRect(0, 0, cw, ch);

    // Floating sunlight dust motes
    for (const d of dust) {
      d.x += d.vx * dt;
      d.y += d.vy * dt;
      if (d.x > cw + 6) d.x = -6;
      if (d.y < -6) d.y = ch + 6;
      if (d.y > ch + 6) d.y = -6;
      ctx.fillStyle = 'rgba(255, 228, 145, ' + d.a + ')';
      ctx.beginPath();
      ctx.arc(d.x, d.y, d.r, 0, Math.PI * 2);
      ctx.fill();
    }

    // Speed lines in Drive mode
    if (currentScreen === 'drive' && driveSpeed > 65) {
      const intensity = Math.min(1, (driveSpeed - 65) / 180);
      ctx.strokeStyle = 'rgba(255, 232, 160, ' + (intensity * 0.42) + ')';
      ctx.lineWidth = 2;
      for (let i = 0; i < 12; i++) {
        const y = ((i * 73 + tElapsed * 640) % ch);
        const side = i % 2 === 0 ? 0 : cw - 110;
        ctx.beginPath();
        ctx.moveTo(side, y);
        ctx.lineTo(side + 110, y + (Math.random() - 0.5) * 6);
        ctx.stroke();
      }
    }

    // Muzzle flash
    if (muzzleFlash > 0) {
      muzzleFlash -= dt;
      const mx = cw * 0.46;
      const my = ch * 0.45;
      const g = ctx.createRadialGradient(mx, my, 2, mx, my, 54);
      g.addColorStop(0, 'rgba(255, 250, 210, 0.95)');
      g.addColorStop(0.4, 'rgba(255, 190, 45, 0.65)');
      g.addColorStop(1, 'rgba(255, 130, 0, 0)');
      ctx.fillStyle = g;
      ctx.beginPath();
      ctx.arc(mx, my, 54, 0, Math.PI * 2);
      ctx.fill();
    }

    // Tracers
    tracers = tracers.filter((tr) => {
      tr.life -= dt;
      if (tr.life <= 0) return false;
      const a = tr.life / tr.max;
      ctx.strokeStyle = 'rgba(255, 230, 120, ' + a + ')';
      ctx.lineWidth = 3 * a + 1;
      ctx.beginPath();
      ctx.moveTo(tr.sx, tr.sy);
      ctx.lineTo(tr.tx, tr.ty);
      ctx.stroke();
      return true;
    });

    // Shockwaves
    shockwaves = shockwaves.filter((sw) => {
      sw.life -= dt;
      if (sw.life <= 0) return false;
      const prog = 1 - sw.life / sw.max;
      sw.r = 14 + prog * sw.maxR;
      ctx.strokeStyle = 'rgba(255, 217, 90, ' + ((1 - prog) * 0.85) + ')';
      ctx.lineWidth = 6 * (1 - prog) + 1;
      ctx.beginPath();
      ctx.arc(sw.x, sw.y, sw.r, 0, Math.PI * 2);
      ctx.stroke();
      return true;
    });

    // Sparks & Blast Smoke
    particles = particles.filter((p) => {
      p.life -= dt;
      if (p.life <= 0) return false;
      p.x += p.vx * dt;
      p.y += p.vy * dt;
      if (p.kind === 'spark') p.vy += 320 * dt;
      const a = p.life / p.max;
      ctx.globalAlpha = Math.max(0, a);
      ctx.fillStyle = p.color;
      ctx.beginPath();
      ctx.arc(p.x, p.y, p.kind === 'smoke' ? p.size * (1.3 - a * 0.5) : p.size, 0, Math.PI * 2);
      ctx.fill();
      ctx.globalAlpha = 1;
      return true;
    });

    // Floating Damage / Loot popups
    ctx.font = '800 15px system-ui, sans-serif';
    ctx.textAlign = 'center';
    floaters = floaters.filter((fl) => {
      fl.life -= dt;
      if (fl.life <= 0) return false;
      fl.y -= 36 * dt;
      ctx.globalAlpha = Math.max(0, fl.life / fl.max);
      ctx.fillStyle = '#000';
      ctx.fillText(fl.text, fl.x + 1, fl.y + 1);
      ctx.fillStyle = fl.color;
      ctx.fillText(fl.text, fl.x, fl.y);
      ctx.globalAlpha = 1;
      return true;
    });

    requestAnimationFrame(frame);
  }

  // ===== BOOT =====
  SFX.setEnabled(save.sfx);
  resizeCanvas();
  initDust();
  window.addEventListener('resize', resizeCanvas);
  wireEvents();
  syncSettingsButtons();
  updateHud();
  showShayari(0);
  requestAnimationFrame(frame);

  // Register Service Worker cleanly on HTTP(S) (GitHub Pages / localhost)
  if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.protocol === 'http:')) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
})();
