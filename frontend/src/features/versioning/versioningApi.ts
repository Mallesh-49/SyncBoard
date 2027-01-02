import { apiRequest } from '../../shared/api/apiClient';
import type { CanvasElement } from '../canvas/types';
import type { BoardSnapshotSummary } from './types';

export function listSnapshots(boardId: string): Promise<BoardSnapshotSummary[]> {
  return apiRequest<BoardSnapshotSummary[]>(`/boards/${boardId}/snapshots`);
}

export function createSnapshot(boardId: string, label: string): Promise<BoardSnapshotSummary> {
  return apiRequest<BoardSnapshotSummary>(`/boards/${boardId}/snapshots`, {
    method: 'POST',
    body: JSON.stringify({ label }),
  });
}

export function restoreSnapshot(boardId: string, snapshotId: string): Promise<CanvasElement[]> {
  return apiRequest<CanvasElement[]>(`/boards/${boardId}/snapshots/${snapshotId}/restore`, {
    method: 'POST',
  });
}
