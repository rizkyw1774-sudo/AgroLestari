import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { AnimatePresence, MotionConfig, motion } from 'motion/react';
import {
  ArrowLeftRight,
  Bell,
  ClipboardCheck,
  Download,
  FileBarChart2,
  LayoutDashboard,
  Package,
  Plus,
  Sprout,
  WifiOff,
} from 'lucide-react';
import { ConfirmModal, ConfirmState } from '@/src/components/ConfirmModal';
import { DashboardView } from '@/src/components/DashboardView';
import { KatalogStatusFilter, KatalogView } from '@/src/components/KatalogView';
import { LaporanView } from '@/src/components/LaporanView';
import { NotificationSheet } from '@/src/components/NotificationSheet';
import { OpnameView } from '@/src/components/OpnameView';
import { ProductModal } from '@/src/components/ProductModal';
import { ReminderModal } from '@/src/components/ReminderModal';
import { ToastContainer } from '@/src/components/ToastContainer';
import { TransaksiView } from '@/src/components/TransaksiView';
import { TransferModal } from '@/src/components/TransferModal';
import { useOnlineStatus } from '@/src/hooks/useOnlineStatus';
import { usePWAInstall } from '@/src/hooks/usePWAInstall';
import { triggerFileDownload } from '@/src/lib/csv';
import {
  formatNumber,
  generateId,
  hapticTap,
  sanitizeProduct,
  sanitizeReminder,
  sanitizeTransaction,
} from '@/src/lib/format';
import { agKV } from '@/src/lib/kv';
import { playReminderBeep, showDeviceNotification } from '@/src/lib/notifications';
import {
  createInitialTransactions,
  DEFAULT_CATEGORIES,
  DEFAULT_UNITS,
  INITIAL_PRODUCTS,
  INITIAL_REMINDERS,
  uniqCI,
} from '@/src/lib/seed';
import {
  AutoBackupState,
  NotificationConfig,
  PersistedAppState,
  Product,
  StockTransaction,
  SyncReminder,
  TabId,
  ToastAction,
  ToastItem,
} from '@/src/types/inventory';

const STORAGE_KEY = 'agro_lestari_apkagro2_state_v1';
const LAST_BACKUP_KEY = 'agro_lestari_last_backup_v1';
const AUTO_BACKUP_KEY = 'agro_autobackup_v1';
const NOTIF_CFG_KEY = 'agro_notif_v1';
const FOUR_DAYS_MS = 4 * 86400000;

const DEFAULT_NOTIF_CFG: NotificationConfig = {
  iv: 60,
  dev: false,
  snd: true,
  last: 0,
  snz: {},
};

const DEFAULT_AUTO_BACKUP: AutoBackupState = {
  on: true,
  last: 0,
  snaps: [],
};

const TAB_NAV_ITEMS: Array<{ id: TabId; label: string; shortLabel: string; icon: React.ReactNode }> = [
  { id: 'dashboard', label: 'Beranda & Ringkasan', shortLabel: 'Beranda', icon: <LayoutDashboard className="w-5 h-5" /> },
  { id: 'katalog', label: 'Katalog Barang', shortLabel: 'Katalog', icon: <Package className="w-5 h-5" /> },
  { id: 'transaksi', label: 'Stok Masuk / Keluar', shortLabel: 'Mutasi', icon: <ArrowLeftRight className="w-5 h-5" /> },
  { id: 'opname', label: 'Cek Fisik (Opname)', shortLabel: 'Opname', icon: <ClipboardCheck className="w-5 h-5" /> },
  { id: 'laporan', label: 'Laporan & Backup', shortLabel: 'Laporan', icon: <FileBarChart2 className="w-5 h-5" /> },
];

