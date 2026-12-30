import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { vi } from 'vitest';
import App from './App';

describe('App Auth & Workspace flow', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('renders Sign In form when unauthenticated and switches to Register', () => {
    render(<App />);

    expect(screen.getByText('Sign in to your workspace')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Register' }));
    expect(screen.getByLabelText('Display Name')).toBeInTheDocument();
  });

  it('signs in and loads workspace dashboard', async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => ({
          accessToken: 'jwt-123',
          tokenType: 'Bearer',
          user: { id: 'u1', email: 'ada@collabspace.dev', displayName: 'Ada', avatarUrl: null },
        }),
      })
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => [
          { id: 'ws1', name: 'Core Engineering', slug: 'core-eng', role: 'OWNER', createdAt: '' },
        ],
      })
      .mockResolvedValueOnce({
        ok: true,
        status: 200,
        json: async () => [
          {
            id: 'b1',
            workspaceId: 'ws1',
            title: 'Architecture Board',
            description: null,
            archived: false,
            currentVersion: 1,
            role: 'OWNER',
            createdAt: '',
            updatedAt: '',
          },
        ],
      });

    vi.stubGlobal('fetch', fetchMock);

    render(<App />);

    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'ada@collabspace.dev' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'password123' } });
    const signInButtons = screen.getAllByRole('button', { name: 'Sign In' });
    fireEvent.click(signInButtons[signInButtons.length - 1]);

    await waitFor(() => {
      expect(screen.getByText('Core Engineering')).toBeInTheDocument();
      expect(screen.getByText('Architecture Board')).toBeInTheDocument();
    });
  });
});
