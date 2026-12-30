import { apiRequest } from '../../shared/api/apiClient';
import type { Workspace } from './types';

export function listWorkspaces(): Promise<Workspace[]> {
  return apiRequest<Workspace[]>('/workspaces');
}

export function createWorkspace(name: string): Promise<Workspace> {
  return apiRequest<Workspace>('/workspaces', {
    method: 'POST',
    body: JSON.stringify({ name }),
  });
}