export default function App() {
  const [ready, setReady] = useState(false);
  const [activeTab, setActiveTab] = useState<TabId>('dashboard');

  const [products, setProducts] = useState<Product[]>([]);
  const [transactions, setTransactions] = useState<StockTransaction[]>([]);
  const [reminders, setReminders] = useState<SyncReminder[]>([]);
  const [lastBackupStr, setLastBackupStr] = useState<string | null>(null);
  const [autoBackup, setAutoBackup] = useState<AutoBackupState>(DEFAULT_AUTO_BACKUP);
  const [notifCfg, setNotifCfg] = useState<NotificationConfig>(DEFAULT_NOTIF_CFG);

  // Katalog filters
  const [katalogSearch, setKatalogSearch] = useState('');
  const [katalogCategory, setKatalogCategory] = useState('SEMUA');
  const [katalogStatus, setKatalogStatus] = useState<KatalogStatusFilter>('SEMUA');

  // Transaksi pre-selection
  const [trxPreselectId, setTrxPreselectId] = useState('');
  const [trxPreselectMode, setTrxPreselectMode] = useState<'MASUK' | 'KELUAR'>('KELUAR');

  // Modals & sheets
  const [productModalOpen, setProductModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<Product | null>(null);
  const [reminderModalOpen, setReminderModalOpen] = useState(false);
  const [notifSheetOpen, setNotifSheetOpen] = useState(false);
  const [transferModalOpen, setTransferModalOpen] = useState(false);
  const [bellRinging, setBellRinging] = useState(false);

  const [confirmState, setConfirmState] = useState<ConfirmState>({
    open: false,
    title: '',
    message: '',
    okText: 'Ya, Lanjutkan',
    isDanger: false,
  });

  const [toasts, setToasts] = useState<ToastItem[]>([]);
  const prevAlertIdsRef = useRef<Set<string>>(new Set());
  const isOnline = useOnlineStatus();
  const { isInstallable, isInstalled, install } = usePWAInstall();

  const addToast = useCallback(
    (
      message: string,
      type: ToastItem['type'] = 'success',
      sub?: string,
      action?: ToastAction,
    ) => {
      const id = generateId('toast');
      const duration = type === 'error' ? 4800 : type === 'reminder' ? 9500 : 3400;
      setToasts((prev) => [...prev.slice(-2), { id, message, type, sub, action, duration }]);
      window.setTimeout(() => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
      }, duration);
    },
    [],
  );

  const dismissToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const confirmAction = useCallback(
    (title: string, message: string, okText = 'Ya, Lanjutkan', isDanger = false) => {
      return new Promise<boolean>((resolve) => {
        setConfirmState({
          open: true,
          title,
          message,
          okText,
          isDanger,
          resolve,
        });
      });
    },
    [],
  );

  const handleConfirmResult = useCallback(
    (ok: boolean) => {
      const resolver = confirmState.resolve;
      setConfirmState((prev) => ({ ...prev, open: false, resolve: undefined }));
      resolver?.(ok);
    },
    [confirmState.resolve],
  );

  // Hydrate from IndexedDB on startup
  useEffect(() => {
    let mounted = true;
    void agKV.ready().then(() => {
      if (!mounted) return;
      let loadedProducts: Product[] = [];
      let loadedTransactions: StockTransaction[] = [];
      let loadedReminders: SyncReminder[] = [];

      const raw = agKV.get(STORAGE_KEY);
      if (raw) {
        try {
          const parsed = JSON.parse(raw) as Partial<PersistedAppState>;
          loadedProducts = (parsed.products || [])
            .map(sanitizeProduct)
            .filter((x): x is Product => Boolean(x));
          loadedTransactions = (parsed.transactions || [])
            .map(sanitizeTransaction)
            .filter((x): x is StockTransaction => Boolean(x))
            .sort((a, b) => b.timestamp - a.timestamp);
          loadedReminders = (parsed.reminders || [])
            .map(sanitizeReminder)
            .filter((x): x is SyncReminder => Boolean(x));
        } catch {
          loadedProducts = [];
        }
      }

      if (loadedProducts.length === 0) {
        loadedProducts = [...INITIAL_PRODUCTS];
        loadedTransactions = createInitialTransactions();
        loadedReminders = [...INITIAL_REMINDERS];
        agKV.set(
          STORAGE_KEY,
          JSON.stringify({
            products: loadedProducts,
            transactions: loadedTransactions,
            reminders: loadedReminders,
          }),
        );
      }

      // Auto backup load
      let loadedAuto = DEFAULT_AUTO_BACKUP;
      try {
        const rawAuto = agKV.get(AUTO_BACKUP_KEY);
        if (rawAuto) {
          const parsed = JSON.parse(rawAuto) as Partial<AutoBackupState>;
          loadedAuto = {
            on: parsed.on !== false,
            last: Number(parsed.last) || 0,
            snaps: Array.isArray(parsed.snaps) ? parsed.snaps.slice(-3) : [],
          };
        }
      } catch {
        loadedAuto = DEFAULT_AUTO_BACKUP;
      }

      // Notification config load
      let loadedNotif = DEFAULT_NOTIF_CFG;
      try {
        const rawNotif = agKV.get(NOTIF_CFG_KEY);
        if (rawNotif) {
          const parsed = JSON.parse(rawNotif) as Partial<NotificationConfig>;
          loadedNotif = {
            iv: typeof parsed.iv === 'number' ? parsed.iv : 60,
            dev: Boolean(parsed.dev),
            snd: parsed.snd !== false,
            last: Number(parsed.last) || 0,
            snz: parsed.snz && typeof parsed.snz === 'object' ? parsed.snz : {},
          };
        }
      } catch {
        loadedNotif = DEFAULT_NOTIF_CFG;
      }

      prevAlertIdsRef.current = new Set(
        loadedProducts
          .filter((p) => (Number(p.stock) || 0) <= (Number(p.minStock) || 0))
          .map((p) => p.id),
      );

      setProducts(loadedProducts);
      setTransactions(loadedTransactions);
      setReminders(loadedReminders);
      setLastBackupStr(agKV.get(LAST_BACKUP_KEY));
      setAutoBackup(loadedAuto);
      setNotifCfg(loadedNotif);
      setReady(true);
    });

    return () => {
      mounted = false;
    };
  }, []);

  // Persist core inventory state whenever products/transactions/reminders change after hydration
  useEffect(() => {
    if (!ready) return;
    const payload: PersistedAppState = { products, transactions, reminders };
    agKV.set(STORAGE_KEY, JSON.stringify(payload));
  }, [ready, products, transactions, reminders]);

  const categories = useMemo(
    () => uniqCI([...DEFAULT_CATEGORIES, ...products.map((p) => p.category)]),
    [products],
  );

  const units = useMemo(
    () => uniqCI([...DEFAULT_UNITS, ...products.map((p) => p.unit)]),
    [products],
  );

  const activeAlerts = useMemo(() => {
    const now = Date.now();
    return products
      .filter(
        (p) =>
          (Number(p.stock) || 0) <= (Number(p.minStock) || 0) &&
          (notifCfg.snz[p.id] || 0) <= now,
      )
      .sort((a, b) => Number(a.stock) - Number(b.stock));
  }, [products, notifCfg.snz]);

  const updateNotifCfg = useCallback((next: NotificationConfig) => {
    setNotifCfg(next);
    agKV.set(NOTIF_CFG_KEY, JSON.stringify(next));
  }, []);

  const triggerAlertNotification = useCallback(
    (alerts: Product[], currentCfg: NotificationConfig) => {
      if (alerts.length === 0) return;
      const out = alerts.filter((p) => Number(p.stock) <= 0);
      const low = alerts.filter((p) => Number(p.stock) > 0);
      const first = alerts[0];
      const title =
        alerts.length === 1
          ? out.length
            ? `Stok habis: ${first.name}`
            : `Stok menipis: ${first.name}`
          : out.length > 0 && low.length > 0
            ? `${out.length} barang habis · ${low.length} menipis`
            : out.length > 0
              ? `${out.length} barang habis di gudang`
              : `${low.length} barang stok menipis`;

      const sub =
        alerts.length === 1
          ? `Sisa ${formatNumber(first.stock)} ${first.unit} · min ${formatNumber(first.minStock)} ${first.unit}`
          : `${alerts
              .slice(0, 2)
              .map((p) => p.name)
              .join(', ')}${alerts.length > 2 ? ` +${alerts.length - 2} lagi` : ''}`;

      setBellRinging(true);
      window.setTimeout(() => setBellRinging(false), 1000);
      playReminderBeep(currentCfg.snd);
      addToast(title, 'reminder', sub, {
        label: alerts.length === 1 ? 'Restok' : 'Lihat',
        onClick: () => {
          if (alerts.length === 1) {
            setTrxPreselectId(first.id);
            setTrxPreselectMode('MASUK');
            setActiveTab('transaksi');
          } else {
            setNotifSheetOpen(true);
          }
        },
      });
      if (currentCfg.dev) {
        void showDeviceNotification(title, sub, () => setNotifSheetOpen(true));
      }
      const nextCfg = { ...currentCfg, last: Date.now() };
      setNotifCfg(nextCfg);
      agKV.set(NOTIF_CFG_KEY, JSON.stringify(nextCfg));
    },
    [addToast],
  );

  // Detect newly depleted items immediately after stock changes
  useEffect(() => {
    if (!ready) return;
    const currentIds = new Set(
      products
        .filter((p) => (Number(p.stock) || 0) <= (Number(p.minStock) || 0))
        .map((p) => p.id),
    );
    const newlyTriggered = activeAlerts.filter((p) => !prevAlertIdsRef.current.has(p.id));
    prevAlertIdsRef.current = currentIds;

    if (newlyTriggered.length > 0) {
      triggerAlertNotification(newlyTriggered, notifCfg);
    }
  }, [ready, products, activeAlerts, notifCfg, triggerAlertNotification]);

  // Periodic reminder timer
  useEffect(() => {
    if (!ready || notifCfg.iv <= 0) return;
    const check = () => {
      if (activeAlerts.length > 0 && Date.now() - notifCfg.last >= notifCfg.iv * 60000) {
        triggerAlertNotification(activeAlerts, notifCfg);
      }
    };
    const timer = window.setInterval(check, 60000);
    return () => window.clearInterval(timer);
  }, [ready, activeAlerts, notifCfg, triggerAlertNotification]);

  // 4-day auto backup creation helper
  const runAutoSnapshot = useCallback(
    (kind: 'auto' | 'manual' | 'safety', currentAuto: AutoBackupState, showToast = false) => {
      const payload = {
        app: 'AgroLestari',
        version: '1.1',
        exportedAt: new Date().toISOString(),
        data: { products, transactions, reminders },
      };
      const nextSnaps = [
        ...currentAuto.snaps.slice(-2),
        {
          ts: Date.now(),
          kind,
          p: products.length,
          t: transactions.length,
          json: JSON.stringify(payload),
        },
      ];
      const nextState: AutoBackupState = {
        on: currentAuto.on,
        last: kind === 'safety' ? currentAuto.last : Date.now(),
        snaps: nextSnaps,
      };
      setAutoBackup(nextState);
      agKV.set(AUTO_BACKUP_KEY, JSON.stringify(nextState));
      if (showToast) {
        addToast('Cadangan otomatis berhasil disimpan ke perangkat');
      }
      return nextState;
    },
    [products, transactions, reminders, addToast],
  );

  useEffect(() => {
    if (!ready || !autoBackup.on) return;
    if (products.length === 0) return;
    if (!autoBackup.last || Date.now() - autoBackup.last >= FOUR_DAYS_MS) {
      runAutoSnapshot('auto', autoBackup, false);
    }
  }, [ready, autoBackup, products.length, runAutoSnapshot]);

  const handleSaveProduct = (data: Omit<Product, 'id'>, existingId?: string) => {
    if (existingId) {
      setProducts((prev) =>
        prev.map((p) => (p.id === existingId ? { ...data, id: existingId } : p)),
      );
      addToast('Data barang berhasil diperbarui');
    } else {
      const newProd: Product = { ...data, id: generateId('prod') };
      setProducts((prev) => [newProd, ...prev]);
      if (newProd.stock > 0) {
        const initTrx: StockTransaction = {
          id: generateId('trx'),
          timestamp: Date.now(),
          productId: newProd.id,
          productSku: newProd.sku,
          productName: newProd.name,
          unit: newProd.unit,
          type: 'MASUK',
          qty: newProd.stock,
          prevStock: 0,
          newStock: newProd.stock,
          note: 'Stok Awal Input Barang Baru',
        };
        setTransactions((prev) => [initTrx, ...prev]);
      }
      addToast(`Barang "${newProd.name}" berhasil ditambahkan`);
    }
    setProductModalOpen(false);
    setEditingProduct(null);
  };

  const handleDeleteProduct = async (prod: Product) => {
    const ok = await confirmAction(
      'Hapus Barang?',
      `Anda yakin ingin menghapus "${prod.name}" (${prod.sku}) dari daftar barang gudang? Riwayat mutasi lama tetap disimpan.`,
      'Ya, Hapus',
      true,
    );
    if (!ok) return;
    setProducts((prev) => prev.filter((p) => p.id !== prod.id));
    addToast(`"${prod.name}" telah dihapus`);
  };

  const handleSubmitTransaction = ({
    productId,
    mode,
    qty,
    timestamp,
    note,
    newCost,
    costMode = 'replace',
    newPrice,
  }: {
    productId: string;
    mode: 'MASUK' | 'KELUAR';
    qty: number;
    timestamp: number;
    note: string;
    newCost?: number;
    costMode?: 'replace' | 'average';
    newPrice?: number;
  }): boolean => {
    const target = products.find((p) => p.id === productId);
    if (!target) {
      addToast('Barang tidak ditemukan', 'error');
      return false;
    }

    if (mode === 'KELUAR' && qty > target.stock) {
      addToast(
        `Stok tidak cukup! Sisa ${target.name} hanya ${formatNumber(target.stock)} ${target.unit}`,
        'error',
      );
      return false;
    }

    const prevStock = Number(target.stock) || 0;
    const newStock =
      mode === 'MASUK'
        ? Math.round((prevStock + qty) * 1000) / 1000
        : Math.round((prevStock - qty) * 1000) / 1000;
    const signedDelta = mode === 'MASUK' ? qty : -qty;

    let updatedCost = target.cost;
    let updatedPrice = target.price;
    const priceUpdates: string[] = [];

    if (mode === 'MASUK') {
      if (typeof newCost === 'number' && newCost >= 0 && newCost !== target.cost) {
        if (costMode === 'average') {
          const totalExistingVal = Math.max(0, prevStock) * target.cost;
          const totalIncomingVal = qty * newCost;
          updatedCost =
            newStock > 0 ? Math.round((totalExistingVal + totalIncomingVal) / newStock) : newCost;
          priceUpdates.push(`Modal rata-rata: ${updatedCost.toLocaleString('id-ID')}`);
        } else {
          updatedCost = Math.round(newCost);
          priceUpdates.push(`Modal baru: ${updatedCost.toLocaleString('id-ID')}`);
        }
      }

      if (typeof newPrice === 'number' && newPrice >= 0 && newPrice !== target.price) {
        updatedPrice = Math.round(newPrice);
        priceUpdates.push(`Harga jual baru: ${updatedPrice.toLocaleString('id-ID')}`);
      }
    }

    const baseNote = note || (mode === 'MASUK' ? 'Stok Masuk' : 'Stok Keluar');
    const finalNote =
      priceUpdates.length > 0 ? `${baseNote} (${priceUpdates.join(' · ')})` : baseNote;

    const trx: StockTransaction = {
      id: generateId('trx'),
      timestamp,
      productId: target.id,
      productSku: target.sku,
      productName: target.name,
      unit: target.unit,
      type: mode,
      qty: signedDelta,
      prevStock,
      newStock,
      note: finalNote,
    };

    setProducts((prev) =>
      prev.map((p) =>
        p.id === target.id
          ? { ...p, stock: newStock, cost: updatedCost, price: updatedPrice }
          : p,
      ),
    );
    setTransactions((prev) =>
      [trx, ...prev].sort((a, b) => b.timestamp - a.timestamp),
    );
    addToast(
      `Stok ${mode === 'MASUK' ? 'Masuk' : 'Keluar'} dicatat: ${target.name} (${
        signedDelta > 0 ? '+' : ''
      }${formatNumber(signedDelta)} ${target.unit})`,
      'success',
      priceUpdates.length > 0 ? priceUpdates.join(' · ') : undefined,
    );
    return true;
  };

  const handleConfirmOpname = async ({
    productId,
    actualStock,
    reason,
    note,
    timestamp,
  }: {
    productId: string;
    actualStock: number;
    reason: string;
    note: string;
    timestamp?: number;
  }): Promise<boolean> => {
    const prod = products.find((p) => p.id === productId);
    if (!prod) return false;
    const diff = Math.round((actualStock - prod.stock) * 1000) / 1000;
    const ok = await confirmAction(
      'Sesuaikan Stok Fisik?',
      `Ubah stok "${prod.name}" dari ${formatNumber(prod.stock)} ${prod.unit} menjadi ${formatNumber(
        actualStock,
      )} ${prod.unit} (Selisih ${diff > 0 ? '+' : ''}${formatNumber(diff)})?`,
      'Ya, Sesuaikan',
      false,
    );
    if (!ok) return false;

    const fullNote = `Opname (${reason})${note ? ` — ${note}` : ''}`;
    const trx: StockTransaction = {
      id: generateId('trx'),
      timestamp: typeof timestamp === 'number' && Number.isFinite(timestamp) && timestamp > 0 ? timestamp : Date.now(),
      productId: prod.id,
      productSku: prod.sku,
      productName: prod.name,
      unit: prod.unit,
      type: 'OPNAME',
      qty: diff,
      prevStock: prod.stock,
      newStock: actualStock,
      note: fullNote,
    };

    setProducts((prev) =>
      prev.map((p) => (p.id === prod.id ? { ...p, stock: actualStock } : p)),
    );
    setTransactions((prev) =>
      [trx, ...prev].sort((a, b) => b.timestamp - a.timestamp),
    );
    addToast(`Stok opname "${prod.name}" berhasil disesuaikan menjadi ${formatNumber(actualStock)} ${prod.unit}`);
    return true;
  };

  const handleApplyBatchTransfer = (
    items: Array<{ productId: string; delta: number; note: string }>,
  ) => {
    if (items.length === 0) return;
    const newTrxList: StockTransaction[] = [];
    const deltaMap = new Map<string, Array<{ delta: number; note: string }>>();
    for (const item of items) {
      const list = deltaMap.get(item.productId) || [];
      list.push({ delta: item.delta, note: item.note });
      deltaMap.set(item.productId, list);
    }

    const baseTs = Date.now();
    let offset = 0;

    setProducts((prev) =>
      prev.map((p) => {
        const changes = deltaMap.get(p.id);
        if (!changes) return p;
        let currentStock = Number(p.stock) || 0;
        for (const ch of changes) {
          const prevStock = currentStock;
          const nextStock = Math.round((currentStock + ch.delta) * 1000) / 1000;
          newTrxList.push({
            id: generateId('trx'),
            timestamp: baseTs + offset++,
            productId: p.id,
            productSku: p.sku,
            productName: p.name,
            unit: p.unit,
            type: ch.delta >= 0 ? 'MASUK' : 'KELUAR',
            qty: ch.delta,
            prevStock,
            newStock: nextStock,
            note: ch.note,
          });
          currentStock = nextStock;
        }
        return { ...p, stock: currentStock };
      }),
    );

    if (newTrxList.length > 0) {
      setTransactions((prev) =>
        [...newTrxList.reverse(), ...prev].sort((a, b) => b.timestamp - a.timestamp),
      );
    }
  };

  const handleApplyBatchCatalog = (
    operations: Array<{ existingId?: string; patch: Partial<Product> }>,
  ) => {
    if (operations.length === 0) return;
    const patchMap = new Map<string, Partial<Product>>();
    const added: Product[] = [];

    for (const op of operations) {
      if (op.existingId) {
        patchMap.set(op.existingId, op.patch);
      } else {
        const created = sanitizeProduct({
          id: generateId('prod'),
          ...op.patch,
        });
        if (created) added.push(created);
      }
    }

    setProducts((prev) => [
      ...added,
      ...prev.map((p) => (patchMap.has(p.id) ? { ...p, ...patchMap.get(p.id) } : p)),
    ]);
  };

  const handleExportJsonBackup = () => {
    const payload = {
      app: 'AgroLestari',
      version: '1.1',
      exportedAt: new Date().toISOString(),
      data: { products, transactions, reminders },
    };
    const jsonStr = JSON.stringify(payload, null, 2);
    triggerFileDownload(
      jsonStr,
      `Backup_AgroLestari_${new Date().toISOString().slice(0, 10)}.json`,
      'application/json',
    );
    const nowStr = String(Date.now());
    agKV.set(LAST_BACKUP_KEY, nowStr);
    setLastBackupStr(nowStr);
    addToast('File Backup JSON berhasil disimpan ke perangkat Anda');
  };

  const applyParsedBackup = (rawJson: string): boolean => {
    try {
      const parsed = JSON.parse(rawJson) as {
        data?: { products?: unknown[]; transactions?: unknown[]; reminders?: unknown[] };
        products?: unknown[];
        transactions?: unknown[];
        reminders?: unknown[];
      };
      const container = parsed.data || parsed;
      if (!Array.isArray(container.products)) {
        addToast('Format file backup tidak valid', 'error');
        return false;
      }
      const nextProducts = container.products
        .map(sanitizeProduct)
        .filter((x): x is Product => Boolean(x));
      if (nextProducts.length === 0 && container.products.length > 0) {
        addToast('File backup tidak berisi data barang yang valid', 'error');
        return false;
      }
      const nextTrx = Array.isArray(container.transactions)
        ? container.transactions
            .map(sanitizeTransaction)
            .filter((x): x is StockTransaction => Boolean(x))
            .sort((a, b) => b.timestamp - a.timestamp)
        : [];
      const nextRem = Array.isArray(container.reminders)
        ? container.reminders
            .map(sanitizeReminder)
            .filter((x): x is SyncReminder => Boolean(x))
        : [];

      runAutoSnapshot('safety', autoBackup, false);
      setProducts(nextProducts);
      setTransactions(nextTrx);
      setReminders(nextRem);
      addToast('Data berhasil dipulihkan dari file backup');
      setActiveTab('dashboard');
      return true;
    } catch {
      addToast('Gagal membaca file backup. Pastikan file .json asli', 'error');
      return false;
    }
  };

  const handleRestoreJsonFile = (file: File) => {
    const reader = new FileReader();
    reader.onload = async () => {
      const text = String(reader.result || '');
      const ok = await confirmAction(
        'Pulihkan Data dari Backup?',
        'Data gudang saat ini akan digantikan oleh isi file backup tersebut (snapshot pengaman otomatis dibuat sebelumnya). Lanjutkan?',
        'Ya, Pulihkan Data',
        false,
      );
      if (ok) applyParsedBackup(text);
    };
    reader.readAsText(file);
  };

  const handleRestoreSnapshot = async (ts: number) => {
    const snap = autoBackup.snaps.find((s) => s.ts === ts);
    if (!snap) return;
    const ok = await confirmAction(
      'Pulihkan Snapshot Cadangan?',
      `Pulihkan data ke snapshot (${snap.p} barang, ${snap.t} mutasi)? Snapshot pengaman saat ini tetap dibuat terlebih dahulu.`,
      'Ya, Pulihkan',
      false,
    );
    if (ok) applyParsedBackup(snap.json);
  };

  const handleResetFactory = async () => {
    const ok = await confirmAction(
      'Reset ke Data Bawaan?',
      'Semua barang, riwayat transaksi, dan pengingat Anda saat ini akan dihapus dan dikembalikan ke data contoh awal. Yakin?',
      'Ya, Reset Semua',
      true,
    );
    if (!ok) return;
    runAutoSnapshot('safety', autoBackup, false);
    setProducts([...INITIAL_PRODUCTS]);
    setTransactions(createInitialTransactions());
    setReminders([...INITIAL_REMINDERS]);
    setKatalogSearch('');
    setKatalogCategory('SEMUA');
    setKatalogStatus('SEMUA');
    addToast('Aplikasi di-reset ke data contoh bawaan', 'warning');
    setActiveTab('dashboard');
  };

  const navigateTab = (tab: TabId) => {
    hapticTap(6);
    setActiveTab(tab);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const openQuickTransaction = (productId: string, mode: 'MASUK' | 'KELUAR' = 'KELUAR') => {
    setTrxPreselectId(productId);
    setTrxPreselectMode(mode);
    navigateTab('transaksi');
  };

  if (!ready) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-slate-50 p-6">
        <div className="text-center space-y-3">
          <div className="w-12 h-12 rounded-2xl bg-[#14532D] text-white mx-auto flex items-center justify-center shadow-md">
            <Sprout className="w-6 h-6" />
          </div>
          <p className="text-sm font-bold text-slate-700">Memuat data gudang Agro Lestari…</p>
        </div>
      </div>
    );
  }

  return (
    <MotionConfig reducedMotion="user">
      <div className="min-h-screen flex flex-col bg-slate-50 text-slate-900">
        {/* Top App Bar */}
        <header className="no-print bg-white/95 backdrop-blur-md border-b border-slate-200 sticky top-0 z-30 shadow-xs">
          <div className="max-w-7xl mx-auto px-3.5 sm:px-6 h-16 flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5 min-w-0">
              <motion.div
                whileHover={{ rotate: -6, scale: 1.05 }}
                whileTap={{ scale: 0.94 }}
                transition={{ type: 'spring', stiffness: 450, damping: 24 }}
                className="bg-[#14532D] text-white p-2 rounded-xl shadow-xs shrink-0"
              >
                <Sprout className="w-5 h-5 sm:w-6 sm:h-6" />
              </motion.div>
              <div className="min-w-0">
                <h1 className="font-extrabold text-base sm:text-lg tracking-tight text-slate-900 leading-tight truncate">
                  Agro Lestari
                </h1>
                <p className="text-[11px] sm:text-xs font-medium text-slate-500 truncate">
                  Manajemen Stok &amp; Gudang Tani
                </p>
              </div>
            </div>

            <div className="flex items-center gap-1.5 sm:gap-2 shrink-0">
              {!isOnline && (
                <span
                  className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-amber-50 border border-amber-200 text-amber-800 text-[11px] font-bold"
                  title="Mode Offline Aktif — Data tersimpan lokal"
                >
                  <WifiOff className="w-3.5 h-3.5 shrink-0" />
                  <span className="hidden sm:inline">Offline</span>
                </span>
              )}

              {isInstallable && !isInstalled && (
                <motion.button
                  whileHover={{ y: -1 }}
                  whileTap={{ scale: 0.94 }}
                  transition={{ type: 'spring', stiffness: 500, damping: 28 }}
                  type="button"
                  onClick={async () => {
                    const accepted = await install();
                    if (accepted) addToast('Agro Lestari berhasil dipasang ke layar utama');
                  }}
                  className="px-2.5 sm:px-3 py-2 min-h-[40px] rounded-xl text-xs font-bold bg-emerald-50 text-[#14532D] border border-emerald-200 hover:bg-emerald-100 flex items-center gap-1.5 transition"
                  title="Pasang sebagai Aplikasi Android"
                >
                  <Download className="w-4 h-4 shrink-0" />
                  <span className="hidden sm:inline">Pasang App</span>
                </motion.button>
              )}

              <motion.button
                whileHover={{ y: -1 }}
                whileTap={{ scale: 0.92 }}
                transition={{ type: 'spring', stiffness: 500, damping: 28 }}
                type="button"
                onClick={() => {
                  hapticTap(6);
                  setNotifSheetOpen(true);
                }}
                aria-label="Pengingat stok menipis"
                className={`relative p-2.5 min-w-[42px] min-h-[42px] rounded-xl text-slate-700 hover:bg-slate-100 border border-slate-200 flex items-center justify-center transition ${
                  bellRinging ? 'bell-ring' : ''
                }`}
              >
                <Bell className="w-5 h-5" />
                <AnimatePresence>
                  {activeAlerts.length > 0 && (
                    <motion.span
                      key="alert-badge"
                      initial={{ scale: 0, opacity: 0 }}
                      animate={{ scale: 1, opacity: 1 }}
                      exit={{ scale: 0, opacity: 0 }}
                      transition={{ type: 'spring', stiffness: 520, damping: 24 }}
                      className="absolute -top-1 -right-1 min-w-[18px] h-[18px] px-1 rounded-full bg-red-600 text-white text-[10px] font-extrabold leading-[18px] text-center shadow-xs tabular-nums"
                    >
                      {activeAlerts.length > 99 ? '99+' : activeAlerts.length}
                    </motion.span>
                  )}
                </AnimatePresence>
              </motion.button>

              <motion.button
                whileHover={{ y: -1 }}
                whileTap={{ scale: 0.94 }}
                transition={{ type: 'spring', stiffness: 500, damping: 28 }}
                type="button"
                onClick={() => {
                  hapticTap(6);
                  setTransferModalOpen(true);
                }}
                className="px-3 py-2 min-h-[42px] rounded-xl text-xs sm:text-sm font-bold bg-white hover:bg-slate-50 text-[#14532D] border border-slate-200 flex items-center gap-1.5 transition shrink-0"
                title="Transfer Stok & Sinkron Barang dengan Kasir"
              >
                <ArrowLeftRight className="w-4 h-4 shrink-0" />
                <span className="hidden sm:inline">Transfer</span>
              </motion.button>

              <motion.button
                whileHover={{ y: -1 }}
                whileTap={{ scale: 0.94 }}
                transition={{ type: 'spring', stiffness: 500, damping: 28 }}
                type="button"
                onClick={() => {
                  setEditingProduct(null);
                  setProductModalOpen(true);
                }}
                className="hidden sm:flex px-3.5 py-2 min-h-[42px] rounded-xl text-sm font-bold bg-[#166534] hover:bg-[#14532D] text-white items-center gap-1.5 shadow-xs transition shrink-0"
              >
                <Plus className="w-4 h-4 shrink-0" /> Tambah Barang
              </motion.button>

              <motion.button
                whileHover={{ y: -1 }}
                whileTap={{ scale: 0.94 }}
                transition={{ type: 'spring', stiffness: 500, damping: 28 }}
                type="button"
                onClick={() => openQuickTransaction('', 'KELUAR')}
                className="px-3 py-2 min-h-[42px] rounded-xl text-xs sm:text-sm font-bold bg-[#14532D] hover:bg-[#166534] text-white flex items-center gap-1.5 shadow-xs transition shrink-0"
              >
                <Plus className="w-4 h-4 sm:hidden shrink-0" />
                <span className="hidden sm:inline">+ Catat Mutasi</span>
                <span className="sm:hidden">Mutasi</span>
              </motion.button>
            </div>
          </div>
        </header>

        <div className="flex-1 flex max-w-7xl w-full mx-auto">
          {/* Desktop Sidebar */}
          <aside className="no-print hidden lg:flex flex-col w-64 shrink-0 border-r border-slate-200 bg-white pt-6 pb-8 px-4 gap-1.5 sticky top-16 h-[calc(100vh-4rem)]">
            {TAB_NAV_ITEMS.map((item) => {
              const active = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => navigateTab(item.id)}
                  className={`relative w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-semibold text-left transition-colors ${
                    active ? 'text-white font-bold' : 'text-slate-700 hover:bg-emerald-50'
                  }`}
                >
                  {active && (
                    <motion.span
                      layoutId="desktopNavPill"
                      transition={{ type: 'spring', stiffness: 450, damping: 34 }}
                      className="absolute inset-0 rounded-xl bg-[#14532D] shadow-xs"
                    />
                  )}
                  <span className="relative z-10 flex items-center gap-3">
                    {item.icon}
                    <span>{item.label}</span>
                  </span>
                </button>
              );
            })}
          </aside>

          {/* Main View with Smooth Tab Transition */}
          <main className="flex-1 min-w-0 p-4 sm:p-6 pb-28 lg:pb-10">
            <AnimatePresence mode="wait" initial={false}>
              <motion.div
                key={activeTab}
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -6 }}
                transition={{ duration: 0.18, ease: [0.22, 1, 0.36, 1] }}
              >
                {activeTab === 'dashboard' && (
                  <DashboardView
                    products={products}
                    transactions={transactions}
                    reminders={reminders}
                    onNavigateTab={navigateTab}
                    onFilterKatalogRestock={() => {
                      setKatalogSearch('');
                      setKatalogCategory('SEMUA');
                      setKatalogStatus('PERLU_RESTOK');
                      navigateTab('katalog');
                    }}
                    onQuickRestock={(id) => openQuickTransaction(id, 'MASUK')}
                    onOpenReminderModal={() => setReminderModalOpen(true)}
                    onToggleReminder={(id) =>
                      setReminders((prev) =>
                        prev.map((r) => (r.id === id ? { ...r, done: !r.done } : r)),
                      )
                    }
                    onDeleteReminder={(id) =>
                      setReminders((prev) => prev.filter((r) => r.id !== id))
                    }
                  />
                )}

                {activeTab === 'katalog' && (
                  <KatalogView
                    products={products}
                    categories={categories}
                    search={katalogSearch}
                    categoryFilter={katalogCategory}
                    statusFilter={katalogStatus}
                    onSearchChange={setKatalogSearch}
                    onCategoryChange={setKatalogCategory}
                    onStatusChange={setKatalogStatus}
                    onResetFilters={() => {
                      setKatalogSearch('');
                      setKatalogCategory('SEMUA');
                      setKatalogStatus('SEMUA');
                    }}
                    onAddProduct={() => {
                      setEditingProduct(null);
                      setProductModalOpen(true);
                    }}
                    onEditProduct={(p) => {
                      setEditingProduct(p);
                      setProductModalOpen(true);
                    }}
                    onDeleteProduct={handleDeleteProduct}
                    onQuickTransaction={(id) => openQuickTransaction(id, 'KELUAR')}
                  />
                )}

                {activeTab === 'transaksi' && (
                  <TransaksiView
                    products={products}
                    transactions={transactions}
                    preselectedProductId={trxPreselectId}
                    preselectedMode={trxPreselectMode}
                    onSubmitTransaction={handleSubmitTransaction}
                    onToast={addToast}
                  />
                )}

                {activeTab === 'opname' && (
                  <OpnameView
                    products={products}
                    transactions={transactions}
                    onConfirmOpname={handleConfirmOpname}
                    onToast={addToast}
                  />
                )}

                {activeTab === 'laporan' && (
                  <LaporanView
                    products={products}
                    transactions={transactions}
                    lastBackupStr={lastBackupStr}
                    autoBackup={autoBackup}
                    onExportJsonBackup={handleExportJsonBackup}
                    onRestoreJsonFile={handleRestoreJsonFile}
                    onResetFactory={handleResetFactory}
                    onToggleAutoBackup={(enabled) => {
                      const next = { ...autoBackup, on: enabled };
                      setAutoBackup(next);
                      agKV.set(AUTO_BACKUP_KEY, JSON.stringify(next));
                    }}
                    onRunAutoBackupNow={() => runAutoSnapshot('manual', autoBackup, true)}
                    onRestoreSnapshot={handleRestoreSnapshot}
                    onToast={addToast}
                  />
                )}
              </motion.div>
            </AnimatePresence>
          </main>
        </div>

        {/* Android Material 3 Bottom Navigation Bar */}
        <nav
          aria-label="Navigasi utama"
          className="no-print lg:hidden fixed bottom-0 left-0 right-0 bg-white/95 backdrop-blur-md border-t border-slate-200 z-30 shadow-[0_-4px_20px_rgba(15,23,42,0.06)] pb-[env(safe-area-inset-bottom,0px)]"
        >
          <div className="grid grid-cols-5 h-16 max-w-xl mx-auto px-1">
            {TAB_NAV_ITEMS.map((item) => {
              const active = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => navigateTab(item.id)}
                  className={`flex flex-col items-center justify-center gap-0.5 text-[11px] transition min-h-[48px] ${
                    active ? 'text-[#14532D] font-bold' : 'text-slate-500 font-medium'
                  }`}
                >
                  <span className="relative px-3.5 py-1 rounded-full flex items-center justify-center">
                    {active && (
                      <motion.span
                        layoutId="mobileNavPill"
                        transition={{ type: 'spring', stiffness: 480, damping: 32 }}
                        className="absolute inset-0 rounded-full bg-emerald-100"
                      />
                    )}
                    <span className="relative z-10">{item.icon}</span>
                  </span>
                  <span>{item.shortLabel}</span>
                </button>
              );
            })}
          </div>
        </nav>

      {/* Modals & Sheets */}
      <ProductModal
        open={productModalOpen}
        editingProduct={editingProduct}
        products={products}
        categories={categories}
        units={units}
        onClose={() => {
          setProductModalOpen(false);
          setEditingProduct(null);
        }}
        onSave={handleSaveProduct}
        onToast={addToast}
      />

      <ReminderModal
        open={reminderModalOpen}
        onClose={() => setReminderModalOpen(false)}
        onSave={(text) => {
          setReminders((prev) => [{ id: generateId('rem'), text, done: false }, ...prev]);
          addToast('Catatan pengingat ditambahkan');
        }}
      />

      <NotificationSheet
        open={notifSheetOpen}
        onClose={() => setNotifSheetOpen(false)}
        products={products}
        cfg={notifCfg}
        onUpdateCfg={updateNotifCfg}
        onRestock={(id) => openQuickTransaction(id, 'MASUK')}
        onToast={addToast}
      />

      <TransferModal
        open={transferModalOpen}
        products={products}
        transactions={transactions}
        onClose={() => setTransferModalOpen(false)}
        onApplyBatchTransfer={handleApplyBatchTransfer}
        onApplyBatchCatalog={handleApplyBatchCatalog}
        onToast={addToast}
      />

      <ConfirmModal state={confirmState} onResult={handleConfirmResult} />

      <ToastContainer toasts={toasts} onDismiss={dismissToast} />
      </div>
    </MotionConfig>
  );
}
