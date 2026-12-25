const EFFECTS = new Set(['ui_tap','trace_start','trace_complete','trace_retry','round_win','round_retry','kaiju_walk','kaiju_fire','building_hit','building_collapse','cart_escape','cart_roll_loop','chase_blast','chase_step','timer_tick','battle_windup','battle_fire','battle_water','battle_crystal','battle_hit']);

export class SoundEffects {
  constructor({storage, createAudio = () => new Audio()} = {}) {
    this.storage = storage;
    this.createAudio = createAudio;
    this.active = new Set();
    this.loop = null;
    this.suspended = false;
    try { this.enabled = storage?.getItem('godline.sfx.enabled') !== 'false'; }
    catch { this.enabled = true; }
  }
  play(name, volume = .35, loop = false) {
    if (!EFFECTS.has(name) || !this.enabled || this.suspended) return null;
    if (loop && this.loop) return this.loop;
    const audio = this.createAudio();
    audio.src = `sfx/${name}.wav`;
    audio.volume = volume;
    audio.loop = loop;
    if (loop) this.loop = audio;
    this.active.add(audio);
    const cleanup = () => { this.active.delete(audio); if (this.loop === audio) this.loop = null; };
    audio.addEventListener('ended', cleanup, {once:true});
    audio.addEventListener('error', cleanup, {once:true});
    audio.play()?.catch(cleanup);
    return audio;
  }
  stopLoop() { if (this.loop) { this.loop.pause(); this.active.delete(this.loop); this.loop = null; } }
  stopAll() { for (const audio of this.active) audio.pause(); this.active.clear(); this.loop = null; }
  setEnabled(enabled) {
    this.enabled = enabled;
    try { this.storage?.setItem('godline.sfx.enabled', String(enabled)); } catch {}
    if (!enabled) this.stopAll();
  }
  suspend() { this.suspended = true; this.stopAll(); }
  resume() { this.suspended = false; }
}
