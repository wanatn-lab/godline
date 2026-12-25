const TRACKS = {
  abc: 'audio/giggles-stomp.wav',
  rail: 'audio/sunny-tram.wav',
  battle: 'audio/monster-chalk.wav',
};

export class BackgroundMusic {
  constructor({ audio = new Audio(), storage, onBlocked = () => {} } = {}) {
    this.audio = audio;
    this.storage = storage;
    this.onBlocked = onBlocked;
    this.mode = null;
    this.suspended = false;
    this.blocked = false;
    try { this.enabled = storage?.getItem('godline.music.enabled') !== 'false'; }
    catch { this.enabled = true; }
    audio.loop = true;
    audio.volume = 0.12;
    audio.preload = 'none';
  }
  start(mode) {
    if (!TRACKS[mode]) return;
    this.mode = mode;
    this.audio.pause();
    this.audio.src = TRACKS[mode];
    this.suspended = false;
    this.play();
  }
  play() {
    if (!this.mode || !this.enabled || this.suspended) return;
    this.blocked = false;
    const playing = this.audio.play();
    playing?.catch(() => { if (this.mode && this.enabled && !this.suspended) { this.blocked = true; this.onBlocked(); } });
  }
  setEnabled(enabled) {
    this.enabled = enabled;
    try { this.storage?.setItem('godline.music.enabled', String(enabled)); } catch {}
    if (enabled) this.play(); else this.audio.pause();
  }
  suspend() { this.suspended = true; this.audio.pause(); }
  resume() { this.suspended = false; this.play(); }
  stop() { this.audio.pause(); this.mode = null; this.suspended = false; }
}
