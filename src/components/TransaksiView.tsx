import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowDownLeft,
  ArrowUpRight,
  Download,
  History,
  RotateCcw,
  Share2,
} from 'lucide-react';
import { DateRangeSheet } from '@/src/components/DateRangeSheet';
import { DateTimePickerSheet } from '@/src/components/DateTimePickerSheet';
import { SelectSheet, SelectOption } from '@/src/components/SelectSheet';
import { AgroCSV, shareFileOnAndroid, triggerFileDownload } from '@/src/lib/csv';
import {
  formatDateTime,
  formatNumber,
  formatRupiah,
  hapticTap,
  toLocalInputDateTime,
} from '@/src/lib/format';
import { Product, StockTransaction } from '@/src/types/inventory';

interface TransaksiViewProps {
  products: Product[];
  transactions: StockTransaction[];
  preselectedProductId: string;
  preselectedMode: 'MASUK' | 'KELUAR';
  onSubmitTransaction: (payload: {
    productId: string;
    mode: 'MASUK' | 'KELUAR';
    qty: number;
    timestamp: number;
    note: string;
    newCost?: number;
    costMode?: 'replace' | 'average';
    newPrice?: number;
  }) => boolean;
  onToast: (msg: string, type?: 'success' | 'error' | 'warning') => void;
}

const HISTORY_TYPE_OPTIONS: SelectOption[] = [
  { value: 'SEMUA', label: 'Semua Mutasi' },
  { value: 'MASUK', label: 'Stok Masuk (+)' },
  { value: 'KELUAR', label: 'Stok Keluar (-)' },
  { value: 'OPNAME', label: 'Penyesuaian Opname' },
];

