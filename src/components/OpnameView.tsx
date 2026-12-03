import React, { useEffect, useMemo, useState } from 'react';
import {
  ClipboardCheck,
  Download,
  History,
  Minus,
  Plus,
  RotateCcw,
  Save,
  Share2,
} from 'lucide-react';
import { DateRangeSheet } from '@/src/components/DateRangeSheet';
import { DateTimePickerSheet } from '@/src/components/DateTimePickerSheet';
import { SelectSheet, SelectOption } from '@/src/components/SelectSheet';
import { AgroCSV, shareFileOnAndroid, triggerFileDownload } from '@/src/lib/csv';
import {
  formatDateTime,
  formatNumber,
  hapticTap,
  toLocalInputDateTime,
} from '@/src/lib/format';
import { Product, StockTransaction } from '@/src/types/inventory';

interface OpnameViewProps {
  products: Product[];
  transactions: StockTransaction[];
  onConfirmOpname: (payload: {
    productId: string;
    actualStock: number;
    reason: string;
    note: string;
    timestamp?: number;
  }) => Promise<boolean>;
  onToast: (msg: string, type?: 'success' | 'error' | 'warning') => void;
}

const REASON_OPTIONS: SelectOption[] = [
  { value: 'Penyesuaian Hitung Fisik Rutin', label: 'Penyesuaian Hitung Fisik Rutin' },
  { value: 'Salah Catat / Terlewat Saat Ramai', label: 'Salah Catat / Terlewat Saat Ramai' },
  { value: 'Susut / Kemasan Bocor / Rusak', label: 'Susut / Kemasan Bocor / Rusak' },
  { value: 'Barang Ketemu di Gudang', label: 'Barang Ketemu di Gudang' },
  { value: 'Lainnya', label: 'Lainnya' },
];

const HISTORY_DIFF_OPTIONS: SelectOption[] = [
  { value: 'SEMUA', label: 'Semua Selisih' },
  { value: 'LEBIH', label: 'Fisik Lebih (+)' },
  { value: 'KURANG', label: 'Fisik Kurang (-)' },
];

const QUICK_OPNAME_NOTES = [
  'Hitung ulang rak harian',
  'Ditemukan selisih kemasan di rak belakang',
  'Barang rusak / bocor saat dicek',
  'Sinkronisasi stok toko fisik & online',
];

