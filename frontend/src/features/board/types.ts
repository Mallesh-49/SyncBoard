export type BoardRole = 'OWNER' | 'EDITOR' | 'COMMENTER' | 'VIEWER';

export interface Board {
  id: string;
  workspaceId: string;
  title: string;
  description: string | null;
  archived: boolean;
  currentVersion: number;
  role: BoardRole;
  createdAt: string;
  updatedAt: string;
}

export interface BoardMember {
  userId: string;
  email: string;
  displayName: string;
  role: BoardRole;
  joinedAt: string;
}

export interface BoardInvite {
  id: string;
  boardId: string;
  email: string;
  token: string;
  role: BoardRole;
  expiresAt: string;
  acceptedAt: string | null;
}
