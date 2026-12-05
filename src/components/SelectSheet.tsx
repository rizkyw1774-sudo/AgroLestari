import React, { useEffect, useMemo, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Check, ChevronsUpDown, Search } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { useAndroidBack } from '@/src/hooks/useAndroidBack';
import { hapticTap } from '@/src/lib/format';

export interface SelectOption {
  value: string;
  label: string;
  sku?: string;
  name?: string;
  sub?: string;
  status?: 'aman' | 'menipis' | 'habis';
  isCustom?: boolean;
}

interface SelectSheetProps {
  id?: string;
  label: string;
  value: string;
  options: SelectOption[];
  placeholder?: string;
  onChange: (value: string) => void;
  className?: string;
  searchable?: boolean;
}

export const SelectSheet: React.FC<SelectSheetProps> = ({
  id,
  label,
  value,
  options,
  placeholder = 'Pilih…',
  onChange,
  className = '',
  searchable,
}) => {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [dragY, setDragY] = useState(0);
  const startYRef = useRef<number | null>(null);
  const searchInputRef = useRef<HTMLInputElement>(null);

  useAndroidBack(open, () => setOpen(false));

  const selectedOption = useMemo(
    () => options.find((o) => o.value === value),
    [options, value],
  );

  const mainOptions = useMemo(() => options.filter((o) => !o.isCustom), [options]);
  const customOptions = useMemo(() => options.filter((o) => o.isCustom), [options]);
  const showSearch = searchable ?? mainOptions.length > 7;

  const filteredMain = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return mainOptions;
    return mainOptions.filter(
      (o) =>
        o.label.toLowerCase().includes(q) ||
        (o.sku && o.sku.toLowerCase().includes(q)) ||
        (o.name && o.name.toLowerCase().includes(q)),
    );
  }, [mainOptions, query]);

  useEffect(() => {
    if (!open) return;
    setQuery('');
    setDragY(0);
    const prevOverflow = document.documentElement.style.overflow;
    document.documentElement.style.overflow = 'hidden';

    const timer = window.setTimeout(() => {
      if (showSearch && window.innerWidth >= 640) {
        searchInputRef.current?.focus({ preventScroll: true });
      }
    }, 80);

    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        e.stopPropagation();
        setOpen(false);
      }
    };
    window.addEventListener('keydown', handleKey, true);

    return () => {
      window.clearTimeout(timer);
      document.documentElement.style.overflow = prevOverflow;
      window.removeEventListener('keydown', handleKey, true);
    };
  }, [open, showSearch]);

  const handlePick = (val: string) => {
    hapticTap(8);
    onChange(val);
    setOpen(false);
  };

  const sheetPortal = (
    <AnimatePresence>
      {open && (
        <motion.div
          key="select-sheet-ov"
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.2, ease: 'easeOut' }}
          className="ag-ov on"
          role="dialog"
          aria-modal="true"
          aria-label={label}
          onClick={(e) => {
            e.stopPropagation();
            if (e.target === e.currentTarget) setOpen(false);
          }}
        >
          <motion.div
            key="select-sheet-pn"
            initial={{ opacity: 0, y: 48, scale: 0.97 }}
            animate={{ opacity: 1, y: dragY, scale: 1 }}
            exit={{ opacity: 0, y: 48, scale: 0.97 }}
            transition={
              startYRef.current != null
                ? { duration: 0 }
                : { type: 'spring', stiffness: 420, damping: 32, mass: 0.85 }
            }
            onClick={(e) => e.stopPropagation()}
            className="ag-sheet"
          >
            <div
              onPointerDown={(e) => {
                if (window.innerWidth >= 640 || (e.target as HTMLElement).closest('.ag-x')) return;
                startYRef.current = e.clientY;
                setDragY(0);
              }}
              onPointerMove={(e) => {
                if (startYRef.current == null) return;
                setDragY(Math.max(0, e.clientY - startYRef.current));
              }}
              onPointerUp={() => {
                if (startYRef.current == null) return;
                startYRef.current = null;
                if (dragY > 90) setOpen(false);
                else setDragY(0);
              }}
              onPointerCancel={() => {
                startYRef.current = null;
                setDragY(0);
              }}
            >
              <div className="ag-grab" />
              <div className="ag-head">
                <motion.button
                  type="button"
                  whileTap={{ scale: 0.92 }}
                  className="ag-x"
                  onClick={() => setOpen(false)}
                >
                  Tutup
                </motion.button>
                <h3>{label}</h3>
                <span style={{ minWidth: 52 }} />
              </div>
            </div>

            {showSearch && (
              <div className="ag-search">
                <Search className="w-4 h-4 text-slate-400 shrink-0" />
                <input
                  ref={searchInputRef}
                  type="search"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="Cari…"
                  autoComplete="off"
                />
              </div>
            )}

            <div className="ag-list" role="listbox">
              {filteredMain.length > 0 ? (
                <div className="ag-card">
                  {filteredMain.map((o, idx) => {
                    const isSelected = o.value === value;
                    return (
                      <motion.button
                        key={o.value || `__empty-${idx}`}
                        type="button"
                        role="option"
                        aria-selected={isSelected}
                        whileTap={{ scale: 0.985 }}
                        onClick={(e) => {
                          e.stopPropagation();
                          handlePick(o.value);
                        }}
                        className={`ag-row ${isSelected ? 'sel' : ''} ${o.value === '' ? 'ph' : ''}`}
                      >
                        {o.sku ? (
                          <>
                            <span className="ag-sku">{o.sku}</span>
                            <i className="ag-sep" />
                            <span className="ag-main">
                              <span className="ag-name">{o.name || o.label}</span>
                              {o.sub && <span className={`ag-sub ${o.status || ''}`}>{o.sub}</span>}
                            </span>
                          </>
                        ) : (
                          <span className="flex-1 truncate">{o.label}</span>
                        )}
                        {isSelected && (
                          <motion.span
                            initial={{ scale: 0.4, opacity: 0 }}
                            animate={{ scale: 1, opacity: 1 }}
                            transition={{ type: 'spring', stiffness: 500, damping: 24 }}
                            className="shrink-0"
                          >
                            <Check className="w-5 h-5 text-[#14532D]" strokeWidth={2.8} />
                          </motion.span>
                        )}
                      </motion.button>
                    );
                  })}
                </div>
              ) : (
                <div className="ag-empty">Tidak ditemukan</div>
              )}

              {customOptions.length > 0 && (
                <div className="ag-card">
                  {customOptions.map((o) => {
                    const isSelected = o.value === value;
                    return (
                      <motion.button
                        key={o.value}
                        type="button"
                        role="option"
                        aria-selected={isSelected}
                        whileTap={{ scale: 0.985 }}
                        onClick={(e) => {
                          e.stopPropagation();
                          handlePick(o.value);
                        }}
                        className={`ag-row cu ${isSelected ? 'sel' : ''}`}
                      >
                        <span className="flex-1 truncate">{o.label}</span>
                        {isSelected && (
                          <motion.span
                            initial={{ scale: 0.4, opacity: 0 }}
                            animate={{ scale: 1, opacity: 1 }}
                            transition={{ type: 'spring', stiffness: 500, damping: 24 }}
                            className="shrink-0"
                          >
                            <Check className="w-5 h-5 text-[#14532D]" strokeWidth={2.8} />
                          </motion.span>
                        )}
                      </motion.button>
                    );
                  })}
                </div>
              )}
            </div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );

  return (
    <>
      <motion.button
        id={id}
        type="button"
        aria-haspopup="listbox"
        aria-expanded={open}
        whileTap={{ scale: 0.98 }}
        transition={{ type: 'spring', stiffness: 520, damping: 28 }}
        onClick={(e) => {
          e.stopPropagation();
          setOpen(true);
        }}
        className={`ag-trigger w-full min-h-[44px] ${className}`}
      >
        {selectedOption?.sku ? (
          <span className="ag-label ag-lf">
            <span className="ag-sku">{selectedOption.sku}</span>
            <i className="ag-vsep" />
            <span className="ag-nm">{selectedOption.name || selectedOption.label}</span>
          </span>
        ) : (
          <span className={`ag-label ${value ? '' : 'ag-ph'}`}>
            {selectedOption ? selectedOption.label : placeholder}
          </span>
        )}
        <ChevronsUpDown className="w-4 h-4 ag-chev" />
      </motion.button>

      {typeof document !== 'undefined' ? createPortal(sheetPortal, document.body) : sheetPortal}
    </>
  );
};
