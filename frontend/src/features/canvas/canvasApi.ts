import { apiRequest } from '../../shared/api/apiClient';
import type { CanvasElement, SaveCanvasElementPayload } from './types';

export function listCanvasElements(boardId: string): Promise<CanvasElement[]> {
  return apiRequest<CanvasElement[]>(`/boards/${boardId}/elements`);
}

export function createCanvasElement(
  boardId: string,
  payload: SaveCanvasElementPayload
): Promise<CanvasElement> {
  return apiRequest<CanvasElement>(`/boards/${boardId}/elements`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function updateCanvasElement(
  boardId: string,
  elementId: string,
  payload: SaveCanvasElementPayload
): Promise<CanvasElement> {
  return apiRequest<CanvasElement>(`/boards/${boardId}/elements/${elementId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function deleteCanvasElement(boardId: string, elementId: string): Promise<void> {
  return apiRequest<void>(`/boards/${boardId}/elements/${elementId}`, {
    method: 'DELETE',
  });
}
