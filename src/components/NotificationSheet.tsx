import React, { useEffect, useMemo, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { useAndroidBack } from '@/src/hooks/useAndroidBack';
import { formatNumber, formatShortTime, hapticTap } from '@/src/lib/format';
import {
  canUseDeviceNotification,
  getNotificationPermission,
  playReminderBeep,
  showDeviceNotification,
} from '@/src/lib/notifications';
import { NotificationConfig, Product } from '@/src/types/inventory';

const INTERVAL_OPTIONS: Array<[number, string]> = [
  [0, 'Mati'],
  [30, '30 mnt'],
  [60, '1 jam'],
  [240, '4 jam'],
  [1440, 'Harian'],
];

interface NotificationSheetProps {
  open: boolean;
  onClose: () => void;
  products: Product[];
  cfg: NotificationConfig;
  onUpdateCfg: (next: NotificationConfig) => void;
  onRestock: (productId: string) => void;
  onToast: (msg: string, type?: 'success' | 'error' | 'warning' | 'reminder', sub?: string) => void;
}

export const NotificationSheet: React.FC<NotificationSheetProps> = ({
  open,
  onClose,
  products,
  cfg,
  onUpdateCfg,
  onRestock,
  onToast,
}) => {
  const [dragY, setDragY] = useState(0);
  const startYRef = useRef<number | null>(null);

  useAndroidBack(open, onClose);

  useEffect(() => {
    if (!open) return;
    setDragY(0);
    const prev = document.documentElement.style.overflow;
    document.documentElement.style.overflow = 'hidden';
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        onClose();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => {
      document.documentElement.style.overflow = prev;
      window.removeEventListener('keydown', onKey);
    };
  }, [open, onClose]);

  const now = Date.now();
  const { activeOut, activeLow, snoozed, activeCount } = useMemo(() => {
    const alerts = products
      .filter((p) => (Number(p.stock) || 0) <= (Number(p.minStock) || 0))
      .map((p) => ({ ...p, out: (Number(p.stock) || 0) <= 0 }))
      .sort((a, b) => Number(b.out) - Number(a.out) || a.stock - b.stock);

    const activeList = alerts.filter((p) => (cfg.snz[p.id] || 0) <= now);
    const snoozedList = alerts.filter((p) => (cfg.snz[p.id] || 0) > now);

    return {
      activeOut: activeList.filter((p) => p.out),
      activeLow: activeList.filter((p) => !p.out),
      snoozed: snoozedList,
      activeCount: activeList.length,
    };
  }, [products, cfg.snz, now]);

  const perm = getNotificationPermission();
  const devSupported = canUseDeviceNotification();
  const devOn = cfg.dev && perm === 'granted';

  const helperText = !devSupported
    ? 'Perangkat ini tidak mendukung notifikasi sistem. Pengingat tetap tampil di dalam aplikasi.'
    : perm === 'denied'
      ? 'Izin notifikasi diblokir. Aktifkan di Pengaturan Aplikasi / Chrome untuk menerima notifikasi.'
      : 'Tampilkan pengingat stok menipis di panel notifikasi Android.';

  const totalAlerts = activeCount + snoozed.length;
  const summaryText =
    totalAlerts === 0
      ? 'Semua stok aman'
      : activeCount > 0
        ? `${activeCount} barang perlu dipesan${snoozed.length ? ` · ${snoozed.length} ditunda` : ''}`
        : 'Semua pengingat sedang ditunda.';

  const nextSchedule =
    activeCount === 0
      ? ''
      : cfg.iv > 0
        ? `Pengingat berikutnya sekitar ${formatShortTime(Math.max(Date.now() + 60000, cfg.last + cfg.iv * 60000))}`
        : 'Pengingat berkala nonaktif. Peringatan tetap muncul saat stok baru menipis.';

  const handleToggleDev = async () => {
    hapticTap(8);
    if (cfg.dev) {
      onUpdateCfg({ ...cfg, dev: false });
      return;
    }
    try {
      const res = await Notification.requestPermission();
      if (res === 'granted') {
        onUpdateCfg({ ...cfg, dev: true });
        await showDeviceNotification(
          'Notifikasi Agro Lestari aktif',
          'Anda akan diingatkan saat stok gudang menipis atau habis.',
        );
      } else {
        onToast('Izin notifikasi belum diberikan', 'warning', 'Pengingat tetap tampil di dalam aplikasi.');
      }
    } catch {
      onToast('Notifikasi perangkat tidak tersedia', 'warning', 'Pengingat tetap tampil di dalam aplikasi.');
    }
  };

  const renderRow = (p: Product & { out: boolean }, isSnoozed: boolean) => {
    const pct = p.out
      ? 0
      : Math.max(6, Math.min(100, Math.round((p.stock / Math.max(1, p.minStock)) * 100)));
    const sub = isSnoozed
      ? `Ditunda hingga ${formatShortTime(cfg.snz[p.id])}`
      : p.out
        ? p.stock < 0
          ? `Stok minus (${formatNumber(p.stock)} ${p.unit})`
          : 'Stok habis'
        : `Sisa ${formatNumber(p.stock)} ${p.unit} · min ${formatNumber(p.minStock)}`;

    return (
      <motion.div
        layout
        initial={{ opacity: 0, y: 8, scale: 0.98 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        exit={{ opacity: 0, x: -16, scale: 0.96 }}
        transition={{ type: 'spring', stiffness: 420, damping: 30 }}
        key={p.id}
        className={`nt-row ${isSnoozed ? 'snz' : ''}`}
      >
        <span className="ag-sku">{p.sku}</span>
        <i className="ag-sep" />
        <span className="ag-main">
          <span className="ag-name">{p.name}</span>
          <span className={`ag-sub ${isSnoozed ? '' : p.out ? 'habis' : 'menipis'}`}>{sub}</span>
          <span className={`nt-bar ${p.out ? 'r' : 'a'}`}>
            <i style={{ width: `${pct}%` }} />
          </span>
        </span>
        <span className="nt-act">
          {isSnoozed ? (
            <motion.button
              type="button"
              whileTap={{ scale: 0.92 }}
              className="nt-lnk"
              onClick={() => {
                const nextSnz = { ...cfg.snz };
                delete nextSnz[p.id];
                onUpdateCfg({ ...cfg, snz: nextSnz });
              }}
            >
              Aktifkan
            </motion.button>
          ) : (
            <>
              <motion.button
                type="button"
                whileHover={{ scale: 1.03 }}
                whileTap={{ scale: 0.92 }}
                className="nt-go"
                onClick={() => {
                  hapticTap(8);
                  onClose();
                  onRestock(p.id);
                }}
              >
                Restok
              </motion.button>
              <motion.button
                type="button"
                whileTap={{ scale: 0.92 }}
                className="nt-lnk"
                onClick={() => {
                  onUpdateCfg({
                    ...cfg,
                    snz: { ...cfg.snz, [p.id]: Date.now() + 86400000 },
                  });
                }}
              >
                Tunda 1 hari
              </motion.button>
            </>
          )}
        </span>
      </motion.div>
    );
  };

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          key="notif-sheet-ov"
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.2, ease: 'easeOut' }}
          className="ag-ov on"
          role="dialog"
          aria-modal="true"
          aria-label="Pengingat stok"
          onClick={(e) => {
            if (e.target === e.currentTarget) onClose();
          }}
        >
          <motion.div
            key="notif-sheet-pn"
            initial={{ opacity: 0, y: 48, scale: 0.97 }}
            animate={{ opacity: 1, y: dragY, scale: 1 }}
            exit={{ opacity: 0, y: 48, scale: 0.97 }}
            transition={
              startYRef.current != null
                ? { duration: 0 }
                : { type: 'spring', stiffness: 420, damping: 32, mass: 0.85 }
            }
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
                if (dragY > 90) onClose();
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
                  onClick={onClose}
                >
                  Tutup
                </motion.button>
                <h3>Pengingat Stok</h3>
                <span style={{ minWidth: 52 }} />
              </div>
            </div>

            <div className="ag-list">
              <div className="text-center py-1 px-2 text-slate-600 text-sm">
                <span className="font-bold text-slate-900">{summaryText}</span>
                {totalAlerts === 0 && (
                  <div className="text-xs text-slate-400 mt-0.5">
                    Anda akan diberi tahu saat ada barang yang menipis.
                  </div>
                )}
              </div>

              {activeOut.length > 0 && (
                <>
                  <div className="nt-h">Habis · {activeOut.length}</div>
                  <div className="ag-card">
                    <AnimatePresence mode="popLayout" initial={false}>
                      {activeOut.map((p) => renderRow(p, false))}
                    </AnimatePresence>
                  </div>
                </>
              )}

              {activeLow.length > 0 && (
                <>
                  <div className="nt-h">Menipis · {activeLow.length}</div>
                  <div className="ag-card">
                    <AnimatePresence mode="popLayout" initial={false}>
                      {activeLow.map((p) => renderRow(p, false))}
                    </AnimatePresence>
                  </div>
                </>
              )}

              {snoozed.length > 0 && (
                <>
                  <div className="nt-h">Ditunda · {snoozed.length}</div>
                  <div className="ag-card">
                    <AnimatePresence mode="popLayout" initial={false}>
                      {snoozed.map((p) => renderRow(p, true))}
                    </AnimatePresence>
                  </div>
                </>
              )}

              <div className="nt-h">Ingatkan saya</div>
              <div className="nt-seg">
                {INTERVAL_OPTIONS.map(([val, label]) => (
                  <motion.button
                    key={val}
                    type="button"
                    whileTap={{ scale: 0.93 }}
                    className={cfg.iv === val ? 'on' : ''}
                    onClick={() => {
                      hapticTap(6);
                      onUpdateCfg({ ...cfg, iv: val });
                    }}
                  >
                    {label}
                  </motion.button>
                ))}
              </div>
              {nextSchedule && <p className="nt-note">{nextSchedule}</p>}

              <div className="nt-h">Notifikasi</div>
              <div className="ag-card">
                <div className="nt-set">
                  <div>
                    <b className="text-[15px] text-slate-900">Notifikasi perangkat</b>
                    <small>{helperText}</small>
                  </div>
                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.9 }}
                    className={`nt-sw ${devOn ? 'on' : ''}`}
                    role="switch"
                    aria-checked={devOn}
                    aria-label="Notifikasi perangkat"
                    disabled={!devSupported || perm === 'denied'}
                    onClick={handleToggleDev}
                  />
                </div>
                <div className="nt-set">
                  <div>
                    <b className="text-[15px] text-slate-900">Suara pengingat</b>
                    <small>Bunyi singkat saat pengingat muncul.</small>
                  </div>
                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.9 }}
                    className={`nt-sw ${cfg.snd ? 'on' : ''}`}
                    role="switch"
                    aria-checked={Boolean(cfg.snd)}
                    aria-label="Suara pengingat"
                    onClick={() => {
                      const nextSnd = !cfg.snd;
                      onUpdateCfg({ ...cfg, snd: nextSnd });
                      if (nextSnd) playReminderBeep(true);
                    }}
                  />
                </div>
                {devSupported && (
                  <div className="nt-set">
                    <div>
                      <b className="text-[15px] text-slate-900">Uji notifikasi perangkat</b>
                      <small>Kirim pengingat percobaan dengan logo gudang ke bilah notifikasi.</small>
                    </div>
                    <motion.button
                      type="button"
                      whileTap={{ scale: 0.94 }}
                      className="nt-go"
                      onClick={async () => {
                        hapticTap(8);
                        if (Notification.permission !== 'granted') {
                          const permRes = await Notification.requestPermission();
                          if (permRes === 'granted') {
                            onUpdateCfg({ ...cfg, dev: true });
                          } else {
                            onToast('Izin notifikasi ditolak di browser/perangkat', 'warning');
                            return;
                          }
                        }
                        await showDeviceNotification(
                          'Pengingat Gudang Agro Lestari',
                          activeCount > 0
                            ? `${activeCount} barang perlu dicek atau segera dipesan ulang.`
                            : 'Notifikasi perangkat aktif — pengingat akan tampil langsung di perangkat.',
                        );
                        onToast('Notifikasi uji dikirim ke perangkat');
                      }}
                    >
                      Uji Notif
                    </motion.button>
                  </div>
                )}
              </div>
            </div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
};
