/* Sheru Bhai: Royal Empire — Eye-Level Street-Perspective PWA Controller */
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
    lastDailyDate: '',
    streak: 0,
    sfx: true,
    music: true,
    subtitles: true
  };

  function cloneDefault() {
    return Object.assign({}, DEFAULT_SAVE, {
      upgrades: Object.assign({}, DEFAULT_SAVE.upgrades),
      ownedVehicles: DEFAULT_SAVE.ownedVehicles.slice()
    });
  }

  function loadSave() {
    try {
      const raw = localStorage.getItem(SAVE_KEY);
      if (!raw) return cloneDefault();
      const parsed = JSON.parse(raw);
      return Object.assign(cloneDefault(), parsed, {
        upgrades: Object.assign({}, DEFAULT_SAVE.upgrades, parsed.upgrades || {}),
        ownedVehicles: Array.isArray(parsed.ownedVehicles) ? parsed.ownedVehicles : DEFAULT_SAVE.ownedVehicles.slice()
      });
    } catch (e) {
      return cloneDefault();
    }
  }

  let save = loadSave();
  function persist() {
    try { localStorage.setItem(SAVE_KEY, JSON.stringify(save)); } catch (e) {}
  }

  // ===== RUNTIME STATE =====
  let gameStarted = false;
  let activePanel = 'world';
  let paused = false;
  let grenades = 5;
  let fireTimer = null;
  let gasHold = false, brakeHold = false, nitroHold = false;
  let shayariTimer = null, toastTimer = null;
  let engineRevAcc = 0;

  // Auction state
  let lotIdx = 0, aucBid = 200, aucLeader = 'Opening Floor Bid', aucPlayerLeads = false;
  let aucTimer = 12, aucRivalCd = 2.4, aucActive = false, aucLog = [];

  const worldCanvas = document.getElementById('world-canvas');
  const wctx = worldCanvas.getContext('2d');
  const miniCanvas = document.getElementById('minimap-canvas');
  const mctx = miniCanvas.getContext('2d');
  let cw = 1, ch = 1, dpr = 1;

  function resizeCanvas() {
    const stage = document.getElementById('stage');
    if (!stage) return;
    dpr = Math.min(2, window.devicePixelRatio || 1);
    cw = Math.max(1, stage.clientWidth);
    ch = Math.max(1, stage.clientHeight);
    worldCanvas.width = Math.floor(cw * dpr);
    worldCanvas.height = Math.floor(ch * dpr);
    wctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  // ===== EYE-LEVEL 3D STREET WORLD =====
  const world = window.SheruWorld.createWorld({
    getWeaponBonus: () => (save.upgrades.weapon - 1) * 8,
    getEngineLevel: () => save.upgrades.engine,
    onHit: () => SFX.playHitSpark(),
    onCrash: () => SFX.playCrash(),
    onExplosion: () => SFX.playExplosion(),
    onCarToggle: (entered, label) => {
      SFX.playCarDoor();
      if (entered) {
        SFX.playEngineRev(0.55);
        showToast('Driving ' + label + '! Steer, Nitro & Ram!');
      } else {
        showToast('Exited ' + label);
      }
      syncVehicleUi();
    },
    onEnemyDefeated: (e) => {
      save.rep += e.type === 'tiger' ? 40 : 25;
      grenades = Math.min(8, grenades + (Math.random() < 0.4 ? 1 : 0));
      persist();
      updateHud();
    },
    onPickup: (cash, dia) => {
      save.cashCr += cash;
      save.diamonds += dia;
      SFX.playCoin();
      persist();
      updateHud();
    },
    onMissionComplete: (wave) => {
      const cash = 650 + wave * 200;
      const dia = 50 + wave * 15;
      save.cashCr += cash;
      save.diamonds += dia;
      save.rep += 160;
      persist(); updateHud();
      SFX.playVictory();
      showShayari(2);
      showToast('MISSION CLEARED! +' + formatCr(cash) + ' & +' + dia + '💎');
    },
    onMissionFailed: (reason) => {
      showToast('Mission failed: ' + reason);
    },
    onPlayerHit: (dmg) => {
      const p = world.state.player;
      p.hp = Math.max(0, p.hp - dmg);
      if (p.hp <= 0) {
        p.hp = p.maxHp;
        p.inVehicle = false;
        showToast('Health refilled! Keep ruling the street!');
        showShayari(2);
      }
      updateHud();
    }
  });

  function syncPlayerMaxHp() {
    const m = save.hpMax + (save.upgrades.armor - 1) * 20;
    world.state.player.maxHp = m;
    world.state.player.hp = Math.min(world.state.player.hp || m, m);
  }
  syncPlayerMaxHp();
  world.state.player.hp = world.state.player.maxHp;
  world.setVehicleId(save.selectedVehicle);

  // ===== UI HELPERS =====
  function formatCr(n) { return '₹ ' + Math.round(n).toLocaleString('en-IN') + ' Cr'; }
  function getRank() {
    let cur = DATA.ranks[0];
    for (const r of DATA.ranks) if (save.rep >= r.minRep) cur = r;
    return { title: cur.title, lvl: Math.max(1, cur.lvlBase + Math.floor((save.rep - cur.minRep) / 120)) };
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
    toastTimer = setTimeout(() => el.classList.remove('show'), 2300);
  }
  function showShayari(idx) {
    if (!save.subtitles) return;
    const item = DATA.shayari[(typeof idx === 'number' ? idx : Math.floor(Math.random() * DATA.shayari.length)) % DATA.shayari.length];
    document.getElementById('shayari-hi').textContent = item.hi;
    document.getElementById('shayari-en').textContent = item.en;
    const b = document.getElementById('shayari-banner');
    b.classList.add('visible');
    clearTimeout(shayariTimer);
    shayariTimer = setTimeout(() => b.classList.remove('visible'), 4600);
  }
  function openModal(id) { document.getElementById(id).classList.add('open'); }
  function closeModal(id) {
    document.getElementById(id).classList.remove('open');
    if (id === 'modal-pause') paused = false;
  }

  function updateHud() {
    const r = getRank();
    document.getElementById('hud-lvl').textContent = 'Lv. ' + r.lvl;
    document.getElementById('hud-rank').textContent = r.title;
    document.getElementById('hud-cash').textContent = formatCr(save.cashCr);
    document.getElementById('hud-diamonds').textContent = Math.round(save.diamonds).toLocaleString('en-IN');
    const p = world.state.player;
    const pct = Math.max(0, Math.min(100, (p.hp / p.maxHp) * 100));
    document.getElementById('hud-hp-fill').style.width = pct + '%';
    document.getElementById('hud-hp-text').textContent = Math.round(p.hp) + ' / ' + p.maxHp;
    document.getElementById('hud-ammo').textContent = grenades;
    document.getElementById('daily-dot').style.display = save.lastDailyDate === todayStr() ? 'none' : 'block';
  }

  function syncMusicIcons() {
    const icon = save.music ? '🔊' : '🔇';
    document.getElementById('start-music-icon').textContent = icon;
    document.getElementById('start-music-txt').textContent = save.music ? 'MUSIC ON' : 'MUSIC OFF';
    document.getElementById('hud-music-icon').textContent = icon;
    document.getElementById('tog-music').textContent = save.music ? 'ON' : 'OFF';
    document.getElementById('tog-sfx').textContent = save.sfx ? 'ON' : 'OFF';
    document.getElementById('tog-subs').textContent = save.subtitles ? 'ON' : 'OFF';
  }

  function syncVehicleUi() {
    const driving = world.state.player.inVehicle;
    document.getElementById('drive-controls').classList.toggle('visible', driving);
    document.getElementById('drive-speed-pill').classList.toggle('visible', driving);
    const stealBtn = document.getElementById('btn-steal-drive');
    stealBtn.classList.add('visible');
    if (driving) {
      stealBtn.textContent = '🚪 EXIT CAR';
      stealBtn.classList.add('zone');
    } else {
      const veh = DATA.vehicles.find((v) => v.id === save.selectedVehicle) || DATA.vehicles[0];
      stealBtn.textContent = '🚗 DRIVE ' + veh.name.split('(')[0].trim().toUpperCase();
      stealBtn.classList.remove('zone');
    }
  }

  function switchPanel(name) {
    SFX.playClick();
    activePanel = name;
    stopFire();
    document.querySelectorAll('.screen-layer').forEach((s) => s.classList.remove('active'));
    document.getElementById('screen-' + name).classList.add('active');
    if (name === 'auction') startAuctionLot(lotIdx);
    if (name === 'garage') renderGarage();
  }

  // ===== START SCREEN & 0 -> 100% LOADING =====
  function launchFromStart() {
    SFX.unlock();
    SFX.setMusicEnabled(save.music);
    if (save.music) SFX.startMusic();
    SFX.playClick();

    const start = document.getElementById('start-screen');
    const load = document.getElementById('loading-screen');
    const quote = DATA.shayari[Math.floor(Math.random() * DATA.shayari.length)];
    document.getElementById('load-shayari-hi').textContent = quote.hi;
    document.getElementById('load-shayari-en').textContent = quote.en;

    start.classList.add('hidden');
    load.classList.add('active');

    let pct = 0;
    const fill = document.getElementById('load-bar-fill');
    const txt = document.getElementById('load-pct');
    const iv = setInterval(() => {
      pct = Math.min(100, pct + 8 + Math.random() * 11);
      fill.style.width = Math.round(pct) + '%';
      txt.textContent = 'LOADING ' + Math.round(pct) + '%';
      if (pct >= 100) {
        clearInterval(iv);
        setTimeout(() => {
          start.style.display = 'none';
          load.classList.remove('active');
          gameStarted = true;
          resizeCanvas();
          syncVehicleUi();
          showShayari(0);
          showToast('Move forward, fight enemies, or tap DRIVE!');
        }, 180);
      }
    }, 90);
  }

  // ===== COMBAT =====
  function doFire() {
    SFX.unlock();
    if (activePanel !== 'world' || paused) return;
    if (world.fireWeapon()) SFX.playGunshot();
  }
  function startFire() {
    if (fireTimer) return;
    doFire();
    fireTimer = setInterval(doFire, 150);
  }
  function stopFire() {
    clearInterval(fireTimer);
    fireTimer = null;
  }
  function doPunch() {
    SFX.unlock();
    if (activePanel !== 'world' || paused) return;
    if (world.punch()) SFX.playPunch();
  }
  function doJump() {
    SFX.unlock();
    if (activePanel !== 'world' || paused) return;
    if (world.jump()) SFX.playJump();
  }
  function doGrenade() {
    SFX.unlock();
    if (activePanel !== 'world' || paused) return;
    if (grenades <= 0) { showToast('Knock down enemies for more grenades!'); return; }
    grenades -= 1;
    world.throwGrenade();
    updateHud();
  }

  // ===== AUCTION HALL =====
  function startAuctionLot(index) {
    lotIdx = index % DATA.auctionLots.length;
    const lot = DATA.auctionLots[lotIdx];
    aucBid = lot.startCr;
    aucLeader = 'Opening Floor Bid';
    aucPlayerLeads = false;
    aucTimer = 12;
    aucRivalCd = 2.2;
    aucActive = true;
    aucLog = ['Auctioneer: Lot "' + lot.name + '" opens at ' + formatCr(lot.startCr)];
    renderAuction();
  }

  function placeBid(kind) {
    SFX.unlock();
    if (!aucActive) { startAuctionLot(lotIdx + 1); return; }
    const lot = DATA.auctionLots[lotIdx];
    let add = 100, lbl = '+100 Cr';
    if (kind === '1000') { add = 1000; lbl = '+1 Arab-Kharab'; }
    else if (kind === '5000') { add = 5000; lbl = '+1 Trillion $'; }
    else if (kind === 'allin') { add = Math.max(lot.rivalMax - aucBid + 500, 10000); lbl = 'ALL-IN!'; }
    aucBid += add;
    aucLeader = 'Sheru Bhai (YOU)';
    aucPlayerLeads = true;
    aucTimer = 9.0;
    aucRivalCd = 2.2 + Math.random() * 1.4;
    SFX.playGavel();
    aucLog.unshift('Sheru Bhai roared ' + lbl + ' → ' + formatCr(aucBid));
    if (aucLog.length > 8) aucLog.pop();
    renderAuction();
  }

  function resolveAuction() {
    aucActive = false;
    const lot = DATA.auctionLots[lotIdx];
    SFX.playGavel();
    if (aucPlayerLeads) {
      save.cashCr += lot.rewardCr; save.diamonds += lot.rewardDiamonds; save.rep += lot.rep;
      persist(); updateHud(); SFX.playVictory();
      aucLog.unshift('SOLD TO SHERU BHAI! +' + formatCr(lot.rewardCr) + ' & +' + lot.rewardDiamonds + '💎!');
      showToast('WON! +' + formatCr(lot.rewardCr) + ' & +' + lot.rewardDiamonds + '💎');
    } else {
      aucLog.unshift('Sold to ' + aucLeader + '. Tap Next Lot to reclaim!');
    }
    renderAuction();
  }

  function renderAuction() {
    const lot = DATA.auctionLots[lotIdx];
    document.getElementById('auc-lot-name').textContent = lot.name;
    document.getElementById('auc-current-bid').textContent = formatCr(aucBid);
    const ld = document.getElementById('auc-leader');
    ld.textContent = aucActive ? ('Highest: ' + aucLeader) : (aucPlayerLeads ? 'SOLD TO SHERU BHAI 👑' : 'Sold to ' + aucLeader);
    ld.className = 'auction-leader' + (!aucPlayerLeads && aucActive && aucLeader !== 'Opening Floor Bid' ? ' rival' : '');
    document.getElementById('auc-timer-fill').style.width = Math.max(0, Math.min(100, (aucTimer / 12) * 100)) + '%';
    document.getElementById('auc-timer-label').textContent = aucActive ? ('Hammer drops in ' + aucTimer.toFixed(1) + 's') : 'Lot Complete';
    const feed = document.getElementById('auc-feed');
    feed.replaceChildren();
    aucLog.forEach((line) => { const d = document.createElement('div'); d.textContent = line; feed.appendChild(d); });
  }

  // ===== GARAGE =====
  function renderGarage() {
    const up = document.getElementById('garage-upgrades-card');
    up.replaceChildren();
    const t = document.createElement('div');
    t.style.cssText = 'font-size:12px;font-weight:800;color:#ffd95a;margin-bottom:6px;';
    t.textContent = '⚙️ ROYAL UPGRADES (Saves Offline)';
    up.appendChild(t);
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
        if (save.cashCr < u.cost) { showToast('Need ' + formatCr(u.cost)); return; }
        save.cashCr -= u.cost; save.upgrades[u.key] += 1; save.rep += 45;
        syncPlayerMaxHp(); world.state.player.hp = world.state.player.maxHp;
        SFX.playCoin(); persist(); updateHud(); renderGarage();
        showToast(u.label + ' upgraded to Lv.' + save.upgrades[u.key] + '!');
      });
      row.appendChild(b);
    });
    up.appendChild(row);

    const grid = document.getElementById('garage-vehicles-grid');
    grid.replaceChildren();
    DATA.vehicles.forEach((v) => {
      const owned = save.ownedVehicles.includes(v.id);
      const eq = save.selectedVehicle === v.id;
      const card = document.createElement('div');
      card.className = 'luxury-card';
      const nm = document.createElement('div');
      nm.style.cssText = 'font-weight:800;font-size:14px;color:#fff;';
      nm.textContent = v.name + (eq ? ' ✓' : '');
      const meta = document.createElement('div');
      meta.style.cssText = 'font-size:11px;color:#c8cfd9;margin-top:4px;';
      meta.textContent = v.tag + ' • Speed ' + v.topSpeed + ' • Armor ' + v.armor;
      const br = document.createElement('div');
      br.className = 'btn-row';
      const btn = document.createElement('button');
      btn.className = eq ? 'outline-btn' : 'gold-btn';
      btn.textContent = owned ? (eq ? 'Drive Now' : 'Select & Drive') : ('Buy • ' + formatCr(v.priceCr));
      btn.addEventListener('click', () => {
        if (!owned) {
          if (save.cashCr < v.priceCr) { showToast('Need ' + formatCr(v.priceCr)); return; }
          save.cashCr -= v.priceCr; save.ownedVehicles.push(v.id); save.selectedVehicle = v.id;
          SFX.playCoin(); showToast('Unlocked ' + v.name + '!');
        } else {
          save.selectedVehicle = v.id;
          SFX.playEngineRev(0.55);
        }
        persist(); updateHud();
        world.setVehicleId(v.id);
        if (!world.state.player.inVehicle) world.toggleVehicle(v.id);
        syncVehicleUi();
        switchPanel('world');
      });
      br.appendChild(btn);
      card.append(nm, meta, br);
      grid.appendChild(card);
    });
  }

  // ===== LEADERBOARD & DAILY =====
  function renderLeaderboard() {
    const list = document.getElementById('leaderboard-list');
    list.replaceChildren();
    const rows = DATA.leaderboardRivals.map((r) => ({ name: r.name, netWorthCr: r.netWorthCr, rank: r.rank, you: false }));
    rows.push({ name: 'Sheru Bhai (YOU)', netWorthCr: save.cashCr, rank: getRank().title, you: true });
    rows.sort((a, b) => b.netWorthCr - a.netWorthCr);
    rows.forEach((r, i) => {
      const div = document.createElement('div');
      div.className = 'leader-row' + (r.you ? ' you' : '');
      const l = document.createElement('span');
      l.textContent = '#' + (i + 1) + '  ' + r.name + ' • ' + r.rank;
      const rt = document.createElement('span');
      rt.style.cssText = 'font-weight:800;color:#ffd95a;';
      rt.textContent = formatCr(r.netWorthCr);
      div.append(l, rt);
      list.appendChild(div);
    });
  }

  function openDaily() {
    const claimed = save.lastDailyDate === todayStr();
    const btn = document.getElementById('btn-claim-daily');
    if (claimed) {
      document.getElementById('daily-desc').textContent = 'Already claimed today! Streak: ' + save.streak + ' day(s).';
      btn.disabled = true; btn.textContent = 'Claimed ✓';
    } else {
      const cb = 500 + (save.streak % 7) * 150;
      const db = 50 + (save.streak % 7) * 15;
      document.getElementById('daily-desc').textContent = 'Claim ' + formatCr(cb) + ' and +' + db + ' Diamonds!';
      btn.disabled = false; btn.textContent = 'Claim Reward';
    }
    openModal('modal-daily');
  }

  // ===== TOUCH JOYSTICK =====
  function bindJoystick() {
    const pad = document.getElementById('world-joy');
    const knob = document.getElementById('world-joy-knob');
    let activeId = null;

    function updatePos(cx, cy) {
      const rect = pad.getBoundingClientRect();
      const rx = rect.left + rect.width / 2;
      const ry = rect.top + rect.height / 2;
      const maxR = rect.width * 0.34;
      let dx = cx - rx, dy = cy - ry;
      const d = Math.hypot(dx, dy);
      if (d > maxR) { dx = (dx / d) * maxR; dy = (dy / d) * maxR; }
      knob.style.transform = 'translate(' + dx + 'px,' + dy + 'px)';
      world.state.joyX = dx / maxR;
      world.state.joyY = dy / maxR;
    }
    function reset() {
      activeId = null;
      world.state.joyX = 0; world.state.joyY = 0;
      knob.style.transform = 'translate(0px,0px)';
    }

    pad.addEventListener('pointerdown', (e) => {
      SFX.unlock(); activeId = e.pointerId; pad.setPointerCapture(e.pointerId); updatePos(e.clientX, e.clientY);
    });
    pad.addEventListener('pointermove', (e) => { if (e.pointerId === activeId) updatePos(e.clientX, e.clientY); });
    pad.addEventListener('pointerup', (e) => { if (e.pointerId === activeId) reset(); });
    pad.addEventListener('pointercancel', (e) => { if (e.pointerId === activeId) reset(); });
  }

  function bindHold(id, onDown, onUp) {
    const el = document.getElementById(id);
    if (!el) return;
    el.addEventListener('pointerdown', (e) => { e.preventDefault(); SFX.unlock(); onDown(); });
    ['pointerup', 'pointercancel', 'pointerleave'].forEach((ev) => el.addEventListener(ev, () => onUp && onUp()));
  }

  // ===== WIRE EVENTS =====
  function wire() {
    document.getElementById('btn-play-now').addEventListener('click', launchFromStart);
    document.getElementById('btn-start-music').addEventListener('click', () => {
      save.music = !save.music; SFX.setMusicEnabled(save.music); persist(); syncMusicIcons();
    });
    document.getElementById('btn-music-toggle').addEventListener('click', () => {
      save.music = !save.music; SFX.setMusicEnabled(save.music); persist(); syncMusicIcons();
    });

    document.querySelectorAll('[data-panel]').forEach((b) => {
      b.addEventListener('click', () => switchPanel(b.getAttribute('data-panel')));
    });
    document.querySelectorAll('[data-close]').forEach((b) => {
      b.addEventListener('click', () => closeModal(b.getAttribute('data-close')));
    });

    document.getElementById('btn-quick-wave').addEventListener('click', () => {
      world.startRescueMission();
      grenades = Math.max(grenades, 5);
      updateHud(); syncVehicleUi();
      showShayari(3);
      showToast('Short Mission: Knock down 8 approaching enemies!');
    });
    document.getElementById('btn-quick-shayari').addEventListener('click', () => showShayari());
    document.getElementById('btn-steal-drive').addEventListener('click', () => {
      SFX.unlock();
      world.toggleVehicle(save.selectedVehicle);
      syncVehicleUi();
    });

    document.getElementById('btn-sprint').addEventListener('click', () => {
      world.state.sprint = !world.state.sprint;
      document.getElementById('btn-sprint').classList.toggle('toggled', world.state.sprint);
      SFX.playClick();
    });

    bindHold('btn-fire', startFire, stopFire);
    document.getElementById('btn-punch').addEventListener('click', doPunch);
    document.getElementById('btn-jump').addEventListener('click', doJump);
    document.getElementById('btn-grenade').addEventListener('click', doGrenade);
    bindHold('btn-gas', () => { gasHold = true; }, () => { gasHold = false; });
    bindHold('btn-brake', () => { brakeHold = true; }, () => { brakeHold = false; });
    bindHold('btn-nitro', () => { nitroHold = true; SFX.playNitro(); }, () => { nitroHold = false; });
    document.getElementById('btn-horn').addEventListener('click', () => { SFX.unlock(); SFX.playHorn(); });

    bindJoystick();

    document.querySelectorAll('[data-bid]').forEach((b) => b.addEventListener('click', () => placeBid(b.getAttribute('data-bid'))));
    document.getElementById('btn-auction-next').addEventListener('click', () => startAuctionLot(lotIdx + 1));
    document.getElementById('btn-spawn-selected').addEventListener('click', () => {
      world.setVehicleId(save.selectedVehicle);
      if (!world.state.player.inVehicle) world.toggleVehicle(save.selectedVehicle);
      syncVehicleUi();
      switchPanel('world');
      showToast('Hit the boulevard!');
    });

    document.getElementById('btn-profile').addEventListener('click', () => { renderLeaderboard(); openModal('modal-leaderboard'); });
    document.getElementById('btn-cash-plus').addEventListener('click', () => switchPanel('auction'));
    document.getElementById('btn-diamond-plus').addEventListener('click', openDaily);
    document.getElementById('btn-daily').addEventListener('click', openDaily);
    document.getElementById('btn-leaderboard').addEventListener('click', () => { renderLeaderboard(); openModal('modal-leaderboard'); });
    document.getElementById('btn-settings').addEventListener('click', () => { syncMusicIcons(); openModal('modal-settings'); });
    document.getElementById('btn-pause').addEventListener('click', () => { paused = true; openModal('modal-pause'); });
    document.getElementById('btn-respawn-home').addEventListener('click', () => {
      world.reset(); syncVehicleUi(); closeModal('modal-pause'); switchPanel('world');
    });

    document.getElementById('btn-claim-daily').addEventListener('click', () => {
      if (save.lastDailyDate === todayStr()) return;
      const cb = 500 + (save.streak % 7) * 150;
      const db = 50 + (save.streak % 7) * 15;
      save.cashCr += cb; save.diamonds += db; save.streak += 1; save.lastDailyDate = todayStr(); save.rep += 40;
      persist(); updateHud(); SFX.playVictory();
      showToast('Claimed ' + formatCr(cb) + ' & +' + db + '💎!');
      closeModal('modal-daily');
    });

    document.getElementById('tog-music').addEventListener('click', () => { save.music = !save.music; SFX.setMusicEnabled(save.music); persist(); syncMusicIcons(); });
    document.getElementById('tog-sfx').addEventListener('click', () => { save.sfx = !save.sfx; SFX.setEnabled(save.sfx); persist(); syncMusicIcons(); });
    document.getElementById('tog-subs').addEventListener('click', () => { save.subtitles = !save.subtitles; persist(); syncMusicIcons(); });
    document.getElementById('btn-reset-save').addEventListener('click', () => {
      localStorage.removeItem(SAVE_KEY);
      save = cloneDefault();
      syncPlayerMaxHp(); world.reset(); persist(); updateHud(); syncVehicleUi(); closeModal('modal-settings');
      showToast('Progress reset!');
    });

    // Keyboard controls
    window.addEventListener('keydown', (e) => {
      if (!gameStarted) return;
      if (e.key === 'ArrowUp' || e.key === 'w' || e.key === 'W') world.state.keys.up = true;
      else if (e.key === 'ArrowDown' || e.key === 's' || e.key === 'S') world.state.keys.down = true;
      else if (e.key === 'ArrowLeft' || e.key === 'a' || e.key === 'A') world.state.keys.left = true;
      else if (e.key === 'ArrowRight' || e.key === 'd' || e.key === 'D') world.state.keys.right = true;
      else if (e.key === 'Shift') world.state.keys.nitro = true;
      else if (e.code === 'Space') { e.preventDefault(); doFire(); }
      else if (e.key === 'e' || e.key === 'E' || e.key === 'f' || e.key === 'F') { world.toggleVehicle(save.selectedVehicle); syncVehicleUi(); }
      else if (e.key === 'p' || e.key === 'P') doPunch();
      else if (e.key === 'j' || e.key === 'J') doJump();
      else if (e.key === 'g' || e.key === 'G') doGrenade();
      else if (e.key === 'h' || e.key === 'H') SFX.playHorn();
    });
    window.addEventListener('keyup', (e) => {
      if (e.key === 'ArrowUp' || e.key === 'w' || e.key === 'W') world.state.keys.up = false;
      else if (e.key === 'ArrowDown' || e.key === 's' || e.key === 'S') world.state.keys.down = false;
      else if (e.key === 'ArrowLeft' || e.key === 'a' || e.key === 'A') world.state.keys.left = false;
      else if (e.key === 'ArrowRight' || e.key === 'd' || e.key === 'D') world.state.keys.right = false;
      else if (e.key === 'Shift') world.state.keys.nitro = false;
    });
  }

  // ===== MAIN 60FPS LOOP =====
  let lastTs = performance.now();
  function loop(ts) {
    const dt = Math.min(0.05, Math.max(0.001, (ts - lastTs) / 1000));
    lastTs = ts;

    if (gameStarted && !paused) {
      if (activePanel === 'world') {
        world.update(dt, { paused: false, gas: gasHold, brake: brakeHold, nitro: nitroHold });

        // Drive speedometer
        if (world.state.player.inVehicle) {
          const kmh = Math.round(Math.abs(world.state.speed) * 14.5);
          document.getElementById('drive-speed-txt').textContent = kmh + ' KM/H';
          document.getElementById('drive-nitro-bar').style.width = Math.round(world.state.nitro) + '%';
          if (kmh > 35) {
            engineRevAcc += dt;
            if (engineRevAcc > 0.34) { engineRevAcc = 0; SFX.playEngineRev(Math.min(1, kmh / 260)); }
          }
        }

        // Mission timer pill
        const mp = document.getElementById('mission-pill');
        if (world.state.mission.active) {
          mp.classList.add('visible');
          const t = Math.max(0, Math.ceil(world.state.mission.timeLeft));
          const mm = String(Math.floor(t / 60)).padStart(2, '0');
          const ss = String(t % 60).padStart(2, '0');
          document.getElementById('mission-pill-txt').textContent = '⏱ ' + mm + ':' + ss + ' • ' + world.state.mission.kills + '/' + world.state.mission.targetKills;
        } else {
          mp.classList.remove('visible');
        }
      } else if (activePanel === 'auction' && aucActive) {
        aucTimer -= dt; aucRivalCd -= dt;
        const lot = DATA.auctionLots[lotIdx];
        if (aucRivalCd <= 0 && aucBid < lot.rivalMax) {
          const rivals = ['Black Panther', 'Chhote Boss', 'Golden Jackal'];
          const rv = rivals[Math.floor(Math.random() * rivals.length)];
          const inc = 100 + Math.floor(Math.random() * 3) * 150;
          aucBid += inc; aucLeader = rv; aucPlayerLeads = false;
          aucTimer = Math.max(aucTimer, 6); aucRivalCd = 2.6 + Math.random() * 1.8;
          SFX.playClick();
          aucLog.unshift(rv + ' countered +' + inc + ' Cr → ' + formatCr(aucBid));
          if (aucLog.length > 8) aucLog.pop();
        }
        if (aucTimer <= 0) resolveAuction();
        else renderAuction();
      }
    }

    world.render(wctx, cw, ch);
    world.renderMiniMap(mctx, 120);
    requestAnimationFrame(loop);
  }

  // ===== BOOT =====
  SFX.setEnabled(save.sfx);
  SFX.setMusicEnabled(save.music);
  resizeCanvas();
  window.addEventListener('resize', resizeCanvas);
  wire();
  syncMusicIcons();
  syncVehicleUi();
  updateHud();
  requestAnimationFrame(loop);

  if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.protocol === 'http:')) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
})();
