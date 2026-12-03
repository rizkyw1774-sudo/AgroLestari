import React, { useMemo } from 'react';
import {
  AlertTriangle,
  ArrowDownLeft,
  ArrowUpRight,
  Check,
  CheckCircle2,
  ClipboardCheck,
  Layers,
  Plus,
  RefreshCw,
  Trash2,
} from 'lucide-react';
import { CountUpText } from '@/src/components/CountUpText';
import {
  formatDateTime,
  formatNumber,
  formatRupiah,
  getStockStatus,
} from '@/src/lib/format';
import { CORE_CATEGORIES } from '@/src/lib/seed';
import { Product, StockTransaction, SyncReminder, TabId } from '@/src/types/inventory';

interface DashboardViewProps {
  products: Product[];
  transactions: StockTransaction[];
  reminders: SyncReminder[];
  onNavigateTab: (tab: TabId) => void;
  onFilterKatalogRestock: () => void;
  onQuickRestock: (productId: string) => void;
  onOpenReminderModal: () => void;
  onToggleReminder: (id: string) => void;
  onDeleteReminder: (id: string) => void;
}

export const DashboardView: React.FC<DashboardViewProps> = ({
  products,
  transactions,
  reminders,
  onNavigateTab,
  onFilterKatalogRestock,
  onQuickRestock,
  onOpenReminderModal,
  onToggleReminder,
  onDeleteReminder,
}) => {
  const stats = useMemo(() => {
    let totalCost = 0;
    let totalSell = 0;
    const lowStockList: Product[] = [];

    for (const p of products) {
      const s = Number(p.stock) || 0;
      const c = Number(p.cost) || 0;
      const pr = Number(p.price) || 0;
      totalCost += s * c;
      totalSell += s * pr;
      if (s <= (Number(p.minStock) || 0)) {
        lowStockList.push(p);
      }
    }

    lowStockList.sort((a, b) => Number(a.stock) - Number(b.stock));

    const profit = totalSell - totalCost;
    const margin = totalSell > 0 ? Math.round((profit / totalSell) * 100) : 0;

    return { totalCost, totalSell, profit, margin, lowStockList };
  }, [products]);

  const categoryBreakdown = useMemo(() => {
    const map = new Map<string, { val: number; count: number; qtySum: number }>();
    for (const core of CORE_CATEGORIES) {
      map.set(core, { val: 0, count: 0, qtySum: 0 });
    }
    for (const p of products) {
      const cat = p.category?.trim() || 'Lainnya';
      const entry = map.get(cat) || { val: 0, count: 0, qtySum: 0 };
      entry.val += (Number(p.stock) || 0) * (Number(p.cost) || 0);
      entry.count += 1;
      entry.qtySum += Math.max(0, Number(p.stock) || 0);
      map.set(cat, entry);
    }

    const list = Array.from(map.entries()).map(([cat, info]) => ({
      cat,
      ...info,
    }));

    // Keep core categories + non-empty categories, sorted by value desc
    return list
      .filter((item) => item.count > 0 || CORE_CATEGORIES.includes(item.cat))
      .sort((a, b) => b.val - a.val);
  }, [products]);

  const recentTransactions = useMemo(() => transactions.slice(0, 5), [transactions]);

  return (
    <section className="space-y-5">
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-xs min-w-0 flex flex-col justify-between gap-2">
          <div>
            <p className="text-[11px] font-bold text-slate-500 uppercase tracking-wider leading-snug">
              Total Nilai Aset (Modal)
            </p>
            <p className="mt-2 font-extrabold text-slate-900 tabular-nums">
              <CountUpText value={stats.totalCost} mode="rupiah" />
            </p>
          </div>
          <p className="text-xs text-slate-500 leading-snug">
            Total modal barang yang ada di gudang
          </p>
        </div>

        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-xs min-w-0 flex flex-col justify-between gap-2">
          <div>
            <p className="text-[11px] font-bold text-slate-500 uppercase tracking-wider leading-snug">
              Perkiraan Omset (Jika Terjual)
            </p>
            <p className="mt-2 font-extrabold text-[#14532D] tabular-nums">
              <CountUpText value={stats.totalSell} mode="rupiah" />
            </p>
          </div>
          <p className="text-xs text-slate-500 leading-snug">
            Berdasarkan harga jual toko saat ini
          </p>
        </div>

        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-xs min-w-0 flex flex-col justify-between gap-2">
          <div>
            <p className="text-[11px] font-bold text-slate-500 uppercase tracking-wider leading-snug">
              Estimasi Laba Kotor
            </p>
            <p
              className={`mt-2 font-extrabold tabular-nums ${
                stats.profit < 0 ? 'text-red-700' : 'text-emerald-700'
              }`}
            >
              <CountUpText value={stats.profit} mode="rupiah" />
            </p>
          </div>
          <p className="text-xs text-slate-600 leading-snug">
            Potensi margin{' '}
            <span
              className={`font-bold tabular-nums ${
                stats.margin < 0 ? 'text-red-700' : 'text-[#14532D]'
              }`}
            >
              {stats.margin}%
            </span>
          </p>
        </div>

        <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-xs min-w-0 flex flex-col justify-between gap-2">
          <div>
            <p className="text-[11px] font-bold text-slate-500 uppercase tracking-wider leading-snug">
              Jenis Barang Aktif
            </p>
            <p className="mt-2 font-extrabold text-slate-900 tabular-nums">
              <CountUpText value={products.length} mode="sku" />
            </p>
          </div>
          <div className="pt-0.5">
            {stats.lowStockList.length > 0 ? (
              <button
                type="button"
                onClick={onFilterKatalogRestock}
                className="inline-flex items-center gap-1.5 text-xs font-bold text-red-700 bg-red-50 hover:bg-red-100 border border-red-200 px-3 py-1.5 min-h-[34px] rounded-xl transition"
              >
                <AlertTriangle className="w-3.5 h-3.5 shrink-0" />
                {stats.lowStockList.length} Barang Perlu Restok
              </button>
            ) : (
              <span className="inline-flex items-center gap-1.5 text-xs font-bold text-emerald-700 bg-emerald-50 border border-emerald-200 px-3 py-1.5 rounded-xl">
                <CheckCircle2 className="w-3.5 h-3.5 shrink-0" /> Semua Stok Aman
              </span>
            )}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
        <div className="lg:col-span-2 bg-white rounded-2xl border border-slate-200 shadow-xs overflow-hidden">
          <div className="px-4 sm:px-5 py-4 border-b border-slate-100 flex items-center justify-between gap-2 bg-amber-50/40">
            <div className="flex items-center gap-2 min-w-0">
              <AlertTriangle className="w-5 h-5 text-amber-600 shrink-0" />
              <h2 className="font-bold text-sm sm:text-base text-slate-900 truncate">
                Perhatian: Stok Menipis &amp; Habis
              </h2>
            </div>
            <button
              type="button"
              onClick={onFilterKatalogRestock}
              className="text-xs font-bold text-[#14532D] hover:underline shrink-0 py-1 px-2"
            >
              Lihat Semua →
            </button>
          </div>
          <div className="divide-y divide-slate-100">
            {stats.lowStockList.length === 0 ? (
              <div className="p-8 text-center text-slate-500 text-sm">
                Bagus! Tidak ada barang yang menipis atau habis saat ini.
              </div>
            ) : (
              stats.lowStockList.map((p) => {
                const st = getStockStatus(p);
                return (
                  <div
                    key={p.id}
                    className="px-4 sm:px-5 py-3.5 flex items-center justify-between gap-3 hover:bg-slate-50 transition"
                  >
                    <div className="min-w-0">
                      <div className="flex flex-wrap items-center gap-1.5">
                        <span className="text-xs font-mono font-bold text-slate-500">{p.sku}</span>
                        <span className="text-slate-300">·</span>
                        <span
                          className={`text-[11px] font-bold px-2 py-0.5 rounded-md border ${st.badgeClass}`}
                        >
                          {st.label}
                        </span>
                      </div>
                      <p className="font-bold text-slate-900 text-sm sm:text-base truncate mt-0.5">
                        {p.name}
                      </p>
                      <p className="text-xs text-slate-500 mt-0.5">
                        Sisa:{' '}
                        <span className="font-bold text-red-700 tabular-nums">
                          {formatNumber(p.stock)} {p.unit}
                        </span>{' '}
                        · Batas min: {formatNumber(p.minStock)} {p.unit}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => onQuickRestock(p.id)}
                      className="shrink-0 px-3.5 py-2.5 min-h-[44px] bg-[#14532D] hover:bg-[#166534] text-white text-xs font-bold rounded-xl transition flex items-center gap-1"
                    >
                      <Plus className="w-3.5 h-3.5" /> Restok
                    </button>
                  </div>
                );
              })
            )}
          </div>
        </div>

        <div className="bg-white rounded-2xl border border-slate-200 shadow-xs overflow-hidden flex flex-col">
          <div className="px-4 sm:px-5 py-4 border-b border-slate-100 flex items-center justify-between gap-2">
            <h2 className="font-bold text-sm sm:text-base text-slate-900 flex items-center gap-2 min-w-0">
              <Layers className="w-4 h-4 text-[#14532D] shrink-0" />
              <span className="truncate">Sebaran Nilai per Kategori</span>
            </h2>
          </div>
          <div className="p-4 sm:p-5 space-y-3.5 flex-1">
            {categoryBreakdown.length === 0 ? (
              <p className="text-sm text-slate-400 text-center py-6">Belum ada data kategori.</p>
            ) : (
              categoryBreakdown.map((item) => {
                const pct =
                  stats.totalCost > 0
                    ? Math.max(0, Math.min(100, Math.round((item.val / stats.totalCost) * 100)))
                    : 0;
                return (
                  <div key={item.cat}>
                    <div className="flex justify-between items-baseline text-xs mb-1 gap-2">
                      <span className="font-bold text-slate-800 truncate">
                        {item.cat}{' '}
                        <span className="text-slate-400 font-normal">({item.count} brg)</span>
                      </span>
                      <span className="font-bold text-slate-900 shrink-0 tabular-nums">
                        {formatRupiah(item.val)}
                      </span>
                    </div>
                    <div className="w-full h-2.5 bg-slate-100 rounded-full overflow-hidden">
                      <div
                        className="h-full bg-[#166534] rounded-full transition-all duration-300"
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        <div className="bg-white rounded-2xl border border-slate-200 shadow-xs overflow-hidden">
          <div className="px-4 sm:px-5 py-4 border-b border-slate-100 flex items-center justify-between gap-2 bg-emerald-50/40">
            <div className="flex items-center gap-2 min-w-0">
              <RefreshCw className="w-4 h-4 text-[#14532D] shrink-0" />
              <h2 className="font-bold text-sm sm:text-base text-slate-900 truncate">
                Catatan Sinkronisasi Toko Fisik &amp; Online
              </h2>
            </div>
            <button
              type="button"
              onClick={onOpenReminderModal}
              className="text-xs font-bold bg-[#14532D] text-white px-3.5 py-2 min-h-[36px] rounded-xl hover:bg-[#166534] transition shrink-0"
            >
              + Pengingat
            </button>
          </div>
          <div className="p-4 space-y-2.5">
            {reminders.length === 0 ? (
              <p className="text-center text-slate-400 text-xs py-4">
                Belum ada catatan pengingat sinkronisasi.
              </p>
            ) : (
              reminders.map((r) => (
                <div
                  key={r.id}
                  className={`flex items-start justify-between gap-3 p-3 rounded-xl border ${
                    r.done ? 'bg-slate-50 border-slate-200 opacity-65' : 'bg-white border-slate-200'
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => onToggleReminder(r.id)}
                    className="flex items-start gap-2.5 text-left flex-1 min-h-[28px]"
                  >
                    <span
                      className={`mt-0.5 w-5 h-5 rounded-md border flex items-center justify-center shrink-0 ${
                        r.done
                          ? 'bg-[#14532D] border-[#14532D] text-white'
                          : 'border-slate-300 bg-white'
                      }`}
                    >
                      {r.done && <Check className="w-3.5 h-3.5" strokeWidth={3} />}
                    </span>
                    <span
                      className={`text-sm leading-snug ${
                        r.done ? 'line-through text-slate-500' : 'text-slate-800 font-medium'
                      }`}
                    >
                      {r.text}
                    </span>
                  </button>
                  <button
                    type="button"
                    onClick={() => onDeleteReminder(r.id)}
                    className="text-slate-400 hover:text-red-600 p-1.5 rounded-lg min-w-[36px] min-h-[36px] flex items-center justify-center shrink-0"
                    title="Hapus catatan"
                    aria-label="Hapus catatan pengingat"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))
            )}
          </div>
        </div>

        <div className="bg-white rounded-2xl border border-slate-200 shadow-xs overflow-hidden">
          <div className="px-4 sm:px-5 py-4 border-b border-slate-100 flex items-center justify-between gap-2">
            <h2 className="font-bold text-sm sm:text-base text-slate-900">5 Mutasi Stok Terbaru</h2>
            <button
              type="button"
              onClick={() => onNavigateTab('transaksi')}
              className="text-xs font-bold text-[#14532D] hover:underline py-1 px-2"
            >
              Riwayat Lengkap →
            </button>
          </div>
          <div className="divide-y divide-slate-100">
            {recentTransactions.length === 0 ? (
              <div className="p-8 text-center text-slate-500 text-sm">
                Belum ada riwayat transaksi.
              </div>
            ) : (
              recentTransactions.map((t) => {
                const isIn = t.type === 'MASUK';
                const isOp = t.type === 'OPNAME';
                const iconClass = isIn
                  ? 'bg-emerald-100 text-emerald-700'
                  : isOp
                    ? 'bg-amber-100 text-amber-700'
                    : 'bg-red-100 text-red-700';
                const qtySign = t.qty > 0 ? '+' : '';
                return (
                  <div
                    key={t.id}
                    className="px-4 sm:px-5 py-3 flex items-center justify-between gap-3"
                  >
                    <div className="flex items-center gap-3 min-w-0">
                      <div className={`p-2 rounded-xl shrink-0 ${iconClass}`}>
                        {isIn ? (
                          <ArrowDownLeft className="w-4 h-4" />
                        ) : isOp ? (
                          <ClipboardCheck className="w-4 h-4" />
                        ) : (
                          <ArrowUpRight className="w-4 h-4" />
                        )}
                      </div>
                      <div className="min-w-0">
                        <p className="font-bold text-sm text-slate-900 truncate">{t.productName}</p>
                        <p className="text-xs text-slate-500 truncate">
                          {formatDateTime(t.timestamp)} · {t.note || '-'}
                        </p>
                      </div>
                    </div>
                    <div className="text-right shrink-0">
                      <p
                        className={`font-extrabold text-sm tabular-nums ${
                          isIn ? 'text-emerald-700' : isOp ? 'text-amber-700' : 'text-red-700'
                        }`}
                      >
                        {qtySign}
                        {formatNumber(t.qty)} {t.unit}
                      </p>
                      <p className="text-[11px] text-slate-500 tabular-nums">
                        Sisa: {formatNumber(t.newStock)}
                      </p>
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </div>
      </div>
    </section>
  );
};
