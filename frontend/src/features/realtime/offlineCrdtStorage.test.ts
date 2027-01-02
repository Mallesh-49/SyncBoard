import {
  clearOfflineDirtyFlag,
  loadOfflineCrdtState,
  saveOfflineCrdtState,
} from './offlineCrdtStorage';
import { YjsCanvasDoc } from './yjsCanvasDoc';

describe('offlineCrdtStorage', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it('persists and restores binary Yjs state with dirty flag', () => {
    const doc = new YjsCanvasDoc();
    doc.upsertLocal({
      id: 'el-offline-1',
      boardId: 'b1',
      type: 'STICKY_NOTE',
      x: 42,
      y: 84,
      width: 180,
      height: 160,
      rotation: 0,
      zIndex: 1,
      style: {},
      data: { text: 'Offline note' },
      version: 1,
    });

    const encoded = doc.encodeFullState();
    saveOfflineCrdtState('b1', encoded, true);

    const loaded = loadOfflineCrdtState('b1');
    expect(loaded.dirty).toBe(true);
    expect(loaded.state).not.toBeNull();

    const recovered = new YjsCanvasDoc();
    recovered.applyRemoteUpdate(loaded.state!);
    expect(recovered.getElements()).toHaveLength(1);
    expect(recovered.getElements()[0].data.text).toBe('Offline note');

    clearOfflineDirtyFlag('b1');
    expect(loadOfflineCrdtState('b1').dirty).toBe(false);

    doc.destroy();
    recovered.destroy();
  });
});
