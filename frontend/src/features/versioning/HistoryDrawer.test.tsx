import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { vi } from 'vitest';
import { HistoryDrawer } from './HistoryDrawer';

describe('HistoryDrawer', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('lists snapshots, saves a new snapshot, and restores a snapshot', async () => {
    const onRestored = vi.fn();
    const fetchMock = vi
      .fn()
      // listSnapshots
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => [
          {
            id: 's1',
            boardId: 'b1',
            version: 2,
            label: 'Initial layout',
            elementCount: 3,
            createdByName: 'Ada',
            createdAt: '',
          },
        ],
      })
      // createSnapshot
      .mockResolvedValueOnce({
        ok: true,
        status: 201,
        json: async () => ({
          id: 's2',
          boardId: 'b1',
          version: 3,
          label: 'Milestone 2',
          elementCount: 4,
          createdByName: 'Ada',
          createdAt: '',
        }),
      })
      // restoreSnapshot
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => [{ id: 'e1', type: 'RECTANGLE' }],
      });

    vi.stubGlobal('fetch', fetchMock);

    render(
      <HistoryDrawer boardId="b1" boardRole="EDITOR" onRestored={onRestored} onClose={vi.fn()} />
    );

    await waitFor(() => {
      expect(screen.getByText('Initial layout')).toBeInTheDocument();
    });

    fireEvent.change(screen.getByPlaceholderText(/Snapshot label/i), {
      target: { value: 'Milestone 2' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Save Snapshot' }));

    await waitFor(() => {
      expect(screen.getByText('Milestone 2')).toBeInTheDocument();
    });

    fireEvent.click(screen.getAllByRole('button', { name: 'Restore' })[0]);

    await waitFor(() => {
      expect(onRestored).toHaveBeenCalledWith([{ id: 'e1', type: 'RECTANGLE' }]);
    });
  });
});
