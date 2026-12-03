import React, { useMemo, useRef, useState } from 'react';
import {
  AlertTriangle,
  ArrowDown,
  ArrowUp,
  ArrowUpDown,
  Check,
  ChevronDown,
  ChevronRight,
  Clock,
  Copy,
  Database,
  Download,
  Eye,
  FileSpreadsheet,
  FolderOpen,
  HardDrive,
  LayoutGrid,
  Printer,
  RotateCcw,
  Search,
  Share2,
  Table2,
  X,
} from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { AgroCSV, shareFileOnAndroid, triggerFileDownload } from '@/src/lib/csv';
import { agKV } from '@/src/lib/kv';
import {
  formatDateTime,
  formatNumber,
  formatRupiah,
  getStockStatus,
} from '@/src/lib/format';
import { AutoBackupState, Product, StockTransaction } from '@/src/types/inventory';

type SortKey = 'name' | 'sku' | 'category' | 'stock' | 'cost' | 'totalCost' | 'totalSell' | 'profit';
type StatusFilter = 'SEMUA' | 'AMAN' | 'MENIPIS' | 'HABIS' | 'RESTOK';
type ReportViewMode = 'table' | 'cards';

interface LaporanViewProps {
  products: Product[];
  transactions: StockTransaction[];
  lastBackupStr: string | null;
  autoBackup: AutoBackupState;
  onExportJsonBackup: () => void;
  onRestoreJsonFile: (file: File) => void;
  onResetFactory: () => void;
  onToggleAutoBackup: (enabled: boolean) => void;
  onRunAutoBackupNow: () => void;
  onRestoreSnapshot: (ts: number) => void;
  onToast: (msg: string, type?: 'success' | 'error' | 'warning') => void;
}

