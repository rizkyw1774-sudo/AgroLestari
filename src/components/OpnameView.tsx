import React, { useEffect, useMemo, useState } from 'react';
import { ClipboardCheck, Info, Save } from 'lucide-react';
import { SelectSheet, SelectOption } from '@/src/components/SelectSheet';
import { formatDateTime, formatNumber, hapticTap } from '@/src/lib/format';
import { Product, StockTransaction } from '@/src/types/inventory';

interface OpnameViewProps {
  products: Product[];
  transactions: StockTransaction[];
  onConfirmOpname: (payload: {
    productId: string;
    actualStock: number;
    reason: string;
    note: string;
  }) => Promise<boolean>;
  onToast: (msg: string, type?: 'success' | 'error' | 'warning') => void;
}

const REASON_OPTIONS: SelectOption[] = [
  { value: 'Penyesuaian Hitung Fisik Rutin', label: 'Penyesuaian Hitung Fisik Rutin' },
  { value: 'Salah Catat / Terlewat Saat Ramai', label: 'Salah Catat / Terlewat Saat Ramai' },
  { value: 'Susut / Kemasan Bocor / Rusak', label: 'Susut / Kemasan Bocor / Rusak' },
  { value: 'Lainnya', label: 'Lainnya' },
];

export const OpnameView: React.FC<OpnameViewProps> = ({
  products,
  transactions,
  onConfirmOpname,
  onToast,
}) => {
  const [productId, setProductId] = useState('');
  const [actualStock, setActualStock] = useState('');
  const [reason, setReason] = useState('Penyesuaian Hitung Fisik Rutin');
  const [note, setNote] = useState('');

  // Bug fix #19: Reset selection if selected product was deleted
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
      { value: '', label: '— Pilih Barang yang Dihitung Fisik —' },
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

  const opnameHistory = useMemo(
    () => transactions.filter((t) => t.type === 'OPNAME').slice(0, 15),
    [transactions],
  );

  const parsedActual = actualStock === '' ? null : Math.round((Number(actualStock) || 0) * 1000) / 1000;
  const diff =
    selectedProduct && parsedActual !== null
      ? Math.round((parsedActual - selectedProduct.stock) * 1000) / 1000
      : null;

  const handleSelectProduct = (val: string) => {
    setProductId(val);
    const prod = products.find((p) => p.id === val);
    setActualStock(prod ? String(prod.stock) : '');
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
    hapticTap(10);
    const committed = await onConfirmOpname({
      productId: selectedProduct.id,
      actualStock: parsedActual,
      reason,
      note: note.trim(),
    });
    if (committed) {
      setNote('');
      setActualStock(String(parsedActual));
    }
  };

  return (
    <section className="max-w-4xl mx-auto space-y-5">
      <div className="bg-amber-50/70 border border-amber-200 rounded-2xl p-4 sm:p-5 flex items-start gap-3">
        <Info className="w-5 h-5 text-amber-700 shrink-0 mt-0.5" />
        <div className="text-xs sm:text-sm text-amber-950 leading-relaxed">
          <p className="font-bold">Apa fungsi Cek Fisik / Stok Opname?</p>
          <p className="mt-1">
            Gunakan menu ini bila jumlah barang nyata di rak gudang berbeda dengan catatan aplikasi.
            Aplikasi otomatis mencatat selisihnya dan menyeimbangkan stok sistem agar sinkron kembali
            untuk toko fisik maupun online.
          </p>
        </div>
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 shadow-xs p-5 space-y-5">
        <h2 className="text-lg sm:text-xl font-extrabold text-slate-900">
          Penyesuaian Stok Fisik (Opname)
        </h2>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label htmlFor="opname-product" className="block text-sm font-bold text-slate-800 mb-1.5">
              Pilih Barang yang Dicek *
            </label>
            <SelectSheet
              id="opname-product"
              label="Pilih Barang"
              value={productId}
              options={productOptions}
              onChange={handleSelectProduct}
              placeholder="— Pilih Barang yang Dihitung Fisik —"
              searchable
              className="w-full px-4 py-3 text-base font-semibold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25"
            />
          </div>

          {selectedProduct && (
            <>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-1">
                <div className="p-4 rounded-xl bg-slate-50 border border-slate-200">
                  <p className="text-xs font-bold text-slate-500 uppercase">
                    Stok di Catatan Sistem
                  </p>
                  <p className="text-2xl font-extrabold text-slate-900 mt-1 tabular-nums">
                    {formatNumber(selectedProduct.stock)} {selectedProduct.unit}
                  </p>
                </div>

                <div>
                  <label
                    htmlFor="opname-actual"
                    className="block text-sm font-bold text-slate-800 mb-1.5"
                  >
                    Jumlah Fisik Nyata di Rak *
                  </label>
                  <input
                    type="number"
                    inputMode="decimal"
                    id="opname-actual"
                    min="0"
                    step="any"
                    required
                    value={actualStock}
                    onChange={(e) => setActualStock(e.target.value)}
                    className="w-full px-4 py-3 text-xl font-extrabold bg-white border-2 border-[#14532D] rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 tabular-nums"
                  />
                </div>
              </div>

              {diff !== null && (
                <div
                  className={`p-3.5 rounded-xl border text-sm font-bold flex items-center justify-between ${
                    diff === 0
                      ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
                      : diff > 0
                        ? 'bg-emerald-50 border-emerald-200 text-emerald-800'
                        : 'bg-red-50 border-red-200 text-red-800'
                  }`}
                >
                  <span>Selisih Stok</span>
                  <span className="tabular-nums">
                    {diff === 0
                      ? 'Cocok (Selisih 0 — tidak ada penyesuaian)'
                      : `${diff > 0 ? '+' : ''}${formatNumber(diff)} ${selectedProduct.unit} (${
                          diff > 0 ? 'Fisik Lebih Banyak' : 'Fisik Lebih Sedikit'
                        })`}
                  </span>
                </div>
              )}
            </>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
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
                className="w-full px-3.5 py-2.5 text-sm font-semibold bg-slate-50 border border-slate-300 rounded-xl"
              />
            </div>

            <div>
              <label htmlFor="opname-note" className="block text-sm font-bold text-slate-800 mb-1.5">
                Catatan Tambahan (Opsional)
              </label>
              <input
                type="text"
                id="opname-note"
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="Misal: Ditemukan 1 sak di rak belakang"
                className="w-full px-3.5 py-2.5 min-h-[44px] text-sm bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:bg-white"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={!selectedProduct}
            className="w-full sm:w-auto px-6 py-3.5 min-h-[48px] bg-[#14532D] hover:bg-[#166534] disabled:opacity-50 text-white font-extrabold text-sm rounded-xl shadow-xs transition flex items-center justify-center gap-2"
          >
            <Save className="w-4 h-4" /> Simpan Penyesuaian Stok Fisik
          </button>
        </form>
      </div>

      <div className="bg-white rounded-2xl border border-slate-200 shadow-xs overflow-hidden">
        <div className="px-5 py-4 border-b border-slate-200 flex items-center gap-2">
          <ClipboardCheck className="w-5 h-5 text-[#14532D]" />
          <h3 className="font-bold text-slate-900">Riwayat Penyesuaian Stok (Opname)</h3>
        </div>
        <div className="divide-y divide-slate-100">
          {opnameHistory.length === 0 ? (
            <div className="p-8 text-center text-slate-400 text-sm">
              Belum ada riwayat cek fisik opname.
            </div>
          ) : (
            opnameHistory.map((t) => (
              <div
                key={t.id}
                className="px-5 py-3.5 flex items-center justify-between gap-3"
              >
                <div className="min-w-0">
                  <p className="font-bold text-sm text-slate-900 truncate">
                    [{t.productSku}] {t.productName}
                  </p>
                  <p className="text-xs text-slate-500 mt-0.5">
                    {formatDateTime(t.timestamp)} · {t.note || '-'}
                  </p>
                </div>
                <div className="text-right shrink-0 tabular-nums">
                  <p className="text-xs text-slate-500">
                    {formatNumber(t.prevStock)} →{' '}
                    <span className="font-bold text-slate-900">{formatNumber(t.newStock)}</span>{' '}
                    {t.unit}
                  </p>
                  <p
                    className={`text-xs font-extrabold ${
                      t.qty >= 0 ? 'text-emerald-700' : 'text-red-700'
                    }`}
                  >
                    Selisih: {t.qty >= 0 ? '+' : ''}
                    {formatNumber(t.qty)}
                  </p>
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </section>
  );
};
