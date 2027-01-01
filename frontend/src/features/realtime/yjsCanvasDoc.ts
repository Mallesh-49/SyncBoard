import * as Y from 'yjs';
import type { CanvasElement } from '../canvas/types';

/**
 * Selective Yjs CRDT wrapper for concurrent canvas element synchronization.
 * Permissions, auth, and REST persistence remain server-authoritative.
 */
export class YjsCanvasDoc {
  readonly doc: Y.Doc;
  readonly elementsMap: Y.Map<CanvasElement>;

  constructor() {
    this.doc = new Y.Doc();
    this.elementsMap = this.doc.getMap<CanvasElement>('elements');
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
    this.doc.destroy();
  }
}
