import { useCallback, useEffect, useRef, useState } from 'react';
import Konva from 'konva';
import { Arrow, Circle, Group, Layer, Line, Rect, Stage, Text, Transformer } from 'react-konva';
import { useAuth } from '../auth/AuthContext';
import type { Board } from '../board/types';
import { CollaborationDrawer } from '../collaboration/CollaborationDrawer';
import { useBoardRealtime } from '../realtime/useBoardRealtime';
import { HistoryDrawer } from '../versioning/HistoryDrawer';
import * as canvasApi from './canvasApi';
import type { CanvasElement, CanvasTool, SaveCanvasElementPayload } from './types';

interface CanvasWorkspaceProps {
  board: Board;
  onBack: () => void;
}

const TOOL_ITEMS: { id: CanvasTool; label: string }[] = [
  { id: 'SELECT', label: 'Select' },
  { id: 'RECTANGLE', label: 'Rectangle' },
  { id: 'CIRCLE', label: 'Circle' },
  { id: 'STICKY_NOTE', label: 'Sticky Note' },
  { id: 'TEXT', label: 'Text' },
  { id: 'CONNECTOR', label: 'Connector' },
  { id: 'FREEHAND', label: 'Draw' },
];

export function CanvasWorkspace({ board, onBack }: CanvasWorkspaceProps) {
  const { user } = useAuth();
  const canEdit = board.role === 'OWNER' || board.role === 'EDITOR';

  const [elements, setElements] = useState<CanvasElement[]>([]);
  const [tool, setTool] = useState<CanvasTool>('SELECT');
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [draftElement, setDraftElement] = useState<CanvasElement | null>(null);
  const [editingTextId, setEditingTextId] = useState<string | null>(null);
  const [editingTextValue, setEditingTextValue] = useState('');
  const [stageScale, setStageScale] = useState(1);
  const [stagePos, setStagePos] = useState({ x: 0, y: 0 });
  const [stageSize, setStageSize] = useState({ width: 1000, height: 650 });
  const [rightDrawer, setRightDrawer] = useState<'none' | 'collaboration' | 'history'>('none');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const containerRef = useRef<HTMLDivElement | null>(null);
  const stageRef = useRef<Konva.Stage | null>(null);
  const transformerRef = useRef<Konva.Transformer | null>(null);
  const shapeRefs = useRef<Record<string, Konva.Node | null>>({});
  const drawingStartRef = useRef<{ x: number; y: number } | null>(null);

  const {
    status: wsStatus,
    saveStatus,
    activeUsers,
    remoteCursors,
    yjsElements,
    canUndo,
    canRedo,
    seedYjsElements,
    applyServerCrdtState,
    upsertYjsElement,
    deleteYjsElement,
    replaceYjsElements,
    undo,
    redo,
    sendCursor,
  } = useBoardRealtime({
    boardId: board.id,
    currentUserId: user?.id,
    canEdit,
  });

  useEffect(() => {
    setElements(yjsElements);
  }, [yjsElements]);

  useEffect(() => {
    setLoading(true);
    Promise.all([
      canvasApi.listCanvasElements(board.id),
      canvasApi.fetchCrdtState(board.id).catch(() => null),
    ])
      .then(([list, crdtState]) => {
        if (crdtState) {
          applyServerCrdtState(crdtState);
        }
        seedYjsElements(list);
      })
      .catch((err: unknown) => {
        setError(err instanceof Error ? err.message : 'Failed to load canvas');
      })
      .finally(() => setLoading(false));
  }, [applyServerCrdtState, board.id, seedYjsElements]);

  useEffect(() => {
    const el = containerRef.current;
    if (!el) return;

    const updateSize = () => {
      if (el.clientWidth > 0 && el.clientHeight > 0) {
        setStageSize({ width: el.clientWidth, height: el.clientHeight });
      }
    };

    updateSize();
    window.addEventListener('resize', updateSize);
    return () => window.removeEventListener('resize', updateSize);
  }, []);

  useEffect(() => {
    const transformer = transformerRef.current;
    if (!transformer) return;

    if (selectedId && canEdit && shapeRefs.current[selectedId]) {
      transformer.nodes([shapeRefs.current[selectedId]!]);
    } else {
      transformer.nodes([]);
    }
    transformer.getLayer()?.batchDraw();
  }, [selectedId, elements, canEdit]);

  const toPayload = useCallback((el: CanvasElement): SaveCanvasElementPayload => ({
    id: el.id,
    type: el.type,
    x: el.x,
    y: el.y,
    width: el.width,
    height: el.height,
    rotation: el.rotation,
    zIndex: el.zIndex,
    style: el.style,
    data: el.data,
  }), []);

  const persistNewElement = useCallback(
    async (el: CanvasElement) => {
      upsertYjsElement(el);
      try {
        const saved = await canvasApi.createCanvasElement(board.id, toPayload(el));
        upsertYjsElement(saved);
      } catch (err: unknown) {
        setError(err instanceof Error ? err.message : 'Failed to save element');
        deleteYjsElement(el.id);
      }
    },
    [board.id, deleteYjsElement, toPayload, upsertYjsElement]
  );

  const persistUpdateElement = useCallback(
    async (updated: CanvasElement) => {
      upsertYjsElement(updated);
      try {
        const saved = await canvasApi.updateCanvasElement(board.id, updated.id, toPayload(updated));
        upsertYjsElement(saved);
      } catch (err: unknown) {
        setError(err instanceof Error ? err.message : 'Failed to update element');
      }
    },
    [board.id, toPayload, upsertYjsElement]
  );

  const handleDeleteSelected = useCallback(async () => {
    if (!selectedId || !canEdit) return;
    const targetId = selectedId;
    const snapshot = elements.find((el) => el.id === targetId);
    setSelectedId(null);
    deleteYjsElement(targetId);
    try {
      await canvasApi.deleteCanvasElement(board.id, targetId);
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to delete element');
      if (snapshot) {
        upsertYjsElement(snapshot);
      }
    }
  }, [board.id, canEdit, deleteYjsElement, elements, selectedId, upsertYjsElement]);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (editingTextId) return;
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'z' && canEdit) {
        e.preventDefault();
        if (e.shiftKey) {
          redo();
        } else {
          undo();
        }
        return;
      }
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'y' && canEdit) {
        e.preventDefault();
        redo();
        return;
      }
      if ((e.key === 'Delete' || e.key === 'Backspace') && selectedId && canEdit) {
        e.preventDefault();
        void handleDeleteSelected();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [canEdit, editingTextId, handleDeleteSelected, redo, selectedId, undo]);

  function getPointerCanvasCoords(): { x: number; y: number } | null {
    const stage = stageRef.current;
    if (!stage) return null;
    const pointer = stage.getPointerPosition();
    if (!pointer) return null;
    return {
      x: (pointer.x - stagePos.x) / stageScale,
      y: (pointer.y - stagePos.y) / stageScale,
    };
  }

  function handleMouseDown(e: Konva.KonvaEventObject<MouseEvent>) {
    if (e.target === e.target.getStage()) {
      setSelectedId(null);
    }
    if (!canEdit || tool === 'SELECT') return;

    const coords = getPointerCanvasCoords();
    if (!coords) return;

    const id = crypto.randomUUID();
    const zIndex = elements.length + 1;

    if (tool === 'STICKY_NOTE') {
      const sticky: CanvasElement = {
        id,
        boardId: board.id,
        type: 'STICKY_NOTE',
        x: coords.x,
        y: coords.y,
        width: 180,
        height: 160,
        rotation: 0,
        zIndex,
        style: { fill: '#fef08a', stroke: '#eab308' },
        data: { text: 'Double-click to edit' },
        version: 1,
      };
      setTool('SELECT');
      setSelectedId(id);
      void persistNewElement(sticky);
      return;
    }

    if (tool === 'TEXT') {
      const textEl: CanvasElement = {
        id,
        boardId: board.id,
        type: 'TEXT',
        x: coords.x,
        y: coords.y,
        width: 200,
        height: 44,
        rotation: 0,
        zIndex,
        style: { fill: '#f8fafc', fontSize: 18 },
        data: { text: 'Double-click to edit' },
        version: 1,
      };
      setTool('SELECT');
      setSelectedId(id);
      void persistNewElement(textEl);
      return;
    }

    drawingStartRef.current = coords;

    if (tool === 'FREEHAND') {
      setDraftElement({
        id,
        boardId: board.id,
        type: 'FREEHAND',
        x: 0,
        y: 0,
        width: 1,
        height: 1,
        rotation: 0,
        zIndex,
        style: { stroke: '#38bdf8', strokeWidth: 3 },
        data: { points: [coords.x, coords.y] },
        version: 1,
      });
      return;
    }

    if (tool === 'CONNECTOR') {
      setDraftElement({
        id,
        boardId: board.id,
        type: 'CONNECTOR',
        x: 0,
        y: 0,
        width: 1,
        height: 1,
        rotation: 0,
        zIndex,
        style: { stroke: '#94a3b8', strokeWidth: 2.5 },
        data: { points: [coords.x, coords.y, coords.x, coords.y] },
        version: 1,
      });
      return;
    }

    setDraftElement({
      id,
      boardId: board.id,
      type: tool,
      x: coords.x,
      y: coords.y,
      width: 10,
      height: 10,
      rotation: 0,
      zIndex,
      style:
        tool === 'RECTANGLE'
          ? { fill: '#4f46e5', stroke: '#818cf8', strokeWidth: 2 }
          : { fill: '#0d9488', stroke: '#2dd4bf', strokeWidth: 2 },
      data: {},
      version: 1,
    });
  }

  function handleMouseMove() {
    const coords = getPointerCanvasCoords();
    if (coords) {
      sendCursor(coords.x, coords.y);
    }
    if (!draftElement || !drawingStartRef.current || !coords) return;

    if (draftElement.type === 'FREEHAND') {
      const existing = (draftElement.data.points as number[]) ?? [];
      setDraftElement({
        ...draftElement,
        data: { points: [...existing, coords.x, coords.y] },
      });
      return;
    }

    if (draftElement.type === 'CONNECTOR') {
      const start = drawingStartRef.current;
      setDraftElement({
        ...draftElement,
        data: { points: [start.x, start.y, coords.x, coords.y] },
      });
      return;
    }

    const start = drawingStartRef.current;
    setDraftElement({
      ...draftElement,
      x: Math.min(start.x, coords.x),
      y: Math.min(start.y, coords.y),
      width: Math.max(16, Math.abs(coords.x - start.x)),
      height: Math.max(16, Math.abs(coords.y - start.y)),
    });
  }

  function handleMouseUp() {
    if (!draftElement) return;
    const finished = draftElement;
    setDraftElement(null);
    drawingStartRef.current = null;
    setTool('SELECT');
    setSelectedId(finished.id);
    void persistNewElement(finished);
  }

  function handleWheel(e: Konva.KonvaEventObject<WheelEvent>) {
    e.evt.preventDefault();
    const stage = stageRef.current;
    if (!stage) return;
    const pointer = stage.getPointerPosition();
    if (!pointer) return;

    const scaleBy = 1.06;
    const oldScale = stageScale;
    const newScale = e.evt.deltaY > 0 ? oldScale / scaleBy : oldScale * scaleBy;
    const clamped = Math.min(3, Math.max(0.25, newScale));

    const mousePointTo = {
      x: (pointer.x - stagePos.x) / oldScale,
      y: (pointer.y - stagePos.y) / oldScale,
    };

    setStageScale(clamped);
    setStagePos({
      x: pointer.x - mousePointTo.x * clamped,
      y: pointer.y - mousePointTo.y * clamped,
    });
  }

  function openTextEditor(el: CanvasElement) {
    if (!canEdit) return;
    setEditingTextId(el.id);
    setEditingTextValue(String(el.data.text ?? ''));
  }

  function commitTextEdit() {
    if (!editingTextId) return;
    const target = elements.find((el) => el.id === editingTextId);
    setEditingTextId(null);
    if (!target) return;
    void persistUpdateElement({
      ...target,
      data: { ...target.data, text: editingTextValue },
    });
  }

  const allElements = draftElement ? [...elements, draftElement] : elements;

  return (
    <div className="flex h-screen flex-col bg-slate-950 text-slate-100">
      <header className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-800 bg-slate-900 px-4 py-2.5">
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            className="rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-200 hover:bg-slate-800"
          >
            Back to Boards
          </button>
          <div>
            <h1 className="text-sm font-semibold text-white">{board.title}</h1>
            <p className="text-xs text-slate-400">
              Role: {board.role} {!canEdit && '· Read-only'}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          {TOOL_ITEMS.map((item) => (
            <button
              key={item.id}
              type="button"
              disabled={!canEdit && item.id !== 'SELECT'}
              onClick={() => setTool(item.id)}
              className={`rounded-md px-2.5 py-1.5 text-xs font-medium transition ${
                tool === item.id
                  ? 'bg-indigo-600 text-white'
                  : 'bg-slate-800 text-slate-300 hover:bg-slate-700 disabled:opacity-40'
              }`}
            >
              {item.label}
            </button>
          ))}

          {canEdit && (
            <>
              <button
                type="button"
                disabled={!canUndo}
                onClick={() => undo()}
                className="ml-2 rounded-md border border-slate-700 px-2 py-1.5 text-xs text-slate-200 hover:bg-slate-800 disabled:opacity-40"
              >
                Undo
              </button>
              <button
                type="button"
                disabled={!canRedo}
                onClick={() => redo()}
                className="rounded-md border border-slate-700 px-2 py-1.5 text-xs text-slate-200 hover:bg-slate-800 disabled:opacity-40"
              >
                Redo
              </button>
            </>
          )}

          {canEdit && selectedId && (
            <button
              type="button"
              onClick={() => void handleDeleteSelected()}
              className="ml-2 rounded-md bg-rose-600 px-2.5 py-1.5 text-xs font-medium text-white hover:bg-rose-500"
            >
              Delete
            </button>
          )}
        </div>

        <div className="flex items-center gap-2 text-xs text-slate-400">
          {canEdit && (
            <span
              className={`rounded-full px-2 py-0.5 text-[11px] font-medium ${
                saveStatus === 'saved'
                  ? 'bg-slate-800 text-slate-300'
                  : saveStatus === 'saving'
                    ? 'bg-indigo-950 text-indigo-300'
                    : 'bg-amber-950 text-amber-300 border border-amber-800'
              }`}
            >
              {saveStatus === 'saved'
                ? 'Saved'
                : saveStatus === 'saving'
                  ? 'Saving...'
                  : 'Offline · Cached'}
            </span>
          )}
          <span
            className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-medium ${
              wsStatus === 'connected'
                ? 'bg-emerald-950 text-emerald-300 border border-emerald-800'
                : wsStatus === 'connecting'
                  ? 'bg-amber-950 text-amber-300 border border-amber-800'
                  : 'bg-slate-800 text-slate-400'
            }`}
          >
            {wsStatus === 'connected' ? 'Live' : wsStatus === 'connecting' ? 'Connecting' : 'Offline'}
          </span>
          {activeUsers.length > 0 && (
            <span className="hidden sm:inline text-slate-300" title={activeUsers.map((u) => u.displayName).join(', ')}>
              {activeUsers.length} online
            </span>
          )}
          <span>{Math.round(stageScale * 100)}%</span>
          <button
            type="button"
            onClick={() => {
              setStageScale(1);
              setStagePos({ x: 0, y: 0 });
            }}
            className="rounded border border-slate-700 px-2 py-1 hover:bg-slate-800"
          >
            Reset View
          </button>
          <button
            type="button"
            onClick={() => setRightDrawer((prev) => (prev === 'history' ? 'none' : 'history'))}
            className="rounded border border-slate-700 px-2.5 py-1 text-slate-200 hover:bg-slate-800"
          >
            History
          </button>
          <button
            type="button"
            onClick={() =>
              setRightDrawer((prev) => (prev === 'collaboration' ? 'none' : 'collaboration'))
            }
            className="rounded border border-indigo-700 bg-indigo-950/60 px-2.5 py-1 text-indigo-200 hover:bg-indigo-900/60"
          >
            Comments
          </button>
        </div>
      </header>

      {error && (
        <div role="alert" className="bg-rose-950/80 px-4 py-2 text-xs text-rose-200 border-b border-rose-800">
          {error}
        </div>
      )}

      <div className="relative flex flex-1 overflow-hidden">
        <div ref={containerRef} className="relative flex-1 overflow-hidden">
        {loading && (
          <div className="absolute inset-0 z-10 flex items-center justify-center bg-slate-950/70 text-sm text-slate-300">
            Loading canvas...
          </div>
        )}

        <Stage
          ref={stageRef}
          width={stageSize.width}
          height={stageSize.height}
          scaleX={stageScale}
          scaleY={stageScale}
          x={stagePos.x}
          y={stagePos.y}
          draggable={tool === 'SELECT' && !selectedId}
          onDragEnd={(e) => {
            if (e.target === stageRef.current) {
              setStagePos({ x: e.target.x(), y: e.target.y() });
            }
          }}
          onMouseDown={handleMouseDown}
          onMouseMove={handleMouseMove}
          onMouseUp={handleMouseUp}
          onWheel={handleWheel}
        >
          <Layer>
            {allElements.map((el) => {
              const commonProps = {
                ref: (node: Konva.Node | null) => {
                  shapeRefs.current[el.id] = node;
                },
                draggable: canEdit && tool === 'SELECT',
                onClick: () => setSelectedId(el.id),
                onTap: () => setSelectedId(el.id),
                onDragEnd: (e: Konva.KonvaEventObject<DragEvent>) => {
                  void persistUpdateElement({
                    ...el,
                    x: e.target.x(),
                    y: e.target.y(),
                  });
                },
                onTransformEnd: (e: Konva.KonvaEventObject<Event>) => {
                  const node = e.target;
                  const scaleX = node.scaleX();
                  const scaleY = node.scaleY();
                  node.scaleX(1);
                  node.scaleY(1);
                  void persistUpdateElement({
                    ...el,
                    x: node.x(),
                    y: node.y(),
                    width: Math.max(16, el.width * scaleX),
                    height: Math.max(16, el.height * scaleY),
                    rotation: node.rotation(),
                  });
                },
              };

              if (el.type === 'RECTANGLE') {
                return (
                  <Rect
                    key={el.id}
                    {...commonProps}
                    x={el.x}
                    y={el.y}
                    width={el.width}
                    height={el.height}
                    rotation={el.rotation}
                    fill={String(el.style.fill ?? '#4f46e5')}
                    stroke={String(el.style.stroke ?? '#818cf8')}
                    strokeWidth={Number(el.style.strokeWidth ?? 2)}
                    cornerRadius={6}
                  />
                );
              }

              if (el.type === 'CIRCLE') {
                return (
                  <Circle
                    key={el.id}
                    {...commonProps}
                    x={el.x + el.width / 2}
                    y={el.y + el.height / 2}
                    radius={Math.max(el.width, el.height) / 2}
                    rotation={el.rotation}
                    fill={String(el.style.fill ?? '#0d9488')}
                    stroke={String(el.style.stroke ?? '#2dd4bf')}
                    strokeWidth={Number(el.style.strokeWidth ?? 2)}
                  />
                );
              }

              if (el.type === 'STICKY_NOTE') {
                return (
                  <Group
                    key={el.id}
                    {...commonProps}
                    x={el.x}
                    y={el.y}
                    rotation={el.rotation}
                    onDblClick={() => openTextEditor(el)}
                  >
                    <Rect
                      width={el.width}
                      height={el.height}
                      fill={String(el.style.fill ?? '#fef08a')}
                      stroke={String(el.style.stroke ?? '#eab308')}
                      strokeWidth={1.5}
                      cornerRadius={8}
                      shadowColor="black"
                      shadowBlur={8}
                      shadowOpacity={0.25}
                    />
                    <Text
                      text={String(el.data.text ?? '')}
                      width={el.width - 20}
                      height={el.height - 20}
                      x={10}
                      y={10}
                      fontSize={14}
                      fill="#1e293b"
                    />
                  </Group>
                );
              }

              if (el.type === 'TEXT') {
                return (
                  <Text
                    key={el.id}
                    {...commonProps}
                    x={el.x}
                    y={el.y}
                    width={el.width}
                    rotation={el.rotation}
                    text={String(el.data.text ?? '')}
                    fontSize={Number(el.style.fontSize ?? 18)}
                    fill={String(el.style.fill ?? '#f8fafc')}
                    onDblClick={() => openTextEditor(el)}
                  />
                );
              }

              if (el.type === 'CONNECTOR') {
                return (
                  <Arrow
                    key={el.id}
                    {...commonProps}
                    x={el.x}
                    y={el.y}
                    points={(el.data.points as number[]) ?? [0, 0, 100, 100]}
                    stroke={String(el.style.stroke ?? '#94a3b8')}
                    fill={String(el.style.stroke ?? '#94a3b8')}
                    strokeWidth={Number(el.style.strokeWidth ?? 2.5)}
                    pointerLength={10}
                    pointerWidth={10}
                  />
                );
              }

              return (
                <Line
                  key={el.id}
                  {...commonProps}
                  x={el.x}
                  y={el.y}
                  points={(el.data.points as number[]) ?? []}
                  stroke={String(el.style.stroke ?? '#38bdf8')}
                  strokeWidth={Number(el.style.strokeWidth ?? 3)}
                  tension={0.4}
                  lineCap="round"
                  lineJoin="round"
                />
              );
            })}

            <Transformer ref={transformerRef} rotateEnabled={canEdit} />
          </Layer>
          <Layer listening={false}>
            {remoteCursors.map((cursor) => (
              <Group key={cursor.userId} x={cursor.x} y={cursor.y}>
                <Circle radius={5} fill={cursor.color} />
                <Text
                  x={8}
                  y={-6}
                  text={cursor.displayName}
                  fontSize={12}
                  fill={cursor.color}
                />
              </Group>
            ))}
          </Layer>
        </Stage>

        {editingTextId && (
          <div className="absolute inset-0 z-20 flex items-center justify-center bg-slate-950/60">
            <div className="w-full max-w-sm rounded-xl border border-slate-700 bg-slate-900 p-4 shadow-xl space-y-3">
              <label htmlFor="canvasTextEdit" className="block text-xs font-medium text-slate-300">
                Edit Text
              </label>
              <textarea
                id="canvasTextEdit"
                autoFocus
                rows={4}
                value={editingTextValue}
                onChange={(e) => setEditingTextValue(e.target.value)}
                className="w-full rounded-lg border border-slate-700 bg-slate-950 p-2.5 text-sm text-white focus:border-indigo-500 focus:outline-none"
              />
              <div className="flex justify-end gap-2">
                <button
                  type="button"
                  onClick={() => setEditingTextId(null)}
                  className="rounded-lg border border-slate-700 px-3 py-1.5 text-xs text-slate-300 hover:bg-slate-800"
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={commitTextEdit}
                  className="rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-indigo-500"
                >
                  Save
                </button>
              </div>
            </div>
          </div>
        )}
        </div>

        {rightDrawer === 'collaboration' && (
          <CollaborationDrawer
            boardId={board.id}
            boardRole={board.role}
            onClose={() => setRightDrawer('none')}
          />
        )}

        {rightDrawer === 'history' && (
          <HistoryDrawer
            boardId={board.id}
            boardRole={board.role}
            onRestored={(restored) => {
              setSelectedId(null);
              replaceYjsElements(restored);
            }}
            onClose={() => setRightDrawer('none')}
          />
        )}
      </div>
    </div>
  );
}
