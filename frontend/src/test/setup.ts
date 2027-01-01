import '@testing-library/jest-dom';
import { createElement, forwardRef, type ReactNode } from 'react';
import { vi } from 'vitest';

vi.mock('konva', () => ({ default: {} }));

vi.mock('react-konva', () => ({
  Stage: forwardRef(({ children }: { children?: ReactNode }, _ref) =>
    createElement('div', { 'data-testid': 'konva-stage' }, children)
  ),
  Layer: ({ children }: { children?: ReactNode }) =>
    createElement('div', { 'data-testid': 'konva-layer' }, children),
  Rect: forwardRef((_props, _ref) => createElement('div', { 'data-testid': 'konva-rect' })),
  Circle: forwardRef((_props, _ref) => createElement('div', { 'data-testid': 'konva-circle' })),
  Group: forwardRef(({ children }: { children?: ReactNode }, _ref) =>
    createElement('div', { 'data-testid': 'konva-group' }, children)
  ),
  Text: forwardRef(({ text }: { text?: string }, _ref) =>
    createElement('div', { 'data-testid': 'konva-text' }, text)
  ),
  Arrow: forwardRef((_props, _ref) => createElement('div', { 'data-testid': 'konva-arrow' })),
  Line: forwardRef((_props, _ref) => createElement('div', { 'data-testid': 'konva-line' })),
  Transformer: forwardRef((_props, _ref) =>
    createElement('div', { 'data-testid': 'konva-transformer' })
  ),
}));
