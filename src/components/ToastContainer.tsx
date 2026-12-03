import React, { useRef, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { Bell, Check, AlertTriangle, X } from 'lucide-react';
import { ToastItem } from '@/src/types/inventory';

interface ToastContainerProps {
  toasts: ToastItem[];
  onDismiss: (id: string) => void;
}

const ToastBanner: React.FC<{ toast: ToastItem; onDismiss: (id: string) => void }> = ({
  toast,
  onDismiss,
}) => {
  const [dragY, setDragY] = useState(0);
  const startYRef = useRef<number | null>(null);

  const bgClass =
    toast.type === 'error'
      ? 'bg-red-700 text-white border-red-800'
      : toast.type === 'warning'
        ? 'bg-amber-600 text-white border-amber-700'
        : 'bg-[#14532D] text-white border-[#166534]';

  const renderIcon = () => {
    if (toast.type === 'error') return <X className="w-3.5 h-3.5" strokeWidth={2.6} />;
    if (toast.type === 'warning') return <AlertTriangle className="w-3.5 h-3.5" strokeWidth={2.5} />;
    if (toast.type === 'reminder') return <Bell className="w-3.5 h-3.5" strokeWidth={2.5} />;
    return <Check className="w-3.5 h-3.5" strokeWidth={2.8} />;
  };

  return (
    <motion.div
      layout
      initial={{ opacity: 0, y: -22, scale: 0.94 }}
      animate={{ opacity: 1, y: dragY, scale: 1 }}
      exit={{ opacity: 0, y: -18, scale: 0.94 }}
      transition={{ type: 'spring', stiffness: 460, damping: 30, mass: 0.75 }}
      role={toast.type === 'error' || toast.type === 'reminder' ? 'alert' : 'status'}
      onPointerDown={(e) => {
        if ((e.target as HTMLElement).closest('button')) return;
        startYRef.current = e.clientY;
        setDragY(0);
      }}
      onPointerMove={(e) => {
        if (startYRef.current == null) return;
        setDragY(Math.min(0, e.clientY - startYRef.current));
      }}
      onPointerUp={() => {
        if (startYRef.current == null) return;
        startYRef.current = null;
        if (dragY < -28) onDismiss(toast.id);
        else setDragY(0);
      }}
      onPointerCancel={() => {
        startYRef.current = null;
        setDragY(0);
      }}
      style={{
        touchAction: 'pan-x',
      }}
      className={`${bgClass} border px-4 py-3 rounded-2xl shadow-lg font-medium text-xs sm:text-sm flex items-start justify-between gap-3 pointer-events-auto ag-toast`}
    >
      <span className="mt-0.5 shrink-0 w-5 h-5 rounded-full bg-white/20 flex items-center justify-center">
        {renderIcon()}
      </span>
      <div className="flex-1 min-w-0">
        <div className="leading-snug">{toast.message}</div>
        {toast.sub && (
          <div className="text-[11px] text-white/85 mt-0.5 font-normal leading-snug">{toast.sub}</div>
        )}
        {toast.action && (
          <motion.button
            whileTap={{ scale: 0.92 }}
            type="button"
            onClick={() => {
              onDismiss(toast.id);
              toast.action?.onClick();
            }}
            className="mt-2 px-3 py-1.5 rounded-lg bg-white text-[#14532D] font-bold text-xs min-h-[32px]"
          >
            {toast.action.label}
          </motion.button>
        )}
      </div>
      <motion.button
        whileTap={{ scale: 0.86 }}
        type="button"
        onClick={() => onDismiss(toast.id)}
        className="text-white/80 hover:text-white font-bold p-1 -m-1 rounded-lg min-w-[28px] min-h-[28px] flex items-center justify-center"
        aria-label="Tutup notifikasi"
      >
        <X className="w-4 h-4" />
      </motion.button>
    </motion.div>
  );
};

export const ToastContainer: React.FC<ToastContainerProps> = ({ toasts, onDismiss }) => {
  return (
    <div
      id="toastContainer"
      aria-live="polite"
      className="fixed z-[95] flex flex-col gap-2 pointer-events-none left-1/2 -translate-x-1/2"
      style={{
        top: 'calc(env(safe-area-inset-top, 0px) + 12px)',
        width: 'min(92vw, 420px)',
      }}
    >
      <AnimatePresence mode="popLayout" initial={false}>
        {toasts.map((t) => (
          <ToastBanner key={t.id} toast={t} onDismiss={onDismiss} />
        ))}
      </AnimatePresence>
    </div>
  );
};
