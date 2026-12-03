import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Check, Share2, X } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { useAndroidBack } from '@/src/hooks/useAndroidBack';
import { AgroCSV, shareFileOnAndroid, triggerFileDownload } from '@/src/lib/csv';
import { formatNumber, hapticTap } from '@/src/lib/format';
import { AgroSku } from '@/src/lib/sku';
import { Product, StockTransaction } from '@/src/types/inventory';

type TransferTab = 'send' | 'recv' | 'cat';
type SendView = 'pick' | 'review' | 'done';

interface ParsedReceiveState {
  err?: string;
  id?: string;
  from?: string;
  ok?: Array<{ sku: string; name: string; unit: string; qty: number; product: Product }>;
  miss?: Array<{ sku: string; name: string; unit: string; qty: number }>;
}

interface CatChange {
  key: 'sku' | 'cost' | 'price' | 'name' | 'category' | 'unit' | 'minStock';
  label: string;
  before: string | number;
  after: string | number;
  group: 'sku' | 'price' | 'info';
}

interface CatRow {
  kind: 'new' | 'chg';
  item: {
    sku: string;
    name: string;
    category: string;
    unit: string;
    cost: number | null;
    price: number | null;
    minStock: number | null;
    autoSku?: boolean;
  };
  existing?: Product;
  changes?: CatChange[];
}

interface ParsedCatState {
  err?: string;
  rows?: CatRow[];
  same?: number;
}

interface TransferModalProps {
  open: boolean;
  initialTab?: TransferTab;
  products: Product[];
  transactions: StockTransaction[];
  onClose: () => void;
  onApplyBatchTransfer: (items: Array<{ productId: string; delta: number; note: string }>) => void;
  onApplyBatchCatalog: (
    operations: Array<{ existingId?: string; patch: Partial<Product> }>,
  ) => void;
  onToast: (msg: string, type?: 'success' | 'error' | 'warning') => void;
}

const norm = (s: string) => String(s || '').trim().toLowerCase();

