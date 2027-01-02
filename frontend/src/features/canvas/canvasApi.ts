import { env } from '../../config/env';
import { apiRequest, getStoredToken } from '../../shared/api/apiClient';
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

export async function fetchCrdtState(boardId: string): Promise<Uint8Array | null> {
  const token = getStoredToken();
  const headers = new Headers();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const response = await fetch(`${env.apiBaseUrl}/boards/${boardId}/crdt-state`, {
    method: 'GET',
    headers,
  });

  if (response.status === 204) {
    return null;
  }
  if (!response.ok) {
    throw new Error(`Failed to fetch CRDT state (${response.status})`);
  }

  const buffer = await response.arrayBuffer();
  return new Uint8Array(buffer);
}

export async function saveCrdtState(boardId: string, state: Uint8Array): Promise<void> {
  const token = getStoredToken();
  const headers = new Headers({
    'Content-Type': 'application/octet-stream',
  });
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const body = new Uint8Array(state).buffer;
  const response = await fetch(`${env.apiBaseUrl}/boards/${boardId}/crdt-state`, {
    method: 'PUT',
    headers,
    body,
  });

  if (!response.ok) {
    throw new Error(`Failed to save CRDT state (${response.status})`);
  }
}
