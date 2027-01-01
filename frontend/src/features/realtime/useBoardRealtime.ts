import { useCallback, useEffect, useRef, useState } from 'react';
import { env } from '../../config/env';
import { getStoredToken } from '../../shared/api/apiClient';
import type { CanvasElement } from '../canvas/types';
import type {
  ConnectionStatus,
  PresenceUser,
  RemoteCursor,
  WsMessage,
  WsMessageType,
} from './types';
import { YjsCanvasDoc } from './yjsCanvasDoc';

const CURSOR_COLORS = ['#f43f5e', '#38bdf8', '#10b981', '#f59e0b', '#a855f7', '#ec4899'];

function pickColor(userId: string): string {
  let hash = 0;
  for (let i = 0; i < userId.length; i++) {
    hash = (hash * 31 + userId.charCodeAt(i)) | 0;
  }
  return CURSOR_COLORS[Math.abs(hash) % CURSOR_COLORS.length];
}

export function buildBoardWsUrl(boardId: string, token: string): string {
  const apiUrl = new URL(env.apiBaseUrl);
  const wsProtocol = apiUrl.protocol === 'https:' ? 'wss:' : 'ws:';
  return `${wsProtocol}//${apiUrl.host}/ws/boards/${boardId}?token=${encodeURIComponent(token)}`;
}

interface UseBoardRealtimeOptions {
  boardId: string;
  currentUserId?: string;
  canEdit?: boolean;
  onRemoteElementCreate?: (element: CanvasElement) => void;
  onRemoteElementUpdate?: (element: CanvasElement) => void;
  onRemoteElementDelete?: (elementId: string) => void;
}