function escapeHtml(raw: string): string {
  return raw
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export const LaporanView: React.FC<LaporanViewProps> = ({
  products,
  transactions,
  lastBackupStr,
  autoBackup,
  onExportJsonBackup,
  onRestoreJsonFile,
  onResetFactory,
  onToggleAutoBackup,
  onRunAutoBackupNow,
  onRestoreSnapshot,
  onToast,
}) => {
  const [showStorageInfo, setShowStorageInfo] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('SEMUA');
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('SEMUA');
  const [sortKey, setSortKey] = useState<SortKey>('category');
  const [sortAsc, setSortAsc] = useState(true);
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const [printPreviewOpen, setPrintPreviewOpen] = useState(false);
  const [viewMode, setViewMode] = useState<ReportViewMode>('table');
  const [copiedSku, setCopiedSku] = useState<string | null>(null);

  const restoreInputRef = useRef<HTMLInputElement>(null);

  const handleCopySku = (sku: string, e: React.MouseEvent) => {
    e.stopPropagation();
    if (navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(sku).catch(() => {});
    }
    setCopiedSku(sku);
    onToast(`SKU ${sku} disalin`, 'success');
    window.setTimeout(() => {
      setCopiedSku((curr) => (curr === sku ? null : curr));
    }, 1800);
  };

  const categorySummary = useMemo(() => {
    const counts = new Map<string, { label: string; count: number }>();
    let aman = 0;
    let menipis = 0;
    let habis = 0;
    for (const p of products) {
      const cat = p.category.trim();
      if (cat) {
        const key = cat.toLowerCase();
        const prev = counts.get(key);
        if (prev) prev.count += 1;
        else counts.set(key, { label: cat, count: 1 });
      }
      const st = getStockStatus(p);
      if (st.code === 'AMAN') aman += 1;
      else if (st.code === 'MENIPIS') menipis += 1;
      else habis += 1;
    }
    const list = Array.from(counts.values()).sort((a, b) => a.label.localeCompare(b.label));
    return {
      list,
      aman,
      menipis,
      habis,
      restok: menipis + habis,
    };
  }, [products]);

  const reportData = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();

    const filtered = products.filter((p) => {
      const matchQuery =
        !q ||
        p.name.toLowerCase().includes(q) ||
        p.sku.toLowerCase().includes(q) ||
        (p.location || '').toLowerCase().includes(q);
      const matchCat =
        categoryFilter === 'SEMUA' ||
        p.category.toLowerCase() === categoryFilter.toLowerCase();
      const st = getStockStatus(p);
      const matchStatus =
        statusFilter === 'SEMUA' ||
        (statusFilter === 'RESTOK'
          ? st.code === 'MENIPIS' || st.code === 'HABIS'
          : st.code === statusFilter);
      return matchQuery && matchCat && matchStatus;
    });

    const sorted = [...filtered].sort((a, b) => {
      const dir = sortAsc ? 1 : -1;
      switch (sortKey) {
        case 'sku':
          return dir * a.sku.localeCompare(b.sku);
        case 'name':
          return dir * a.name.localeCompare(b.name);
        case 'category': {
          const c = a.category.localeCompare(b.category);
          return dir * (c !== 0 ? c : a.name.localeCompare(b.name));
        }
        case 'stock':
          return dir * ((Number(a.stock) || 0) - (Number(b.stock) || 0));
        case 'cost':
          return dir * ((Number(a.cost) || 0) - (Number(b.cost) || 0));
        case 'totalCost':
          return (
            dir *
            ((Number(a.stock) || 0) * (Number(a.cost) || 0) -
              (Number(b.stock) || 0) * (Number(b.cost) || 0))
          );
        case 'totalSell':
          return (
            dir *
            ((Number(a.stock) || 0) * (Number(a.price) || 0) -
              (Number(b.stock) || 0) * (Number(b.price) || 0))
          );
        case 'profit': {
          const pa =
            (Number(a.stock) || 0) * ((Number(a.price) || 0) - (Number(a.cost) || 0));
          const pb =
            (Number(b.stock) || 0) * ((Number(b.price) || 0) - (Number(b.cost) || 0));
          return dir * (pa - pb);
        }
      }
    });

    let totalCost = 0;
    let totalSell = 0;
    for (const p of sorted) {
      totalCost += (Number(p.stock) || 0) * (Number(p.cost) || 0);
      totalSell += (Number(p.stock) || 0) * (Number(p.price) || 0);
    }

    return {
      sorted,
      totalCost,
      totalSell,
      estProfit: totalSell - totalCost,
    };
  }, [products, searchQuery, categoryFilter, statusFilter, sortKey, sortAsc]);

  const toggleSort = (key: SortKey) => {
    if (sortKey === key) {
      setSortAsc((prev) => !prev);
    } else {
      setSortKey(key);
      setSortAsc(key === 'name' || key === 'sku' || key === 'category');
    }
  };

  const renderSortIcon = (key: SortKey) => {
    if (sortKey !== key) return <ArrowUpDown className="w-3 h-3 opacity-45 shrink-0" />;
    return sortAsc ? (
      <ArrowUp className="w-3 h-3 text-[#14532D] shrink-0" />
    ) : (
      <ArrowDown className="w-3 h-3 text-[#14532D] shrink-0" />
    );
  };

  const buildPrintableHtml = () => {
    const rowsHtml = reportData.sorted
      .map((p, idx) => {
        const st = getStockStatus(p);
        const modalTotal = (Number(p.stock) || 0) * (Number(p.cost) || 0);
        const jualTotal = (Number(p.stock) || 0) * (Number(p.price) || 0);
        const labaTotal = jualTotal - modalTotal;
        return `<tr>
          <td style="text-align:center">${idx + 1}</td>
          <td style="font-family:monospace">${escapeHtml(p.sku)}</td>
          <td><strong>${escapeHtml(p.name)}</strong>${
            p.location ? `<div style="font-size:10px;color:#64748b">${escapeHtml(p.location)}</div>` : ''
          }</td>
          <td>${escapeHtml(p.category)}</td>
          <td style="text-align:right;font-weight:700">${escapeHtml(formatNumber(p.stock))} ${escapeHtml(p.unit)}</td>
          <td style="text-align:right">${escapeHtml(formatRupiah(p.cost))}</td>
          <td style="text-align:right">${escapeHtml(formatRupiah(modalTotal))}</td>
          <td style="text-align:right;font-weight:700;color:#14532D">${escapeHtml(formatRupiah(jualTotal))}</td>
          <td style="text-align:right">${escapeHtml(formatRupiah(labaTotal))}</td>
          <td style="text-align:center">${escapeHtml(st.label)}</td>
        </tr>`;
      })
      .join('');

    return `<!doctype html>
<html lang="id">
<head>
<meta charset="utf-8" />
<title>Laporan Valuasi &amp; Stok Gudang Agro Lestari</title>
<style>
  @page { size: A4 landscape; margin: 12mm; }
  body { font-family: system-ui, -apple-system, "Segoe UI", sans-serif; color: #0f172a; margin: 0; padding: 16px; font-size: 11px; }
  .head { display: flex; justify-content: space-between; align-items: flex-start; border-bottom: 2px solid #14532D; padding-bottom: 10px; margin-bottom: 12px; gap: 16px; }
  h1 { margin: 0; font-size: 17px; color: #14532D; }
  .sub { color: #475569; margin-top: 3px; font-size: 11px; }
  .sum { text-align: right; line-height: 1.5; font-variant-numeric: tabular-nums; }
  table { width: 100%; border-collapse: collapse; font-variant-numeric: tabular-nums; }
  th, td { border: 1px solid #cbd5e1; padding: 6px 8px; vertical-align: middle; }
  th { background: #f1f5f9; text-transform: uppercase; font-size: 10px; color: #334155; }
  tfoot td { background: #ecfdf5; font-weight: 800; border-top: 2px solid #14532D; }
  tr { break-inside: avoid; }
</style>
</head>
<body>
  <div class="head">
    <div>
      <h1>LAPORAN VALUASI &amp; STOK GUDANG AGRO LESTARI</h1>
      <div class="sub">Dicetak pada ${escapeHtml(formatDateTime(Date.now()))} &middot; ${reportData.sorted.length} barang ditampilkan</div>
    </div>
    <div class="sum">
      <div>Total Nilai Modal: <strong>${escapeHtml(formatRupiah(reportData.totalCost))}</strong></div>
      <div>Potensi Omset Jual: <strong style="color:#14532D">${escapeHtml(formatRupiah(reportData.totalSell))}</strong></div>
      <div>Estimasi Laba Kotor: <strong>${escapeHtml(formatRupiah(reportData.estProfit))}</strong></div>
    </div>
  </div>
  <table>
    <thead>
      <tr>
        <th style="width:32px">No</th>
        <th>SKU</th>
        <th>Nama Barang</th>
        <th>Kategori</th>
        <th style="text-align:right">Stok</th>
        <th style="text-align:right">Harga Modal</th>
        <th style="text-align:right">Nilai Modal</th>
        <th style="text-align:right">Potensi Jual</th>
        <th style="text-align:right">Est. Laba</th>
        <th style="text-align:center">Status</th>
      </tr>
    </thead>
    <tbody>${rowsHtml}</tbody>
    <tfoot>
      <tr>
        <td colspan="6" style="text-align:right">TOTAL (${reportData.sorted.length} BARANG)</td>
        <td style="text-align:right">${escapeHtml(formatRupiah(reportData.totalCost))}</td>
        <td style="text-align:right;color:#14532D">${escapeHtml(formatRupiah(reportData.totalSell))}</td>
        <td style="text-align:right">${escapeHtml(formatRupiah(reportData.estProfit))}</td>
        <td></td>
      </tr>
    </tfoot>
  </table>
</body>
</html>`;
  };

  const handlePrintReport = () => {
    const bridge = (window as unknown as { AndroidPrint?: { printPage?: () => void } }).AndroidPrint;
    if (bridge?.printPage) {
      bridge.printPage();
      return;
    }

    try {
      const iframe = document.createElement('iframe');
      iframe.style.position = 'fixed';
      iframe.style.right = '0';
      iframe.style.bottom = '0';
      iframe.style.width = '0';
      iframe.style.height = '0';
      iframe.style.border = '0';
      iframe.setAttribute('aria-hidden', 'true');

      const cleanup = () => {
        window.setTimeout(() => {
          iframe.remove();
        }, 1200);
      };

      iframe.onload = () => {
        try {
          const win = iframe.contentWindow;
          if (!win) throw new Error('No iframe window');
          win.focus();
          win.print();
          onToast('Dialog cetak / simpan PDF dibuka');
          cleanup();
        } catch {
          cleanup();
          window.print();
        }
      };

      iframe.srcdoc = buildPrintableHtml();
      document.body.appendChild(iframe);
    } catch {
      window.print();
    }
  };

  const handleDownloadPrintableHtml = () => {
    triggerFileDownload(
      buildPrintableHtml(),
      `Laporan_Stok_Siap_Cetak_${new Date().toISOString().slice(0, 10)}.html`,
      'text/html;charset=utf-8',
    );
    onToast('File laporan siap cetak (.html) diunduh');
  };

  const buildStockCsv = () => {
    const rows: Array<Array<unknown>> = [
      [
        'SKU',
        'Nama Barang',
        'Kategori',
        'Satuan',
        'Harga Modal',
        'Harga Jual',
        'Stok Fisik',
        'Batas Min',
        'Nilai Aset Modal',
        'Potensi Nilai Jual',
        'Status',
        'Lokasi Rak',
      ],
      ...products.map((p) => {
        const st = getStockStatus(p);
        return [
          p.sku,
          p.name,
          p.category,
          p.unit,
          p.cost,
          p.price,
          p.stock,
          p.minStock,
          p.stock * p.cost,
          p.stock * p.price,
          st.label,
          p.location || '',
        ];
      }),
    ];
    return AgroCSV.build(rows);
  };

  const buildHistoryCsv = () => {
    const rows: Array<Array<unknown>> = [
      ['Tanggal & Waktu', 'SKU', 'Nama Barang', 'Jenis Mutasi', 'Jumlah', 'Satuan', 'Stok Awal', 'Stok Akhir', 'Keterangan'],
      ...transactions.map((t) => [
        formatDateTime(t.timestamp),
        t.productSku,
        t.productName,
        t.type,
        t.qty,
        t.unit,
        t.prevStock,
        t.newStock,
        t.note || '',
      ]),
    ];
    return AgroCSV.build(rows);
  };

  const handleExportCsv = (type: 'stock' | 'history') => {
    if (type === 'stock') {
      triggerFileDownload(
        buildStockCsv(),
        `Stok_Gudang_AgroLestari_${new Date().toISOString().slice(0, 10)}.csv`,
        'text/csv;charset=utf-8',
      );
      onToast('File data stok (Excel CSV) berhasil diunduh');
    } else {
      if (transactions.length === 0) {
        onToast('Tidak ada riwayat mutasi untuk diekspor', 'error');
        return;
      }
      triggerFileDownload(
        buildHistoryCsv(),
        `Riwayat_Mutasi_AgroLestari_${new Date().toISOString().slice(0, 10)}.csv`,
        'text/csv;charset=utf-8',
      );
      onToast('File riwayat mutasi (Excel CSV) berhasil diunduh');
    }
  };

  const handleShareStockCsv = async () => {
    const fname = `Stok_Gudang_AgroLestari_${new Date().toISOString().slice(0, 10)}.csv`;
    const ok = await shareFileOnAndroid(
      buildStockCsv(),
      fname,
      'text/csv',
      'Laporan Stok Gudang Agro Lestari',
    );
    if (!ok) {
      handleExportCsv('stock');
    }
  };

  const backupBanner = useMemo(() => {
    if (!lastBackupStr) {
      return {
        cls: 'bg-amber-50 border-amber-200 text-amber-900',
        text: 'Anda belum pernah melakukan Backup Manual ke file. Disarankan unduh cadangan JSON secara berkala.',
      };
    }
    const diffDays = Math.floor((Date.now() - Number(lastBackupStr)) / 86400000);
    if (diffDays >= 7) {
      return {
        cls: 'bg-amber-50 border-amber-200 text-amber-900',
        text: `Terakhir backup ${diffDays} hari lalu (${formatDateTime(
          Number(lastBackupStr),
        )}). Sebaiknya buat cadangan terbaru.`,
      };
    }
    return {
      cls: 'bg-emerald-50 border-emerald-200 text-emerald-900',
      text: `Backup terakhir: ${formatDateTime(Number(lastBackupStr))}`,
    };
  }, [lastBackupStr]);

  const sortedSnaps = useMemo(
    () => [...autoBackup.snaps].sort((a, b) => b.ts - a.ts),
    [autoBackup.snaps],
  );

  const nextAutoText = useMemo(() => {
    if (!autoBackup.on) return 'Cadangan otomatis nonaktif';
    if (!autoBackup.last) return 'Jadwal pertama akan dibuat otomatis';
    const rem = Math.max(0, autoBackup.last + 4 * 86400000 - Date.now());
    const days = Math.ceil(rem / 86400000);
    return rem <= 0
      ? 'Jadwal berikutnya siap dibuat'
      : `Cadangan otomatis berikutnya ~${days} hari lagi`;
  }, [autoBackup]);

  const hasActiveFilter =
    searchQuery.trim() !== '' || categoryFilter !== 'SEMUA' || statusFilter !== 'SEMUA';

  return (
    <section className="space-y-5">
      {/* Main Action Grid */}
      <div className="no-print grid grid-cols-1 md:grid-cols-2 gap-5">
        <div className="bg-white rounded-2xl border border-slate-200 shadow-xs p-5 sm:p-6 space-y-4">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-xl bg-emerald-100 text-[#14532D]">
              <FileSpreadsheet className="w-6 h-6" />
            </div>
            <div>
              <h3 className="text-base sm:text-lg font-extrabold text-slate-900">
                Ekspor &amp; Cetak Laporan
              </h3>
              <p className="text-xs sm:text-sm text-slate-500">
                Unduh Excel CSV, bagikan stok, atau cetak laporan PDF siap arsip.
              </p>
            </div>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 pt-1">
            <motion.button
              type="button"
              whileHover={{ scale: 1.015 }}
              whileTap={{ scale: 0.95 }}
              onClick={() => handleExportCsv('stock')}
              className="w-full py-3 min-h-[44px] px-4 bg-[#14532D] hover:bg-[#166534] text-white font-bold text-xs sm:text-sm rounded-xl transition flex items-center justify-center gap-2"
            >
              <Download className="w-4 h-4 shrink-0" /> Data Stok (CSV)
            </motion.button>
            <motion.button
              type="button"
              whileHover={{ scale: 1.015 }}
              whileTap={{ scale: 0.95 }}
              onClick={() => handleExportCsv('history')}
              className="w-full py-3 min-h-[44px] px-4 bg-emerald-50 hover:bg-emerald-100 text-[#14532D] border border-emerald-200 font-bold text-xs sm:text-sm rounded-xl transition flex items-center justify-center gap-2"
            >
              <Download className="w-4 h-4 shrink-0" /> Riwayat Mutasi
            </motion.button>
            <motion.button
              type="button"
              whileHover={{ scale: 1.015 }}
              whileTap={{ scale: 0.95 }}
              onClick={handleShareStockCsv}
              className="w-full py-3 min-h-[44px] px-4 bg-slate-100 hover:bg-slate-200 text-slate-800 font-bold text-xs sm:text-sm rounded-xl transition flex items-center justify-center gap-2"
            >
              <Share2 className="w-4 h-4 shrink-0" /> Bagikan Stok
            </motion.button>
            <motion.button
              type="button"
              whileHover={{ scale: 1.015 }}
              whileTap={{ scale: 0.95 }}
              onClick={handlePrintReport}
              className="w-full py-3 min-h-[44px] px-4 bg-slate-900 hover:bg-slate-800 text-white font-bold text-xs sm:text-sm rounded-xl transition flex items-center justify-center gap-2"
            >
              <Printer className="w-4 h-4 shrink-0" /> Cetak / Simpan PDF
            </motion.button>
          </div>
          <div className="flex flex-wrap items-center justify-between gap-2 pt-1 border-t border-slate-100 text-xs">
            <motion.button
              type="button"
              whileTap={{ scale: 0.94 }}
              onClick={() => setPrintPreviewOpen(true)}
              className="font-bold text-[#14532D] hover:underline flex items-center gap-1.5 py-1"
            >
              <Eye className="w-3.5 h-3.5" /> Pratinjau Lembar Cetak A4
            </motion.button>
            <motion.button
              type="button"
              whileTap={{ scale: 0.94 }}
              onClick={handleDownloadPrintableHtml}
              className="font-semibold text-slate-600 hover:text-slate-900 hover:underline py-1"
            >
              Unduh File Cetak (.html)
            </motion.button>
          </div>
        </div>

        <div className="bg-white rounded-2xl border border-slate-200 shadow-xs p-5 sm:p-6 space-y-4">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-xl bg-amber-100 text-amber-800">
              <Database className="w-6 h-6" />
            </div>
            <div>
              <h3 className="text-base sm:text-lg font-extrabold text-slate-900">
                Cadangan Data Permanen (Backup)
              </h3>
              <p className="text-xs sm:text-sm text-slate-500">
                Simpan file cadangan penuh JSON ke memori HP atau pulihkan dari file lama.
              </p>
            </div>
          </div>

          <div className={`text-xs px-3.5 py-2.5 rounded-xl border font-medium ${backupBanner.cls}`}>
            {backupBanner.text}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <motion.button
              type="button"
              whileHover={{ scale: 1.015 }}
              whileTap={{ scale: 0.95 }}
              onClick={onExportJsonBackup}
              className="w-full py-3 min-h-[44px] px-4 bg-slate-900 hover:bg-slate-800 text-white font-bold text-xs sm:text-sm rounded-xl transition flex items-center justify-center gap-2"
            >
              <Download className="w-4 h-4 shrink-0" /> Simpan Backup (JSON)
            </motion.button>
            <motion.button
              type="button"
              whileHover={{ scale: 1.015 }}
              whileTap={{ scale: 0.95 }}
              onClick={() => restoreInputRef.current?.click()}
              className="w-full py-3 min-h-[44px] px-4 bg-slate-100 hover:bg-slate-200 text-slate-800 font-bold text-xs sm:text-sm rounded-xl transition flex items-center justify-center gap-2"
            >
              <FolderOpen className="w-4 h-4 shrink-0" /> Pulihkan (JSON)
            </motion.button>
            <input
              ref={restoreInputRef}
              type="file"
              accept=".json,application/json"
              className="hidden"
              onChange={(e) => {
                const file = e.target.files?.[0];
                e.target.value = '';
                if (file) onRestoreJsonFile(file);
              }}
            />
          </div>

          <div className="pt-2 border-t border-slate-100 flex items-center justify-between">
            <span className="text-xs text-slate-400">Butuh mulai dari data awal contoh?</span>
            <motion.button
              type="button"
              whileTap={{ scale: 0.94 }}
              onClick={onResetFactory}
              className="text-xs font-bold text-red-600 hover:underline py-1 flex items-center gap-1"
            >
              <RotateCcw className="w-3.5 h-3.5" /> Reset Data Bawaan
            </motion.button>
          </div>
        </div>
      </div>

      {/* Auto Backup 4-day Snapshots */}
      <div className="no-print bg-white rounded-2xl border border-slate-200 shadow-xs p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <Clock className="w-5 h-5 text-[#14532D] shrink-0" />
            <div>
              <h3 className="font-bold text-sm sm:text-base text-slate-900">
                Cadangan Otomatis Perangkat (Tiap 4 Hari)
              </h3>
              <p className="text-xs text-slate-500">{nextAutoText}</p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <label className="flex items-center gap-2 text-xs font-bold text-slate-700 cursor-pointer">
              <input
                type="checkbox"
                checked={autoBackup.on}
                onChange={(e) => onToggleAutoBackup(e.target.checked)}
                className="w-4 h-4 accent-[#14532D]"
              />
              Aktifkan
            </label>
            <motion.button
              type="button"
              whileTap={{ scale: 0.95 }}
              onClick={onRunAutoBackupNow}
              className="px-3.5 py-2 min-h-[40px] bg-emerald-50 hover:bg-emerald-100 text-[#14532D] border border-emerald-200 text-xs font-bold rounded-xl transition"
            >
              Cadangkan Sekarang
            </motion.button>
          </div>
        </div>

        {sortedSnaps.length === 0 ? (
          <p className="text-xs text-slate-400 italic py-2">
            Belum ada snapshot cadangan otomatis tersimpan.
          </p>
        ) : (
          <div className="divide-y divide-slate-100 border border-slate-100 rounded-xl overflow-hidden">
            {sortedSnaps.map((snap) => (
              <div
                key={snap.ts}
                className="px-4 py-3 flex items-center justify-between gap-3 bg-slate-50/40"
              >
                <div className="text-xs">
                  <div className="font-bold text-slate-900">
                    {formatDateTime(snap.ts)}{' '}
                    <span className="font-semibold text-slate-500">
                      ({snap.kind === 'manual' ? 'Manual' : snap.kind === 'safety' ? 'Pengaman' : 'Otomatis'})
                    </span>
                  </div>
                  <div className="text-slate-500 mt-0.5 tabular-nums">
                    {snap.p} barang · {snap.t} mutasi
                  </div>
                </div>
                <motion.button
                  type="button"
                  whileTap={{ scale: 0.94 }}
                  onClick={() => onRestoreSnapshot(snap.ts)}
                  className="px-3 py-2 min-h-[38px] bg-white hover:bg-slate-100 border border-slate-200 text-slate-800 text-xs font-bold rounded-xl transition shrink-0"
                >
                  Pulihkan
                </motion.button>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Collapsible Device Storage Info */}
      <div className="no-print bg-white rounded-2xl border border-slate-200 shadow-xs overflow-hidden">
        <button
          type="button"
          onClick={() => setShowStorageInfo((v) => !v)}
          className="w-full px-5 py-4 flex items-center justify-between text-left hover:bg-slate-50 transition min-h-[52px]"
        >
          <span className="flex items-center gap-2.5 text-sm font-bold text-slate-800">
            <HardDrive className="w-4 h-4 text-slate-500" />
            Lokasi Penyimpanan Data Perangkat
          </span>
          <ChevronDown
            className={`w-4 h-4 text-slate-500 transition-transform ${
              showStorageInfo ? 'rotate-180' : ''
            }`}
          />
        </button>
        <AnimatePresence initial={false}>
          {showStorageInfo && (
            <motion.div
              key="storage-info-body"
              initial={{ opacity: 0, height: 0 }}
              animate={{ opacity: 1, height: 'auto' }}
              exit={{ opacity: 0, height: 0 }}
              transition={{ duration: 0.2, ease: 'easeOut' }}
              className="overflow-hidden"
            >
              <div className="px-5 pb-4 text-xs text-slate-600 space-y-1.5 border-t border-slate-100 pt-3 leading-relaxed">
                <p>
                  <b>Media aktif:</b> {agKV.backendLabel}
                </p>
                <p>
                  Semua katalog barang, riwayat mutasi, dan snapshot tersimpan lokal di database{' '}
                  <b>IndexedDB</b> perangkat Anda sehingga tetap dapat diakses penuh tanpa koneksi
                  internet.
                </p>
                <p>
                  Untuk pemindahan antar perangkat atau cadangan ekstra aman, gunakan tombol{' '}
                  <b>Simpan Backup (JSON)</b> atau menu <b>Transfer Stok</b> di bilah atas.
                </p>
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </div>

      {/* Interactive & Printable Inventory Valuation Sheet */}
      <div className="print-container bg-white rounded-3xl border border-slate-200/80 shadow-xs p-5 sm:p-6 space-y-5">
        {/* Header & Interactive Summary KPIs */}
        <div className="flex flex-col gap-4 pb-4 border-b border-slate-100">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h3 className="text-lg sm:text-xl font-extrabold text-slate-900 tracking-tight">
                Laporan Valuasi &amp; Stok Gudang Agro Lestari
              </h3>
              <p className="text-xs text-slate-500 mt-1">
                Diperbarui {formatDateTime(Date.now())} · Menampilkan{' '}
                <strong className="text-slate-800">{reportData.sorted.length}</strong> dari{' '}
                {products.length} item · Ketuk kolom untuk mengurutkan atau baris untuk rincian
              </p>
            </div>

            {categorySummary.restok > 0 && (
              <motion.button
                type="button"
                whileHover={{ scale: 1.03 }}
                whileTap={{ scale: 0.93 }}
                onClick={() =>
                  setStatusFilter((prev) => (prev === 'RESTOK' ? 'SEMUA' : 'RESTOK'))
                }
                className={`no-print inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full text-xs font-bold border transition ${
                  statusFilter === 'RESTOK'
                    ? 'bg-amber-600 text-white border-amber-600 shadow-xs'
                    : 'bg-amber-50 text-amber-800 border-amber-200/80 hover:bg-amber-100'
                }`}
              >
                <AlertTriangle className="w-3.5 h-3.5" />
                {categorySummary.restok} Perlu Restok
              </motion.button>
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5 sm:gap-3 text-xs tabular-nums">
            <motion.button
              type="button"
              whileHover={{ y: -1, scale: 1.01 }}
              whileTap={{ scale: 0.97 }}
              onClick={() => {
                setSortKey('totalCost');
                setSortAsc(false);
              }}
              className={`text-left px-4 py-3 rounded-2xl border transition group ${
                sortKey === 'totalCost'
                  ? 'bg-slate-100/90 border-slate-300 shadow-xs'
                  : 'bg-slate-50/80 border-slate-200/70 hover:border-slate-300 hover:bg-slate-100/60'
              }`}
              title="Urutkan berdasarkan Nilai Modal"
            >
              <div className="flex items-center justify-between text-[11px] font-bold uppercase tracking-wide text-slate-500">
                <span>Total Modal Aset</span>
                <span className="text-[10px] font-semibold text-slate-400 group-hover:text-slate-600">
                  Urutkan ↓
                </span>
              </div>
              <div className="text-sm sm:text-base font-extrabold text-slate-900 mt-1">
                {formatRupiah(reportData.totalCost)}
              </div>
            </motion.button>

            <motion.button
              type="button"
              whileHover={{ y: -1, scale: 1.01 }}
              whileTap={{ scale: 0.97 }}
              onClick={() => {
                setSortKey('totalSell');
                setSortAsc(false);
              }}
              className={`text-left px-4 py-3 rounded-2xl border transition group ${
                sortKey === 'totalSell'
                  ? 'bg-emerald-100/70 border-emerald-300 shadow-xs'
                  : 'bg-emerald-50/80 border-emerald-200/70 hover:border-emerald-300 hover:bg-emerald-100/60'
              }`}
              title="Urutkan berdasarkan Potensi Omset"
            >
              <div className="flex items-center justify-between text-[11px] font-bold uppercase tracking-wide text-[#14532D]">
                <span>Potensi Omset</span>
                <span className="text-[10px] font-semibold text-emerald-700/70 group-hover:text-[#14532D]">
                  Urutkan ↓
                </span>
              </div>
              <div className="text-sm sm:text-base font-extrabold text-[#14532D] mt-1">
                {formatRupiah(reportData.totalSell)}
              </div>
            </motion.button>

            <motion.button
              type="button"
              whileHover={{ y: -1, scale: 1.01 }}
              whileTap={{ scale: 0.97 }}
              onClick={() => {
                setSortKey('profit');
                setSortAsc(false);
              }}
              className={`text-left px-4 py-3 rounded-2xl border transition group ${
                sortKey === 'profit'
                  ? 'bg-emerald-50/90 border-emerald-300 shadow-xs'
                  : 'bg-slate-50/80 border-slate-200/70 hover:border-emerald-200 hover:bg-emerald-50/50'
              }`}
              title="Urutkan berdasarkan Estimasi Laba"
            >
              <div className="flex items-center justify-between text-[11px] font-bold uppercase tracking-wide text-slate-500">
                <span>Estimasi Laba</span>
                <span className="text-[10px] font-semibold text-emerald-700">
                  {reportData.totalCost > 0
                    ? `Margin ${Math.round((reportData.estProfit / reportData.totalCost) * 100)}%`
                    : 'Urutkan ↓'}
                </span>
              </div>
              <div
                className={`text-sm sm:text-base font-extrabold mt-1 ${
                  reportData.estProfit < 0 ? 'text-red-700' : 'text-emerald-700'
                }`}
              >
                {formatRupiah(reportData.estProfit)}
              </div>
            </motion.button>
          </div>
        </div>

        {/* Soft Interactive Search, Category Chips & View Toggle */}
        <div className="no-print space-y-3 bg-slate-50/70 p-3.5 sm:p-4 rounded-2xl border border-slate-200/70">
          <div className="flex flex-col sm:flex-row gap-2.5 items-stretch sm:items-center">
            <div className="relative flex-1">
              <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Cari nama barang, kode SKU, atau lokasi rak…"
                className="w-full pl-10 pr-10 py-2.5 min-h-[42px] bg-white border border-slate-200 rounded-xl text-xs sm:text-sm font-medium text-slate-900 shadow-2xs focus:outline-none focus:ring-2 focus:ring-[#14532D]/15 focus:border-[#14532D] transition"
              />
              {searchQuery && (
                <button
                  type="button"
                  onClick={() => setSearchQuery('')}
                  aria-label="Hapus pencarian"
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1 rounded-full text-slate-400 hover:text-slate-700 hover:bg-slate-100"
                >
                  <X className="w-4 h-4" />
                </button>
              )}
            </div>

            <div className="inline-flex p-1 bg-white rounded-xl border border-slate-200/80 shadow-2xs self-start sm:self-auto">
              <motion.button
                type="button"
                whileTap={{ scale: 0.94 }}
                onClick={() => setViewMode('table')}
                className={`px-3 py-1.5 rounded-lg text-xs font-bold inline-flex items-center gap-1.5 transition ${
                  viewMode === 'table'
                    ? 'bg-[#14532D] text-white shadow-2xs'
                    : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                <Table2 className="w-3.5 h-3.5" />
                Tabel
              </motion.button>
              <motion.button
                type="button"
                whileTap={{ scale: 0.94 }}
                onClick={() => setViewMode('cards')}
                className={`px-3 py-1.5 rounded-lg text-xs font-bold inline-flex items-center gap-1.5 transition ${
                  viewMode === 'cards'
                    ? 'bg-[#14532D] text-white shadow-2xs'
                    : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                <LayoutGrid className="w-3.5 h-3.5" />
                Kartu
              </motion.button>
            </div>
          </div>

          {/* Horizontal Category Filter Pills */}
          <div className="flex items-center gap-1.5 overflow-x-auto pb-0.5">
            <motion.button
              type="button"
              whileTap={{ scale: 0.92 }}
              onClick={() => setCategoryFilter('SEMUA')}
              className={`shrink-0 px-3 py-1.5 rounded-full text-xs font-bold border transition ${
                categoryFilter === 'SEMUA'
                  ? 'bg-[#14532D] text-white border-[#14532D] shadow-2xs'
                  : 'bg-white text-slate-600 border-slate-200/80 hover:border-emerald-300 hover:text-slate-900'
              }`}
            >
              Semua ({products.length})
            </motion.button>
            {categorySummary.list.map((cat) => {
              const active = categoryFilter.toLowerCase() === cat.label.toLowerCase();
              return (
                <motion.button
                  key={cat.label}
                  type="button"
                  whileTap={{ scale: 0.92 }}
                  onClick={() =>
                    setCategoryFilter(active ? 'SEMUA' : cat.label)
                  }
                  className={`shrink-0 px-3 py-1.5 rounded-full text-xs font-bold border transition ${
                    active
                      ? 'bg-[#14532D] text-white border-[#14532D] shadow-2xs'
                      : 'bg-white text-slate-600 border-slate-200/80 hover:border-emerald-300 hover:text-slate-900'
                  }`}
                >
                  {cat.label} ({cat.count})
                </motion.button>
              );
            })}
          </div>

          {/* Status Chips & Reset */}
          <div className="flex flex-wrap items-center justify-between gap-2 pt-0.5">
            <div className="flex flex-wrap items-center gap-1.5">
              {(
                [
                  { id: 'SEMUA', label: 'Semua Status', count: products.length },
                  { id: 'AMAN', label: 'Aman', count: categorySummary.aman },
                  { id: 'MENIPIS', label: 'Menipis', count: categorySummary.menipis },
                  { id: 'HABIS', label: 'Habis', count: categorySummary.habis },
                ] as const
              ).map((s) => {
                const active = statusFilter === s.id;
                return (
                  <motion.button
                    key={s.id}
                    type="button"
                    whileTap={{ scale: 0.92 }}
                    onClick={() => setStatusFilter(s.id)}
                    className={`px-2.5 py-1 rounded-lg text-[11px] font-bold border transition ${
                      active
                        ? 'bg-slate-900 text-white border-slate-900'
                        : 'bg-white text-slate-600 border-slate-200/80 hover:border-slate-300'
                    }`}
                  >
                    {s.label} ({s.count})
                  </motion.button>
                );
              })}
            </div>

            {hasActiveFilter && (
              <motion.button
                type="button"
                whileTap={{ scale: 0.93 }}
                onClick={() => {
                  setSearchQuery('');
                  setCategoryFilter('SEMUA');
                  setStatusFilter('SEMUA');
                }}
                className="text-xs font-bold text-[#14532D] hover:underline px-2 py-1 inline-flex items-center gap-1"
              >
                <RotateCcw className="w-3 h-3" /> Reset Filter
              </motion.button>
            )}
          </div>
        </div>

        {/* Interactive Fluid Card Grid View (Hidden in Print) */}
        {viewMode === 'cards' && (
          <div className="no-print grid grid-cols-1 md:grid-cols-2 gap-3.5">
            {reportData.sorted.length === 0 ? (
              <div className="md:col-span-2 py-12 px-4 text-center text-slate-500 text-sm bg-slate-50/70 rounded-2xl border border-dashed border-slate-200">
                Tidak ada barang yang cocok dengan{' '}
                {searchQuery ? <strong>"{searchQuery}"</strong> : 'filter ini'}.
              </div>
            ) : (
              reportData.sorted.map((p) => {
                const st = getStockStatus(p);
                const totalModal = (Number(p.stock) || 0) * (Number(p.cost) || 0);
                const totalJual = (Number(p.stock) || 0) * (Number(p.price) || 0);
                const laba = totalJual - totalModal;
                const isExpanded = expandedId === p.id;
                const marginPct =
                  p.cost > 0 ? Math.round(((p.price - p.cost) / p.cost) * 100) : 0;
                const healthDenom = Math.max((p.minStock || 1) * 2.5, p.stock || 1, 1);
                const healthPct = Math.min(100, Math.max(4, Math.round((p.stock / healthDenom) * 100)));

                const statusClass =
                  st.code === 'HABIS'
                    ? 'bg-red-50 text-red-700 border-red-200/80'
                    : st.code === 'MENIPIS'
                    ? 'bg-amber-50 text-amber-800 border-amber-200/80'
                    : 'bg-emerald-50 text-emerald-800 border-emerald-200/80';

                const barColor =
                  st.code === 'HABIS'
                    ? 'bg-red-500'
                    : st.code === 'MENIPIS'
                    ? 'bg-amber-500'
                    : 'bg-emerald-600';

                return (
                  <div
                    key={p.id}
                    onClick={() => setExpandedId(isExpanded ? null : p.id)}
                    className={`rounded-2xl border p-4 cursor-pointer transition-all ${
                      isExpanded
                        ? 'border-[#14532D]/40 bg-emerald-50/35 shadow-sm'
                        : 'border-slate-200/80 bg-white hover:border-emerald-300/80 hover:shadow-xs'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex flex-wrap items-center gap-1.5">
                        <span className="font-mono text-[11px] font-bold px-2 py-0.5 rounded-md bg-emerald-50 text-[#14532D] border border-emerald-200/70">
                          {p.sku}
                        </span>
                        <button
                          type="button"
                          onClick={(e) => handleCopySku(p.sku, e)}
                          title="Salin SKU"
                          className="p-1 rounded-md text-slate-400 hover:text-[#14532D] hover:bg-emerald-50 transition"
                        >
                          {copiedSku === p.sku ? (
                            <Check className="w-3.5 h-3.5 text-emerald-700" />
                          ) : (
                            <Copy className="w-3.5 h-3.5" />
                          )}
                        </button>
                        <span className="text-[11px] font-semibold px-2 py-0.5 rounded-full bg-slate-100 text-slate-600">
                          {p.category}
                        </span>
                      </div>
                      <span
                        className={`shrink-0 px-2.5 py-0.5 rounded-full border text-[11px] font-bold ${statusClass}`}
                      >
                        {st.label}
                      </span>
                    </div>

                    <div className="mt-2.5 flex items-start justify-between gap-2">
                      <div>
                        <h4 className="font-bold text-sm text-slate-900 leading-snug">
                          {p.name}
                        </h4>
                        <p className="text-[11px] text-slate-500 mt-0.5">
                          Rak: {p.location || 'Belum diatur'} · Min {formatNumber(p.minStock)}{' '}
                          {p.unit}
                        </p>
                      </div>
                      <ChevronRight
                        className={`w-4 h-4 text-slate-400 shrink-0 mt-0.5 transition-transform duration-200 ${
                          isExpanded ? 'rotate-90 text-[#14532D]' : ''
                        }`}
                      />
                    </div>

                    {/* Stock Gauge Bar */}
                    <div className="mt-3 space-y-1">
                      <div className="flex items-center justify-between text-[11px]">
                        <span className="text-slate-500 font-medium">Stok Tersedia</span>
                        <span className="font-extrabold text-slate-900 tabular-nums">
                          {formatNumber(p.stock)} {p.unit}
                        </span>
                      </div>
                      <div className="h-1.5 w-full rounded-full bg-slate-100 overflow-hidden">
                        <div
                          className={`h-full rounded-full transition-all duration-300 ${barColor}`}
                          style={{ width: `${p.stock <= 0 ? 0 : healthPct}%` }}
                        />
                      </div>
                    </div>

                    {/* Divided 3-Col Financial Summary */}
                    <div className="mt-3.5 grid grid-cols-3 divide-x divide-slate-200/70 rounded-xl bg-slate-50/80 border border-slate-200/60 py-2 px-1 text-center tabular-nums">
                      <div className="px-1.5">
                        <div className="text-[10px] font-semibold text-slate-500">Nilai Modal</div>
                        <div className="text-xs font-bold text-slate-900 mt-0.5 truncate">
                          {formatRupiah(totalModal)}
                        </div>
                      </div>
                      <div className="px-1.5">
                        <div className="text-[10px] font-semibold text-[#14532D]">Potensi Jual</div>
                        <div className="text-xs font-extrabold text-[#14532D] mt-0.5 truncate">
                          {formatRupiah(totalJual)}
                        </div>
                      </div>
                      <div className="px-1.5">
                        <div className="text-[10px] font-semibold text-slate-500">Est. Laba</div>
                        <div
                          className={`text-xs font-bold mt-0.5 truncate ${
                            laba < 0 ? 'text-red-700' : 'text-emerald-700'
                          }`}
                        >
                          {formatRupiah(laba)}
                        </div>
                      </div>
                    </div>

                    <AnimatePresence initial={false}>
                      {isExpanded && (
                        <motion.div
                          key={`card-exp-${p.id}`}
                          initial={{ opacity: 0, height: 0 }}
                          animate={{ opacity: 1, height: 'auto' }}
                          exit={{ opacity: 0, height: 0 }}
                          transition={{ duration: 0.18, ease: 'easeOut' }}
                          className="overflow-hidden"
                        >
                          <div className="mt-3 pt-3 border-t border-emerald-200/70 grid grid-cols-2 gap-2.5 text-xs">
                            <div className="bg-white rounded-xl p-2.5 border border-slate-200/70">
                              <span className="text-[11px] text-slate-500 block">Harga Modal / Unit</span>
                              <strong className="text-slate-900 tabular-nums">
                                {formatRupiah(p.cost)} / {p.unit}
                              </strong>
                            </div>
                            <div className="bg-white rounded-xl p-2.5 border border-slate-200/70">
                              <span className="text-[11px] text-slate-500 block">
                                Harga Jual / Unit ({marginPct}% Margin)
                              </span>
                              <strong className="text-emerald-700 tabular-nums">
                                {formatRupiah(p.price)} / {p.unit}
                              </strong>
                            </div>
                          </div>
                        </motion.div>
                      )}
                    </AnimatePresence>
                  </div>
                );
              })
            )}
          </div>
        )}

        {/* Softly Divided Interactive Table (Always rendered for print; visible on screen when viewMode === 'table') */}
        <div
          className={`print-scroll-reset overflow-x-auto rounded-2xl border border-slate-200/80 shadow-xs bg-white ${
            viewMode === 'cards' ? 'hidden print:block' : ''
          }`}
        >
          <table className="w-full text-left border-collapse text-xs sm:text-sm">
            <thead>
              <tr className="bg-slate-50/95 border-b border-slate-200/80 text-[11px] font-bold text-slate-600 uppercase tracking-wider divide-x divide-slate-200/60">
                <th className="py-3.5 px-2.5 text-center w-11">No</th>
                <th
                  className={`py-3.5 px-3.5 whitespace-nowrap transition-colors ${
                    sortKey === 'sku' ? 'bg-emerald-50/80 text-[#14532D]' : ''
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => toggleSort('sku')}
                    className="inline-flex items-center gap-1 hover:text-[#14532D] font-bold uppercase"
                  >
                    SKU {renderSortIcon('sku')}
                  </button>
                </th>
                <th
                  className={`py-3.5 px-3.5 min-w-[210px] transition-colors ${
                    sortKey === 'name' ? 'bg-emerald-50/80 text-[#14532D]' : ''
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => toggleSort('name')}
                    className="inline-flex items-center gap-1 hover:text-[#14532D] font-bold uppercase"
                  >
                    Nama Barang {renderSortIcon('name')}
                  </button>
                </th>
                <th
                  className={`py-3.5 px-3.5 whitespace-nowrap transition-colors ${
                    sortKey === 'category' ? 'bg-emerald-50/80 text-[#14532D]' : ''
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => toggleSort('category')}
                    className="inline-flex items-center gap-1 hover:text-[#14532D] font-bold uppercase"
                  >
                    Kategori {renderSortIcon('category')}
                  </button>
                </th>
                <th
                  className={`py-3.5 px-3.5 text-right whitespace-nowrap transition-colors ${
                    sortKey === 'stock' ? 'bg-emerald-50/80 text-[#14532D]' : ''
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => toggleSort('stock')}
                    className="inline-flex items-center gap-1 ml-auto hover:text-[#14532D] font-bold uppercase"
                  >
                    Stok {renderSortIcon('stock')}
                  </button>
                </th>
                <th
                  className={`py-3.5 px-3.5 text-right whitespace-nowrap transition-colors ${
                    sortKey === 'cost' ? 'bg-emerald-50/80 text-[#14532D]' : ''
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => toggleSort('cost')}
                    className="inline-flex items-center gap-1 ml-auto hover:text-[#14532D] font-bold uppercase"
                  >
                    Modal/Unit {renderSortIcon('cost')}
                  </button>
                </th>
                <th
                  className={`py-3.5 px-3.5 text-right whitespace-nowrap transition-colors ${
                    sortKey === 'totalCost' ? 'bg-emerald-50/80 text-[#14532D]' : ''
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => toggleSort('totalCost')}
                    className="inline-flex items-center gap-1 ml-auto hover:text-[#14532D] font-bold uppercase"
                  >
                    Nilai Modal {renderSortIcon('totalCost')}
                  </button>
                </th>
                <th
                  className={`py-3.5 px-3.5 text-right whitespace-nowrap transition-colors ${
                    sortKey === 'totalSell' ? 'bg-emerald-50/80 text-[#14532D]' : ''
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => toggleSort('totalSell')}
                    className="inline-flex items-center gap-1 ml-auto hover:text-[#14532D] font-bold uppercase"
                  >
                    Potensi Jual {renderSortIcon('totalSell')}
                  </button>
                </th>
                <th
                  className={`py-3.5 px-3.5 text-right whitespace-nowrap transition-colors ${
                    sortKey === 'profit' ? 'bg-emerald-50/80 text-[#14532D]' : ''
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => toggleSort('profit')}
                    className="inline-flex items-center gap-1 ml-auto hover:text-[#14532D] font-bold uppercase"
                  >
                    Est. Laba {renderSortIcon('profit')}
                  </button>
                </th>
                <th className="py-3.5 px-3.5 text-center whitespace-nowrap">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {reportData.sorted.length === 0 ? (
                <tr>
                  <td colSpan={10} className="py-12 px-4 text-center text-slate-500 text-sm">
                    Tidak ada barang yang cocok dengan kata kunci{' '}
                    {searchQuery ? <strong>"{searchQuery}"</strong> : 'filter ini'}.
                  </td>
                </tr>
              ) : (
                reportData.sorted.map((p, idx) => {
                  const st = getStockStatus(p);
                  const totalModal = (Number(p.stock) || 0) * (Number(p.cost) || 0);
                  const totalJual = (Number(p.stock) || 0) * (Number(p.price) || 0);
                  const laba = totalJual - totalModal;
                  const isExpanded = expandedId === p.id;
                  const marginPct =
                    p.cost > 0 ? Math.round(((p.price - p.cost) / p.cost) * 100) : 0;
                  const healthDenom = Math.max((p.minStock || 1) * 2.5, p.stock || 1, 1);
                  const healthPct = Math.min(
                    100,
                    Math.max(4, Math.round((p.stock / healthDenom) * 100)),
                  );

                  const statusClass =
                    st.code === 'HABIS'
                      ? 'bg-red-50 text-red-700 border-red-200/80'
                      : st.code === 'MENIPIS'
                      ? 'bg-amber-50 text-amber-800 border-amber-200/80'
                      : 'bg-emerald-50 text-emerald-800 border-emerald-200/80';

                  const barColor =
                    st.code === 'HABIS'
                      ? 'bg-red-500'
                      : st.code === 'MENIPIS'
                      ? 'bg-amber-500'
                      : 'bg-emerald-600';

                  return (
                    <React.Fragment key={p.id}>
                      <tr
                        onClick={() => setExpandedId(isExpanded ? null : p.id)}
                        className={`divide-x divide-slate-200/50 cursor-pointer transition-colors group ${
                          isExpanded
                            ? 'bg-emerald-50/55 shadow-[inset_3px_0_0_#14532D]'
                            : idx % 2 === 1
                            ? 'bg-slate-50/35 hover:bg-emerald-50/40'
                            : 'bg-white hover:bg-emerald-50/40'
                        }`}
                        title="Ketuk baris untuk melihat rincian valuasi barang"
                      >
                        <td className="py-3 px-2.5 text-center text-slate-400 font-semibold tabular-nums">
                          <span className="inline-flex items-center gap-0.5">
                            <ChevronRight
                              className={`no-print w-3.5 h-3.5 transition-transform duration-200 ${
                                isExpanded
                                  ? 'rotate-90 text-[#14532D]'
                                  : 'text-slate-300 group-hover:text-slate-500'
                              }`}
                            />
                            {idx + 1}
                          </span>
                        </td>
                        <td className="py-3 px-3.5 whitespace-nowrap">
                          <span className="font-mono text-[11px] font-bold px-2 py-0.5 rounded-md bg-emerald-50/90 text-[#14532D] border border-emerald-200/70">
                            {p.sku}
                          </span>
                        </td>
                        <td className="py-3 px-3.5">
                          <div className="font-bold text-slate-900 leading-snug group-hover:text-[#14532D] transition-colors">
                            {p.name}
                          </div>
                          {p.location && (
                            <div className="text-[11px] text-slate-400 mt-0.5">
                              Rak: {p.location}
                            </div>
                          )}
                        </td>
                        <td className="py-3 px-3.5 whitespace-nowrap">
                          <span className="inline-flex px-2.5 py-0.5 rounded-full bg-slate-100/80 text-slate-700 text-xs font-medium">
                            {p.category}
                          </span>
                        </td>
                        <td className="py-3 px-3.5 text-right font-bold tabular-nums whitespace-nowrap text-slate-900">
                          {formatNumber(p.stock)}{' '}
                          <span className="font-normal text-slate-500 text-xs">{p.unit}</span>
                        </td>
                        <td className="py-3 px-3.5 text-right text-slate-600 tabular-nums whitespace-nowrap">
                          {formatRupiah(p.cost)}
                        </td>
                        <td className="py-3 px-3.5 text-right font-semibold text-slate-800 tabular-nums whitespace-nowrap">
                          {formatRupiah(totalModal)}
                        </td>
                        <td className="py-3 px-3.5 text-right font-extrabold text-[#14532D] tabular-nums whitespace-nowrap">
                          {formatRupiah(totalJual)}
                        </td>
                        <td
                          className={`py-3 px-3.5 text-right font-bold tabular-nums whitespace-nowrap ${
                            laba < 0 ? 'text-red-700' : 'text-emerald-700'
                          }`}
                        >
                          {formatRupiah(laba)}
                        </td>
                        <td className="py-3 px-3.5 text-center whitespace-nowrap">
                          <span
                            className={`inline-block px-2.5 py-0.5 rounded-full border text-[11px] font-bold ${statusClass}`}
                          >
                            {st.label}
                          </span>
                        </td>
                      </tr>

                      {isExpanded && (
                        <tr className="no-print bg-emerald-50/35">
                          <td colSpan={10} className="px-4 py-3.5 text-xs text-slate-700">
                            <motion.div
                              initial={{ opacity: 0, y: -6 }}
                              animate={{ opacity: 1, y: 0 }}
                              transition={{ duration: 0.18, ease: 'easeOut' }}
                              className="rounded-2xl bg-white border border-emerald-200/80 p-3.5 sm:p-4 shadow-xs space-y-3"
                            >
                              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 items-center">
                                <div>
                                  <span className="text-[11px] text-slate-500 block">
                                    Harga Jual Satuan
                                  </span>
                                  <strong className="text-sm text-slate-900 tabular-nums">
                                    {formatRupiah(p.price)} / {p.unit}
                                  </strong>
                                </div>
                                <div>
                                  <span className="text-[11px] text-slate-500 block">
                                    Margin Laba Satuan
                                  </span>
                                  <strong className="text-sm text-emerald-700 tabular-nums">
                                    {formatRupiah(p.price - p.cost)} ({marginPct}%)
                                  </strong>
                                </div>
                                <div>
                                  <span className="text-[11px] text-slate-500 block">
                                    Batas Stok Minimum
                                  </span>
                                  <strong className="text-sm text-slate-900 tabular-nums">
                                    {formatNumber(p.minStock)} {p.unit}
                                  </strong>
                                </div>
                                <div className="flex items-center justify-between gap-2">
                                  <div>
                                    <span className="text-[11px] text-slate-500 block">
                                      Lokasi Rak
                                    </span>
                                    <strong className="text-sm text-slate-900">
                                      {p.location || 'Belum diatur'}
                                    </strong>
                                  </div>
                                  <button
                                    type="button"
                                    onClick={(e) => handleCopySku(p.sku, e)}
                                    className="px-2.5 py-1.5 rounded-xl bg-slate-100 hover:bg-emerald-50 text-slate-700 hover:text-[#14532D] border border-slate-200/80 text-[11px] font-bold inline-flex items-center gap-1 transition shrink-0"
                                  >
                                    {copiedSku === p.sku ? (
                                      <>
                                        <Check className="w-3.5 h-3.5 text-emerald-700" />
                                        Tersalin
                                      </>
                                    ) : (
                                      <>
                                        <Copy className="w-3.5 h-3.5" />
                                        Salin SKU
                                      </>
                                    )}
                                  </button>
                                </div>
                              </div>

                              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2 border-t border-slate-100">
                                <div className="space-y-1">
                                  <div className="flex justify-between text-[11px]">
                                    <span className="text-slate-500 font-semibold">
                                      Kesehatan Stok vs Min ({formatNumber(p.minStock)} {p.unit})
                                    </span>
                                    <span className="font-bold text-slate-800 tabular-nums">
                                      {formatNumber(p.stock)} {p.unit}
                                    </span>
                                  </div>
                                  <div className="h-2 rounded-full bg-slate-100 overflow-hidden">
                                    <div
                                      className={`h-full rounded-full transition-all ${barColor}`}
                                      style={{ width: `${p.stock <= 0 ? 0 : healthPct}%` }}
                                    />
                                  </div>
                                </div>

                                <div className="space-y-1">
                                  <div className="flex justify-between text-[11px]">
                                    <span className="text-slate-500 font-semibold">
                                      Rasio Keuntungan Kotor
                                    </span>
                                    <span className="font-bold text-emerald-700 tabular-nums">
                                      +{marginPct}%
                                    </span>
                                  </div>
                                  <div className="h-2 rounded-full bg-slate-100 overflow-hidden">
                                    <div
                                      className="h-full rounded-full bg-[#14532D] transition-all"
                                      style={{ width: `${Math.min(100, Math.max(4, marginPct))}%` }}
                                    />
                                  </div>
                                </div>
                              </div>
                            </motion.div>
                          </td>
                        </tr>
                      )}
                    </React.Fragment>
                  );
                })
              )}
            </tbody>
            {reportData.sorted.length > 0 && (
              <tfoot>
                <tr className="bg-gradient-to-r from-emerald-50/90 via-emerald-50/60 to-slate-50 border-t border-emerald-200/80 text-xs sm:text-sm font-extrabold text-slate-900 divide-x divide-emerald-200/50">
                  <td colSpan={6} className="py-3.5 px-3.5 text-right uppercase tracking-wide text-slate-700">
                    Total ({reportData.sorted.length} Barang)
                  </td>
                  <td className="py-3.5 px-3.5 text-right tabular-nums whitespace-nowrap">
                    {formatRupiah(reportData.totalCost)}
                  </td>
                  <td className="py-3.5 px-3.5 text-right text-[#14532D] tabular-nums whitespace-nowrap">
                    {formatRupiah(reportData.totalSell)}
                  </td>
                  <td
                    className={`py-3.5 px-3.5 text-right tabular-nums whitespace-nowrap ${
                      reportData.estProfit < 0 ? 'text-red-700' : 'text-emerald-700'
                    }`}
                  >
                    {formatRupiah(reportData.estProfit)}
                  </td>
                  <td className="py-3.5 px-3.5" />
                </tr>
              </tfoot>
            )}
          </table>
        </div>
      </div>

      {/* Print Preview Modal */}
      <AnimatePresence>
        {printPreviewOpen && (
          <motion.div
            key="print-preview-ov"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.2, ease: 'easeOut' }}
            className="no-print fixed inset-0 z-50 bg-slate-900/60 backdrop-blur-xs flex items-center justify-center p-3 sm:p-6"
            role="dialog"
            aria-modal="true"
            onClick={(e) => {
              if (e.target === e.currentTarget) setPrintPreviewOpen(false);
            }}
          >
            <motion.div
              key="print-preview-card"
              initial={{ opacity: 0, scale: 0.92, y: 20 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.94, y: 14 }}
              transition={{ type: 'spring', stiffness: 420, damping: 28 }}
              className="bg-white rounded-2xl max-w-5xl w-full max-h-[90vh] flex flex-col shadow-2xl border border-slate-200 overflow-hidden"
            >
              <div className="px-5 py-3.5 bg-[#14532D] text-white flex items-center justify-between gap-3">
                <div>
                  <h4 className="font-extrabold text-sm sm:text-base">
                    Pratinjau Lembar Cetak Laporan Stok
                  </h4>
                  <p className="text-[11px] text-emerald-100">
                    {reportData.sorted.length} barang · Sesuai hasil pencarian &amp; filter aktif
                  </p>
                </div>
                <motion.button
                  type="button"
                  whileHover={{ rotate: 90, scale: 1.08 }}
                  whileTap={{ scale: 0.9 }}
                  onClick={() => setPrintPreviewOpen(false)}
                  className="p-1.5 rounded-lg text-emerald-100 hover:text-white hover:bg-white/10"
                  aria-label="Tutup pratinjau cetak"
                >
                  <X className="w-5 h-5" />
                </motion.button>
              </div>
              <div className="flex-1 overflow-auto bg-slate-100 p-3 sm:p-5">
                <iframe
                  title="Pratinjau Cetak Laporan"
                  srcDoc={buildPrintableHtml()}
                  className="w-full min-h-[520px] bg-white border border-slate-300 rounded-lg shadow-sm"
                />
              </div>
              <div className="px-5 py-3 bg-slate-50 border-t border-slate-200 flex flex-wrap items-center justify-end gap-2.5">
                <motion.button
                  type="button"
                  whileTap={{ scale: 0.95 }}
                  onClick={handleDownloadPrintableHtml}
                  className="px-4 py-2.5 min-h-[42px] rounded-xl bg-white border border-slate-300 hover:bg-slate-100 text-slate-800 text-xs sm:text-sm font-bold flex items-center gap-2"
                >
                  <Download className="w-4 h-4" /> Unduh File Cetak (.html)
                </motion.button>
                <motion.button
                  type="button"
                  whileHover={{ scale: 1.02 }}
                  whileTap={{ scale: 0.95 }}
                  onClick={handlePrintReport}
                  className="px-5 py-2.5 min-h-[42px] rounded-xl bg-[#14532D] hover:bg-[#166534] text-white text-xs sm:text-sm font-bold flex items-center gap-2"
                >
                  <Printer className="w-4 h-4" /> Cetak / Simpan PDF
                </motion.button>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </section>
  );
};
