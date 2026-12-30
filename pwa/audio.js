/* Web Audio API synthesizer + Royal Hip-Hop background beat for Sheru Bhai: Royal Empire */
(function () {
  'use strict';

  let ctx = null;
  let sfxEnabled = true;
  let musicEnabled = true;
  let musicPlaying = false;
  let musicTimer = null;
  let musicStep = 0;
  let lastShotAt = 0;

  function ensureContext() {
    if (!ctx) {
      const AC = window.AudioContext || window.webkitAudioContext;
      if (!AC) return null;
      try {
        ctx = new AC();
      } catch (e) {
        return null;
      }
    }
    if (ctx.state === 'suspended') {
      ctx.resume().catch(() => {});
    }
    return ctx;
  }

  function noiseBuffer(durationSec) {
    const c = ensureContext();
    if (!c) return null;
    const len = Math.max(1, Math.floor(c.sampleRate * durationSec));
    const buf = c.createBuffer(1, len, c.sampleRate);
    const data = buf.getChannelData(0);
    for (let i = 0; i < len; i++) data[i] = Math.random() * 2 - 1;
    return buf;
  }

  /* ===== Synthesized Royal Beat (96 BPM — 16th-note step sequencer) ===== */
  const BASS_NOTES = [55, 55, 0, 55, 65.41, 0, 55, 0, 49, 49, 0, 49, 61.74, 0, 41.2, 0];
  const LEAD_NOTES = [220, 0, 261.63, 277.18, 0, 220, 0, 196, 220, 0, 329.63, 0, 293.66, 261.63, 220, 0];

  function playMusicTick() {
    if (!musicEnabled || !musicPlaying) return;
    const c = ensureContext();
    if (!c || c.state !== 'running') return;
    const now = c.currentTime;
    const s = musicStep % 16;

    // Kick on 0, 6, 8, 14
    if (s === 0 || s === 6 || s === 8 || s === 14) {
      const osc = c.createOscillator();
      const g = c.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(128, now);
      osc.frequency.exponentialRampToValueAtTime(38, now + 0.14);
      g.gain.setValueAtTime(0.18, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.17);
      osc.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.18);
    }

    // Crisp snare/clap on 4 and 12
    if (s === 4 || s === 12) {
      const buf = noiseBuffer(0.11);
      if (buf) {
        const src = c.createBufferSource();
        src.buffer = buf;
        const flt = c.createBiquadFilter();
        flt.type = 'bandpass';
        flt.frequency.setValueAtTime(1600, now);
        const g = c.createGain();
        g.gain.setValueAtTime(0.075, now);
        g.gain.exponentialRampToValueAtTime(0.001, now + 0.1);
        src.connect(flt); flt.connect(g); g.connect(c.destination);
        src.start(now); src.stop(now + 0.11);
      }
    }

    // Closed hi-hat groove
    if (s % 2 === 0 || s === 11 || s === 15) {
      const buf = noiseBuffer(0.035);
      if (buf) {
        const src = c.createBufferSource();
        src.buffer = buf;
        const flt = c.createBiquadFilter();
        flt.type = 'highpass';
        flt.frequency.setValueAtTime(7500, now);
        const g = c.createGain();
        g.gain.setValueAtTime(s % 4 === 2 ? 0.032 : 0.018, now);
        g.gain.exponentialRampToValueAtTime(0.001, now + 0.03);
        src.connect(flt); flt.connect(g); g.connect(c.destination);
        src.start(now); src.stop(now + 0.035);
      }
    }

    // Deep sub-bass line
    const bf = BASS_NOTES[s];
    if (bf > 0) {
      const osc = c.createOscillator();
      const g = c.createGain();
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(bf, now);
      g.gain.setValueAtTime(0.09, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.24);
      osc.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.25);
    }

    // Royal golden pluck melody (sitar-inspired harmonic)
    const lf = LEAD_NOTES[s];
    if (lf > 0 && Math.floor(musicStep / 16) % 2 === 0) {
      const osc = c.createOscillator();
      const flt = c.createBiquadFilter();
      const g = c.createGain();
      osc.type = 'sawtooth';
      osc.frequency.setValueAtTime(lf, now);
      flt.type = 'lowpass';
      flt.frequency.setValueAtTime(1450, now);
      flt.frequency.exponentialRampToValueAtTime(420, now + 0.2);
      g.gain.setValueAtTime(0.032, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.22);
      osc.connect(flt); flt.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.23);
    }

    musicStep += 1;
  }

  const SheruAudio = {
    setEnabled(flag) {
      sfxEnabled = !!flag;
    },
    setMusicEnabled(flag) {
      musicEnabled = !!flag;
      if (musicEnabled) {
        this.startMusic();
      } else {
        this.stopMusic();
      }
    },
    isEnabled() {
      return sfxEnabled;
    },
    isMusicEnabled() {
      return musicEnabled;
    },
    unlock() {
      ensureContext();
      if (musicEnabled && !musicPlaying) this.startMusic();
    },
    startMusic() {
      if (!musicEnabled) return;
      ensureContext();
      if (musicPlaying) return;
      musicPlaying = true;
      musicTimer = setInterval(playMusicTick, 156); // ~96 BPM 16th notes
    },
    stopMusic() {
      musicPlaying = false;
      if (musicTimer) {
        clearInterval(musicTimer);
        musicTimer = null;
      }
    },
    playClick() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      const osc = c.createOscillator(); const g = c.createGain();
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(640, now);
      osc.frequency.exponentialRampToValueAtTime(280, now + 0.05);
      g.gain.setValueAtTime(0.08, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.055);
      osc.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.06);
    },
    playGunshot() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const nowMs = performance.now();
      if (nowMs - lastShotAt < 75) return;
      lastShotAt = nowMs;
      const now = c.currentTime;

      const osc = c.createOscillator(); const oscG = c.createGain();
      osc.type = 'sawtooth';
      osc.frequency.setValueAtTime(195, now);
      osc.frequency.exponentialRampToValueAtTime(42, now + 0.11);
      oscG.gain.setValueAtTime(0.22, now);
      oscG.gain.exponentialRampToValueAtTime(0.001, now + 0.12);
      osc.connect(oscG); oscG.connect(c.destination);
      osc.start(now); osc.stop(now + 0.13);

      const buf = noiseBuffer(0.11);
      if (buf) {
        const src = c.createBufferSource(); src.buffer = buf;
        const flt = c.createBiquadFilter(); flt.type = 'bandpass';
        flt.frequency.setValueAtTime(1900, now); flt.Q.setValueAtTime(0.9, now);
        const ng = c.createGain();
        ng.gain.setValueAtTime(0.26, now);
        ng.gain.exponentialRampToValueAtTime(0.001, now + 0.1);
        src.connect(flt); flt.connect(ng); ng.connect(c.destination);
        src.start(now); src.stop(now + 0.11);
      }
    },
    playPunch() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      const osc = c.createOscillator(); const g = c.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(170, now);
      osc.frequency.exponentialRampToValueAtTime(48, now + 0.13);
      g.gain.setValueAtTime(0.32, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.14);
      osc.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.15);
      const buf = noiseBuffer(0.08);
      if (buf) {
        const src = c.createBufferSource(); src.buffer = buf;
        const ng = c.createGain();
        ng.gain.setValueAtTime(0.16, now);
        ng.gain.exponentialRampToValueAtTime(0.001, now + 0.08);
        src.connect(ng); ng.connect(c.destination);
        src.start(now); src.stop(now + 0.085);
      }
    },
    playJump() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      const osc = c.createOscillator(); const g = c.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(180, now);
      osc.frequency.exponentialRampToValueAtTime(430, now + 0.12);
      g.gain.setValueAtTime(0.1, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.14);
      osc.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.15);
    },
    playCarDoor() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      const osc = c.createOscillator(); const g = c.createGain();
      osc.type = 'square';
      osc.frequency.setValueAtTime(150, now);
      osc.frequency.exponentialRampToValueAtTime(52, now + 0.09);
      g.gain.setValueAtTime(0.16, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.1);
      osc.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.11);
    },
    playCrash() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      const buf = noiseBuffer(0.18);
      if (buf) {
        const src = c.createBufferSource(); src.buffer = buf;
        const flt = c.createBiquadFilter(); flt.type = 'lowpass';
        flt.frequency.setValueAtTime(750, now);
        const g = c.createGain();
        g.gain.setValueAtTime(0.24, now);
        g.gain.exponentialRampToValueAtTime(0.001, now + 0.18);
        src.connect(flt); flt.connect(g); g.connect(c.destination);
        src.start(now); src.stop(now + 0.19);
      }
    },
    playExplosion() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      const osc = c.createOscillator(); const og = c.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(140, now);
      osc.frequency.exponentialRampToValueAtTime(24, now + 0.56);
      og.gain.setValueAtTime(0.45, now);
      og.gain.exponentialRampToValueAtTime(0.001, now + 0.6);
      osc.connect(og); og.connect(c.destination);
      osc.start(now); osc.stop(now + 0.62);

      const buf = noiseBuffer(0.66);
      if (buf) {
        const src = c.createBufferSource(); src.buffer = buf;
        const flt = c.createBiquadFilter(); flt.type = 'lowpass';
        flt.frequency.setValueAtTime(980, now);
        flt.frequency.exponentialRampToValueAtTime(130, now + 0.6);
        const ng = c.createGain();
        ng.gain.setValueAtTime(0.38, now);
        ng.gain.exponentialRampToValueAtTime(0.001, now + 0.63);
        src.connect(flt); flt.connect(ng); ng.connect(c.destination);
        src.start(now); src.stop(now + 0.65);
      }
    },
    playHitSpark() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      const osc = c.createOscillator(); const g = c.createGain();
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(1180 + Math.random() * 260, now);
      osc.frequency.exponentialRampToValueAtTime(420, now + 0.07);
      g.gain.setValueAtTime(0.09, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.075);
      osc.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.08);
    },
    playGavel() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      [0, 0.14].forEach((offset, idx) => {
        const t = now + offset;
        const osc = c.createOscillator(); const g = c.createGain();
        osc.type = 'triangle';
        osc.frequency.setValueAtTime(idx === 0 ? 185 : 155, t);
        osc.frequency.exponentialRampToValueAtTime(46, t + 0.11);
        g.gain.setValueAtTime(0.32, t);
        g.gain.exponentialRampToValueAtTime(0.001, t + 0.13);
        osc.connect(g); g.connect(c.destination);
        osc.start(t); osc.stop(t + 0.14);
      });
    },
    playCoin() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      [880, 1175, 1568].forEach((freq, i) => {
        const t = now + i * 0.06;
        const osc = c.createOscillator(); const g = c.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(freq, t);
        g.gain.setValueAtTime(0.11, t);
        g.gain.exponentialRampToValueAtTime(0.001, t + 0.18);
        osc.connect(g); g.connect(c.destination);
        osc.start(t); osc.stop(t + 0.2);
      });
    },
    playVictory() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      [523.25, 659.25, 783.99, 1046.5].forEach((f, i) => {
        const t = now + i * 0.11;
        const osc = c.createOscillator(); const g = c.createGain();
        osc.type = 'triangle';
        osc.frequency.setValueAtTime(f, t);
        g.gain.setValueAtTime(0.14, t);
        g.gain.exponentialRampToValueAtTime(0.001, t + 0.34);
        osc.connect(g); g.connect(c.destination);
        osc.start(t); osc.stop(t + 0.36);
      });
    },
    playEngineRev(speedRatio) {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      const osc = c.createOscillator(); const g = c.createGain();
      osc.type = 'sawtooth';
      const base = 54 + Math.min(1, Math.max(0, speedRatio)) * 125;
      osc.frequency.setValueAtTime(base, now);
      osc.frequency.linearRampToValueAtTime(base * 1.15, now + 0.12);
      g.gain.setValueAtTime(0.055, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.15);
      const flt = c.createBiquadFilter(); flt.type = 'lowpass';
      flt.frequency.setValueAtTime(300 + speedRatio * 520, now);
      osc.connect(flt); flt.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.16);
    },
    playHorn() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      [410, 515].forEach((freq) => {
        const osc = c.createOscillator(); const g = c.createGain();
        osc.type = 'sawtooth';
        osc.frequency.setValueAtTime(freq, now);
        g.gain.setValueAtTime(0.06, now);
        g.gain.exponentialRampToValueAtTime(0.001, now + 0.32);
        const flt = c.createBiquadFilter(); flt.type = 'lowpass';
        flt.frequency.setValueAtTime(1200, now);
        osc.connect(flt); flt.connect(g); g.connect(c.destination);
        osc.start(now); osc.stop(now + 0.34);
      });
    },
    playNitro() {
      if (!sfxEnabled) return;
      const c = ensureContext(); if (!c) return;
      const now = c.currentTime;
      const buf = noiseBuffer(0.32); if (!buf) return;
      const src = c.createBufferSource(); src.buffer = buf;
      const flt = c.createBiquadFilter(); flt.type = 'bandpass';
      flt.frequency.setValueAtTime(420, now);
      flt.frequency.exponentialRampToValueAtTime(1900, now + 0.28);
      const g = c.createGain();
      g.gain.setValueAtTime(0.14, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.32);
      src.connect(flt); flt.connect(g); g.connect(c.destination);
      src.start(now); src.stop(now + 0.33);
    },
    speakShayari(text, allowSpeech) {
      if (!sfxEnabled || !allowSpeech || !('speechSynthesis' in window)) return;
      try {
        window.speechSynthesis.cancel();
        const u = new SpeechSynthesisUtterance(text);
        u.lang = 'hi-IN'; u.rate = 0.92; u.pitch = 0.85;
        window.speechSynthesis.speak(u);
      } catch (e) {}
    }
  };

  window.SheruAudio = SheruAudio;
})();
