// Local to this browser and origin. Storage failures are returned to the caller.
const MODES = new Set(['abc', 'thai', 'rail', 'rail_1', 'rail_11', 'battle']);
const PREFIX = 'godline.web.progress.v1.';
function keyFor(mode) {
  if (!MODES.has(mode)) throw new TypeError('Unknown game mode');
  return PREFIX + mode;
}
function validSnapshot(value) {
  return value !== null && typeof value === 'object' && !Array.isArray(value);
}
export function loadProgress(storage, mode) {
  const key = keyFor(mode);
  try {
    const raw = storage.getItem(key);
    if (raw === null) return {ok: true, value: null};
    const value = JSON.parse(raw);
    if (!validSnapshot(value)) return {ok: false, error: 'invalid_data'};
    return {ok: true, value};
  } catch (error) {
    return {ok: false, error: error instanceof SyntaxError ? 'invalid_data' : 'unavailable'};
  }
}
export function saveProgress(storage, mode, snapshot) {
  const key = keyFor(mode);
  if (!validSnapshot(snapshot)) return {ok: false, error: 'invalid_data'};
  try {
    const encoded = JSON.stringify(snapshot);
    const decoded = JSON.parse(encoded);
    if (!validSnapshot(decoded)) return {ok: false, error: 'invalid_data'};
    storage.setItem(key, encoded);
    return {ok: true};
  } catch {
    return {ok: false, error: 'unavailable'};
  }
}
// Access can itself throw, e.g. when browser storage is disabled.
export function browserStorage() {
  try {
    const value = globalThis.localStorage;
    return value && typeof value.getItem === 'function' && typeof value.setItem === 'function'
      ? {ok: true, value} : {ok: false, error: 'unavailable'};
  }
  catch { return {ok: false, error: 'unavailable'}; }
}
