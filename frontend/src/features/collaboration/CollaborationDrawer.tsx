import { useEffect, useState, type FormEvent } from 'react';
import type { BoardRole } from '../board/types';
import * as collaborationApi from './collaborationApi';
import type { ActivityLogItem, BoardComment, UserNotification } from './types';

interface CollaborationDrawerProps {
  boardId: string;
  boardRole: BoardRole;
  onClose: () => void;
}

const QUICK_EMOJIS = ['👍', '🚀', '❤️'];

export function CollaborationDrawer({ boardId, boardRole, onClose }: CollaborationDrawerProps) {
  const canComment = boardRole === 'OWNER' || boardRole === 'EDITOR' || boardRole === 'COMMENTER';

  const [tab, setTab] = useState<'comments' | 'activity' | 'notifications'>('comments');
  const [comments, setComments] = useState<BoardComment[]>([]);
  const [activity, setActivity] = useState<ActivityLogItem[]>([]);
  const [notifications, setNotifications] = useState<UserNotification[]>([]);
  const [newComment, setNewComment] = useState('');
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    collaborationApi.listComments(boardId).then(setComments).catch(() => {});
    collaborationApi.listActivity(boardId).then(setActivity).catch(() => {});
    collaborationApi.listNotifications().then(setNotifications).catch(() => {});
  }, [boardId]);

  async function handlePostComment(e: FormEvent) {
    e.preventDefault();
    if (!newComment.trim() || !canComment) return;
    setError(null);
    try {
      const created = await collaborationApi.createComment(boardId, {
        content: newComment.trim(),
      });
      setComments((prev) => [...prev, created]);
      setNewComment('');
      collaborationApi.listActivity(boardId).then(setActivity).catch(() => {});
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to post comment');
    }
  }

  async function handleReaction(commentId: string, emoji: string) {
    if (!canComment) return;
    try {
      const updated = await collaborationApi.toggleCommentReaction(boardId, commentId, emoji);
      setComments((prev) => prev.map((c) => (c.id === commentId ? updated : c)));
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to update reaction');
    }
  }

  async function handleResolve(comment: BoardComment) {
    if (!canComment) return;
    try {
      const updated = await collaborationApi.toggleCommentResolve(
        boardId,
        comment.id,
        !comment.resolved
      );
      setComments((prev) => prev.map((c) => (c.id === comment.id ? updated : c)));
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to update comment');
    }
  }

  async function handleMarkRead(notificationId: string) {
    try {
      const updated = await collaborationApi.markNotificationRead(notificationId);
      setNotifications((prev) => prev.map((n) => (n.id === notificationId ? updated : n)));
    } catch {
      // Ignore
    }
  }

  const unreadCount = notifications.filter((n) => !n.read).length;

  return (
    <aside className="w-80 shrink-0 border-l border-slate-800 bg-slate-900 flex flex-col h-full">
      <div className="flex items-center justify-between border-b border-slate-800 px-4 py-3">
        <h2 className="text-sm font-semibold text-white">Collaboration</h2>
        <button
          type="button"
          onClick={onClose}
          className="rounded px-2 py-1 text-xs text-slate-400 hover:bg-slate-800 hover:text-white"
        >
          Close
        </button>
      </div>

      <div className="flex border-b border-slate-800 text-xs">
        <button
          type="button"
          onClick={() => setTab('comments')}
          className={`flex-1 py-2 font-medium ${
            tab === 'comments' ? 'border-b-2 border-indigo-500 text-white' : 'text-slate-400'
          }`}
        >
          Comments ({comments.length})
        </button>
        <button
          type="button"
          onClick={() => setTab('activity')}
          className={`flex-1 py-2 font-medium ${
            tab === 'activity' ? 'border-b-2 border-indigo-500 text-white' : 'text-slate-400'
          }`}
        >
          Activity
        </button>
        <button
          type="button"
          onClick={() => setTab('notifications')}
          className={`flex-1 py-2 font-medium ${
            tab === 'notifications' ? 'border-b-2 border-indigo-500 text-white' : 'text-slate-400'
          }`}
        >
          Alerts {unreadCount > 0 ? `(${unreadCount})` : ''}
        </button>
      </div>

      {error && (
        <div role="alert" className="bg-rose-950/70 px-3 py-2 text-xs text-rose-200">
          {error}
        </div>
      )}

      <div className="flex-1 overflow-y-auto p-3 space-y-3">
        {tab === 'comments' && (
          <>
            {comments.map((c) => (
              <div
                key={c.id}
                className={`rounded-lg border p-3 text-xs space-y-2 ${
                  c.resolved
                    ? 'border-slate-800 bg-slate-950/40 opacity-70'
                    : 'border-slate-700 bg-slate-950/80'
                }`}
              >
                <div className="flex items-center justify-between">
                  <span className="font-semibold text-white">{c.authorName}</span>
                  {canComment && (
                    <button
                      type="button"
                      onClick={() => void handleResolve(c)}
                      className="text-[11px] text-indigo-400 hover:underline"
                    >
                      {c.resolved ? 'Reopen' : 'Resolve'}
                    </button>
                  )}
                </div>
                <p className="text-slate-200 whitespace-pre-wrap">{c.content}</p>
                <div className="flex flex-wrap gap-1 pt-1">
                  {QUICK_EMOJIS.map((emoji) => {
                    const count = c.reactions[emoji] ?? 0;
                    return (
                      <button
                        key={emoji}
                        type="button"
                        disabled={!canComment}
                        onClick={() => void handleReaction(c.id, emoji)}
                        className="rounded border border-slate-700 bg-slate-900 px-1.5 py-0.5 text-[11px] text-slate-300 hover:border-indigo-500 disabled:opacity-50"
                      >
                        {emoji} {count > 0 ? count : ''}
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}
            {comments.length === 0 && (
              <p className="text-xs text-slate-500">No comments yet. Use @name to mention teammates.</p>
            )}
          </>
        )}

        {tab === 'activity' && (
          <ul className="space-y-2 text-xs">
            {activity.map((item) => (
              <li key={item.id} className="rounded-lg border border-slate-800 bg-slate-950/60 p-2.5">
                <p className="text-slate-200">{item.summary}</p>
                <span className="text-[11px] text-slate-500">{item.actionType}</span>
              </li>
            ))}
            {activity.length === 0 && <li className="text-slate-500">No activity recorded yet.</li>}
          </ul>
        )}

        {tab === 'notifications' && (
          <ul className="space-y-2 text-xs">
            {notifications.map((n) => (
              <li
                key={n.id}
                className={`rounded-lg border p-2.5 space-y-1 ${
                  n.read ? 'border-slate-800 bg-slate-950/40' : 'border-indigo-700 bg-indigo-950/30'
                }`}
              >
                <p className="text-slate-200">{n.message}</p>
                {!n.read && (
                  <button
                    type="button"
                    onClick={() => void handleMarkRead(n.id)}
                    className="text-[11px] text-indigo-400 hover:underline"
                  >
                    Mark read
                  </button>
                )}
              </li>
            ))}
            {notifications.length === 0 && <li className="text-slate-500">No notifications.</li>}
          </ul>
        )}
      </div>

      {tab === 'comments' && canComment && (
        <form onSubmit={handlePostComment} className="border-t border-slate-800 p-3 space-y-2">
          <textarea
            rows={2}
            value={newComment}
            onChange={(e) => setNewComment(e.target.value)}
            placeholder="Write a comment... (@mention teammates)"
            className="w-full rounded-lg border border-slate-700 bg-slate-950 p-2 text-xs text-white focus:border-indigo-500 focus:outline-none"
          />
          <button
            type="submit"
            className="w-full rounded-lg bg-indigo-600 py-1.5 text-xs font-medium text-white hover:bg-indigo-500"
          >
            Post Comment
          </button>
        </form>
      )}
    </aside>
  );
}
