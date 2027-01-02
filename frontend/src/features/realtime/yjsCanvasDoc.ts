import * as Y from 'yjs';
import type { CanvasElement } from '../canvas/types';

/**
 * Selective Yjs CRDT wrapper for concurrent canvas element synchronization
 * with local Undo/Redo tracking via Y.UndoManager.
 */
export class YjsCanvasDoc {
  readonly doc: Y.Doc;
  readonly elementsMap: Y.Map<CanvasElement>;
  readonly undoManager: Y.UndoManager;

  constructor() {
    this.doc = new Y.Doc();
    this.elementsMap = this.doc.getMap<CanvasElement>('elements');
    this.undoManager = new Y.UndoManager(this.elementsMap, {
      trackedOrigins: new Set(['local']),
      captureTimeout: 300,
    });
  }

  seedFromRest(elements: CanvasElement[]): void {
    this.doc.transact(() => {
      for (const el of elements) {
        if (!this.elementsMap.has(el.id)) {
          this.elementsMap.set(el.id, el);
        }
      }
    }, 'seed');
  }

  upsertLocal(element: CanvasElement): void {
    this.doc.transact(() => {
      this.elementsMap.set(element.id, element);
    }, 'local');
  }

  deleteLocal(elementId: string): void {
    this.doc.transact(() => {
      this.elementsMap.delete(elementId);
    }, 'local');
  }

  replaceAllLocal(elements: CanvasElement[]): void {
    this.doc.transact(() => {
      for (const key of Array.from(this.elementsMap.keys())) {
        this.elementsMap.delete(key);
      }
      for (const el of elements) {
        this.elementsMap.set(el.id, el);
      }
    }, 'local');
  }

  undo(): boolean {
    if (!this.undoManager.canUndo()) return false;
    this.undoManager.undo();
    return true;
  }

  redo(): boolean {
    if (!this.undoManager.canRedo()) return false;
    this.undoManager.redo();
    return true;
  }

  canUndo(): boolean {
    return this.undoManager.canUndo();
  }

  canRedo(): boolean {
    return this.undoManager.canRedo();
  }

  applyRemoteUpdate(update: Uint8Array): void {
    Y.applyUpdate(this.doc, update, 'remote');
  }

  encodeFullState(): Uint8Array {
    return Y.encodeStateAsUpdate(this.doc);
  }

  getElements(): CanvasElement[] {
    return Array.from(this.elementsMap.values()).sort(
      (a, b) => a.zIndex - b.zIndex || a.id.localeCompare(b.id)
    );
  }

  destroy(): void {
    this.undoManager.destroy();
    this.doc.destroy();
  }
}
