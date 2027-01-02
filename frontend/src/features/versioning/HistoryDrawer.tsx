import { useEffect, useState, type FormEvent } from 'react';
import type { BoardRole } from '../board/types';
import type { CanvasElement } from '../canvas/types';
import type { BoardSnapshotSummary } from './types';
import * as versioningApi from './versioningApi';

interface HistoryDrawerProps {
  boardId: string;
  boardRole: BoardRole;
  onRestored: (elements: CanvasElement[]) => void;
  onClose: () => void;
}

export function HistoryDrawer({ boardId, boardRole, onRestored, onClose }: HistoryDrawerProps) {
  const canEdit = boardRole === 'OWNER' || boardRole === 'EDITOR';

  const [snapshots, setSnapshots] = useState<BoardSnapshotSummary[]>([]);
  const [label, setLabel] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    versioningApi
      .listSnapshots(boardId)
      .then(setSnapshots)
      .catch((err: unknown) => {
        setError(err instanceof Error ? err.message : 'Failed to load snapshots');
      });
  }, [boardId]);

  async function handleCreateSnapshot(e: FormEvent) {
    e.preventDefault();
    if (!label.trim() || !canEdit) return;
    setError(null);
    setBusy(true);
    try {
      const created = await versioningApi.createSnapshot(boardId, label.trim());
      setSnapshots((prev) => [created, ...prev]);
      setLabel('');
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to create snapshot');
    } finally {
      setBusy(false);
    }
  }

  async function handleRestore(snapshotId: string) {
    if (!canEdit) return;
    setError(null);
    setBusy(true);
    try {
      const restored = await versioningApi.restoreSnapshot(boardId, snapshotId);
      onRestored(restored);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to restore snapshot');
    } finally {
      setBusy(false);
    }
  }

  return (
    <aside className="w-80 shrink-0 border-l border-slate-800 bg-slate-900 flex flex-col h-full">
      <div className="flex items-center justify-between border-b border-slate-800 px-4 py-3">
        <h2 className="text-sm font-semibold text-white">Version History</h2>
        <button
          type="button"
          onClick={onClose}
          className="rounded px-2 py-1 text-xs text-slate-400 hover:bg-slate-800 hover:text-white"
        >
          Close
        </button>
      </div>

      {error && (
        <div role="alert" className="bg-rose-950/70 px-3 py-2 text-xs text-rose-200">
          {error}
        </div>
      )}

      {canEdit && (
        <form onSubmit={handleCreateSnapshot} className="border-b border-slate-800 p-3 space-y-2">
          <input
            type="text"
            value={label}
            onChange={(e) => setLabel(e.target.value)}
            placeholder="Snapshot label (e.g. v1.0 Architecture)"
            className="w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs text-white focus:border-indigo-500 focus:outline-none"
          />
          <button
            type="submit"
            disabled={busy}
            className="w-full rounded-lg bg-indigo-600 py-1.5 text-xs font-medium text-white hover:bg-indigo-500 disabled:opacity-50"
          >
            Save Snapshot
          </button>
        </form>
      )}

      <div className="flex-1 overflow-y-auto p-3 space-y-2.5">
        {snapshots.map((snap) => (
          <div
            key={snap.id}
            className="rounded-lg border border-slate-800 bg-slate-950/70 p-3 text-xs space-y-1.5"
          >
            <div className="flex items-center justify-between">
              <span className="font-semibold text-white">{snap.label}</span>
              <span className="rounded bg-slate-800 px-1.5 py-0.5 text-[10px] text-indigo-300">
                v{snap.version}
              </span>
            </div>
            <p className="text-[11px] text-slate-400">
              {snap.elementCount} elements &middot; by {snap.createdByName}
            </p>
            {canEdit && (
              <button
                type="button"
                disabled={busy}
                onClick={() => void handleRestore(snap.id)}
                className="mt-1 rounded border border-slate-700 px-2.5 py-1 text-[11px] text-slate-200 hover:border-indigo-500 hover:text-white disabled:opacity-50"
              >
                Restore
              </button>
            )}
          </div>
        ))}
        {snapshots.length === 0 && (
          <p className="text-xs text-slate-500">No snapshots saved yet.</p>
        )}
      </div>
    </aside>
  );
}