export const TransaksiView: React.FC<TransaksiViewProps> = ({
  products,
  transactions,
  preselectedProductId,
  preselectedMode,
  onSubmitTransaction,
  onToast,
}) => {
  const [mode, setMode] = useState<'MASUK' | 'KELUAR'>(preselectedMode);
  const [productId, setProductId] = useState(preselectedProductId);
  const [qty, setQty] = useState('');
  const [dateTimeInput, setDateTimeInput] = useState(() => toLocalInputDateTime(new Date()));
  const [note, setNote] = useState('');
  const [useWeightedAvgCost, setUseWeightedAvgCost] = useState(false);
  const [newCost, setNewCost] = useState('');
  const [newPrice, setNewPrice] = useState('');

  const [historySearch, setHistorySearch] = useState('');
  const [historyType, setHistoryType] = useState('SEMUA');
  const [dateFrom, setDateFrom] = useState('');
  const [dateTo, setDateTo] = useState('');

  useEffect(() => {
    setMode(preselectedMode);
  }, [preselectedMode]);

  useEffect(() => {
    if (preselectedProductId) {
      setProductId(preselectedProductId);
    }
  }, [preselectedProductId]);

  // Clear stale selection if product was deleted
  useEffect(() => {
    if (productId && !products.some((p) => p.id === productId)) {
      setProductId('');
    }
  }, [products, productId]);

  const selectedProduct = useMemo(
    () => products.find((p) => p.id === productId) || null,
    [products, productId],
  );

  useEffect(() => {
    if (selectedProduct) {
      setNewCost(String(selectedProduct.cost));
      setNewPrice(String(selectedProduct.price));
    } else {
      setNewCost('');
      setNewPrice('');
    }
  }, [selectedProduct]);

  const productOptions: SelectOption[] = useMemo(() => {
    const sorted = [...products].sort((a, b) => a.name.localeCompare(b.name, 'id-ID'));
    return [
      { value: '', label: '— Pilih Barang Terlebih Dahulu —' },
      ...sorted.map((p) => ({
        value: p.id,
        label: `[${p.sku}] ${p.name} (Sisa: ${formatNumber(p.stock)} ${p.unit})`,
        sku: p.sku,
        name: p.name,
        sub: `Sisa: ${formatNumber(p.stock)} ${p.unit}`,
        status: (p.stock <= 0 ? 'habis' : p.stock <= p.minStock ? 'menipis' : 'aman') as
          | 'aman'
          | 'menipis'
          | 'habis',
      })),
    ];
  }, [products]);

  const filteredHistory = useMemo(() => {
    const q = historySearch.trim().toLowerCase();
    const startTs = dateFrom ? new Date(`${dateFrom}T00:00:00`).getTime() : 0;
    const endTs = dateTo ? new Date(`${dateTo}T23:59:59.999`).getTime() : Number.MAX_SAFE_INTEGER;

    return transactions.filter((t) => {
      const matchSearch =
        !q ||
        t.productName.toLowerCase().includes(q) ||
        t.productSku.toLowerCase().includes(q) ||
        (t.note || '').toLowerCase().includes(q);
      const matchType = historyType === 'SEMUA' || t.type === historyType;
      const matchDate = t.timestamp >= startTs && t.timestamp <= endTs;
      return matchSearch && matchType && matchDate;
    });
  }, [transactions, historySearch, historyType, dateFrom, dateTo]);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!productId) {
      onToast('Silakan pilih barang terlebih dahulu', 'error');
      return;
    }
    const parsedQty = Math.round((Number(qty) || 0) * 1000) / 1000;
    if (!(parsedQty > 0)) {
      onToast('Jumlah barang harus lebih dari 0', 'error');
      return;
    }
    const parsedTs = dateTimeInput ? new Date(dateTimeInput).getTime() : Date.now();
    const validTs = Number.isFinite(parsedTs) && parsedTs > 0 ? parsedTs : Date.now();

    const parsedCost =
      mode === 'MASUK' && newCost !== ''
        ? Math.max(0, Math.round(Number(newCost) || 0))
        : undefined;
    const parsedPrice =
      mode === 'MASUK' && newPrice !== ''
        ? Math.max(0, Math.round(Number(newPrice) || 0))
        : undefined;

    const ok = onSubmitTransaction({
      productId,
      mode,
      qty: parsedQty,
      timestamp: validTs,
      note: note.trim(),
      newCost: parsedCost,
      costMode: useWeightedAvgCost ? 'average' : 'replace',
      newPrice: parsedPrice,
    });

    if (ok) {
      hapticTap(12);
      setQty('');
      setNote('');
      setUseWeightedAvgCost(false);
      // Bug fix #6: Always reset datetime-local to current time after recording transaction
      setDateTimeInput(toLocalInputDateTime(new Date()));
    }
  };

  const buildHistoryCsv = () => {
    const rows: Array<Array<unknown>> = [
      ['Tanggal & Waktu', 'SKU', 'Nama Barang', 'Jenis Mutasi', 'Jumlah', 'Satuan', 'Stok Awal', 'Stok Akhir', 'Keterangan'],
      ...filteredHistory.map((t) => [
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

  const handleDownloadHistory = () => {
    if (filteredHistory.length === 0) {
      onToast('Tidak ada riwayat mutasi untuk diekspor', 'error');
      return;
    }
    const csv = buildHistoryCsv();
    triggerFileDownload(
      csv,
      `Riwayat_Mutasi_AgroLestari_${new Date().toISOString().slice(0, 10)}.csv`,
      'text/csv;charset=utf-8',
    );
    onToast('File riwayat mutasi CSV berhasil diunduh');
  };

  const handleShareHistory = async () => {
    if (filteredHistory.length === 0) {
      onToast('Tidak ada riwayat mutasi untuk dibagikan', 'error');
      return;
    }
    const csv = buildHistoryCsv();
    const fname = `Riwayat_Mutasi_AgroLestari_${new Date().toISOString().slice(0, 10)}.csv`;
    const ok = await shareFileOnAndroid(csv, fname, 'text/csv', 'Riwayat Mutasi Stok Agro Lestari');
    if (!ok) {
      triggerFileDownload(csv, fname, 'text/csv;charset=utf-8');
      onToast('File riwayat mutasi CSV berhasil diunduh');
    }
  };

  const quickNotes =
    mode === 'MASUK'
      ? ['Pembelian dari Distributor', 'Retur Pembeli / Batal Kirim', 'Tambahan Stok Gudang']
      : [
          'Toko Fisik (Pelanggan Langsung)',
          'Pesanan Shopee / Online',
          'Pesanan Tokopedia / TikTok',
          'Barang Rusak / Kedaluwarsa',
        ];

  return (
    <section className="grid grid-cols-1 lg:grid-cols-12 gap-5">
      <div className="lg:col-span-5 bg-white rounded-2xl border border-slate-200 shadow-xs p-5 space-y-5 self-start">
        <div>
          <h2 className="text-lg sm:text-xl font-extrabold text-slate-900">Catat Pergerakan Stok</h2>
          <p className="text-xs sm:text-sm text-slate-500">
            Pilih tipe barang masuk atau keluar, lalu simpan ke buku mutasi.
          </p>
        </div>

        {/* Single unified segmented toggle (Bug fix #1) */}
        <div className="grid grid-cols-2 gap-2 p-1.5 bg-slate-100 rounded-xl">
          <button
            type="button"
            onClick={() => {
              hapticTap(6);
              setMode('MASUK');
            }}
            className={`py-2.5 min-h-[44px] rounded-lg text-sm font-bold flex items-center justify-center gap-2 transition ${
              mode === 'MASUK'
                ? 'bg-[#166534] text-white shadow-xs'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            <ArrowDownLeft className="w-4 h-4" /> Stok Masuk
          </button>
          <button
            type="button"
            onClick={() => {
              hapticTap(6);
              setMode('KELUAR');
            }}
            className={`py-2.5 min-h-[44px] rounded-lg text-sm font-bold flex items-center justify-center gap-2 transition ${
              mode === 'KELUAR'
                ? 'bg-red-700 text-white shadow-xs'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            <ArrowUpRight className="w-4 h-4" /> Stok Keluar
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label htmlFor="trx-product-select" className="block text-sm font-bold text-slate-800 mb-1.5">
              Pilih Barang *
            </label>
            <SelectSheet
              id="trx-product-select"
              label="Pilih Barang"
              value={productId}
              options={productOptions}
              onChange={setProductId}
              placeholder="— Pilih Barang Terlebih Dahulu —"
              searchable
              className="w-full px-3.5 py-3 text-base font-semibold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D]"
            />
            {selectedProduct && (
              <div className="mt-2 p-3 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between text-xs sm:text-sm">
                <span className="text-slate-600">
                  Stok di gudang: <strong className="text-slate-900">{selectedProduct.sku}</strong>
                </span>
                <span className="font-extrabold text-[#14532D] tabular-nums">
                  {formatNumber(selectedProduct.stock)} {selectedProduct.unit}
                </span>
              </div>
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label htmlFor="trx-qty" className="block text-sm font-bold text-slate-800 mb-1.5">
                Jumlah *
              </label>
              <div className="relative">
                <input
                  type="number"
                  inputMode="decimal"
                  id="trx-qty"
                  min="0.001"
                  step="any"
                  required
                  value={qty}
                  onChange={(e) => setQty(e.target.value)}
                  placeholder="0"
                  className="w-full pl-4 pr-16 py-3 text-lg font-extrabold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white tabular-nums"
                />
                <span className="absolute right-3.5 top-1/2 -translate-y-1/2 text-xs font-bold text-slate-500">
                  {selectedProduct?.unit || 'satuan'}
                </span>
              </div>
            </div>

            <div>
              <label htmlFor="trx-date-input" className="block text-sm font-bold text-slate-800 mb-1.5">
                Tanggal &amp; Jam
              </label>
              <DateTimePickerSheet
                id="trx-date-input"
                value={dateTimeInput}
                onChange={setDateTimeInput}
              />
            </div>
          </div>

          {mode === 'MASUK' && (
            <div className="p-3.5 rounded-xl bg-emerald-50/70 border border-emerald-200 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <p className="text-xs font-extrabold text-emerald-950 uppercase tracking-wide">
                  Harga Modal &amp; Harga Jual Baru
                </p>
                {selectedProduct && (
                  <span className="text-[11px] text-emerald-800 font-semibold">
                    Opsional (ubah jika harga berubah)
                  </span>
                )}
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label
                    htmlFor="trx-new-cost"
                    className="block text-xs font-bold text-emerald-950 mb-1"
                  >
                    Harga Modal Baru (Rp)
                  </label>
                  <input
                    type="number"
                    inputMode="numeric"
                    id="trx-new-cost"
                    min="0"
                    step="1"
                    disabled={!selectedProduct}
                    value={newCost}
                    onChange={(e) => setNewCost(e.target.value)}
                    placeholder="Contoh: 118000"
                    className="w-full px-3 py-2.5 min-h-[42px] text-sm font-bold bg-white border border-emerald-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 disabled:bg-slate-100 disabled:text-slate-400 tabular-nums"
                  />
                  {selectedProduct && (
                    <p className="text-[11px] text-slate-600 mt-1 tabular-nums">
                      Modal saat ini: <b>{formatRupiah(selectedProduct.cost)}</b>
                    </p>
                  )}
                </div>

                <div>
                  <label
                    htmlFor="trx-new-price"
                    className="block text-xs font-bold text-emerald-950 mb-1"
                  >
                    Harga Jual Baru (Rp)
                  </label>
                  <input
                    type="number"
                    inputMode="numeric"
                    id="trx-new-price"
                    min="0"
                    step="1"
                    disabled={!selectedProduct}
                    value={newPrice}
                    onChange={(e) => setNewPrice(e.target.value)}
                    placeholder="Contoh: 140000"
                    className="w-full px-3 py-2.5 min-h-[42px] text-sm font-bold bg-white border border-emerald-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 disabled:bg-slate-100 disabled:text-slate-400 tabular-nums"
                  />
                  {selectedProduct && (
                    <p className="text-[11px] text-slate-600 mt-1 tabular-nums">
                      Harga jual saat ini: <b>{formatRupiah(selectedProduct.price)}</b>
                    </p>
                  )}
                </div>
              </div>

              {selectedProduct && (
                <>
                  <label className="flex items-center gap-2 text-xs font-semibold text-emerald-950 cursor-pointer pt-0.5">
                    <input
                      type="checkbox"
                      checked={useWeightedAvgCost}
                      onChange={(e) => setUseWeightedAvgCost(e.target.checked)}
                      className="rounded text-[#14532D] focus:ring-[#14532D] w-4 h-4 accent-[#14532D]"
                    />
                    Hitung rata-rata harga modal (gabung stok lama + stok masuk)
                  </label>

                  {(() => {
                    const parsedNewCost =
                      newCost !== '' ? Math.max(0, Math.round(Number(newCost) || 0)) : selectedProduct.cost;
                    const parsedNewPrice =
                      newPrice !== '' ? Math.max(0, Math.round(Number(newPrice) || 0)) : selectedProduct.price;
                    const parsedQty = Math.max(0, Number(qty) || 0);
                    const finalCostPreview =
                      useWeightedAvgCost && parsedQty > 0 && parsedNewCost !== selectedProduct.cost
                        ? Math.round(
                            (Math.max(0, selectedProduct.stock) * selectedProduct.cost +
                              parsedQty * parsedNewCost) /
                              (Math.max(0, selectedProduct.stock) + parsedQty),
                          )
                        : parsedNewCost;
                    const costChanged = parsedNewCost !== selectedProduct.cost;
                    const priceChanged = parsedNewPrice !== selectedProduct.price;
                    const belowCost = parsedNewPrice < finalCostPreview;

                    return (
                      <div className="space-y-1">
                        {(costChanged || priceChanged) && (
                          <div className="text-[11px] font-semibold text-[#14532D] bg-white/80 border border-emerald-200 rounded-lg px-2.5 py-1.5 tabular-nums">
                            {costChanged && (
                              <div>
                                Modal: {formatRupiah(selectedProduct.cost)} →{' '}
                                <b>{formatRupiah(finalCostPreview)}</b>
                                {useWeightedAvgCost && parsedQty > 0 ? ' (rata-rata)' : ''}
                              </div>
                            )}
                            {priceChanged && (
                              <div>
                                Harga Jual: {formatRupiah(selectedProduct.price)} →{' '}
                                <b>{formatRupiah(parsedNewPrice)}</b>
                              </div>
                            )}
                          </div>
                        )}
                        {belowCost && (
                          <p className="text-[11px] font-bold text-amber-800 bg-amber-50 border border-amber-200 rounded-lg px-2.5 py-1.5">
                            Perhatian: Harga jual ({formatRupiah(parsedNewPrice)}) lebih rendah dari
                            harga modal ({formatRupiah(finalCostPreview)}).
                          </p>
                        )}
                      </div>
                    );
                  })()}
                </>
              )}
            </div>
          )}

          <div>
            <label htmlFor="trx-note" className="block text-sm font-bold text-slate-800 mb-1.5">
              Keterangan / Asal / Tujuan
            </label>
            <input
              type="text"
              id="trx-note"
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder={
                mode === 'MASUK'
                  ? 'Misal: Nota Supplier Tani Makmur'
                  : 'Misal: Toko Fisik / Resi Shopee'
              }
              className="w-full px-3.5 py-3 text-sm bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white"
            />
            <div className="flex flex-wrap gap-1.5 mt-2">
              {quickNotes.map((preset) => (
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
            className={`w-full py-3.5 min-h-[48px] text-white font-extrabold text-sm sm:text-base rounded-xl shadow-xs transition flex items-center justify-center gap-2 ${
              mode === 'MASUK'
                ? 'bg-[#166534] hover:bg-[#14532D]'
                : 'bg-red-700 hover:bg-red-800'
            }`}
          >
            {mode === 'MASUK' ? (
              <>
                <ArrowDownLeft className="w-5 h-5" /> Simpan Stok Masuk
              </>
            ) : (
              <>
                <ArrowUpRight className="w-5 h-5" /> Simpan Stok Keluar
              </>
            )}
          </button>
        </form>
      </div>

      <div className="lg:col-span-7 bg-white rounded-2xl border border-slate-200 shadow-xs overflow-hidden flex flex-col">
        <div className="p-4 sm:p-5 border-b border-slate-200 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="font-extrabold text-slate-900 text-base sm:text-lg flex items-center gap-2">
              <History className="w-5 h-5 text-[#14532D]" /> Buku Riwayat Mutasi Stok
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
                id="history-filter-type"
                label="Jenis Mutasi"
                value={historyType}
                options={HISTORY_TYPE_OPTIONS}
                onChange={setHistoryType}
                className="w-full px-3 py-2.5 text-xs sm:text-sm bg-slate-50 border border-slate-200 rounded-xl font-semibold text-slate-700"
              />
            </div>
            <div className="sm:col-span-4 flex items-center gap-1.5">
              <div className="flex-1 min-w-0">
                <DateRangeSheet
                  dateFrom={dateFrom}
                  dateTo={dateTo}
                  transactions={transactions}
                  onApply={(f, t) => {
                    setDateFrom(f);
                    setDateTo(t);
                  }}
                />
              </div>
              {(historySearch || historyType !== 'SEMUA' || dateFrom || dateTo) && (
                <button
                  type="button"
                  onClick={() => {
                    setHistorySearch('');
                    setHistoryType('SEMUA');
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
                <th className="py-3 px-3 text-right">Mutasi</th>
                <th className="py-3 px-4 text-right">Sisa Akhir</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 text-xs sm:text-sm">
              {filteredHistory.length === 0 ? (
                <tr>
                  <td colSpan={4} className="p-8 text-center text-slate-400">
                    Tidak ada riwayat mutasi yang cocok dengan filter.
                  </td>
                </tr>
              ) : (
                filteredHistory.map((t) => {
                  const isIn = t.type === 'MASUK';
                  const isOp = t.type === 'OPNAME';
                  const badgeClass = isIn
                    ? 'bg-emerald-100 text-emerald-800 border-emerald-200'
                    : isOp
                      ? 'bg-amber-100 text-amber-800 border-amber-200'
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
                          {t.type}
                        </span>
                        <div
                          className={`font-extrabold tabular-nums ${
                            isIn ? 'text-emerald-700' : isOp ? 'text-amber-700' : 'text-red-700'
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
