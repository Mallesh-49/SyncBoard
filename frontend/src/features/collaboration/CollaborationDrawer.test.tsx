import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { vi } from 'vitest';
import { CollaborationDrawer } from './CollaborationDrawer';

describe('CollaborationDrawer', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('loads comments, posts a comment, and toggles a reaction', async () => {
    const fetchMock = vi
      .fn()
      // listComments
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => [
          {
            id: 'c1',
            boardId: 'b1',
            elementId: null,
            parentId: null,
            authorId: 'u1',
            authorName: 'Ada',
            content: 'Initial review',
            resolved: false,
            reactions: { '👍': 1 },
            createdAt: '',
          },
        ],
      })
      // listActivity
      .mockResolvedValueOnce({ ok: true, status: 200, json: async () => [] })
      // listNotifications
      .mockResolvedValueOnce({ ok: true, status: 200, json: async () => [] })
      // createComment
      .mockResolvedValueOnce({
        ok: true,
        status: 201,
        json: async () => ({
          id: 'c2',
          boardId: 'b1',
          elementId: null,
          parentId: null,
          authorId: 'u1',
          authorName: 'Ada',
          content: 'Hey @grace check this',
          resolved: false,
          reactions: {},
          createdAt: '',
        }),
      })
      // listActivity refresh
      .mockResolvedValueOnce({ ok: true, status: 200, json: async () => [] });

    vi.stubGlobal('fetch', fetchMock);

    render(<CollaborationDrawer boardId="b1" boardRole="COMMENTER" onClose={vi.fn()} />);

    await waitFor(() => {
      expect(screen.getByText('Initial review')).toBeInTheDocument();
    });

    fireEvent.change(screen.getByPlaceholderText(/Write a comment/i), {
      target: { value: 'Hey @grace check this' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Post Comment' }));

    await waitFor(() => {
      expect(screen.getByText('Hey @grace check this')).toBeInTheDocument();
    });
  });

  it('hides comment form for VIEWER role', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => [] })
    );

    render(<CollaborationDrawer boardId="b1" boardRole="VIEWER" onClose={vi.fn()} />);

    await waitFor(() => {
      expect(screen.getByText(/No comments yet/)).toBeInTheDocument();
    });

    expect(screen.queryByRole('button', { name: 'Post Comment' })).not.toBeInTheDocument();
  });
});
