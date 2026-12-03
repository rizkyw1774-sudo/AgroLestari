import React, { useMemo } from 'react';
import {
  ArrowUpDown,
  Edit3,
  MapPin,
  PackageOpen,
  Plus,
  Search,
  Trash2,
  X,
} from 'lucide-react';
import { SelectSheet, SelectOption } from '@/src/components/SelectSheet';
import { formatNumber, formatRupiah, getStockStatus } from '@/src/lib/format';
import { Product } from '@/src/types/inventory';

export type KatalogStatusFilter = 'SEMUA' | 'PERLU_RESTOK' | 'AMAN' | 'MENIPIS' | 'HABIS';

interface KatalogViewProps {
  products: Product[];
  categories: string[];
  search: string;
  categoryFilter: string;
  statusFilter: KatalogStatusFilter;
  onSearchChange: (val: string) => void;
  onCategoryChange: (val: string) => void;
  onStatusChange: (val: KatalogStatusFilter) => void;
  onResetFilters: () => void;
  onAddProduct: () => void;
  onEditProduct: (product: Product) => void;
  onDeleteProduct: (product: Product) => void;
  onQuickTransaction: (productId: string) => void;
}

const STATUS_OPTIONS: SelectOption[] = [
  { value: 'SEMUA', label: 'Semua Status Stok' },
  { value: 'PERLU_RESTOK', label: 'Perlu Restok (Menipis & Habis)' },
  { value: 'AMAN', label: 'Stok Aman' },
  { value: 'MENIPIS', label: 'Stok Menipis' },
  { value: 'HABIS', label: 'Stok Habis / Minus' },
];

