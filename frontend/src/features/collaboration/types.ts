export interface BoardComment {
  id: string;
  boardId: string;
  elementId: string | null;
  parentId: string | null;
  authorId: string;
  authorName: string;
  content: string;
  resolved: boolean;
  reactions: Record<string, number>;
  createdAt: string;
}

export interface ActivityLogItem {
  id: string;
  boardId: string;
  actorId: string;
  actorName: string;
  actionType: string;
  summary: string;
  createdAt: string;
}

export interface UserNotification {
  id: string;
  boardId: string | null;
  type: string;
  message: string;
  read: boolean;
  createdAt: string;
}
