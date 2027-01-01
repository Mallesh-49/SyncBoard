export type WsMessageType =
  | 'PRESENCE_STATE'
  | 'USER_JOINED'
  | 'USER_LEFT'
  | 'CURSOR_MOVE'
  | 'ELEMENT_CREATE'
  | 'ELEMENT_UPDATE'
  | 'ELEMENT_DELETE'
  | 'ERROR';

export interface PresenceUser {
  userId: string;
  displayName: string;
  role: string;
}

export interface RemoteCursor {
  userId: string;
  displayName: string;
  x: number;
  y: number;
  color: string;
}

export interface WsMessage<T = unknown> {
  type: WsMessageType;
  senderId?: string | null;
  senderName?: string | null;
  payload?: T;
}

export type ConnectionStatus = 'connecting' | 'connected' | 'disconnected';
