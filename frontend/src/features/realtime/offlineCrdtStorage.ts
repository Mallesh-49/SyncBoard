const STATE_PREFIX = 'collabspace_crdt_state_';
const DIRTY_PREFIX = 'collabspace_crdt_dirty_';

export function uint8ToBase64(bytes: Uint8Array): string {
  let binary = '';
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary);
}

export function base64ToUint8(base64: string): Uint8Array {
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

export function saveOfflineCrdtState(boardId: string, state: Uint8Array, dirty: boolean): void {
  try {
    localStorage.setItem(`${STATE_PREFIX}${boardId}`, uint8ToBase64(state));
    if (dirty) {
      localStorage.setItem(`${DIRTY_PREFIX}${boardId}`, '1');
    } else {
      localStorage.removeItem(`${DIRTY_PREFIX}${boardId}`);
    }
  } catch {
    // Ignore storage quota errors
  }
}

export function loadOfflineCrdtState(boardId: string): {
  state: Uint8Array | null;
  dirty: boolean;
} {
  try {
    const raw = localStorage.getItem(`${STATE_PREFIX}${boardId}`);
    const dirty = localStorage.getItem(`${DIRTY_PREFIX}${boardId}`) === '1';
    if (!raw) {
      return { state: null, dirty };
    }
    return { state: base64ToUint8(raw), dirty };
  } catch {
    return { state: null, dirty: false };
  }
}

export function clearOfflineDirtyFlag(boardId: string): void {
  try {
    localStorage.removeItem(`${DIRTY_PREFIX}${boardId}`);
  } catch {
    // Ignore
  }
}