export const OpnameView: React.FC<OpnameViewProps> = ({
  products,
  transactions,
  onConfirmOpname,
  onToast,
}) => {
  const [productId, setProductId] = useState('');
  const [actualStock, setActualStock] = useState('');
  const [dateTimeInput, setDateTimeInput] = useState(() => toLocalInputDateTime(new Date()));
  const [reason, setReason] = useState('Penyesuaian Hitung Fisik Rutin');
  const [note, setNote] = useState('');

  const [historySearch, setHistorySearch] = useState('');
  const [historyDiffFilter, setHistoryDiffFilter] = useState('SEMUA');
  const [dateFrom, setDateFrom] = useState('');
  const [dateTo, setDateTo] = useState('');

  // Reset selection if selected product was deleted
  useEffect(() => {
    if (productId && !products.some((p) => p.id === productId)) {
      setProductId('');
      setActualStock('');
    }
  }, [products, productId]);

  const selectedProduct = useMemo(
    () => products.find((p) => p.id === productId) || null,
    [products, productId],
  );

  const productOptions: SelectOption[] = useMemo(() => {
    const sorted = [...products].sort((a, b) => a.name.localeCompare(b.name, 'id-ID'));
    return [
      { value: '', label: '— Pilih Barang Terlebih Dahulu —' },
      ...sorted.map((p) => ({
        value: p.id,
        label: `[${p.sku}] ${p.name} (Sistem: ${formatNumber(p.stock)} ${p.unit})`,
        sku: p.sku,
        name: p.name,
        sub: `Sistem: ${formatNumber(p.stock)} ${p.unit}`,
        status: (p.stock <= 0 ? 'habis' : p.stock <= p.minStock ? 'menipis' : 'aman') as
          | 'aman'
          | 'menipis'
          | 'habis',
      })),
    ];
  }, [products]);

  const opnameTransactions = useMemo(
    () => transactions.filter((t) => t.type === 'OPNAME'),
    [transactions],
  );

  const filteredHistory = useMemo(() => {
    const q = historySearch.trim().toLowerCase();
    const startTs = dateFrom ? new Date(`${dateFrom}T00:00:00`).getTime() : 0;
    const endTs = dateTo ? new Date(`${dateTo}T23:59:59.999`).getTime() : Number.MAX_SAFE_INTEGER;

    return opnameTransactions.filter((t) => {
      const matchSearch =
        !q ||
        t.productName.toLowerCase().includes(q) ||
        t.productSku.toLowerCase().includes(q) ||
        (t.note || '').toLowerCase().includes(q);
      const matchDiff =
        historyDiffFilter === 'SEMUA' ||
        (historyDiffFilter === 'LEBIH' && t.qty > 0) ||
        (historyDiffFilter === 'KURANG' && t.qty < 0);
      const matchDate = t.timestamp >= startTs && t.timestamp <= endTs;
      return matchSearch && matchDiff && matchDate;
    });
  }, [opnameTransactions, historySearch, historyDiffFilter, dateFrom, dateTo]);

  const parsedActual =
    actualStock === '' ? null : Math.round((Number(actualStock) || 0) * 1000) / 1000;
  const diff =
    selectedProduct && parsedActual !== null
      ? Math.round((parsedActual - selectedProduct.stock) * 1000) / 1000
      : null;

  const handleSelectProduct = (val: string) => {
    setProductId(val);
    const prod = products.find((p) => p.id === val);
    setActualStock(prod ? String(prod.stock) : '');
  };

  const adjustActualBy = (delta: number) => {
    if (!selectedProduct) return;
    hapticTap(5);
    const current = parsedActual !== null ? parsedActual : selectedProduct.stock;
    const next = Math.max(0, Math.round((current + delta) * 1000) / 1000);
    setActualStock(String(next));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedProduct || parsedActual === null || parsedActual < 0) {
      onToast('Pilih barang dan masukkan stok fisik aktual yang valid', 'error');
      return;
    }
    if (parsedActual === selectedProduct.stock) {
      onToast('Stok fisik sama persis dengan stok sistem. Tidak perlu penyesuaian.', 'warning');
      return;
    }
    const parsedTs = dateTimeInput ? new Date(dateTimeInput).getTime() : Date.now();
    const validTs = Number.isFinite(parsedTs) && parsedTs > 0 ? parsedTs : Date.now();

    hapticTap(10);
    const committed = await onConfirmOpname({
      productId: selectedProduct.id,
      actualStock: parsedActual,
      reason,
      note: note.trim(),
      timestamp: validTs,
    });
    if (committed) {
      setNote('');
      setActualStock(String(parsedActual));
      setDateTimeInput(toLocalInputDateTime(new Date()));
    }
  };

  const buildHistoryCsv = () => {
    const rows: Array<Array<unknown>> = [
      [
        'Tanggal & Waktu',
        'SKU',
        'Nama Barang',
        'Selisih',
        'Satuan',
        'Stok Sistem Awal',
        'Stok Fisik Akhir',
        'Keterangan',
      ],
      ...filteredHistory.map((t) => [
        formatDateTime(t.timestamp),
        t.productSku,
        t.productName,
        t.qty,
        t.unit,
        t.prevStock,
        t.newStock,
        t.note || '',
      ]),
    ];
    return AgroCSV.build(rows);
  };

  const handleDownloadHistory = () => {
    if (filteredHistory.length === 0) {
      onToast('Tidak ada riwayat opname untuk diekspor', 'error');
      return;
    }
    const csv = buildHistoryCsv();
    triggerFileDownload(
      csv,
      `Riwayat_Opname_AgroLestari_${new Date().toISOString().slice(0, 10)}.csv`,
      'text/csv;charset=utf-8',
    );
    onToast('File riwayat opname CSV berhasil diunduh');
  };

  const handleShareHistory = async () => {
    if (filteredHistory.length === 0) {
      onToast('Tidak ada riwayat opname untuk dibagikan', 'error');
      return;
    }
    const csv = buildHistoryCsv();
    const fname = `Riwayat_Opname_AgroLestari_${new Date().toISOString().slice(0, 10)}.csv`;
    const ok = await shareFileOnAndroid(
      csv,
      fname,
      'text/csv',
      'Riwayat Penyesuaian Stok (Opname) Agro Lestari',
    );
    if (!ok) {
      triggerFileDownload(csv, fname, 'text/csv;charset=utf-8');
      onToast('File riwayat opname CSV berhasil diunduh');
    }
  };

  return (
    <section className="grid grid-cols-1 lg:grid-cols-12 gap-5">
      {/* Left Column: Opname Input Form (matches TransaksiView left card) */}
      <div className="lg:col-span-5 bg-white rounded-2xl border border-slate-200 shadow-xs p-5 space-y-5 self-start">
        <div>
          <h2 className="text-lg sm:text-xl font-extrabold text-slate-900">
            Catat Cek Fisik (Opname)
          </h2>
          <p className="text-xs sm:text-sm text-slate-500">
            Samakan stok sistem dengan jumlah fisik nyata di rak gudang.
          </p>
        </div>

        {/* Status Mode Bar matching Mutasi's top bar */}
        <div className="p-2.5 rounded-xl bg-amber-50/80 border border-amber-200 flex items-center gap-2.5 text-xs text-amber-950">
          <div className="w-8 h-8 rounded-lg bg-amber-100 text-amber-800 flex items-center justify-center shrink-0">
            <ClipboardCheck className="w-4 h-4" />
          </div>
          <div className="min-w-0">
            <p className="font-extrabold">Mode Penyesuaian Stok Nyata</p>
            <p className="text-[11px] text-amber-800">
              Selisih otomatis tercatat di buku mutasi &amp; riwayat opname.
            </p>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label htmlFor="opname-product" className="block text-sm font-bold text-slate-800 mb-1.5">
              Pilih Barang *
            </label>
            <SelectSheet
              id="opname-product"
              label="Pilih Barang"
              value={productId}
              options={productOptions}
              onChange={handleSelectProduct}
              placeholder="— Pilih Barang Terlebih Dahulu —"
              searchable
              className="w-full px-3.5 py-3 text-base font-semibold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D]"
            />
            {selectedProduct && (
              <div className="mt-2 p-3 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between text-xs sm:text-sm">
                <span className="text-slate-600">
                  Stok di catatan sistem:{' '}
                  <strong className="text-slate-900">{selectedProduct.sku}</strong>
                </span>
                <span className="font-extrabold text-[#14532D] tabular-nums">
                  {formatNumber(selectedProduct.stock)} {selectedProduct.unit}
                </span>
              </div>
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label htmlFor="opname-actual" className="block text-sm font-bold text-slate-800 mb-1.5">
                Jumlah Fisik Nyata *
              </label>
              <div className="relative">
                <input
                  type="number"
                  inputMode="decimal"
                  id="opname-actual"
                  min="0"
                  step="any"
                  required
                  disabled={!selectedProduct}
                  value={actualStock}
                  onChange={(e) => setActualStock(e.target.value)}
                  placeholder="0"
                  className="w-full pl-4 pr-16 py-3 text-lg font-extrabold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white disabled:bg-slate-100 disabled:text-slate-400 tabular-nums"
                />
                <span className="absolute right-3.5 top-1/2 -translate-y-1/2 text-xs font-bold text-slate-500">
                  {selectedProduct?.unit || 'satuan'}
                </span>
              </div>
              {selectedProduct && (
                <div className="flex items-center gap-1.5 mt-2">
                  <button
                    type="button"
                    onClick={() => adjustActualBy(-1)}
                    className="flex-1 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold flex items-center justify-center gap-1 transition"
                  >
                    <Minus className="w-3 h-3" /> 1
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      hapticTap(5);
                      setActualStock(String(selectedProduct.stock));
                    }}
                    className="flex-1 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold transition"
                  >
                    Reset
                  </button>
                  <button
                    type="button"
                    onClick={() => adjustActualBy(1)}
                    className="flex-1 py-1.5 rounded-lg bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold flex items-center justify-center gap-1 transition"
                  >
                    <Plus className="w-3 h-3" /> 1
                  </button>
                </div>
              )}
            </div>

            <div>
              <label
                htmlFor="opname-date-input"
                className="block text-sm font-bold text-slate-800 mb-1.5"
              >
                Tanggal &amp; Jam
              </label>
              <DateTimePickerSheet
                id="opname-date-input"
                value={dateTimeInput}
                onChange={setDateTimeInput}
              />
            </div>
          </div>

          {selectedProduct && diff !== null && (
            <div
              className={`p-3 rounded-xl border text-xs sm:text-sm font-bold flex items-center justify-between gap-2 ${
                diff === 0
                  ? 'bg-slate-50 border-slate-200 text-slate-700'
                  : diff > 0
                    ? 'bg-emerald-50 border-emerald-200 text-emerald-800'
                    : 'bg-red-50 border-red-200 text-red-800'
              }`}
            >
              <span>Selisih Penyesuaian</span>
              <span className="tabular-nums text-right">
                {diff === 0
                  ? '0 (Cocok dengan sistem)'
                  : `${diff > 0 ? '+' : ''}${formatNumber(diff)} ${selectedProduct.unit} (${
                      diff > 0 ? 'Fisik Lebih Banyak' : 'Fisik Lebih Sedikit'
                    })`}
              </span>
            </div>
          )}

          <div>
            <label htmlFor="opname-reason" className="block text-sm font-bold text-slate-800 mb-1.5">
              Alasan Penyesuaian
            </label>
            <SelectSheet
              id="opname-reason"
              label="Alasan Penyesuaian"
              value={reason}
              options={REASON_OPTIONS}
              onChange={setReason}
              className="w-full px-3.5 py-3 text-sm font-semibold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D]"
            />
          </div>

          <div>
            <label htmlFor="opname-note" className="block text-sm font-bold text-slate-800 mb-1.5">
              Keterangan / Catatan Tambahan
            </label>
            <input
              type="text"
              id="opname-note"
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder="Misal: Ditemukan 1 sak di rak belakang"
              className="w-full px-3.5 py-3 text-sm bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white"
            />
            <div className="flex flex-wrap gap-1.5 mt-2">
              {QUICK_OPNAME_NOTES.map((preset) => (
                <button
                  key={preset}
                  type="button"
                  onClick={() => setNote(preset)}
                  className="text-xs font-medium bg-slate-100 hover:bg-slate-200 text-slate-700 px-2.5 py-1.5 rounded-lg transition"
                >
                  + {preset}
                </button>
              ))}
            </div>
          </div>

          <button
            type="submit"
            disabled={!selectedProduct}
            className="w-full py-3.5 min-h-[48px] bg-[#14532D] hover:bg-[#166534] disabled:opacity-50 text-white font-extrabold text-sm sm:text-base rounded-xl shadow-xs transition flex items-center justify-center gap-2"
          >
            <Save className="w-5 h-5" /> Simpan Penyesuaian Stok Fisik
          </button>
        </form>
      </div>

      {/* Right Column: Opname History Book (matches TransaksiView right card) */}
      <div className="lg:col-span-7 bg-white rounded-2xl border border-slate-200 shadow-xs overflow-hidden flex flex-col">
        <div className="p-4 sm:p-5 border-b border-slate-200 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="font-extrabold text-slate-900 text-base sm:text-lg flex items-center gap-2">
              <History className="w-5 h-5 text-[#14532D]" /> Buku Riwayat Opname Stok
            </h3>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={handleShareHistory}
                className="px-3 py-2 min-h-[40px] bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold rounded-xl flex items-center gap-1.5 transition"
              >
                <Share2 className="w-3.5 h-3.5" /> Bagikan
              </button>
              <button
                type="button"
                onClick={handleDownloadHistory}
                className="px-3 py-2 min-h-[40px] bg-emerald-50 hover:bg-emerald-100 text-[#14532D] border border-emerald-200 text-xs font-bold rounded-xl flex items-center gap-1.5 transition"
              >
                <Download className="w-3.5 h-3.5" /> Unduh CSV
              </button>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-12 gap-2.5">
            <input
              type="search"
              value={historySearch}
              onChange={(e) => setHistorySearch(e.target.value)}
              placeholder="Cari nama barang / SKU / catatan..."
              className="sm:col-span-5 px-3.5 py-2.5 min-h-[42px] text-xs sm:text-sm bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:bg-white"
            />
            <div className="sm:col-span-3">
              <SelectSheet
                id="opname-filter-diff"
                label="Filter Selisih"
                value={historyDiffFilter}
                options={HISTORY_DIFF_OPTIONS}
                onChange={setHistoryDiffFilter}
                className="w-full px-3 py-2.5 text-xs sm:text-sm bg-slate-50 border border-slate-200 rounded-xl font-semibold text-slate-700"
              />
            </div>
            <div className="sm:col-span-4 flex items-center gap-1.5">
              <div className="flex-1 min-w-0">
                <DateRangeSheet
                  dateFrom={dateFrom}
                  dateTo={dateTo}
                  transactions={opnameTransactions}
                  onApply={(f, t) => {
                    setDateFrom(f);
                    setDateTo(t);
                  }}
                />
              </div>
              {(historySearch || historyDiffFilter !== 'SEMUA' || dateFrom || dateTo) && (
                <button
                  type="button"
                  onClick={() => {
                    setHistorySearch('');
                    setHistoryDiffFilter('SEMUA');
                    setDateFrom('');
                    setDateTo('');
                  }}
                  className="p-2.5 min-w-[40px] min-h-[40px] text-slate-600 bg-slate-100 hover:bg-slate-200 rounded-xl flex items-center justify-center shrink-0"
                  title="Reset filter riwayat"
                  aria-label="Reset filter riwayat"
                >
                  <RotateCcw className="w-4 h-4" />
                </button>
              )}
            </div>
          </div>
        </div>

        <div className="overflow-x-auto flex-1">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-bold text-slate-500 uppercase tracking-wider">
                <th className="py-3 px-4">Waktu &amp; Keterangan</th>
                <th className="py-3 px-3">Barang</th>
                <th className="py-3 px-3 text-right">Selisih</th>
                <th className="py-3 px-4 text-right">Stok Akhir</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 text-xs sm:text-sm">
              {filteredHistory.length === 0 ? (
                <tr>
                  <td colSpan={4} className="p-8 text-center text-slate-400">
                    {opnameTransactions.length === 0
                      ? 'Belum ada riwayat cek fisik opname.'
                      : 'Tidak ada riwayat opname yang cocok dengan filter.'}
                  </td>
                </tr>
              ) : (
                filteredHistory.map((t) => {
                  const isPlus = t.qty >= 0;
                  const badgeClass = isPlus
                    ? 'bg-emerald-100 text-emerald-800 border-emerald-200'
                    : 'bg-red-100 text-red-800 border-red-200';
                  return (
                    <tr key={t.id} className="hover:bg-slate-50 transition">
                      <td className="py-3 px-4">
                        <div className="font-semibold text-slate-800 text-xs">
                          {formatDateTime(t.timestamp)}
                        </div>
                        <div className="text-xs text-slate-500 mt-0.5 line-clamp-2">
                          {t.note || '-'}
                        </div>
                      </td>
                      <td className="py-3 px-3">
                        <span className="font-mono text-[11px] font-bold text-slate-500">
                          {t.productSku}
                        </span>
                        <div className="font-bold text-slate-900">{t.productName}</div>
                      </td>
                      <td className="py-3 px-3 text-right whitespace-nowrap">
                        <span
                          className={`inline-block px-2 py-0.5 text-[11px] font-extrabold rounded-md border mb-0.5 ${badgeClass}`}
                        >
                          {isPlus ? 'LEBIH' : 'KURANG'}
                        </span>
                        <div
                          className={`font-extrabold tabular-nums ${
                            isPlus ? 'text-emerald-700' : 'text-red-700'
                          }`}
                        >
                          {t.qty > 0 ? '+' : ''}
                          {formatNumber(t.qty)} {t.unit}
                        </div>
                      </td>
                      <td className="py-3 px-4 text-right whitespace-nowrap tabular-nums">
                        <span className="font-bold text-slate-900">{formatNumber(t.newStock)}</span>{' '}
                        <span className="text-slate-500">{t.unit}</span>
                        <div className="text-[11px] text-slate-400">
                          Awal: {formatNumber(t.prevStock)}
                        </div>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>
    </section>
  );
};
