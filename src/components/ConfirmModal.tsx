import React, { useEffect } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { AlertTriangle } from 'lucide-react';
import { useAndroidBack } from '@/src/hooks/useAndroidBack';

export interface ConfirmState {
  open: boolean;
  title: string;
  message: string;
  okText: string;
  isDanger: boolean;
  resolve?: (ok: boolean) => void;
}

interface ConfirmModalProps {
  state: ConfirmState;
  onResult: (ok: boolean) => void;
}

export const ConfirmModal: React.FC<ConfirmModalProps> = ({ state, onResult }) => {
  useAndroidBack(state.open, () => onResult(false));

  useEffect(() => {
    if (!state.open) return;
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onResult(false);
      }
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [state.open, onResult]);

  return (
    <AnimatePresence>
      {state.open && (
        <motion.div
          key="confirm-backdrop"
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.2, ease: 'easeOut' }}
          className="fixed inset-0 bg-slate-900/55 backdrop-blur-xs z-[90] flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="confirm-title"
          onClick={(e) => {
            if (e.target === e.currentTarget) onResult(false);
          }}
        >
          <motion.div
            key="confirm-panel"
            initial={{ opacity: 0, scale: 0.9, y: 20 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.92, y: 12 }}
            transition={{ type: 'spring', stiffness: 420, damping: 28, mass: 0.8 }}
            className="bg-white rounded-3xl max-w-md w-full shadow-2xl border border-slate-200 p-6 space-y-4"
          >
            <div className="flex items-start gap-3.5">
              <motion.div
                initial={{ scale: 0.6, rotate: -12 }}
                animate={{ scale: 1, rotate: 0 }}
                transition={{ type: 'spring', stiffness: 500, damping: 20, delay: 0.05 }}
                className={`p-3 rounded-2xl shrink-0 ${
                  state.isDanger ? 'bg-red-100 text-red-700' : 'bg-amber-100 text-amber-700'
                }`}
              >
                <AlertTriangle className="w-6 h-6" />
              </motion.div>
              <div className="min-w-0">
                <h3 id="confirm-title" className="text-lg font-extrabold text-slate-900">
                  {state.title}
                </h3>
                <p className="text-sm text-slate-600 mt-1 leading-relaxed">{state.message}</p>
              </div>
            </div>
            <div className="flex justify-end gap-2.5 pt-2">
              <motion.button
                whileHover={{ scale: 1.02 }}
                whileTap={{ scale: 0.94 }}
                transition={{ type: 'spring', stiffness: 500, damping: 26 }}
                type="button"
                onClick={() => onResult(false)}
                className="px-4 py-2.5 min-h-[44px] rounded-xl font-bold text-sm text-slate-700 bg-slate-100 hover:bg-slate-200 transition"
              >
                Batal
              </motion.button>
              <motion.button
                whileHover={{ scale: 1.02 }}
                whileTap={{ scale: 0.94 }}
                transition={{ type: 'spring', stiffness: 500, damping: 26 }}
                type="button"
                onClick={() => onResult(true)}
                className={`px-5 py-2.5 min-h-[44px] rounded-xl font-extrabold text-sm text-white transition shadow-xs ${
                  state.isDanger
                    ? 'bg-red-600 hover:bg-red-700'
                    : 'bg-[#14532D] hover:bg-[#166534]'
                }`}
              >
                {state.okText}
              </motion.button>
            </div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
};
