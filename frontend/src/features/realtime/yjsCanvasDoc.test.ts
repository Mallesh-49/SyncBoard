import * as Y from 'yjs';
import type { CanvasElement } from '../canvas/types';
import { YjsCanvasDoc } from './yjsCanvasDoc';

function makeElement(id: string, x: number, text = ''): CanvasElement {
  return {
    id,
    boardId: 'b1',
    type: 'STICKY_NOTE',
    x,
    y: 50,
    width: 180,
    height: 160,
    rotation: 0,
    zIndex: 1,
    style: {},
    data: { text },
    version: 1,
  };
}

describe('YjsCanvasDoc', () => {
  it('converges two peers on simultaneous edits via binary updates', () => {
    const docA = new YjsCanvasDoc();
    const docB = new YjsCanvasDoc();

    const updatesForB: Uint8Array[] = [];
    const updatesForA: Uint8Array[] = [];

    docA.doc.on('update', (u: Uint8Array, origin: unknown) => {
      if (origin === 'local') updatesForB.push(u);
    });
    docB.doc.on('update', (u: Uint8Array, origin: unknown) => {
      if (origin === 'local') updatesForA.push(u);
    });

    // Simultaneous local edits on different elements
    docA.upsertLocal(makeElement('el-1', 100, 'From A'));
    docB.upsertLocal(makeElement('el-2', 300, 'From B'));

    // Exchange binary CRDT updates
    updatesForB.forEach((u) => docB.applyRemoteUpdate(u));
    updatesForA.forEach((u) => docA.applyRemoteUpdate(u));

    expect(docA.getElements().map((e) => e.id).sort()).toEqual(['el-1', 'el-2']);
    expect(docB.getElements().map((e) => e.id).sort()).toEqual(['el-1', 'el-2']);
    expect(docA.getElements()).toEqual(docB.getElements());

    docA.destroy();
    docB.destroy();
  });

  it('syncs full state to a late-joining peer without overwriting existing CRDT state', () => {
    const docA = new YjsCanvasDoc();
    docA.upsertLocal(makeElement('el-1', 200, 'Latest'));

    const lateJoiner = new YjsCanvasDoc();
    Y.applyUpdate(lateJoiner.doc, docA.encodeFullState(), 'remote');

    // Seeding older REST state should not overwrite el-1 already in CRDT
    lateJoiner.seedFromRest([makeElement('el-1', 10, 'Stale'), makeElement('el-2', 20, 'RestOnly')]);

    const el1 = lateJoiner.elementsMap.get('el-1');
    expect(el1?.x).toBe(200);
    expect(el1?.data.text).toBe('Latest');
    expect(lateJoiner.elementsMap.has('el-2')).toBe(true);

    docA.destroy();
    lateJoiner.destroy();
  });

  it('supports local undo and redo via Y.UndoManager', () => {
    const doc = new YjsCanvasDoc();
    doc.upsertLocal(makeElement('el-1', 100, 'Step 1'));
    expect(doc.getElements()).toHaveLength(1);
    expect(doc.canUndo()).toBe(true);

    expect(doc.undo()).toBe(true);
    expect(doc.getElements()).toHaveLength(0);
    expect(doc.canRedo()).toBe(true);

    expect(doc.redo()).toBe(true);
    expect(doc.getElements()).toHaveLength(1);
    expect(doc.getElements()[0].data.text).toBe('Step 1');

    doc.destroy();
  });
});
