import { useEffect, useId, useRef } from 'react';

interface OverlayEntry {
  id: string;
  onClose: () => void;
}

const overlayStack: OverlayEntry[] = [];
let pendingSyntheticBacks = 0;
let listenerAttached = false;

function handleGlobalPopState() {
  if (pendingSyntheticBacks > 0) {
    pendingSyntheticBacks -= 1;
    return;
  }
  const top = overlayStack.pop();
  if (top) {
    top.onClose();
  }
}

function ensurePopStateListener() {
  if (typeof window === 'undefined' || listenerAttached) return;
  window.addEventListener('popstate', handleGlobalPopState);
  listenerAttached = true;
}

function removeFromStack(id: string): boolean {
  const idx = overlayStack.findIndex((entry) => entry.id === id);
  if (idx === -1) return false;
  overlayStack.splice(idx, 1);
  return true;
}

/**
 * Integrates modal / bottom-sheet open state with Android hardware & gesture Back button
 * using a centralized LIFO overlay stack so closing a nested child sheet (e.g. SelectSheet
 * inside ProductModal) never triggers popstate closure on the parent modal.
 */
export function useAndroidBack(isOpen: boolean, onClose: () => void): void {
  const overlayId = useId();
  const onCloseRef = useRef(onClose);
  onCloseRef.current = onClose;

  useEffect(() => {
    if (!isOpen || typeof window === 'undefined') return;

    ensurePopStateListener();
    const entry: OverlayEntry = {
      id: overlayId,
      onClose: () => onCloseRef.current(),
    };
    overlayStack.push(entry);
    window.history.pushState({ __agOverlayId: overlayId }, '');

    return () => {
      const wasActiveInStack = removeFromStack(overlayId);
      if (wasActiveInStack) {
        const state = window.history.state as { __agOverlayId?: string } | null;
        if (state && state.__agOverlayId) {
          pendingSyntheticBacks += 1;
          window.history.back();
        }
      }
    };
  }, [isOpen, overlayId]);
}