export const KatalogView: React.FC<KatalogViewProps> = ({
  products,
  categories,
  search,
  categoryFilter,
  statusFilter,
  onSearchChange,
  onCategoryChange,
  onStatusChange,
  onResetFilters,
  onAddProduct,
  onEditProduct,
  onDeleteProduct,
  onQuickTransaction,
}) => {
  const filteredProducts = useMemo(() => {
    const q = search.trim().toLowerCase();
    return products
      .filter((p) => {
        const matchSearch =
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
          (statusFilter === 'PERLU_RESTOK'
            ? st.code === 'MENIPIS' || st.code === 'HABIS'
            : st.code === statusFilter);
        return matchSearch && matchCat && matchStatus;
      })
      .sort((a, b) => a.name.localeCompare(b.name, 'id-ID'));
  }, [products, search, categoryFilter, statusFilter]);

  const hasFilter = search.trim() !== '' || categoryFilter !== 'SEMUA' || statusFilter !== 'SEMUA';

  return (
    <section className="space-y-4">
      <div className="bg-white rounded-2xl p-4 sm:p-5 border border-slate-200 shadow-xs space-y-4">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-3">
          <div>
            <h2 className="text-lg sm:text-xl font-extrabold text-slate-900">
              Katalog &amp; Master Barang Gudang
            </h2>
            <p className="text-xs sm:text-sm text-slate-500">
              Kelola stok fisik, harga modal &amp; jual, serta lokasi rak penyimpanan.
            </p>
          </div>
          <button
            type="button"
            onClick={onAddProduct}
            className="w-full md:w-auto px-5 py-3 min-h-[44px] bg-[#166534] hover:bg-[#14532D] text-white font-bold text-sm rounded-xl shadow-xs transition flex items-center justify-center gap-2 shrink-0"
          >
            <Plus className="w-4 h-4" /> Tambah Barang Baru
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-12 gap-3 pt-1">
          <div className="md:col-span-6 relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="search"
              value={search}
              onChange={(e) => onSearchChange(e.target.value)}
              placeholder="Cari nama barang, SKU, atau lokasi rak..."
              className="w-full pl-10 pr-4 py-2.5 min-h-[44px] text-sm bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white transition"
            />
          </div>

          <div className="md:col-span-6 flex flex-wrap items-center gap-2">
            <div className="flex-1 min-w-[180px]">
              <SelectSheet
                id="filter-status"
                label="Filter Status Stok"
                value={statusFilter}
                options={STATUS_OPTIONS}
                onChange={(val) => onStatusChange(val as KatalogStatusFilter)}
                className="w-full px-3.5 py-2.5 text-sm bg-slate-50 border border-slate-200 rounded-xl font-semibold text-slate-700 focus:outline-none focus:ring-2 focus:ring-[#14532D]/25"
              />
            </div>
            <div className="text-xs font-semibold text-slate-500 px-2 shrink-0">
              Menampilkan{' '}
              <span className="font-bold text-slate-900 tabular-nums">
                {filteredProducts.length}
              </span>{' '}
              barang
            </div>
          </div>
        </div>

        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 -mx-1 px-1">
          <button
            type="button"
            onClick={() => onCategoryChange('SEMUA')}
            className={`px-3.5 py-2 min-h-[38px] text-xs font-bold rounded-xl border whitespace-nowrap transition ${
              categoryFilter === 'SEMUA'
                ? 'bg-[#14532D] text-white border-[#14532D]'
                : 'bg-slate-50 text-slate-600 border-slate-200 hover:bg-slate-100'
            }`}
          >
            Semua Kategori
          </button>
          {categories.map((cat) => {
            const active = categoryFilter.toLowerCase() === cat.toLowerCase();
            return (
              <button
                key={cat}
                type="button"
                onClick={() => onCategoryChange(cat)}
                className={`px-3.5 py-2 min-h-[38px] text-xs font-bold rounded-xl border whitespace-nowrap transition ${
                  active
                    ? 'bg-[#14532D] text-white border-[#14532D]'
                    : 'bg-slate-50 text-slate-600 border-slate-200 hover:bg-slate-100'
                }`}
              >
                {cat}
              </button>
            );
          })}
          {hasFilter && (
            <button
              type="button"
              onClick={onResetFilters}
              className="px-3 py-2 min-h-[38px] text-xs font-bold text-red-700 bg-red-50 border border-red-200 rounded-xl whitespace-nowrap flex items-center gap-1"
            >
              <X className="w-3.5 h-3.5" /> Reset
            </button>
          )}
        </div>
      </div>

      {filteredProducts.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-10 text-center shadow-xs">
          <PackageOpen className="w-12 h-12 text-slate-300 mx-auto mb-3" />
          <p className="text-slate-700 font-bold text-base">
            Tidak ada barang yang cocok dengan pencarian Anda.
          </p>
          <p className="text-slate-500 text-xs mt-1">
            Coba ubah kata kunci pencarian atau reset filter kategori &amp; status.
          </p>
          {hasFilter && (
            <button
              type="button"
              onClick={onResetFilters}
              className="mt-4 px-4 py-2.5 min-h-[42px] bg-slate-100 hover:bg-slate-200 text-slate-800 text-xs font-bold rounded-xl transition"
            >
              Tampilkan Semua Barang
            </button>
          )}
        </div>
      ) : (
        <>
          <div className="hidden md:block bg-white rounded-2xl border border-slate-200 shadow-xs overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-bold text-slate-500 uppercase tracking-wider">
                    <th className="py-3.5 px-4">Barang &amp; SKU</th>
                    <th className="py-3.5 px-3">Kategori</th>
                    <th className="py-3.5 px-3 text-right">Harga Modal</th>
                    <th className="py-3.5 px-3 text-right">Harga Jual</th>
                    <th className="py-3.5 px-3 text-right">Stok Fisik</th>
                    <th className="py-3.5 px-3 text-center">Status</th>
                    <th className="py-3.5 px-4 text-right">Aksi</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 text-sm">
                  {filteredProducts.map((p) => {
                    const st = getStockStatus(p);
                    return (
                      <tr key={p.id} className="hover:bg-slate-50/80 transition">
                        <td className="py-3.5 px-4">
                          <div className="font-mono text-xs font-bold text-slate-500">{p.sku}</div>
                          <div className="font-bold text-slate-900 text-[15px] mt-0.5">{p.name}</div>
                          {p.location && (
                            <div className="text-xs text-slate-500 flex items-center gap-1 mt-0.5">
                              <MapPin className="w-3 h-3 shrink-0" /> {p.location}
                            </div>
                          )}
                        </td>
                        <td className="py-3.5 px-3 text-xs font-semibold text-slate-700">
                          {p.category}
                        </td>
                        <td className="py-3.5 px-3 text-right text-slate-600 tabular-nums">
                          {formatRupiah(p.cost)}
                        </td>
                        <td className="py-3.5 px-3 text-right font-bold text-slate-900 tabular-nums">
                          {formatRupiah(p.price)}
                        </td>
                        <td className="py-3.5 px-3 text-right">
                          <span className="font-extrabold text-base text-slate-900 tabular-nums">
                            {formatNumber(p.stock)}
                          </span>{' '}
                          <span className="text-xs text-slate-500">{p.unit}</span>
                          <div className="text-[11px] text-slate-400 tabular-nums">
                            Min: {formatNumber(p.minStock)}
                          </div>
                        </td>
                        <td className="py-3.5 px-3 text-center">
                          <span
                            className={`inline-block px-2.5 py-1 text-xs font-bold rounded-md border ${st.badgeClass}`}
                          >
                            {st.label}
                          </span>
                        </td>
                        <td className="py-3.5 px-4 text-right">
                          <div className="flex items-center justify-end gap-1.5">
                            <button
                              type="button"
                              onClick={() => onQuickTransaction(p.id)}
                              className="px-3 py-1.5 min-h-[36px] bg-emerald-50 hover:bg-emerald-100 text-[#14532D] border border-emerald-200 rounded-lg text-xs font-bold transition"
                              title="Catat Stok Masuk/Keluar"
                            >
                              Catat Stok
                            </button>
                            <button
                              type="button"
                              onClick={() => onEditProduct(p)}
                              className="p-2 min-w-[36px] min-h-[36px] text-slate-600 hover:bg-slate-100 rounded-lg transition flex items-center justify-center"
                              title="Edit Barang"
                              aria-label={`Edit ${p.name}`}
                            >
                              <Edit3 className="w-4 h-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() => onDeleteProduct(p)}
                              className="p-2 min-w-[36px] min-h-[36px] text-red-500 hover:bg-red-50 rounded-lg transition flex items-center justify-center"
                              title="Hapus Barang"
                              aria-label={`Hapus ${p.name}`}
                            >
                              <Trash2 className="w-4 h-4" />
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>

          <div className="md:hidden space-y-3">
            {filteredProducts.map((p) => {
              const st = getStockStatus(p);
              return (
                <div
                  key={p.id}
                  className="bg-white rounded-2xl p-4 border border-slate-200 shadow-xs space-y-3"
                >
                  <div className="flex items-start justify-between gap-2.5">
                    <div className="min-w-0">
                      <div className="text-xs font-mono font-bold text-slate-500">
                        {p.sku} <span className="font-sans font-normal text-slate-300">·</span>{' '}
                        <span className="font-sans font-semibold text-slate-600">{p.category}</span>
                      </div>
                      <h3 className="font-extrabold text-slate-900 text-base leading-snug mt-0.5">
                        {p.name}
                      </h3>
                      {p.location && (
                        <p className="text-xs text-slate-500 flex items-center gap-1 mt-1">
                          <MapPin className="w-3.5 h-3.5 shrink-0" /> {p.location}
                        </p>
                      )}
                    </div>
                    <span
                      className={`shrink-0 px-2.5 py-1 text-xs font-bold rounded-md border ${st.badgeClass}`}
                    >
                      {st.label}
                    </span>
                  </div>

                  <div className="grid grid-cols-3 gap-2 pt-2.5 border-t border-slate-100 text-xs">
                    <div>
                      <p className="text-slate-400">Modal</p>
                      <p className="font-bold text-slate-700 tabular-nums mt-0.5">
                        {formatRupiah(p.cost)}
                      </p>
                    </div>
                    <div>
                      <p className="text-slate-400">Jual</p>
                      <p className="font-bold text-slate-900 tabular-nums mt-0.5">
                        {formatRupiah(p.price)}
                      </p>
                    </div>
                    <div className="text-right">
                      <p className="text-slate-400">Stok (Min {formatNumber(p.minStock)})</p>
                      <p className="font-extrabold text-sm text-[#14532D] tabular-nums mt-0.5">
                        {formatNumber(p.stock)} {p.unit}
                      </p>
                    </div>
                  </div>

                  <div className="flex gap-2 pt-1">
                    <button
                      type="button"
                      onClick={() => onQuickTransaction(p.id)}
                      className="flex-1 min-h-[44px] py-2.5 px-3 bg-[#14532D] hover:bg-[#166534] text-white text-xs font-bold rounded-xl flex items-center justify-center gap-1.5 transition"
                    >
                      <ArrowUpDown className="w-3.5 h-3.5" /> Catat Stok
                    </button>
                    <button
                      type="button"
                      onClick={() => onEditProduct(p)}
                      className="min-h-[44px] px-4 py-2.5 bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold rounded-xl transition flex items-center justify-center"
                      aria-label={`Edit ${p.name}`}
                    >
                      Edit
                    </button>
                    <button
                      type="button"
                      onClick={() => onDeleteProduct(p)}
                      className="min-h-[44px] min-w-[44px] px-3 py-2.5 bg-red-50 hover:bg-red-100 text-red-600 rounded-xl transition flex items-center justify-center"
                      aria-label={`Hapus ${p.name}`}
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        </>
      )}
    </section>
  );
};
