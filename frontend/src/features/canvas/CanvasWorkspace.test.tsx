import { render, screen, waitFor } from '@testing-library/react';
import { vi } from 'vitest';
import { AuthProvider } from '../auth/AuthContext';
import { CanvasWorkspace } from './CanvasWorkspace';
import type { Board } from '../board/types';

const baseBoard: Board = {
  id: 'b1',
  workspaceId: 'ws1',
  title: 'System Architecture',
  description: null,
  archived: false,
  currentVersion: 1,
  role: 'EDITOR',
  createdAt: '',
  updatedAt: '',
};

describe('CanvasWorkspace', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('loads and renders persisted canvas elements for an editor', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: async () => [
          {
            id: 'e1',
            boardId: 'b1',
            type: 'STICKY_NOTE',
            x: 100,
            y: 100,
            width: 180,
            height: 160,
            rotation: 0,
            zIndex: 1,
            style: {},
            data: { text: 'Event Bus' },
            version: 1,
          },
        ],
      })
    );

    render(
      <AuthProvider>
        <CanvasWorkspace board={baseBoard} onBack={vi.fn()} />
      </AuthProvider>
    );

    await waitFor(() => {
      expect(screen.getByText('Event Bus')).toBeInTheDocument();
    });

    expect(screen.getByRole('button', { name: 'Rectangle' })).toBeEnabled();
    expect(screen.getByRole('button', { name: 'Sticky Note' })).toBeEnabled();
  });

  it('disables editing tools for VIEWER role', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        json: async () => [],
      })
    );

    render(
      <AuthProvider>
        <CanvasWorkspace board={{ ...baseBoard, role: 'VIEWER' }} onBack={vi.fn()} />
      </AuthProvider>
    );

    await waitFor(() => {
      expect(screen.getByText(/Read-only/)).toBeInTheDocument();
    });

    expect(screen.getByRole('button', { name: 'Rectangle' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Select' })).toBeEnabled();
  });
});
