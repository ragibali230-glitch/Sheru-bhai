/* Web Audio API synthesizer for Sheru Bhai: Royal Empire (zero external audio files) */
(function () {
  'use strict';

  let ctx = null;
  let enabled = true;
  let lastShotAt = 0;

  function ensureContext() {
    if (!enabled) return null;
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
    for (let i = 0; i < len; i++) {
      data[i] = (Math.random() * 2 - 1);
    }
    return buf;
  }

  const SheruAudio = {
    setEnabled(flag) {
      enabled = !!flag;
    },
    isEnabled() {
      return enabled;
    },
    unlock() {
      ensureContext();
    },
    playClick() {
      const c = ensureContext();
      if (!c) return;
      const now = c.currentTime;
      const osc = c.createOscillator();
      const g = c.createGain();
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(640, now);
      osc.frequency.exponentialRampToValueAtTime(280, now + 0.05);
      g.gain.setValueAtTime(0.08, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.055);
      osc.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.06);
    },
    playGunshot() {
      const c = ensureContext();
      if (!c) return;
      const nowMs = performance.now();
      if (nowMs - lastShotAt < 75) return;
      lastShotAt = nowMs;

      const now = c.currentTime;
      // Low punch body
      const osc = c.createOscillator();
      const oscG = c.createGain();
      osc.type = 'sawtooth';
      osc.frequency.setValueAtTime(190, now);
      osc.frequency.exponentialRampToValueAtTime(42, now + 0.11);
      oscG.gain.setValueAtTime(0.24, now);
      oscG.gain.exponentialRampToValueAtTime(0.001, now + 0.12);
      osc.connect(oscG); oscG.connect(c.destination);
      osc.start(now); osc.stop(now + 0.13);

      // Filtered noise crack
      const buf = noiseBuffer(0.11);
      if (buf) {
        const src = c.createBufferSource();
        src.buffer = buf;
        const flt = c.createBiquadFilter();
        flt.type = 'bandpass';
        flt.frequency.setValueAtTime(1850, now);
        flt.Q.setValueAtTime(0.9, now);
        const ng = c.createGain();
        ng.gain.setValueAtTime(0.28, now);
        ng.gain.exponentialRampToValueAtTime(0.001, now + 0.1);
        src.connect(flt); flt.connect(ng); ng.connect(c.destination);
        src.start(now); src.stop(now + 0.11);
      }
    },
    playExplosion() {
      const c = ensureContext();
      if (!c) return;
      const now = c.currentTime;

      // Deep sub boom
      const osc = c.createOscillator();
      const og = c.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(135, now);
      osc.frequency.exponentialRampToValueAtTime(26, now + 0.55);
      og.gain.setValueAtTime(0.45, now);
      og.gain.exponentialRampToValueAtTime(0.001, now + 0.6);
      osc.connect(og); og.connect(c.destination);
      osc.start(now); osc.stop(now + 0.62);

      // Filtered blast rumble
      const buf = noiseBuffer(0.65);
      if (buf) {
        const src = c.createBufferSource();
        src.buffer = buf;
        const flt = c.createBiquadFilter();
        flt.type = 'lowpass';
        flt.frequency.setValueAtTime(980, now);
        flt.frequency.exponentialRampToValueAtTime(140, now + 0.58);
        const ng = c.createGain();
        ng.gain.setValueAtTime(0.38, now);
        ng.gain.exponentialRampToValueAtTime(0.001, now + 0.62);
        src.connect(flt); flt.connect(ng); ng.connect(c.destination);
        src.start(now); src.stop(now + 0.64);
      }
    },
    playHitSpark() {
      const c = ensureContext();
      if (!c) return;
      const now = c.currentTime;
      const osc = c.createOscillator();
      const g = c.createGain();
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(1180 + Math.random() * 260, now);
      osc.frequency.exponentialRampToValueAtTime(420, now + 0.07);
      g.gain.setValueAtTime(0.09, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.075);
      osc.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.08);
    },
    playGavel() {
      const c = ensureContext();
      if (!c) return;
      const now = c.currentTime;
      [0, 0.14].forEach((offset, idx) => {
        const t = now + offset;
        const osc = c.createOscillator();
        const g = c.createGain();
        osc.type = 'triangle';
        osc.frequency.setValueAtTime(idx === 0 ? 180 : 155, t);
        osc.frequency.exponentialRampToValueAtTime(48, t + 0.11);
        g.gain.setValueAtTime(0.32, t);
        g.gain.exponentialRampToValueAtTime(0.001, t + 0.13);
        osc.connect(g); g.connect(c.destination);
        osc.start(t); osc.stop(t + 0.14);
      });
    },
    playCoin() {
      const c = ensureContext();
      if (!c) return;
      const now = c.currentTime;
      [880, 1175, 1568].forEach((freq, i) => {
        const t = now + i * 0.065;
        const osc = c.createOscillator();
        const g = c.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(freq, t);
        g.gain.setValueAtTime(0.11, t);
        g.gain.exponentialRampToValueAtTime(0.001, t + 0.18);
        osc.connect(g); g.connect(c.destination);
        osc.start(t); osc.stop(t + 0.2);
      });
    },
    playVictory() {
      const c = ensureContext();
      if (!c) return;
      const now = c.currentTime;
      [523.25, 659.25, 783.99, 1046.5].forEach((f, i) => {
        const t = now + i * 0.11;
        const osc = c.createOscillator();
        const g = c.createGain();
        osc.type = 'triangle';
        osc.frequency.setValueAtTime(f, t);
        g.gain.setValueAtTime(0.14, t);
        g.gain.exponentialRampToValueAtTime(0.001, t + 0.34);
        osc.connect(g); g.connect(c.destination);
        osc.start(t); osc.stop(t + 0.36);
      });
    },
    playEngineRev(speedRatio) {
      const c = ensureContext();
      if (!c) return;
      const now = c.currentTime;
      const osc = c.createOscillator();
      const g = c.createGain();
      osc.type = 'sawtooth';
      const base = 58 + Math.min(1, Math.max(0, speedRatio)) * 130;
      osc.frequency.setValueAtTime(base, now);
      osc.frequency.linearRampToValueAtTime(base * 1.18, now + 0.12);
      g.gain.setValueAtTime(0.06, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.16);
      const flt = c.createBiquadFilter();
      flt.type = 'lowpass';
      flt.frequency.setValueAtTime(320 + speedRatio * 550, now);
      osc.connect(flt); flt.connect(g); g.connect(c.destination);
      osc.start(now); osc.stop(now + 0.17);
    },
    playHorn() {
      const c = ensureContext();
      if (!c) return;
      const now = c.currentTime;
      [410, 515].forEach((freq) => {
        const osc = c.createOscillator();
        const g = c.createGain();
        osc.type = 'sawtooth';
        osc.frequency.setValueAtTime(freq, now);
        g.gain.setValueAtTime(0.06, now);
        g.gain.exponentialRampToValueAtTime(0.001, now + 0.34);
        const flt = c.createBiquadFilter();
        flt.type = 'lowpass';
        flt.frequency.setValueAtTime(1200, now);
        osc.connect(flt); flt.connect(g); g.connect(c.destination);
        osc.start(now); osc.stop(now + 0.35);
      });
    },
    playNitro() {
      const c = ensureContext();
      if (!c) return;
      const now = c.currentTime;
      const buf = noiseBuffer(0.32);
      if (!buf) return;
      const src = c.createBufferSource();
      src.buffer = buf;
      const flt = c.createBiquadFilter();
      flt.type = 'bandpass';
      flt.frequency.setValueAtTime(420, now);
      flt.frequency.exponentialRampToValueAtTime(1900, now + 0.28);
      const g = c.createGain();
      g.gain.setValueAtTime(0.14, now);
      g.gain.exponentialRampToValueAtTime(0.001, now + 0.32);
      src.connect(flt); flt.connect(g); g.connect(c.destination);
      src.start(now); src.stop(now + 0.33);
    },
    speakShayari(text, allowSpeech) {
      if (!enabled || !allowSpeech || !('speechSynthesis' in window)) return;
      try {
        window.speechSynthesis.cancel();
        const u = new SpeechSynthesisUtterance(text);
        u.lang = 'hi-IN';
        u.rate = 0.92;
        u.pitch = 0.85;
        window.speechSynthesis.speak(u);
      } catch (e) {
        // silent fallback
      }
    }
  };

  window.SheruAudio = SheruAudio;
})();
