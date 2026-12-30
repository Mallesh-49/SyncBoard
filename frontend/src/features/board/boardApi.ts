import { apiRequest } from '../../shared/api/apiClient';
import type { Board, BoardInvite, BoardMember, BoardRole } from './types';

export function listWorkspaceBoards(workspaceId: string): Promise<Board[]> {
  return apiRequest<Board[]>(`/workspaces/${workspaceId}/boards`);
}

export function createBoard(
  workspaceId: string,
  payload: { title: string; description?: string }
): Promise<Board> {
  return apiRequest<Board>(`/workspaces/${workspaceId}/boards`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listBoardMembers(boardId: string): Promise<BoardMember[]> {
  return apiRequest<BoardMember[]>(`/boards/${boardId}/members`);
}

export function createBoardInvite(
  boardId: string,
  payload: { email: string; role: Exclude<BoardRole, 'OWNER'> }
): Promise<BoardInvite> {
  return apiRequest<BoardInvite>(`/boards/${boardId}/invites`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function acceptBoardInvite(token: string): Promise<Board> {
  return apiRequest<Board>(`/invites/${encodeURIComponent(token)}/accept`, {
    method: 'POST',
  });
}