export const TransferModal: React.FC<TransferModalProps> = ({
  open,
  initialTab = 'send',
  products,
  transactions,
  onClose,
  onApplyBatchTransfer,
  onApplyBatchCatalog,
  onToast,
}) => {
  const [tab, setTab] = useState<TransferTab>(initialTab);
  const [sendView, setSendView] = useState<SendView>('pick');
  const [sel, setSel] = useState<Record<string, number>>({});
  const [searchQ, setSearchQ] = useState('');
  const [lastCreated, setLastCreated] = useState<{
    id: string;
    file: string;
    name: string;
    items: Array<{ sku: string; name: string; unit: string; qty: number }>;
  } | null>(null);

  const [recvParsed, setRecvParsed] = useState<ParsedReceiveState | null>(null);
  const [recvDone, setRecvDone] = useState<{ id: string; count: number } | null>(null);

  const [catParsed, setCatParsed] = useState<ParsedCatState | null>(null);
  const [catChk, setCatChk] = useState<Record<number, boolean>>({});
  const [optPrice, setOptPrice] = useState(true);
  const [optInfo, setOptInfo] = useState(true);
  const [catDone, setCatDone] = useState<{ n: number; u: number; sku?: boolean } | null>(null);

  const [dragY, setDragY] = useState(0);
  const startYRef = useRef<number | null>(null);
  const recvFileRef = useRef<HTMLInputElement>(null);
  const catFileRef = useRef<HTMLInputElement>(null);

  useAndroidBack(open, onClose);

  useEffect(() => {
    if (!open) return;
    setTab(initialTab);
    setSendView('pick');
    setSel({});
    setSearchQ('');
    setLastCreated(null);
    setRecvParsed(null);
    setRecvDone(null);
    setCatParsed(null);
    setCatChk({});
    setOptPrice(true);
    setOptInfo(true);
    setCatDone(null);
    setDragY(0);

    const prev = document.documentElement.style.overflow;
    document.documentElement.style.overflow = 'hidden';
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => {
      document.documentElement.style.overflow = prev;
      window.removeEventListener('keydown', onKey);
    };
  }, [open, initialTab, onClose]);

  const sortedProducts = useMemo(
    () => [...products].sort((a, b) => a.sku.localeCompare(b.sku)),
    [products],
  );

  const filteredSendProducts = useMemo(() => {
    const f = norm(searchQ);
    return sortedProducts.filter(
      (p) => !f || norm(p.name).includes(f) || norm(p.sku).includes(f),
    );
  }, [sortedProducts, searchQ]);

  const selectedItems = useMemo(
    () =>
      sortedProducts
        .filter((p) => (sel[p.id] || 0) > 0)
        .map((p) => ({ product: p, qty: sel[p.id] })),
    [sortedProducts, sel],
  );

  const noSkuItems = useMemo(() => sortedProducts.filter((p) => !p.sku.trim()), [sortedProducts]);

  const activeCatChanges = (row: CatRow) =>
    (row.changes || []).filter(
      (c) =>
        c.group === 'sku' ||
        (c.group === 'price' && optPrice) ||
        (c.group === 'info' && optInfo),
    );

  const catTodo = useMemo(() => {
    if (!catParsed?.rows) return [];
    return catParsed.rows.filter(
      (r, i) => catChk[i] && (r.kind === 'new' || activeCatChanges(r).length > 0),
    );
  }, [catParsed, catChk, optPrice, optInfo]);

  const TABS: Array<[TransferTab, string]> = [
    ['send', 'Kirim ke Kasir'],
    ['recv', 'Terima Retur'],
    ['cat', 'Sinkron Barang'],
  ];

  const tabIndex = TABS.findIndex(([k]) => k === tab);

  const handleConfirmSend = () => {
    if (selectedItems.length === 0) return;
    hapticTap(12);
    const id = `TRF-G-${new Date().toISOString().replace(/\D/g, '').slice(0, 14)}-${Math.random()
      .toString(36)
      .slice(2, 6)
      .toUpperCase()}`;
    const list = selectedItems.map(({ product, qty }) => ({
      sku: product.sku,
      name: product.name,
      unit: product.unit,
      qty,
    }));

    onApplyBatchTransfer(
      selectedItems.map(({ product, qty }) => ({
        productId: product.id,
        delta: -qty,
        note: `Transfer ke Kasir [${id}]`,
      })),
    );

    const file = AgroCSV.build([
      ['#AGRO-TRANSFER', id, 'gudang', new Date().toISOString()],
      ['SKU', 'Nama Barang', 'Satuan', 'Jumlah'],
      ...list.map((i) => [i.sku, i.name, i.unit, i.qty]),
    ]);

    const filename = `${id}.csv`;
    setLastCreated({ id, file, name: filename, items: list });
    setSel({});
    setSendView('done');
    triggerFileDownload(file, filename, 'text/csv;charset=utf-8');
    onToast(`File transfer ${filename} berhasil dibuat`);
  };

  const handleReadRecvFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const f = e.target.files?.[0];
    e.target.value = '';
    if (!f) return;
    const reader = new FileReader();
    reader.onload = () => {
      const raw = AgroCSV.parseAny(String(reader.result || ''));
      if (
        !raw ||
        typeof raw !== 'object' ||
        !('format' in raw) ||
        raw.format !== 'agro-transfer-v1' ||
        !Array.isArray(raw.items)
      ) {
        setRecvParsed({
          err: 'File tidak valid. Gunakan file transfer stok (.csv) dari aplikasi Kasir.',
        });
        return;
      }
      const trfId = String(raw.id || '');
      const trfFrom = String(raw.from || '');
      if (trfFrom === 'gudang') {
        setRecvParsed({
          err: 'File ini dibuat oleh aplikasi Gudang sendiri, bukan dari Kasir.',
        });
        return;
      }
      if (transactions.some((t) => (t.note || '').includes(`[${trfId}]`))) {
        setRecvParsed({
          err: `File ${trfId} sudah pernah diterima. Tidak diproses lagi agar stok tidak ganda.`,
        });
        return;
      }
      const ok: NonNullable<ParsedReceiveState['ok']> = [];
      const miss: NonNullable<ParsedReceiveState['miss']> = [];
      for (const it of raw.items as Array<{ sku: string; name: string; unit: string; qty: number }>) {
        const qty = Number(it.qty);
        if (!(qty > 0)) continue;
        const found =
          products.find((x) => it.sku && norm(x.sku) === norm(it.sku)) ||
          products.find((x) => norm(x.name) === norm(it.name));
        if (found) ok.push({ ...it, qty, product: found });
        else miss.push({ ...it, qty });
      }
      setRecvParsed({ id: trfId, from: trfFrom, ok, miss });
    };
    reader.readAsText(f);
  };

  const handleConfirmRecv = () => {
    if (!recvParsed?.ok?.length || !recvParsed.id) return;
    if (transactions.some((t) => (t.note || '').includes(`[${recvParsed.id}]`))) {
      onToast('File ini sudah pernah diterima', 'error');
      return;
    }
    hapticTap(12);
    const sourceLabel =
      recvParsed.from === 'kasir'
        ? 'Retur dari Kasir'
        : recvParsed.from === 'gudang'
          ? 'Transfer dari Gudang'
          : 'Impor CSV';

    onApplyBatchTransfer(
      recvParsed.ok.map((o) => ({
        productId: o.product.id,
        delta: o.qty,
        note: `${sourceLabel} [${recvParsed.id}]`,
      })),
    );
    setRecvDone({ id: recvParsed.id, count: recvParsed.ok.length });
    setRecvParsed(null);
    onToast(`Retur ${recvParsed.ok.length} barang ditambahkan ke stok`);
  };

  const handleExportCatalog = () => {
    if (sortedProducts.length === 0) {
      onToast('Belum ada barang untuk dikirim', 'error');
      return;
    }
    const file = AgroCSV.build([
      ['#AGRO-KATALOG', '', 'gudang', new Date().toISOString()],
      ['SKU', 'Nama Barang', 'Kategori', 'Satuan', 'Harga Modal', 'Harga Jual', 'Stok Minimum'],
      ...sortedProducts.map((i) => [
        i.sku,
        i.name,
        i.category,
        i.unit,
        i.cost,
        i.price,
        i.minStock,
      ]),
    ]);
    triggerFileDownload(
      file,
      `KATALOG-GUDANG-${new Date().toISOString().slice(0, 10)}.csv`,
      'text/csv;charset=utf-8',
    );
    onToast(`Katalog ${sortedProducts.length} barang diunduh (CSV)`);
  };

  const handleExportTemplate = () => {
    const file = AgroCSV.build([
      ['SKU', 'Nama Barang', 'Kategori', 'Satuan', 'Harga Modal', 'Harga Jual', 'Stok Minimum'],
      ['', '(contoh, hapus baris ini) Pupuk NPK 16-16-16 1 Kg', 'Pupuk', 'kg', 12000, 15000, 10],
    ]);
    triggerFileDownload(file, 'TEMPLATE-KATALOG.csv', 'text/csv;charset=utf-8');
    onToast('Template diunduh. SKU boleh dikosongkan, akan terisi otomatis.');
  };

  const handleFillAutoSkus = () => {
    if (noSkuItems.length === 0) return;
    const used = products.map((p) => p.sku);
    const ops: Array<{ existingId: string; patch: Partial<Product> }> = [];
    for (const m of noSkuItems) {
      const nextSku = AgroSku.next(m.category, used);
      used.push(nextSku);
      ops.push({ existingId: m.id, patch: { sku: nextSku } });
    }
    onApplyBatchCatalog(ops);
    setCatDone({ n: 0, u: ops.length, sku: true });
    onToast(`${ops.length} barang diberi SKU otomatis`);
  };

  const handleReadCatFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const f = e.target.files?.[0];
    e.target.value = '';
    if (!f) return;
    const reader = new FileReader();
    reader.onload = () => {
      const d = AgroCSV.parseAny(String(reader.result || ''));
      if (!d || !('format' in d) || d.format !== 'agro-catalog-v1' || !Array.isArray(d.items)) {
        setCatParsed({
          err: 'File tidak valid. Gunakan file katalog (.csv) dari aplikasi Kasir atau Template.',
        });
        return;
      }
      if (d.from === 'gudang') {
        setCatParsed({
          err: 'File ini dibuat oleh aplikasi Gudang sendiri, bukan dari Kasir.',
        });
        return;
      }

      const rows: CatRow[] = [];
      let same = 0;
      const reserved = d.items.map((r) => String(r.sku || '').trim()).filter(Boolean);

      for (const raw of d.items) {
        const it: CatRow['item'] = {
          sku: String(raw.sku || '').trim().toUpperCase(),
          name: String(raw.name || '').trim(),
          category: String(raw.category || '').trim(),
          unit: String(raw.unit || '').trim(),
          cost: raw.cost == null ? null : Number(raw.cost) || 0,
          price: raw.price == null ? null : Number(raw.price) || 0,
          minStock: raw.minStock == null ? null : Number(raw.minStock) || 0,
        };
        if (!it.name) continue;
        const m =
          products.find((x) => it.sku && norm(x.sku) === norm(it.sku)) ||
          products.find((x) => norm(x.name) === norm(it.name));

        if (!m) {
          if (!it.sku) {
            it.sku = AgroSku.next(
              it.category || 'Lainnya',
              products.map((x) => x.sku).concat(reserved),
            );
            it.autoSku = true;
            reserved.push(it.sku);
          }
          rows.push({ kind: 'new', item: it });
          continue;
        }

        const ch: CatChange[] = [];
        if (!m.sku && it.sku) {
          ch.push({ key: 'sku', label: 'SKU', before: '(kosong)', after: it.sku, group: 'sku' });
        }
        if (it.cost != null && Number(m.cost) !== it.cost) {
          ch.push({
            key: 'cost',
            label: 'Harga modal',
            before: formatNumber(m.cost || 0),
            after: formatNumber(it.cost),
            group: 'price',
          });
        }
        if (it.price != null && Number(m.price) !== it.price) {
          ch.push({
            key: 'price',
            label: 'Harga jual',
            before: formatNumber(m.price || 0),
            after: formatNumber(it.price),
            group: 'price',
          });
        }
        (['name', 'category', 'unit', 'minStock'] as const).forEach((k) => {
          const val = it[k];
          const cur = k === 'minStock' ? Number(m[k]) || 0 : String(m[k] || '').trim();
          if (val != null && val !== '' && val !== cur) {
            const lblMap = {
              name: 'Nama',
              category: 'Kategori',
              unit: 'Satuan',
              minStock: 'Stok minimum',
            };
            ch.push({
              key: k,
              label: lblMap[k],
              before: cur === '' ? '(kosong)' : cur,
              after: val,
              group: 'info',
            });
          }
        });

        if (ch.length > 0) rows.push({ kind: 'chg', item: it, existing: m, changes: ch });
        else same++;
      }

      const nextChk: Record<number, boolean> = {};
      rows.forEach((_r, idx) => {
        nextChk[idx] = true;
      });
      setCatChk(nextChk);
      setCatParsed({ rows, same });
    };
    reader.readAsText(f);
  };

  const handleApplyCatalogSync = () => {
    if (catTodo.length === 0) return;
    hapticTap(12);
    let n = 0;
    let u = 0;
    const ops: Array<{ existingId?: string; patch: Partial<Product> }> = [];
    for (const r of catTodo) {
      if (r.kind === 'new') {
        ops.push({
          patch: {
            sku: r.item.sku.toUpperCase(),
            name: r.item.name,
            category: r.item.category || 'Lainnya',
            unit: r.item.unit || 'pcs',
            cost: r.item.cost || 0,
            price: r.item.price || 0,
            stock: 0,
            minStock: r.item.minStock || 0,
            location: '',
          },
        });
        n++;
      } else if (r.existing) {
        const patch: Partial<Product> = {};
        for (const c of activeCatChanges(r)) {
          (patch as Record<string, unknown>)[c.key] = r.item[c.key];
        }
        ops.push({ existingId: r.existing.id, patch });
        u++;
      }
    }
    onApplyBatchCatalog(ops);
    setCatDone({ n, u });
    setCatParsed(null);
    onToast('Sinkronisasi katalog selesai');
  };

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          key="transfer-ov"
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.2, ease: 'easeOut' }}
          className="agtr-ov"
          role="dialog"
          aria-modal="true"
          aria-label="Transfer Stok dan Sinkron Barang"
          onClick={(e) => {
            if (e.target === e.currentTarget) onClose();
          }}
        >
          <motion.div
            key="transfer-pn"
            initial={{ opacity: 0, y: 48, scale: 0.97 }}
            animate={{ opacity: 1, y: dragY, scale: 1 }}
            exit={{ opacity: 0, y: 48, scale: 0.97 }}
            transition={
              startYRef.current != null
                ? { duration: 0 }
                : { type: 'spring', stiffness: 420, damping: 32, mass: 0.85 }
            }
            className="agtr-pn"
          >
            <div
              className="agtr-h"
              onPointerDown={(e) => {
                if (window.innerWidth >= 640 || (e.target as HTMLElement).closest('button')) return;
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
                if (dragY > 110) onClose();
                else setDragY(0);
              }}
              onPointerCancel={() => {
                startYRef.current = null;
                setDragY(0);
              }}
            >
              <div className="agtr-gr" />
              <div className="flex items-center justify-between">
                <b className="text-[17px] text-slate-900">Transfer Stok &amp; Sinkron Barang</b>
                <motion.button
                  type="button"
                  whileHover={{ rotate: 90, scale: 1.08 }}
                  whileTap={{ scale: 0.9 }}
                  onClick={onClose}
                  className="agtr-x flex items-center justify-center"
                  aria-label="Tutup"
                >
                  <X className="w-4 h-4" />
                </motion.button>
              </div>

              <div className="agtr-t">
                <span className="agtr-ind" style={{ ['--i' as string]: tabIndex }} />
                {TABS.map(([key, label]) => (
                  <motion.button
                    key={key}
                    type="button"
                    whileTap={{ scale: 0.95 }}
                    className={tab === key ? 'on' : ''}
                    onClick={() => {
                      hapticTap(5);
                      setTab(key);
                      if (key === 'send') setSendView('pick');
                    }}
                  >
                    {label}
                  </motion.button>
                ))}
              </div>
            </div>

            {/* BODY */}
            <div className="agtr-b">
              <AnimatePresence mode="wait" initial={false}>
                <motion.div
                  key={tab + sendView}
                  initial={{ opacity: 0, y: 8 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -6 }}
                  transition={{ duration: 0.16, ease: 'easeOut' }}
                >
          {tab === 'send' && sendView === 'pick' && (
            <>
              <input
                type="search"
                className="agtr-in"
                placeholder="Cari nama atau SKU barang…"
                value={searchQ}
                onChange={(e) => setSearchQ(e.target.value)}
                autoComplete="off"
              />
              <div className="text-xs text-slate-500 my-2">
                Ketuk barang atau isi jumlahnya. Bisa memilih banyak barang sekaligus.
              </div>
              {filteredSendProducts.length > 0 ? (
                filteredSendProducts.map((p) => {
                  const qtyVal = sel[p.id] || 0;
                  const out = p.stock <= 0;
                  return (
                    <div
                      key={p.id}
                      onClick={(e) => {
                        if ((e.target as HTMLElement).tagName === 'INPUT' || out) return;
                        hapticTap(6);
                        setSel((prev) => {
                          const next = { ...prev };
                          if (next[p.id] > 0) delete next[p.id];
                          else next[p.id] = Math.min(1, p.stock);
                          return next;
                        });
                      }}
                      className={`agtr-row ${qtyVal > 0 ? 'sel' : ''} ${out ? 'off' : ''}`}
                    >
                      <span className={`agtr-ck ${qtyVal > 0 ? 'on' : ''}`}>
                        <Check className="w-3.5 h-3.5" strokeWidth={3} />
                      </span>
                      <div className="flex-1 min-w-0">
                        <div className="font-bold text-sm text-slate-900 truncate">{p.name}</div>
                        <div className="text-xs text-slate-500">
                          {p.sku || '-'} · Stok {formatNumber(p.stock)} {p.unit}
                        </div>
                      </div>
                      {out ? (
                        <span className="text-xs text-red-600 font-bold">Habis</span>
                      ) : (
                        <input
                          type="number"
                          inputMode="decimal"
                          min="0"
                          max={p.stock}
                          step="any"
                          placeholder="0"
                          value={qtyVal > 0 ? qtyVal : ''}
                          onChange={(e) => {
                            let val = Number(e.target.value);
                            if (!Number.isFinite(val) || val <= 0) {
                              setSel((prev) => {
                                const next = { ...prev };
                                delete next[p.id];
                                return next;
                              });
                              return;
                            }
                            if (val > p.stock) {
                              val = p.stock;
                              onToast(`Stok ${p.name} hanya ${formatNumber(p.stock)}`, 'error');
                            }
                            setSel((prev) => ({ ...prev, [p.id]: val }));
                          }}
                        />
                      )}
                    </div>
                  );
                })
              ) : (
                <p className="text-slate-400 text-center py-6 text-sm">Barang tidak ditemukan</p>
              )}
            </>
          )}

          {tab === 'send' && sendView === 'review' && (
            <>
              <p className="mb-2 text-[13px] text-slate-600">
                Periksa kembali. Stok akan <b>langsung dikurangi</b> dan file transfer dibuat untuk Kasir.
              </p>
              {selectedItems.map(({ product, qty }) => (
                <div key={product.id} className="agtr-li">
                  <span>
                    {product.name}
                    <br />
                    <small className="text-slate-500">
                      {product.sku} · stok {formatNumber(product.stock)} →{' '}
                      {formatNumber(product.stock - qty)}
                    </small>
                  </span>
                  <b className="whitespace-nowrap">
                    − {formatNumber(qty)} {product.unit}
                  </b>
                </div>
              ))}
            </>
          )}

          {tab === 'send' && sendView === 'done' && lastCreated && (
            <>
              <div className="text-center py-2">
                <svg className="agtr-okc" viewBox="0 0 52 52">
                  <circle cx="26" cy="26" r="24" />
                  <path d="M15 27l8 8 15-17" />
                </svg>
                <b className="text-slate-900">Transfer berhasil dibuat</b>
                <div className="text-xs text-slate-500 mt-1 mb-3">{lastCreated.id}</div>
              </div>
              {lastCreated.items.map((it, idx) => (
                <div key={`${it.sku}-${idx}`} className="agtr-li">
                  <span>{it.name}</span>
                  <b>
                    {formatNumber(it.qty)} {it.unit}
                  </b>
                </div>
              ))}
              <p className="text-xs text-slate-500 mt-3 leading-relaxed">
                Kirim file <b>{lastCreated.name}</b> (CSV, bisa dibuka di Excel) ke Kasir, lalu
                terima lewat menu Transfer di sana.
              </p>
            </>
          )}

          {tab === 'recv' && recvDone && (
            <div className="text-center py-4">
              <svg className="agtr-okc" viewBox="0 0 52 52">
                <circle cx="26" cy="26" r="24" />
                <path d="M15 27l8 8 15-17" />
              </svg>
              <b className="text-slate-900">Transfer diterima</b>
              <div className="text-xs text-slate-500 mt-1">
                {recvDone.id} · {recvDone.count} barang ditambahkan ke stok
              </div>
            </div>
          )}

          {tab === 'recv' && !recvDone && (
            <>
              <input
                ref={recvFileRef}
                type="file"
                accept=".csv,.json,text/csv,application/json"
                onChange={handleReadRecvFile}
                className="agtr-in"
              />
              <div className="mt-3 text-[13px]">
                {!recvParsed && (
                  <p className="text-slate-400 m-0">
                    Pilih file transfer (.csv) dari Kasir untuk menerima retur barang.
                  </p>
                )}
                {recvParsed?.err && (
                  <p className="text-red-600 font-semibold m-0">{recvParsed.err}</p>
                )}
                {recvParsed?.ok && (
                  <>
                    <p className="font-bold mb-1.5">{recvParsed.id}</p>
                    {recvParsed.ok.map((o) => (
                      <div key={o.product.id} className="agtr-li">
                        <span>
                          {o.product.name}
                          <br />
                          <small className="text-slate-500">
                            stok {formatNumber(o.product.stock)} →{' '}
                            {formatNumber(o.product.stock + o.qty)}
                          </small>
                        </span>
                        <b className="whitespace-nowrap">
                          + {formatNumber(o.qty)} {o.product.unit}
                        </b>
                      </div>
                    ))}
                    {recvParsed.miss && recvParsed.miss.length > 0 && (
                      <div className="mt-3 text-amber-700 text-xs space-y-1">
                        <p className="font-bold">
                          Tidak ditemukan di aplikasi ini (dilewati). Sinkronkan barang lebih dulu:
                        </p>
                        {recvParsed.miss.map((m, idx) => (
                          <div key={idx}>
                            [{m.sku}] {m.name} × {formatNumber(m.qty)}
                          </div>
                        ))}
                      </div>
                    )}
                  </>
                )}
              </div>
            </>
          )}

          {tab === 'cat' && catDone && (
            <div className="text-center py-4">
              <svg className="agtr-okc" viewBox="0 0 52 52">
                <circle cx="26" cy="26" r="24" />
                <path d="M15 27l8 8 15-17" />
              </svg>
              <b className="text-slate-900">Sinkron barang selesai</b>
              <div className="text-xs text-slate-500 mt-1">
                {catDone.sku
                  ? `${catDone.u} barang diberi SKU otomatis`
                  : `${catDone.n} barang baru ditambahkan (stok 0) · ${catDone.u} barang diperbarui`}
              </div>
            </div>
          )}

          {tab === 'cat' && !catDone && (
            <>
              <div className="agtr-card">
                <b>Kirim katalog ke Kasir</b>
                <p>
                  Berisi SKU, nama, kategori, satuan, harga modal &amp; jual, dan stok minimum.
                  Jumlah stok <b>tidak</b> ikut dikirim.
                </p>
                <motion.button
                  type="button"
                  whileTap={{ scale: 0.96 }}
                  onClick={handleExportCatalog}
                  className="agtr-btn alt"
                >
                  Unduh Katalog CSV ({sortedProducts.length} barang)
                </motion.button>
                <motion.button
                  type="button"
                  whileTap={{ scale: 0.96 }}
                  onClick={handleExportTemplate}
                  className="agtr-btn alt mt-2"
                >
                  Unduh Template CSV (isi lewat Excel)
                </motion.button>
              </div>

              {noSkuItems.length > 0 && (
                <div className="agtr-card">
                  <b>{noSkuItems.length} barang belum punya SKU</b>
                  <p>
                    Isi otomatis sesuai kategori (contoh:{' '}
                    {AgroSku.next(
                      noSkuItems[0].category,
                      products.map((x) => x.sku),
                    )}
                    ).
                  </p>
                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.96 }}
                    onClick={handleFillAutoSkus}
                    className="agtr-btn alt"
                  >
                    Isi SKU Otomatis
                  </motion.button>
                </div>
              )}

              <div className="agtr-card">
                <b>Terima katalog dari Kasir</b>
                <p>
                  Barang yang belum ada akan ditambahkan dengan stok 0. Barang yang sudah ada bisa
                  diperbarui datanya.
                </p>
                <input
                  ref={catFileRef}
                  type="file"
                  accept=".csv,.json,text/csv,application/json"
                  onChange={handleReadCatFile}
                  className="agtr-in"
                />

                {catParsed?.err && (
                  <p className="text-red-600 font-semibold text-xs mt-2.5">{catParsed.err}</p>
                )}
                {catParsed && !catParsed.err && (!catParsed.rows || catParsed.rows.length === 0) && (
                  <p className="text-slate-600 text-xs mt-2.5">
                    Semua {catParsed.same} barang sudah sama. Tidak ada yang perlu disinkronkan.
                  </p>
                )}
                {catParsed?.rows && catParsed.rows.length > 0 && (
                  <div className="mt-3 text-xs space-y-2">
                    <div className="flex flex-wrap gap-3">
                      <label className="flex items-center gap-1.5 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={optPrice}
                          onChange={(e) => setOptPrice(e.target.checked)}
                        />
                        Perbarui harga
                      </label>
                      <label className="flex items-center gap-1.5 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={optInfo}
                          onChange={(e) => setOptInfo(e.target.checked)}
                        />
                        Perbarui nama, kategori, satuan, stok min.
                      </label>
                    </div>
                    <label className="flex items-center gap-1.5 font-bold cursor-pointer">
                      <input
                        type="checkbox"
                        checked={catParsed.rows.every((_r, idx) => Boolean(catChk[idx]))}
                        onChange={(e) => {
                          const next: Record<number, boolean> = {};
                          catParsed.rows?.forEach((_r, idx) => {
                            next[idx] = e.target.checked;
                          });
                          setCatChk(next);
                        }}
                      />
                      Pilih semua ({catParsed.rows.length})
                    </label>
                    {catParsed.rows.map((r, idx) => {
                      const uc = r.kind === 'chg' ? activeCatChanges(r) : [];
                      const checked = Boolean(catChk[idx]);
                      return (
                        <div
                          key={`${r.item.sku}-${idx}`}
                          onClick={() =>
                            setCatChk((prev) => ({ ...prev, [idx]: !prev[idx] }))
                          }
                          className={`agtr-row ${checked ? 'sel' : ''}`}
                          style={{
                            opacity: r.kind === 'chg' && uc.length === 0 ? 0.45 : 1,
                          }}
                        >
                          <span className={`agtr-ck ${checked ? 'on' : ''}`}>
                            <Check className="w-3.5 h-3.5" strokeWidth={3} />
                          </span>
                          <div className="flex-1 min-w-0">
                            <div className="font-bold text-sm text-slate-900">
                              {r.item.name}
                              <span
                                className="agtr-bd"
                                style={
                                  r.kind === 'new'
                                    ? { background: '#dcfce7', color: '#166534' }
                                    : { background: '#fef3c7', color: '#92400e' }
                                }
                              >
                                {r.kind === 'new' ? 'BARU' : 'BERUBAH'}
                              </span>
                            </div>
                            <div className="text-xs text-slate-500">
                              {r.item.sku || '-'}
                              {r.item.autoSku && (
                                <span className="text-amber-700"> (SKU otomatis)</span>
                              )}
                              {r.kind === 'new' &&
                                ` · ${r.item.category || 'Lainnya'} · modal ${formatNumber(
                                  r.item.cost || 0,
                                )} · jual ${formatNumber(r.item.price || 0)}`}
                            </div>
                            {r.kind === 'chg' &&
                              (uc.length > 0 ? (
                                uc.map((c, ci) => (
                                  <div key={ci} className="text-xs text-amber-800">
                                    {c.label}: {c.before} → <b>{c.after}</b>
                                  </div>
                                ))
                              ) : (
                                <div className="text-xs text-slate-400">
                                  Dilewati sesuai pilihan di atas
                                </div>
                              ))}
                          </div>
                        </div>
                      );
                    })}
                    {(catParsed.same || 0) > 0 && (
                      <p className="text-slate-500">{catParsed.same} barang sudah sama.</p>
                    )}
                  </div>
                )}
              </div>
            </>
          )}
                </motion.div>
              </AnimatePresence>
            </div>

            {/* FOOTER */}
            <div className="agtr-f">
              {tab === 'send' && sendView === 'pick' && (
                <>
                  <div className="flex justify-between text-[13px] mb-2">
                    <span>
                      <b>{selectedItems.length}</b> barang dipilih
                    </span>
                    {selectedItems.length > 0 && (
                      <motion.button
                        type="button"
                        whileTap={{ scale: 0.92 }}
                        onClick={() => setSel({})}
                        className="text-red-600 font-semibold"
                      >
                        Kosongkan
                      </motion.button>
                    )}
                  </div>
                  <motion.button
                    type="button"
                    whileTap={selectedItems.length > 0 ? { scale: 0.97 } : undefined}
                    disabled={selectedItems.length === 0}
                    onClick={() => setSendView('review')}
                    className="agtr-btn"
                  >
                    Lanjut: Tinjau Transfer
                  </motion.button>
                </>
              )}

              {tab === 'send' && sendView === 'review' && (
                <div className="flex gap-2">
                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.95 }}
                    onClick={() => setSendView('pick')}
                    className="agtr-btn alt flex-1"
                  >
                    Kembali
                  </motion.button>
                  <motion.button
                    type="button"
                    whileHover={{ scale: 1.01 }}
                    whileTap={{ scale: 0.96 }}
                    onClick={handleConfirmSend}
                    className="agtr-btn flex-[2]"
                  >
                    Konfirmasi &amp; Buat File
                  </motion.button>
                </div>
              )}

              {tab === 'send' && sendView === 'done' && lastCreated && (
                <div className="flex gap-2">
                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.95 }}
                    onClick={() =>
                      triggerFileDownload(lastCreated.file, lastCreated.name, 'text/csv;charset=utf-8')
                    }
                    className="agtr-btn alt flex-1"
                  >
                    Unduh Ulang
                  </motion.button>
                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.95 }}
                    onClick={async () => {
                      const ok = await shareFileOnAndroid(
                        lastCreated.file,
                        lastCreated.name,
                        'text/csv',
                        `Transfer Stok ${lastCreated.id}`,
                      );
                      if (!ok) {
                        triggerFileDownload(
                          lastCreated.file,
                          lastCreated.name,
                          'text/csv;charset=utf-8',
                        );
                      }
                    }}
                    className="agtr-btn alt flex-1"
                  >
                    <Share2 className="w-4 h-4" />
                    Bagikan
                  </motion.button>
                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.96 }}
                    onClick={onClose}
                    className="agtr-btn flex-1"
                  >
                    Selesai
                  </motion.button>
                </div>
              )}

              {tab === 'recv' && recvDone && (
                <motion.button
                  type="button"
                  whileTap={{ scale: 0.97 }}
                  onClick={onClose}
                  className="agtr-btn"
                >
                  Selesai
                </motion.button>
              )}

              {tab === 'recv' && !recvDone && (
                <motion.button
                  type="button"
                  whileTap={recvParsed?.ok?.length ? { scale: 0.97 } : undefined}
                  disabled={!recvParsed?.ok?.length}
                  onClick={handleConfirmRecv}
                  className="agtr-btn"
                >
                  {recvParsed?.ok?.length
                    ? `Terima & Tambah Stok (${recvParsed.ok.length} barang)`
                    : 'Terima & Tambah Stok'}
                </motion.button>
              )}

              {tab === 'cat' && catDone && (
                <motion.button
                  type="button"
                  whileTap={{ scale: 0.97 }}
                  onClick={onClose}
                  className="agtr-btn"
                >
                  Selesai
                </motion.button>
              )}

              {tab === 'cat' && !catDone && (
                <motion.button
                  type="button"
                  whileTap={catTodo.length > 0 ? { scale: 0.97 } : undefined}
                  disabled={catTodo.length === 0}
                  onClick={handleApplyCatalogSync}
                  className="agtr-btn"
                >
                  {catTodo.length > 0
                    ? `Terapkan Sinkron (${catTodo.length} barang)`
                    : 'Terapkan Sinkron'}
                </motion.button>
              )}
            </div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
};
