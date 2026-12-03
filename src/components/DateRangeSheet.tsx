import React, { useEffect, useMemo, useState } from 'react';
import { Calendar, ChevronLeft, ChevronRight, X } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { useAndroidBack } from '@/src/hooks/useAndroidBack';
import { StockTransaction } from '@/src/types/inventory';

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
const DOW = ['Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab', 'Min'];

function pad(n: number): string {
  return n < 10 ? `0${n}` : `${n}`;
}

function ymd(d: Date): string {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

function parseYmd(s: string): Date {
  const [y, m, d] = s.split('-').map(Number);
  return new Date(y, (m || 1) - 1, d || 1);
}

function fmtDate(s: string, withYear: boolean): string {
  const d = parseYmd(s);
  return `${d.getDate()} ${MONTHS_SHORT[d.getMonth()]}${withYear ? ` ${d.getFullYear()}` : ''}`;
}

function formatRangeText(a: string, b: string): string {
  if (!a && !b) return '';
  if (a && (!b || a === b)) return fmtDate(a, true);
  const sameYear = parseYmd(a).getFullYear() === parseYmd(b).getFullYear();
  return `${fmtDate(a, !sameYear)} – ${fmtDate(b, true)}`;
}

interface DateRangeSheetProps {
  dateFrom: string;
  dateTo: string;
  transactions: StockTransaction[];
  onApply: (from: string, to: string) => void;
}

export const DateRangeSheet: React.FC<DateRangeSheetProps> = ({
  dateFrom,
  dateTo,
  transactions,
  onApply,
}) => {
  const [open, setOpen] = useState(false);
  const [tempFrom, setTempFrom] = useState('');
  const [tempTo, setTempTo] = useState('');
  const [viewYear, setViewYear] = useState(() => new Date().getFullYear());
  const [viewMonth, setViewMonth] = useState(() => new Date().getMonth());

  useAndroidBack(open, () => setOpen(false));

  const txDays = useMemo(() => {
    const map: Record<string, true> = {};
    for (const t of transactions) {
      const d = new Date(t.timestamp);
      if (!Number.isNaN(d.getTime())) {
        map[ymd(d)] = true;
      }
    }
    return map;
  }, [transactions]);

  const presets = useMemo(() => {
    const now = new Date();
    const todayStr = ymd(now);
    const yesterday = new Date(now);
    yesterday.setDate(now.getDate() - 1);
    const d7 = new Date(now);
    d7.setDate(now.getDate() - 6);
    const d30 = new Date(now);
    d30.setDate(now.getDate() - 29);
    const monthStart = new Date(now.getFullYear(), now.getMonth(), 1);
    const lastMonthStart = new Date(now.getFullYear(), now.getMonth() - 1, 1);
    const lastMonthEnd = new Date(now.getFullYear(), now.getMonth(), 0);

    return [
      ['Hari ini', todayStr, todayStr],
      ['Kemarin', ymd(yesterday), ymd(yesterday)],
      ['7 hari terakhir', ymd(d7), todayStr],
      ['30 hari terakhir', ymd(d30), todayStr],
      ['Bulan ini', ymd(monthStart), todayStr],
      ['Bulan lalu', ymd(lastMonthStart), ymd(lastMonthEnd)],
      ['Semua tanggal', '', ''],
    ] as Array<[string, string, string]>;
  }, [open]);

  const openPicker = () => {
    setTempFrom(dateFrom);
    setTempTo(dateTo);
    const base = dateFrom ? parseYmd(dateFrom) : new Date();
    setViewYear(base.getFullYear());
    setViewMonth(base.getMonth());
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

  const handleDayPick = (dateStr: string) => {
    if (!tempFrom || (tempFrom && tempTo)) {
      setTempFrom(dateStr);
      setTempTo('');
    } else if (dateStr < tempFrom) {
      setTempFrom(dateStr);
    } else {
      setTempTo(dateStr);
    }
  };

  const labelText = formatRangeText(dateFrom, dateTo);
  const summaryText = tempFrom
    ? tempTo && tempTo !== tempFrom
      ? formatRangeText(tempFrom, tempTo)
      : tempTo
        ? fmtDate(tempFrom, true)
        : `${fmtDate(tempFrom, true)} – pilih tanggal akhir`
    : 'Semua tanggal';

  const firstDay = new Date(viewYear, viewMonth, 1);
  const leadEmpty = (firstDay.getDay() + 6) % 7;
  const totalDays = new Date(viewYear, viewMonth + 1, 0).getDate();
  const todayStr = ymd(new Date());
  const rangeEnd = tempTo || tempFrom;

  return (
    <>
      <motion.button
        type="button"
        whileTap={{ scale: 0.97 }}
        transition={{ type: 'spring', stiffness: 520, damping: 28 }}
        onClick={openPicker}
        className={`dr-btn ${labelText ? 'has' : ''}`}
        aria-haspopup="dialog"
        aria-label="Pilih rentang tanggal"
      >
        <Calendar className="w-[18px] h-[18px] shrink-0" />
        <span className="dr-lbl">
          {labelText ? labelText : <span className="dr-ph">Semua tanggal</span>}
        </span>
        {labelText && (
          <span
            role="button"
            tabIndex={0}
            aria-label="Hapus filter tanggal"
            onClick={(e) => {
              e.stopPropagation();
              onApply('', '');
            }}
            onKeyDown={(e) => {
              if (e.key === 'Enter' || e.key === ' ') {
                e.stopPropagation();
                onApply('', '');
              }
            }}
            className="dr-x"
          >
            <X className="w-3 h-3" strokeWidth={2.8} />
          </span>
        )}
      </motion.button>

      <AnimatePresence>
        {open && (
          <motion.div
            key="dr-ov"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.2, ease: 'easeOut' }}
            className="dr-ov on"
            role="dialog"
            aria-modal="true"
            aria-label="Pilih rentang tanggal"
            onClick={(e) => {
              if (e.target === e.currentTarget) setOpen(false);
            }}
          >
            <motion.div
              key="dr-sheet"
              initial={{ opacity: 0, y: 44, scale: 0.96 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: 44, scale: 0.96 }}
              transition={{ type: 'spring', stiffness: 420, damping: 30, mass: 0.85 }}
              className="dr-sheet"
            >
              <div className="dr-head">
                <div>
                  <h3>Pilih Tanggal</h3>
                  <div className="dr-sum">{summaryText}</div>
                </div>
                <motion.button
                  type="button"
                  whileHover={{ rotate: 90, scale: 1.06 }}
                  whileTap={{ scale: 0.9 }}
                  className="dr-close"
                  aria-label="Tutup"
                  onClick={() => setOpen(false)}
                >
                  <X className="w-4 h-4" />
                </motion.button>
              </div>

              <div className="dr-pre">
                {presets.map(([lbl, pFrom, pTo]) => {
                  const isActive =
                    pFrom === tempFrom && (pTo === tempTo || (!tempTo && pTo === tempFrom));
                  return (
                    <motion.button
                      key={lbl}
                      type="button"
                      whileTap={{ scale: 0.92 }}
                      className={`dr-chip ${isActive ? 'on' : ''}`}
                      onClick={() => {
                        setTempFrom(pFrom);
                        setTempTo(pTo);
                        if (pFrom) {
                          const b = parseYmd(pFrom);
                          setViewYear(b.getFullYear());
                          setViewMonth(b.getMonth());
                        }
                      }}
                    >
                      {lbl}
                    </motion.button>
                  );
                })}
              </div>

              <div className="dr-cal">
                <div className="dr-nav">
                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.88 }}
                    aria-label="Bulan sebelumnya"
                    onClick={() => {
                      if (viewMonth === 0) {
                        setViewMonth(11);
                        setViewYear((y) => y - 1);
                      } else {
                        setViewMonth((m) => m - 1);
                      }
                    }}
                  >
                    <ChevronLeft className="w-4 h-4" />
                  </motion.button>
                  <b>
                    {MONTHS[viewMonth]} {viewYear}
                  </b>
                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.88 }}
                    aria-label="Bulan berikutnya"
                    onClick={() => {
                      if (viewMonth === 11) {
                        setViewMonth(0);
                        setViewYear((y) => y + 1);
                      } else {
                        setViewMonth((m) => m + 1);
                      }
                    }}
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
                    className="dr-grid"
                  >
                    {DOW.map((d) => (
                      <div key={d} className="dr-dow">
                        {d}
                      </div>
                    ))}
                    {Array.from({ length: leadEmpty }).map((_, i) => (
                      <div key={`out-${i}`} className="dr-d out" />
                    ))}
                    {Array.from({ length: totalDays }).map((_, idx) => {
                      const day = idx + 1;
                      const s = `${viewYear}-${pad(viewMonth + 1)}-${pad(day)}`;
                      const cls = ['dr-d'];
                      if (s === todayStr) cls.push('today');
                      if (txDays[s]) cls.push('tx');
                      if (tempFrom) {
                        if (s === tempFrom) cls.push('s');
                        if (rangeEnd && s === rangeEnd) cls.push('e');
                        if (rangeEnd && s > tempFrom && s < rangeEnd) cls.push('mid');
                        if (!tempTo && s === tempFrom) cls.push('e');
                      }
                      return (
                        <motion.button
                          key={s}
                          type="button"
                          whileTap={{ scale: 0.88 }}
                          className={cls.join(' ')}
                          onClick={() => handleDayPick(s)}
                          aria-label={`${day} ${MONTHS[viewMonth]} ${viewYear}`}
                        >
                          <span>{day}</span>
                        </motion.button>
                      );
                    })}
                  </motion.div>
                </AnimatePresence>

                <div className="dr-legend">
                  <i /> Ada catatan mutasi
                </div>
              </div>

              <div className="dr-foot">
                <motion.button
                  type="button"
                  whileTap={{ scale: 0.95 }}
                  className="dr-clear"
                  onClick={() => {
                    setTempFrom('');
                    setTempTo('');
                  }}
                >
                  Hapus
                </motion.button>
                <motion.button
                  type="button"
                  whileHover={{ scale: 1.01 }}
                  whileTap={{ scale: 0.95 }}
                  className="dr-apply"
                  onClick={() => {
                    onApply(tempFrom, tempFrom && !tempTo ? tempFrom : tempTo);
                    setOpen(false);
                  }}
                >
                  Terapkan
                </motion.button>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </>
  );
};
