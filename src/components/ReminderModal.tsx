import React, { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { X } from 'lucide-react';
import { useAndroidBack } from '@/src/hooks/useAndroidBack';

interface ReminderModalProps {
  open: boolean;
  onClose: () => void;
  onSave: (text: string) => void;
}

export const ReminderModal: React.FC<ReminderModalProps> = ({ open, onClose, onSave }) => {
  const [text, setText] = useState('');

  useAndroidBack(open, onClose);

  useEffect(() => {
    if (!open) return;
    setText('');
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onClose]);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleaned = text.trim();
    if (!cleaned) return;
    onSave(cleaned);
    onClose();
  };

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          key="reminder-backdrop"
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.2 }}
          className="fixed inset-0 bg-slate-900/55 backdrop-blur-xs z-50 flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="modal-reminder-title"
          onClick={(e) => {
            if (e.target === e.currentTarget) onClose();
          }}
        >
          <motion.div
            key="reminder-card"
            initial={{ opacity: 0, scale: 0.9, y: 20 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.92, y: 14 }}
            transition={{ type: 'spring', stiffness: 420, damping: 28, mass: 0.85 }}
            className="bg-white rounded-3xl max-w-md w-full shadow-2xl border border-slate-200 overflow-hidden"
          >
            <div className="bg-[#14532D] text-white px-6 py-4 flex items-center justify-between">
              <h3 id="modal-reminder-title" className="text-lg font-extrabold">
                Tambah Catatan Pengingat
              </h3>
              <motion.button
                whileHover={{ rotate: 90 }}
                whileTap={{ scale: 0.88 }}
                transition={{ type: 'spring', stiffness: 450, damping: 22 }}
                type="button"
                onClick={onClose}
                className="text-emerald-200 hover:text-white p-1 rounded-lg min-w-[40px] min-h-[40px] flex items-center justify-center"
                aria-label="Tutup modal pengingat"
              >
                <X className="w-5 h-5" />
              </motion.button>
            </div>
            <form onSubmit={handleSubmit} className="p-6 space-y-4">
              <div>
                <label htmlFor="reminder-text" className="block text-sm font-bold text-slate-800 mb-1.5">
                  Isi Catatan Pengingat *
                </label>
                <textarea
                  id="reminder-text"
                  rows={3}
                  required
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  placeholder="Contoh: Update stok Benih Cabai di Shopee sebelum jam 4 sore..."
                  className="w-full px-4 py-3 text-base bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white transition"
                />
              </div>
              <div className="flex justify-end gap-2">
                <motion.button
                  whileHover={{ scale: 1.02 }}
                  whileTap={{ scale: 0.94 }}
                  transition={{ type: 'spring', stiffness: 500, damping: 26 }}
                  type="button"
                  onClick={onClose}
                  className="px-4 py-2.5 min-h-[44px] rounded-xl font-bold text-slate-700 bg-slate-100 hover:bg-slate-200"
                >
                  Batal
                </motion.button>
                <motion.button
                  whileHover={{ scale: 1.02 }}
                  whileTap={{ scale: 0.94 }}
                  transition={{ type: 'spring', stiffness: 500, damping: 26 }}
                  type="submit"
                  className="px-5 py-2.5 min-h-[44px] rounded-xl font-bold text-white bg-[#166534] hover:bg-[#14532D] shadow-xs"
                >
                  Simpan
                </motion.button>
              </div>
            </form>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
};
