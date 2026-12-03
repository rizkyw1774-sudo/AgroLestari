import React, { useEffect, useMemo, useState } from 'react';
import { Calendar, ChevronLeft, ChevronRight, Clock, Minus, Plus, RotateCcw, X } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { useAndroidBack } from '@/src/hooks/useAndroidBack';
import { hapticTap } from '@/src/lib/format';

const MONTHS = [
  'Januari',
  'Februari',
  'Maret',
  'April',
  'Mei',
  'Juni',
  'Juli',
  'Agustus',
  'September',
  'Oktober',
  'November',
  'Desember',
];
const MONTHS_SHORT = ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des'];
const DAYS_SHORT = ['Min', 'Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab'];
const DOW_HEADERS = ['Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab', 'Min'];

function pad(n: number): string {
  return n < 10 ? `0${n}` : `${n}`;
}

function parseInputDateTime(val: string): Date {
  if (val) {
    const d = new Date(val);
    if (!Number.isNaN(d.getTime())) return d;
  }
  return new Date();
}

function toInputString(d: Date): string {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(
    d.getHours(),
  )}:${pad(d.getMinutes())}`;
}

function formatTriggerLabel(val: string): string {
  const d = parseInputDateTime(val);
  const now = new Date();
  const isToday =
    d.getFullYear() === now.getFullYear() &&
    d.getMonth() === now.getMonth() &&
    d.getDate() === now.getDate();

  const yesterday = new Date(now);
  yesterday.setDate(now.getDate() - 1);
  const isYesterday =
    d.getFullYear() === yesterday.getFullYear() &&
    d.getMonth() === yesterday.getMonth() &&
    d.getDate() === yesterday.getDate();

  const datePart = isToday
    ? 'Hari ini'
    : isYesterday
      ? 'Kemarin'
      : `${DAYS_SHORT[d.getDay()]}, ${d.getDate()} ${MONTHS_SHORT[d.getMonth()]} ${d.getFullYear()}`;
  return `${datePart} · ${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

interface DateTimePickerSheetProps {
  id?: string;
  value: string;
  onChange: (nextValue: string) => void;
}

export const DateTimePickerSheet: React.FC<DateTimePickerSheetProps> = ({
  id,
  value,
  onChange,
}) => {
  const [open, setOpen] = useState(false);
  const [selDate, setSelDate] = useState(() => parseInputDateTime(value));
  const [viewYear, setViewYear] = useState(() => parseInputDateTime(value).getFullYear());
  const [viewMonth, setViewMonth] = useState(() => parseInputDateTime(value).getMonth());

  useAndroidBack(open, () => setOpen(false));

  const openModal = () => {
    hapticTap(6);
    const parsed = parseInputDateTime(value);
    setSelDate(parsed);
    setViewYear(parsed.getFullYear());
    setViewMonth(parsed.getMonth());
    setOpen(true);
  };

  useEffect(() => {
    if (!open) return;
    const prev = document.documentElement.style.overflow;
    document.documentElement.style.overflow = 'hidden';
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setOpen(false);
    };
    window.addEventListener('keydown', onKey);
    return () => {
      document.documentElement.style.overflow = prev;
      window.removeEventListener('keydown', onKey);
    };
  }, [open]);

  const calendarCells = useMemo(() => {
    const first = new Date(viewYear, viewMonth, 1);
    const offset = (first.getDay() + 6) % 7; // Monday = 0
    const daysInMonth = new Date(viewYear, viewMonth + 1, 0).getDate();
    const cells: Array<{ day: number; inMonth: boolean }> = [];
    for (let i = 0; i < offset; i++) cells.push({ day: 0, inMonth: false });
    for (let d = 1; d <= daysInMonth; d++) cells.push({ day: d, inMonth: true });
    while (cells.length % 7 !== 0) cells.push({ day: 0, inMonth: false });
    return cells;
  }, [viewYear, viewMonth]);

  const stepMonth = (delta: number) => {
    hapticTap(4);
    const next = new Date(viewYear, viewMonth + delta, 1);
    setViewYear(next.getFullYear());
    setViewMonth(next.getMonth());
  };

  const selectDay = (day: number) => {
    hapticTap(6);
    const next = new Date(selDate);
    next.setFullYear(viewYear, viewMonth, day);
    setSelDate(next);
  };

  const adjustHour = (delta: number) => {
    hapticTap(5);
    const next = new Date(selDate);
    next.setHours((next.getHours() + delta + 24) % 24);
    setSelDate(next);
  };

  const adjustMinute = (delta: number) => {
    hapticTap(5);
    const next = new Date(selDate);
    next.setMinutes((next.getMinutes() + delta + 60) % 60);
    setSelDate(next);
  };

  const setExactTime = (hour: number, minute: number) => {
    hapticTap(6);
    const next = new Date(selDate);
    next.setHours(hour, minute, 0, 0);
    setSelDate(next);
  };

  const applyPreset = (kind: 'now' | 'morning' | 'afternoon' | 'yesterday') => {
    hapticTap(6);
    const d = new Date();
    if (kind === 'morning') {
      d.setHours(8, 0, 0, 0);
    } else if (kind === 'afternoon') {
      d.setHours(16, 0, 0, 0);
    } else if (kind === 'yesterday') {
      d.setDate(d.getDate() - 1);
    }
    setSelDate(d);
    setViewYear(d.getFullYear());
    setViewMonth(d.getMonth());
  };

  const commit = () => {
    hapticTap(10);
    onChange(toInputString(selDate));
    setOpen(false);
  };

  const today = new Date();

  return (
    <>
      <motion.button
        id={id}
        type="button"
        whileHover={{ scale: 1.005 }}
        whileTap={{ scale: 0.98 }}
        transition={{ type: 'spring', stiffness: 520, damping: 28 }}
        onClick={openModal}
        className="w-full px-3.5 py-3 min-h-[52px] bg-slate-50 hover:bg-emerald-50/50 border border-slate-300 hover:border-[#14532D] rounded-xl flex items-center justify-between gap-2 text-left transition focus:outline-none focus:ring-2 focus:ring-[#14532D]/25"
      >
        <div className="flex items-center gap-2.5 min-w-0">
          <span className="w-8 h-8 rounded-lg bg-[#14532D]/10 text-[#14532D] flex items-center justify-center shrink-0">
            <Calendar className="w-4 h-4" />
          </span>
          <div className="min-w-0">
            <span className="block text-[10px] font-bold uppercase tracking-wide text-slate-400">
              Ketuk untuk ubah waktu
            </span>
            <span className="block text-xs sm:text-sm font-extrabold text-slate-900 truncate tabular-nums">
              {formatTriggerLabel(value)}
            </span>
          </div>
        </div>
        <Clock className="w-4 h-4 text-slate-400 shrink-0" />
      </motion.button>

      <AnimatePresence>
        {open && (
          <motion.div
            key="dtp-ov"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.2, ease: 'easeOut' }}
            className="fixed inset-0 z-[115] bg-slate-900/50 backdrop-blur-xs flex items-end sm:items-center justify-center sm:p-4"
            role="dialog"
            aria-modal="true"
            aria-labelledby="dtp-title"
            onClick={(e) => {
              if (e.target === e.currentTarget) setOpen(false);
            }}
          >
            <motion.div
              key="dtp-pn"
              initial={{ opacity: 0, y: 44, scale: 0.96 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: 44, scale: 0.96 }}
              transition={{ type: 'spring', stiffness: 420, damping: 30, mass: 0.85 }}
              className="bg-white w-full sm:max-w-md rounded-t-3xl sm:rounded-3xl shadow-2xl border border-slate-200 overflow-hidden flex flex-col max-h-[92vh]"
            >
              {/* Modal Header */}
              <div className="px-5 py-4 bg-[#14532D] text-white flex items-center justify-between gap-3">
                <div>
                  <h3 id="dtp-title" className="text-base font-extrabold">
                    Pilih Tanggal &amp; Jam Mutasi
                  </h3>
                  <p className="text-xs text-emerald-100 mt-0.5 tabular-nums">
                    {DAYS_SHORT[selDate.getDay()]}, {selDate.getDate()} {MONTHS[selDate.getMonth()]}{' '}
                    {selDate.getFullYear()} · {pad(selDate.getHours())}:{pad(selDate.getMinutes())}
                  </p>
                </div>
                <motion.button
                  type="button"
                  whileHover={{ rotate: 90, scale: 1.08 }}
                  whileTap={{ scale: 0.9 }}
                  onClick={() => setOpen(false)}
                  className="p-1.5 rounded-xl text-emerald-100 hover:text-white hover:bg-white/10"
                  aria-label="Tutup pemilih tanggal dan jam"
                >
                  <X className="w-5 h-5" />
                </motion.button>
              </div>

              <div className="p-4 sm:p-5 space-y-4 overflow-y-auto">
                {/* Quick Presets */}
                <div className="flex flex-wrap gap-1.5">
                  {[
                    { id: 'now', label: 'Sekarang' },
                    { id: 'morning', label: 'Pagi (08:00)' },
                    { id: 'afternoon', label: 'Sore (16:00)' },
                    { id: 'yesterday', label: 'Kemarin' },
                  ].map((preset) => (
                    <motion.button
                      key={preset.id}
                      type="button"
                      whileHover={{ scale: 1.03 }}
                      whileTap={{ scale: 0.92 }}
                      onClick={() =>
                        applyPreset(preset.id as 'now' | 'morning' | 'afternoon' | 'yesterday')
                      }
                      className="px-3 py-1.5 rounded-xl text-xs font-bold bg-emerald-50 hover:bg-emerald-100 text-[#14532D] border border-emerald-200 transition"
                    >
                      {preset.label}
                    </motion.button>
                  ))}
                </div>

                {/* Interactive Calendar Card */}
                <div className="p-3.5 rounded-2xl bg-slate-50 border border-slate-200 space-y-2.5">
                  <div className="flex items-center justify-between">
                    <motion.button
                      type="button"
                      whileTap={{ scale: 0.88 }}
                      onClick={() => stepMonth(-1)}
                      className="w-9 h-9 rounded-xl bg-white border border-slate-200 hover:border-[#14532D] text-[#14532D] flex items-center justify-center"
                      aria-label="Bulan sebelumnya"
                    >
                      <ChevronLeft className="w-4 h-4" />
                    </motion.button>
                    <span className="text-sm font-extrabold text-slate-900">
                      {MONTHS[viewMonth]} {viewYear}
                    </span>
                    <motion.button
                      type="button"
                      whileTap={{ scale: 0.88 }}
                      onClick={() => stepMonth(1)}
                      className="w-9 h-9 rounded-xl bg-white border border-slate-200 hover:border-[#14532D] text-[#14532D] flex items-center justify-center"
                      aria-label="Bulan berikutnya"
                    >
                      <ChevronRight className="w-4 h-4" />
                    </motion.button>
                  </div>

                  <AnimatePresence mode="wait" initial={false}>
                    <motion.div
                      key={`${viewYear}-${viewMonth}`}
                      initial={{ opacity: 0, y: 6 }}
                      animate={{ opacity: 1, y: 0 }}
                      exit={{ opacity: 0, y: -6 }}
                      transition={{ duration: 0.14, ease: 'easeOut' }}
                      className="grid grid-cols-7 gap-1 text-center"
                    >
                      {DOW_HEADERS.map((d) => (
                        <div key={d} className="text-[11px] font-bold text-slate-400 py-1">
                          {d}
                        </div>
                      ))}
                      {calendarCells.map((cell, i) => {
                        if (!cell.inMonth) {
                          return <div key={`empty-${i}`} className="h-9" />;
                        }
                        const isSelected =
                          selDate.getFullYear() === viewYear &&
                          selDate.getMonth() === viewMonth &&
                          selDate.getDate() === cell.day;
                        const isToday =
                          today.getFullYear() === viewYear &&
                          today.getMonth() === viewMonth &&
                          today.getDate() === cell.day;

                        return (
                          <motion.button
                            key={cell.day}
                            type="button"
                            whileTap={{ scale: 0.88 }}
                            onClick={() => selectDay(cell.day)}
                            className={`h-9 rounded-xl text-xs font-bold tabular-nums transition flex items-center justify-center ${
                              isSelected
                                ? 'bg-[#14532D] text-white shadow-xs'
                                : isToday
                                  ? 'bg-emerald-100 text-[#14532D] ring-1 ring-[#14532D]'
                                  : 'bg-white hover:bg-emerald-50 text-slate-800 border border-slate-100'
                            }`}
                          >
                            {cell.day}
                          </motion.button>
                        );
                      })}
                    </motion.div>
                  </AnimatePresence>
                </div>

                {/* Tactile Time Picker Stepper & Quick Hours */}
                <div className="p-3.5 rounded-2xl bg-slate-50 border border-slate-200 space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-extrabold uppercase tracking-wide text-slate-600 flex items-center gap-1.5">
                      <Clock className="w-3.5 h-3.5 text-[#14532D]" /> Atur Jam &amp; Menit
                    </span>
                    <motion.button
                      type="button"
                      whileTap={{ scale: 0.92 }}
                      onClick={() => applyPreset('now')}
                      className="text-[11px] font-bold text-[#14532D] hover:underline flex items-center gap-1"
                    >
                      <RotateCcw className="w-3 h-3" /> Waktu Sekarang
                    </motion.button>
                  </div>

                  <div className="flex items-center justify-center gap-3">
                    {/* Hour Stepper */}
                    <div className="flex items-center bg-white border border-slate-200 rounded-xl p-1 gap-1 shadow-2xs">
                      <motion.button
                        type="button"
                        whileTap={{ scale: 0.85 }}
                        onClick={() => adjustHour(-1)}
                        className="w-9 h-9 rounded-lg hover:bg-slate-100 text-slate-700 flex items-center justify-center"
                        aria-label="Kurangi jam"
                      >
                        <Minus className="w-4 h-4" />
                      </motion.button>
                      <select
                        aria-label="Pilih jam"
                        value={selDate.getHours()}
                        onChange={(e) => {
                          const next = new Date(selDate);
                          next.setHours(Number(e.target.value));
                          setSelDate(next);
                        }}
                        className="px-2 py-1 text-lg font-extrabold text-slate-900 bg-transparent text-center tabular-nums focus:outline-none"
                      >
                        {Array.from({ length: 24 }, (_, h) => (
                          <option key={h} value={h}>
                            {pad(h)}
                          </option>
                        ))}
                      </select>
                      <motion.button
                        type="button"
                        whileTap={{ scale: 0.85 }}
                        onClick={() => adjustHour(1)}
                        className="w-9 h-9 rounded-lg hover:bg-slate-100 text-slate-700 flex items-center justify-center"
                        aria-label="Tambah jam"
                      >
                        <Plus className="w-4 h-4" />
                      </motion.button>
                    </div>

                    <span className="text-xl font-extrabold text-slate-400">:</span>

                    {/* Minute Stepper */}
                    <div className="flex items-center bg-white border border-slate-200 rounded-xl p-1 gap-1 shadow-2xs">
                      <motion.button
                        type="button"
                        whileTap={{ scale: 0.85 }}
                        onClick={() => adjustMinute(-5)}
                        className="w-9 h-9 rounded-lg hover:bg-slate-100 text-slate-700 flex items-center justify-center"
                        aria-label="Kurangi 5 menit"
                      >
                        <Minus className="w-4 h-4" />
                      </motion.button>
                      <select
                        aria-label="Pilih menit"
                        value={selDate.getMinutes()}
                        onChange={(e) => {
                          const next = new Date(selDate);
                          next.setMinutes(Number(e.target.value));
                          setSelDate(next);
                        }}
                        className="px-2 py-1 text-lg font-extrabold text-slate-900 bg-transparent text-center tabular-nums focus:outline-none"
                      >
                        {Array.from({ length: 60 }, (_, m) => (
                          <option key={m} value={m}>
                            {pad(m)}
                          </option>
                        ))}
                      </select>
                      <motion.button
                        type="button"
                        whileTap={{ scale: 0.85 }}
                        onClick={() => adjustMinute(5)}
                        className="w-9 h-9 rounded-lg hover:bg-slate-100 text-slate-700 flex items-center justify-center"
                        aria-label="Tambah 5 menit"
                      >
                        <Plus className="w-4 h-4" />
                      </motion.button>
                    </div>
                  </div>

                  {/* Quick Time Chips */}
                  <div className="grid grid-cols-4 gap-1.5">
                    {[
                      [8, 0],
                      [12, 0],
                      [15, 0],
                      [17, 0],
                    ].map(([h, m]) => {
                      const active = selDate.getHours() === h && selDate.getMinutes() === m;
                      return (
                        <motion.button
                          key={`${h}:${m}`}
                          type="button"
                          whileTap={{ scale: 0.92 }}
                          onClick={() => setExactTime(h, m)}
                          className={`py-1.5 rounded-lg text-xs font-bold border tabular-nums transition ${
                            active
                              ? 'bg-[#14532D] text-white border-[#14532D]'
                              : 'bg-white text-slate-700 border-slate-200 hover:border-[#14532D]'
                          }`}
                        >
                          {pad(h)}:{pad(m)}
                        </motion.button>
                      );
                    })}
                  </div>
                </div>
              </div>

              {/* Footer */}
              <div className="px-5 py-3.5 bg-slate-50 border-t border-slate-200 flex gap-2.5 pb-[calc(0.9rem+env(safe-area-inset-bottom,0px))]">
                <motion.button
                  type="button"
                  whileTap={{ scale: 0.95 }}
                  onClick={() => setOpen(false)}
                  className="flex-1 py-3 min-h-[44px] rounded-xl bg-white border border-slate-300 hover:bg-slate-100 text-slate-700 font-bold text-sm transition"
                >
                  Batal
                </motion.button>
                <motion.button
                  type="button"
                  whileHover={{ scale: 1.01 }}
                  whileTap={{ scale: 0.95 }}
                  onClick={commit}
                  className="flex-[1.5] py-3 min-h-[44px] rounded-xl bg-[#14532D] hover:bg-[#166534] text-white font-extrabold text-sm shadow-xs transition"
                >
                  Terapkan Waktu
                </motion.button>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </>
  );
};
