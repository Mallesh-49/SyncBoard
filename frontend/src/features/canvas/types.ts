export type ElementType =
  | 'RECTANGLE'
  | 'CIRCLE'
  | 'STICKY_NOTE'
  | 'TEXT'
  | 'CONNECTOR'
  | 'FREEHAND';

export type CanvasTool = 'SELECT' | ElementType;

export interface CanvasElement {
  id: string;
  boardId: string;
  type: ElementType;
  x: number;
  y: number;
  width: number;
  height: number;
  rotation: number;
  zIndex: number;
  style: Record<string, unknown>;
  data: Record<string, unknown>;
  version: number;
  updatedAt?: string;
}

export interface SaveCanvasElementPayload {
  id?: string;
  type: ElementType;
  x: number;
  y: number;
  width: number;
  height: number;
  rotation: number;
  zIndex: number;
  style: Record<string, unknown>;
  data: Record<string, unknown>;
}
