import React, { useEffect, useRef, useState } from 'react';
import { formatRupiah } from '@/src/lib/format';

interface CountUpTextProps {
  value: number;
  mode: 'rupiah' | 'sku';
  className?: string;
}

export const CountUpText: React.FC<CountUpTextProps> = ({ value, mode, className }) => {
  const [displayVal, setDisplayVal] = useState(value);
  const currentRef = useRef(value);
  const rafRef = useRef<number>(0);

  useEffect(() => {
    const prefersReduce =
      typeof window !== 'undefined' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const from = currentRef.current;
    const to = value;

    window.cancelAnimationFrame(rafRef.current);

    if (prefersReduce || from === to) {
      currentRef.current = to;
      setDisplayVal(to);
      return;
    }

    const startTime = performance.now();
    const duration = 550;

    const tick = (now: number) => {
      const progress = Math.min(1, (now - startTime) / duration);
      const eased = 1 - Math.pow(1 - progress, 4);
      const next = Math.round(from + (to - from) * eased);
      currentRef.current = next;
      setDisplayVal(next);
      if (progress < 1) {
        rafRef.current = window.requestAnimationFrame(tick);
      } else {
        currentRef.current = to;
        setDisplayVal(to);
      }
    };

    rafRef.current = window.requestAnimationFrame(tick);
    return () => window.cancelAnimationFrame(rafRef.current);
  }, [value]);

  const text = mode === 'rupiah' ? formatRupiah(displayVal) : `${displayVal} Jenis Barang`;
  const sizeClass =
    mode === 'rupiah' && text.length >= 16
      ? 'text-base sm:text-lg xl:text-lg'
      : mode === 'rupiah' && text.length >= 13
        ? 'text-lg sm:text-xl xl:text-[20px]'
        : 'text-xl sm:text-2xl xl:text-[22px] 2xl:text-2xl';

  return (
    <span className={`block leading-tight tracking-tight whitespace-nowrap ${sizeClass} ${className || ''}`}>
      {text}
    </span>
  );
};
