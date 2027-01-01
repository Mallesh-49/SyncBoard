import { act, renderHook } from '@testing-library/react';
import { vi } from 'vitest';
import { buildBoardWsUrl, useBoardRealtime } from './useBoardRealtime';

class MockWebSocket {
  static OPEN = 1;
  static instances: MockWebSocket[] = [];

  url: string;
  readyState = MockWebSocket.OPEN;
  onopen: (() => void) | null = null;
  onmessage: ((event: { data: string }) => void) | null = null;
  onclose: (() => void) | null = null;
  send = vi.fn();
  close = vi.fn();

  constructor(url: string) {
    this.url = url;
    MockWebSocket.instances.push(this);
  }
}

describe('useBoardRealtime', () => {
  beforeEach(() => {
    localStorage.setItem('collabspace_token', 'jwt-abc');
    MockWebSocket.instances = [];
    vi.stubGlobal('WebSocket', MockWebSocket as unknown as typeof WebSocket);
  });

  afterEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('builds WebSocket URL with boardId and token', () => {
    const url = buildBoardWsUrl('board-1', 'tok-123');
    expect(url).toBe('ws://localhost:8080/ws/boards/board-1?token=tok-123');
  });

  it('tracks presence, remote cursors, and remote element events', () => {
    const onCreate = vi.fn();
    const onUpdate = vi.fn();
    const onDelete = vi.fn();

    const { result } = renderHook(() =>
      useBoardRealtime({
        boardId: 'board-1',
        currentUserId: 'u1',
        onRemoteElementCreate: onCreate,
        onRemoteElementUpdate: onUpdate,
        onRemoteElementDelete: onDelete,
      })
    );

    const ws = MockWebSocket.instances[0];
    expect(ws.url).toContain('/ws/boards/board-1?token=jwt-abc');

    act(() => {
      ws.onopen?.();
      ws.onmessage?.({
        data: JSON.stringify({
          type: 'PRESENCE_STATE',
          payload: { users: [{ userId: 'u2', displayName: 'Grace', role: 'EDITOR' }] },
        }),
      });
      ws.onmessage?.({
        data: JSON.stringify({
          type: 'CURSOR_MOVE',
          senderId: 'u2',
          senderName: 'Grace',
          payload: { x: 120, y: 240 },
        }),
      });
      ws.onmessage?.({
        data: JSON.stringify({
          type: 'ELEMENT_DELETE',
          senderId: 'u2',
          payload: { id: 'el-9' },
        }),
      });
    });

    expect(result.current.status).toBe('connected');
    expect(result.current.activeUsers).toHaveLength(1);
    expect(result.current.remoteCursors[0]).toMatchObject({
      userId: 'u2',
      displayName: 'Grace',
      x: 120,
      y: 240,
    });
    expect(onDelete).toHaveBeenCalledWith('el-9');
  });
});