export function useBoardRealtime({
  boardId,
  currentUserId,
  canEdit = false,
  onRemoteElementCreate,
  onRemoteElementUpdate,
  onRemoteElementDelete,
}: UseBoardRealtimeOptions) {
  const [status, setStatus] = useState<ConnectionStatus>('disconnected');
  const [activeUsers, setActiveUsers] = useState<PresenceUser[]>([]);
  const [remoteCursors, setRemoteCursors] = useState<Record<string, RemoteCursor>>({});
  const [yjsElements, setYjsElements] = useState<CanvasElement[]>([]);

  const wsRef = useRef<WebSocket | null>(null);
  const yjsRef = useRef<YjsCanvasDoc | null>(null);
  const lastCursorSentAtRef = useRef<number>(0);
  const callbacksRef = useRef({
    onRemoteElementCreate,
    onRemoteElementUpdate,
    onRemoteElementDelete,
  });

  useEffect(() => {
    callbacksRef.current = {
      onRemoteElementCreate,
      onRemoteElementUpdate,
      onRemoteElementDelete,
    };
  }, [onRemoteElementCreate, onRemoteElementUpdate, onRemoteElementDelete]);

  useEffect(() => {
    const yjsDoc = new YjsCanvasDoc();
    yjsRef.current = yjsDoc;

    const handleMapChange = () => {
      setYjsElements(yjsDoc.getElements());
    };
    yjsDoc.elementsMap.observe(handleMapChange);

    const handleDocUpdate = (update: Uint8Array, origin: unknown) => {
      if (origin !== 'local') return;
      const ws = wsRef.current;
      if (ws && ws.readyState === WebSocket.OPEN) {
        ws.send(update);
      }
    };
    yjsDoc.doc.on('update', handleDocUpdate);

    return () => {
      yjsDoc.elementsMap.unobserve(handleMapChange);
      yjsDoc.doc.off('update', handleDocUpdate);
      yjsDoc.destroy();
      yjsRef.current = null;
    };
  }, [boardId]);

  useEffect(() => {
    const token = getStoredToken();
    if (!token || typeof WebSocket === 'undefined') {
      setStatus('disconnected');
      return;
    }

    let disposed = false;
    let reconnectTimer: number | undefined;

    function connect() {
      if (disposed) return;
      setStatus('connecting');

      const ws = new WebSocket(buildBoardWsUrl(boardId, token!));
      ws.binaryType = 'arraybuffer';
      wsRef.current = ws;

      ws.onopen = () => {
        if (!disposed) {
          setStatus('connected');
        }
      };

      ws.onmessage = (event) => {
        if (event.data instanceof ArrayBuffer) {
          yjsRef.current?.applyRemoteUpdate(new Uint8Array(event.data));
          return;
        }

        try {
          const msg = JSON.parse(String(event.data)) as WsMessage<Record<string, unknown>>;

          if (msg.type === 'PRESENCE_STATE' && msg.payload?.users) {
            setActiveUsers(msg.payload.users as PresenceUser[]);
            return;
          }

          if (msg.type === 'USER_JOINED' && msg.payload) {
            const joined = msg.payload as unknown as PresenceUser;
            setActiveUsers((prev) =>
              prev.some((u) => u.userId === joined.userId) ? prev : [...prev, joined]
            );
            if (canEdit && yjsRef.current && ws.readyState === WebSocket.OPEN) {
              ws.send(yjsRef.current.encodeFullState());
            }
            return;
          }

          if (msg.type === 'USER_LEFT' && msg.senderId) {
            const leftId = msg.senderId;
            setActiveUsers((prev) => prev.filter((u) => u.userId !== leftId));
            setRemoteCursors((prev) => {
              const next = { ...prev };
              delete next[leftId];
              return next;
            });
            return;
          }

          if (msg.type === 'CURSOR_MOVE' && msg.senderId && msg.senderId !== currentUserId) {
            const x = Number(msg.payload?.x ?? 0);
            const y = Number(msg.payload?.y ?? 0);
            const senderId = msg.senderId;
            setRemoteCursors((prev) => ({
              ...prev,
              [senderId]: {
                userId: senderId,
                displayName: msg.senderName ?? 'Collaborator',
                x,
                y,
                color: pickColor(senderId),
              },
            }));
            return;
          }

          if (msg.type === 'ELEMENT_CREATE' && msg.payload) {
            callbacksRef.current.onRemoteElementCreate?.(msg.payload as unknown as CanvasElement);
            return;
          }

          if (msg.type === 'ELEMENT_UPDATE' && msg.payload) {
            callbacksRef.current.onRemoteElementUpdate?.(msg.payload as unknown as CanvasElement);
            return;
          }

          if (msg.type === 'ELEMENT_DELETE' && msg.payload?.id) {
            callbacksRef.current.onRemoteElementDelete?.(String(msg.payload.id));
          }
        } catch {
          // Ignore malformed frames
        }
      };

      ws.onclose = () => {
        wsRef.current = null;
        if (!disposed) {
          setStatus('disconnected');
          reconnectTimer = window.setTimeout(connect, 2000);
        }
      };
    }

    connect();

    return () => {
      disposed = true;
      if (reconnectTimer !== undefined) {
        window.clearTimeout(reconnectTimer);
      }
      wsRef.current?.close();
      wsRef.current = null;
    };
  }, [boardId, canEdit, currentUserId]);

  const sendMessage = useCallback((type: WsMessageType, payload: unknown) => {
    const ws = wsRef.current;
    if (ws && ws.readyState === WebSocket.OPEN) {
      ws.send(JSON.stringify({ type, payload }));
    }
  }, []);

  const sendCursor = useCallback(
    (x: number, y: number) => {
      const now = Date.now();
      if (now - lastCursorSentAtRef.current < 40) return;
      lastCursorSentAtRef.current = now;
      sendMessage('CURSOR_MOVE', { x, y });
    },
    [sendMessage]
  );

  const seedYjsElements = useCallback((elements: CanvasElement[]) => {
    yjsRef.current?.seedFromRest(elements);
  }, []);

  const upsertYjsElement = useCallback((element: CanvasElement) => {
    yjsRef.current?.upsertLocal(element);
  }, []);

  const deleteYjsElement = useCallback((id: string) => {
    yjsRef.current?.deleteLocal(id);
  }, []);

  const sendElementCreate = useCallback(
    (element: CanvasElement) => sendMessage('ELEMENT_CREATE', element),
    [sendMessage]
  );

  const sendElementUpdate = useCallback(
    (element: CanvasElement) => sendMessage('ELEMENT_UPDATE', element),
    [sendMessage]
  );

  const sendElementDelete = useCallback(
    (id: string) => sendMessage('ELEMENT_DELETE', { id }),
    [sendMessage]
  );

  return {
    status,
    activeUsers,
    remoteCursors: Object.values(remoteCursors),
    yjsElements,
    seedYjsElements,
    upsertYjsElement,
    deleteYjsElement,
    sendCursor,
    sendElementCreate,
    sendElementUpdate,
    sendElementDelete,
  };
}
