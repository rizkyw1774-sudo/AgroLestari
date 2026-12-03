import { useEffect, useRef } from 'react';

/**
 * Integrates modal / bottom-sheet open state with Android hardware & gesture Back button
 * via browser history stack so pressing Back closes the active overlay instead of exiting.
 */
export function useAndroidBack(isOpen: boolean, onClose: () => void): void {
  const pushedRef = useRef(false);
  const onCloseRef = useRef(onClose);
  onCloseRef.current = onClose;

  useEffect(() => {
    if (!isOpen) {
      if (pushedRef.current) {
        pushedRef.current = false;
        if (window.history.state && (window.history.state as { __agOverlay?: boolean }).__agOverlay) {
          window.history.back();
        }
      }
      return;
    }

    pushedRef.current = true;
    window.history.pushState({ __agOverlay: true }, '');

    const handlePopState = () => {
      if (pushedRef.current) {
        pushedRef.current = false;
        onCloseRef.current();
      }
    };

    window.addEventListener('popstate', handlePopState);
    return () => {
      window.removeEventListener('popstate', handlePopState);
      if (pushedRef.current) {
        pushedRef.current = false;
        if (window.history.state && (window.history.state as { __agOverlay?: boolean }).__agOverlay) {
          window.history.back();
        }
      }
    };
  }, [isOpen]);
}
