export interface BoardSnapshotSummary {
  id: string;
  boardId: string;
  version: number;
  label: string;
  elementCount: number;
  createdByName: string;
  createdAt: string;
}
