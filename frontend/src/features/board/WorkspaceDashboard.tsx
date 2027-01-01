import { useEffect, useState, type FormEvent } from 'react';
import { useAuth } from '../auth/AuthContext';
import { CanvasWorkspace } from '../canvas/CanvasWorkspace';
import * as workspaceApi from '../workspace/workspaceApi';
import type { Workspace } from '../workspace/types';
import * as boardApi from './boardApi';
import type { Board, BoardMember, BoardRole } from './types';

export function WorkspaceDashboard() {
  const { user, logout } = useAuth();
  const [workspaces, setWorkspaces] = useState<Workspace[]>([]);
  const [selectedWorkspaceId, setSelectedWorkspaceId] = useState<string>('');
  const [boards, setBoards] = useState<Board[]>([]);
  const [selectedBoard, setSelectedBoard] = useState<Board | null>(null);
  const [members, setMembers] = useState<BoardMember[]>([]);

  const [newWorkspaceName, setNewWorkspaceName] = useState('');
  const [newBoardTitle, setNewBoardTitle] = useState('');
  const [inviteEmail, setInviteEmail] = useState('');
  const [inviteRole, setInviteRole] = useState<Exclude<BoardRole, 'OWNER'>>('EDITOR');
  const [createdInviteToken, setCreatedInviteToken] = useState<string | null>(null);
  const [acceptToken, setAcceptToken] = useState('');
  const [activeCanvasBoard, setActiveCanvasBoard] = useState<Board | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    workspaceApi
      .listWorkspaces()
      .then((list) => {
        setWorkspaces(list);
        if (list.length > 0) {
          setSelectedWorkspaceId(list[0].id);
        }
      })
      .catch((err: unknown) => {
        setError(err instanceof Error ? err.message : 'Failed to load workspaces');
      });
  }, []);

  useEffect(() => {
    if (!selectedWorkspaceId) {
      setBoards([]);
      return;
    }

    boardApi
      .listWorkspaceBoards(selectedWorkspaceId)
      .then((list) => setBoards(list))
      .catch((err: unknown) => {
        setError(err instanceof Error ? err.message : 'Failed to load boards');
      });
  }, [selectedWorkspaceId]);

  useEffect(() => {
    if (!selectedBoard) {
      setMembers([]);
      return;
    }

    boardApi
      .listBoardMembers(selectedBoard.id)
      .then(setMembers)
      .catch((err: unknown) => {
        setError(err instanceof Error ? err.message : 'Failed to load board members');
      });
  }, [selectedBoard]);

  async function handleCreateWorkspace(e: FormEvent) {
    e.preventDefault();
    if (!newWorkspaceName.trim()) return;
    setError(null);
    try {
      const ws = await workspaceApi.createWorkspace(newWorkspaceName.trim());
      setWorkspaces((prev) => [...prev, ws]);
      setSelectedWorkspaceId(ws.id);
      setNewWorkspaceName('');
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to create workspace');
    }
  }

  async function handleCreateBoard(e: FormEvent) {
    e.preventDefault();
    if (!selectedWorkspaceId || !newBoardTitle.trim()) return;
    setError(null);
    try {
      const board = await boardApi.createBoard(selectedWorkspaceId, {
        title: newBoardTitle.trim(),
      });
      setBoards((prev) => [board, ...prev]);
      setNewBoardTitle('');
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to create board');
    }
  }

  async function handleInvite(e: FormEvent) {
    e.preventDefault();
    if (!selectedBoard || !inviteEmail.trim()) return;
    setError(null);
    try {
      const invite = await boardApi.createBoardInvite(selectedBoard.id, {
        email: inviteEmail.trim(),
        role: inviteRole,
      });
      setCreatedInviteToken(invite.token);
      setInviteEmail('');
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to create invite');
    }
  }

  async function handleAcceptInvite(e: FormEvent) {
    e.preventDefault();
    if (!acceptToken.trim()) return;
    setError(null);
    try {
      const board = await boardApi.acceptBoardInvite(acceptToken.trim());
      setBoards((prev) => [board, ...prev.filter((b) => b.id !== board.id)]);
      setAcceptToken('');
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to accept invite');
    }
  }

  if (activeCanvasBoard) {
    return (
      <CanvasWorkspace
        board={activeCanvasBoard}
        onBack={() => setActiveCanvasBoard(null)}
      />
    );
  }

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <header className="border-b border-slate-800 bg-slate-900/70 px-6 py-4 flex items-center justify-between">
        <div>
          <h1 className="text-lg font-semibold text-white">CollabSpace</h1>
          <p className="text-xs text-slate-400">Signed in as {user?.displayName} ({user?.email})</p>
        </div>
        <button
          type="button"
          onClick={logout}
          className="rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-300 hover:bg-slate-800"
        >
          Sign Out
        </button>
      </header>

      <main className="mx-auto max-w-6xl p-6 space-y-6">
        {error && (
          <div role="alert" className="rounded-lg border border-rose-800 bg-rose-950/60 px-4 py-3 text-sm text-rose-200">
            {error}
          </div>
        )}

        <section className="grid gap-6 md:grid-cols-3">
          <div className="rounded-xl border border-slate-800 bg-slate-900 p-5 space-y-4">
            <h2 className="text-sm font-semibold uppercase tracking-wider text-slate-300">Workspaces</h2>
            <form onSubmit={handleCreateWorkspace} className="flex gap-2">
              <input
                type="text"
                value={newWorkspaceName}
                onChange={(e) => setNewWorkspaceName(e.target.value)}
                placeholder="New workspace..."
                className="flex-1 rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-sm text-white focus:border-indigo-500 focus:outline-none"
              />
              <button
                type="submit"
                className="rounded-lg bg-indigo-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-indigo-500"
              >
                Create
              </button>
            </form>

            <ul className="space-y-1.5">
              {workspaces.map((ws) => (
                <li key={ws.id}>
                  <button
                    type="button"
                    onClick={() => {
                      setSelectedWorkspaceId(ws.id);
                      setSelectedBoard(null);
                    }}
                    className={`w-full rounded-lg px-3 py-2 text-left text-sm transition ${
                      ws.id === selectedWorkspaceId
                        ? 'bg-indigo-600/20 text-indigo-300 border border-indigo-500/40'
                        : 'hover:bg-slate-800 text-slate-300'
                    }`}
                  >
                    <div className="font-medium">{ws.name}</div>
                    <div className="text-xs text-slate-400">{ws.role}</div>
                  </button>
                </li>
              ))}
              {workspaces.length === 0 && (
                <li className="text-xs text-slate-500">No workspaces yet. Create one above.</li>
              )}
            </ul>

            <form onSubmit={handleAcceptInvite} className="pt-4 border-t border-slate-800 space-y-2">
              <label htmlFor="acceptToken" className="block text-xs font-medium text-slate-400">
                Join Board via Invite Token
              </label>
              <div className="flex gap-2">
                <input
                  id="acceptToken"
                  type="text"
                  value={acceptToken}
                  onChange={(e) => setAcceptToken(e.target.value)}
                  placeholder="Paste invite token"
                  className="flex-1 rounded-lg border border-slate-700 bg-slate-950 px-3 py-1.5 text-xs text-white focus:border-indigo-500 focus:outline-none"
                />
                <button
                  type="submit"
                  className="rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-200 hover:bg-slate-800"
                >
                  Join
                </button>
              </div>
            </form>
          </div>

          <div className="md:col-span-2 rounded-xl border border-slate-800 bg-slate-900 p-5 space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold uppercase tracking-wider text-slate-300">Boards</h2>
            </div>

            {selectedWorkspaceId ? (
              <form onSubmit={handleCreateBoard} className="flex gap-2">
                <input
                  type="text"
                  value={newBoardTitle}
                  onChange={(e) => setNewBoardTitle(e.target.value)}
                  placeholder="New board title..."
                  className="flex-1 rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-sm text-white focus:border-indigo-500 focus:outline-none"
                />
                <button
                  type="submit"
                  className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-500"
                >
                  New Board
                </button>
              </form>
            ) : (
              <p className="text-sm text-slate-400">Select or create a workspace to manage boards.</p>
            )}

            <div className="grid gap-3 sm:grid-cols-2">
              {boards.map((board) => (
                <button
                  key={board.id}
                  type="button"
                  onClick={() => setSelectedBoard(board)}
                  className={`rounded-lg border p-4 text-left transition ${
                    selectedBoard?.id === board.id
                      ? 'border-indigo-500 bg-indigo-950/30'
                      : 'border-slate-800 bg-slate-950/50 hover:border-slate-700'
                  }`}
                >
                  <div className="font-medium text-white">{board.title}</div>
                  <div className="mt-1 text-xs text-slate-400">Role: {board.role}</div>
                </button>
              ))}
            </div>

            {selectedBoard && (
              <div className="mt-4 rounded-lg border border-slate-800 bg-slate-950/60 p-4 space-y-4">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-semibold text-white">
                    {selectedBoard.title} &mdash; Members
                  </h3>
                  <button
                    type="button"
                    onClick={() => setActiveCanvasBoard(selectedBoard)}
                    className="rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-500"
                  >
                    Open Canvas
                  </button>
                </div>

                <ul className="space-y-1 text-xs text-slate-300">
                  {members.map((m) => (
                    <li key={m.userId} className="flex justify-between">
                      <span>{m.displayName} ({m.email})</span>
                      <span className="font-semibold text-indigo-300">{m.role}</span>
                    </li>
                  ))}
                </ul>

                {selectedBoard.role === 'OWNER' && (
                  <form onSubmit={handleInvite} className="pt-3 border-t border-slate-800 flex flex-wrap gap-2">
                    <input
                      type="email"
                      value={inviteEmail}
                      onChange={(e) => setInviteEmail(e.target.value)}
                      placeholder="Teammate email"
                      className="flex-1 min-w-[180px] rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-xs text-white"
                    />
                    <select
                      value={inviteRole}
                      onChange={(e) => setInviteRole(e.target.value as Exclude<BoardRole, 'OWNER'>)}
                      className="rounded-lg border border-slate-700 bg-slate-900 px-2 py-1.5 text-xs text-white"
                    >
                      <option value="EDITOR">EDITOR</option>
                      <option value="COMMENTER">COMMENTER</option>
                      <option value="VIEWER">VIEWER</option>
                    </select>
                    <button
                      type="submit"
                      className="rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-500"
                    >
                      Invite
                    </button>
                  </form>
                )}

                {createdInviteToken && (
                  <p className="text-xs text-emerald-400 break-all">
                    Invite created! Share token: <code className="text-white">{createdInviteToken}</code>
                  </p>
                )}
              </div>
            )}
          </div>
        </section>
      </main>
    </div>
  );
}
