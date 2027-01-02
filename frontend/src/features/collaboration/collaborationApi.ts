import { apiRequest } from '../../shared/api/apiClient';
import type { ActivityLogItem, BoardComment, UserNotification } from './types';

export function listComments(boardId: string): Promise<BoardComment[]> {
  return apiRequest<BoardComment[]>(`/boards/${boardId}/comments`);
}

export function createComment(
  boardId: string,
  payload: { content: string; elementId?: string; parentId?: string }
): Promise<BoardComment> {
  return apiRequest<BoardComment>(`/boards/${boardId}/comments`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function toggleCommentResolve(
  boardId: string,
  commentId: string,
  resolved: boolean
): Promise<BoardComment> {
  return apiRequest<BoardComment>(`/boards/${boardId}/comments/${commentId}/resolve`, {
    method: 'PATCH',
    body: JSON.stringify({ resolved }),
  });
}

export function toggleCommentReaction(
  boardId: string,
  commentId: string,
  emoji: string
): Promise<BoardComment> {
  return apiRequest<BoardComment>(`/boards/${boardId}/comments/${commentId}/reactions`, {
    method: 'POST',
    body: JSON.stringify({ emoji }),
  });
}

export function listActivity(boardId: string): Promise<ActivityLogItem[]> {
  return apiRequest<ActivityLogItem[]>(`/boards/${boardId}/activity`);
}

export function listNotifications(): Promise<UserNotification[]> {
  return apiRequest<UserNotification[]>('/notifications');
}

export function markNotificationRead(notificationId: string): Promise<UserNotification> {
  return apiRequest<UserNotification>(`/notifications/${notificationId}/read`, {
    method: 'PATCH',
  });
}
