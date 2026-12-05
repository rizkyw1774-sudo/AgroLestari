import React, { useEffect, useMemo, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { AlertTriangle, X } from 'lucide-react';
import { SelectSheet, SelectOption } from '@/src/components/SelectSheet';
import { useAndroidBack } from '@/src/hooks/useAndroidBack';
import { AgroSku } from '@/src/lib/sku';
import { formatRupiah, hapticTap } from '@/src/lib/format';
import { Product } from '@/src/types/inventory';

interface ProductModalProps {
  open: boolean;
  editingProduct: Product | null;
  products: Product[];
  categories: string[];
  units: string[];
  onClose: () => void;
  onSave: (data: Omit<Product, 'id'>, existingId?: string) => void;
  onToast: (msg: string, type?: 'success' | 'error' | 'warning') => void;
}

export const ProductModal: React.FC<ProductModalProps> = ({
  open,
  editingProduct,
  products,
  categories,
  units,
  onClose,
  onSave,
  onToast,
}) => {
  const [sku, setSku] = useState('');
  const [skuIsAuto, setSkuIsAuto] = useState(false);
  const [name, setName] = useState('');
  const [category, setCategory] = useState('');
  const [customCategory, setCustomCategory] = useState('');
  const [unit, setUnit] = useState('');
  const [customUnit, setCustomUnit] = useState('');
  const [cost, setCost] = useState('');
  const [price, setPrice] = useState('');
  const [stock, setStock] = useState('');
  const [minStock, setMinStock] = useState('');
  const [location, setLocation] = useState('');

  useAndroidBack(open, onClose);
  const wasOpenRef = React.useRef(false);
  const lastEditIdRef = React.useRef<string | null>(null);

  useEffect(() => {
    if (!open) {
      wasOpenRef.current = false;
      lastEditIdRef.current = null;
      return;
    }
    const editId = editingProduct?.id ?? null;
    if (wasOpenRef.current && lastEditIdRef.current === editId) {
      return;
    }
    wasOpenRef.current = true;
    lastEditIdRef.current = editId;

    if (editingProduct) {
      setSku(editingProduct.sku);
      setSkuIsAuto(false);
      setName(editingProduct.name);
      setCategory(editingProduct.category || categories[0] || 'Pupuk');
      setCustomCategory('');
      setUnit(editingProduct.unit || units[0] || 'pcs');
      setCustomUnit('');
      setCost(String(editingProduct.cost));
      setPrice(String(editingProduct.price));
      setStock(String(editingProduct.stock));
      setMinStock(String(editingProduct.minStock));
      setLocation(editingProduct.location || '');
    } else {
      const initialCat = categories[0] || 'Pupuk';
      setName('');
      setCategory(initialCat);
      setCustomCategory('');
      setUnit(units[0] || 'sak');
      setCustomUnit('');
      setCost('');
      setPrice('');
      setStock('');
      setMinStock('5');
      setLocation('');
      setSku(AgroSku.next(initialCat, products.map((p) => p.sku)));
      setSkuIsAuto(true);
    }
  }, [open, editingProduct, categories, units, products]);

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !e.defaultPrevented && !document.querySelector('.ag-ov.on')) {
        onClose();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onClose]);

  const catOptions: SelectOption[] = useMemo(
    () => [
      ...categories.map((c) => ({ value: c, label: c })),
      { value: '__custom__', label: 'Ketik sendiri / tambah kategori baru…', isCustom: true },
    ],
    [categories],
  );

  const unitOptions: SelectOption[] = useMemo(
    () => [
      ...units.map((u) => ({ value: u, label: u })),
      { value: '__custom__', label: 'Ketik sendiri / tambah satuan baru…', isCustom: true },
    ],
    [units],
  );

  const handleCategoryChange = (nextCat: string) => {
    setCategory(nextCat);
    if (!editingProduct && skuIsAuto && nextCat !== '__custom__') {
      setSku(AgroSku.next(nextCat, products.map((p) => p.sku)));
    }
  };

  useEffect(() => {
    if (!open || editingProduct || !skuIsAuto || category !== '__custom__') return;
    const timer = window.setTimeout(() => {
      const trimmed = customCategory.trim();
      if (trimmed) {
        setSku(AgroSku.next(trimmed, products.map((p) => p.sku)));
      }
    }, 280);
    return () => window.clearTimeout(timer);
  }, [open, editingProduct, skuIsAuto, category, customCategory, products]);

  const numCost = Number(cost) || 0;
  const numPrice = Number(price) || 0;
  const isSellingBelowCost = cost !== '' && price !== '' && numPrice < numCost;

  const duplicateSku = products.some(
    (p) => p.sku.trim().toUpperCase() === sku.trim().toUpperCase() && p.id !== editingProduct?.id,
  );

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanSku = sku.trim().toUpperCase();
    const cleanName = name.trim();
    if (!cleanSku || !cleanName) {
      onToast('Kode SKU dan Nama Barang wajib diisi', 'error');
      return;
    }
    if (duplicateSku) {
      onToast(`Kode SKU "${cleanSku}" sudah digunakan barang lain`, 'error');
      return;
    }

    let finalCat = category;
    if (category === '__custom__') {
      const cleaned = customCategory
        .trim()
        .replace(/\s+/g, ' ')
        .replace(/(^|\s)(\p{L})/gu, (_m, a: string, b: string) => a + b.toUpperCase());
      if (!cleaned) {
        onToast('Nama kategori baru tidak boleh kosong', 'error');
        return;
      }
      finalCat = categories.find((c) => c.toLowerCase() === cleaned.toLowerCase()) || cleaned;
    }

    let finalUnit = unit;
    if (unit === '__custom__') {
      const cleaned = customUnit.trim().replace(/\s+/g, ' ').toLowerCase();
      if (!cleaned) {
        onToast('Nama satuan baru tidak boleh kosong', 'error');
        return;
      }
      finalUnit = units.find((u) => u.toLowerCase() === cleaned.toLowerCase()) || cleaned;
    }

    const parsedCost = Math.max(0, Math.round(Number(cost) || 0));
    const parsedPrice = Math.max(0, Math.round(Number(price) || 0));
    const parsedStock = Math.max(0, Math.round((Number(stock) || 0) * 1000) / 1000);
    const parsedMinStock = Math.max(0, Math.round((Number(minStock) || 0) * 1000) / 1000);

    hapticTap(10);
    onSave(
      {
        sku: cleanSku,
        name: cleanName,
        category: finalCat,
        unit: finalUnit,
        cost: parsedCost,
        price: parsedPrice,
        stock: parsedStock,
        minStock: parsedMinStock,
        location: location.trim(),
      },
      editingProduct?.id,
    );
  };

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          key="product-modal-backdrop"
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.2 }}
          className="fixed inset-0 bg-slate-900/55 backdrop-blur-xs z-50 flex items-end sm:items-center justify-center sm:p-4 overflow-y-auto"
          role="dialog"
          aria-modal="true"
          aria-labelledby="modal-product-title"
          onClick={(e) => {
            if (e.target === e.currentTarget) onClose();
          }}
        >
          <motion.div
            key="product-modal-panel"
            initial={{ opacity: 0, y: 40, scale: 0.96 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 32, scale: 0.96 }}
            transition={{ type: 'spring', stiffness: 380, damping: 30, mass: 0.85 }}
            className="bg-white rounded-t-3xl sm:rounded-3xl max-w-2xl w-full shadow-2xl border border-slate-200 overflow-hidden sm:my-8 max-h-[92vh] flex flex-col"
          >
            <div className="bg-[#14532D] text-white px-5 sm:px-6 py-4 flex items-center justify-between shrink-0">
              <h3 id="modal-product-title" className="text-lg sm:text-xl font-extrabold">
                {editingProduct ? 'Edit Barang' : 'Tambah Barang Baru'}
              </h3>
              <motion.button
                whileHover={{ rotate: 90 }}
                whileTap={{ scale: 0.88 }}
                transition={{ type: 'spring', stiffness: 450, damping: 22 }}
                type="button"
                onClick={onClose}
                className="text-emerald-200 hover:text-white p-1.5 rounded-xl min-w-[40px] min-h-[40px] flex items-center justify-center"
                aria-label="Tutup modal barang"
              >
                <X className="w-6 h-6" />
              </motion.button>
            </div>

        <form onSubmit={handleSubmit} className="p-5 sm:p-6 space-y-4 overflow-y-auto flex-1">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div>
              <label htmlFor="prod-sku" className="block text-sm font-bold text-slate-800 mb-1">
                Kode / SKU *
              </label>
              <input
                type="text"
                id="prod-sku"
                required
                value={sku}
                onChange={(e) => {
                  setSku(e.target.value);
                  setSkuIsAuto(false);
                }}
                placeholder="Misal: PPK-003"
                className={`w-full px-3.5 py-3 text-base uppercase font-bold bg-slate-50 border rounded-xl focus:outline-none focus:ring-2 focus:bg-white ${
                  duplicateSku
                    ? 'border-red-500 focus:ring-red-200'
                    : 'border-slate-300 focus:ring-[#14532D]/25 focus:border-[#14532D]'
                }`}
              />
              {duplicateSku ? (
                <p className="text-xs text-red-600 font-semibold mt-1">Kode SKU sudah dipakai barang lain.</p>
              ) : (
                skuIsAuto && (
                  <p className="text-xs text-slate-500 mt-1">SKU terisi otomatis sesuai kategori.</p>
                )
              )}
            </div>
            <div className="sm:col-span-2">
              <label htmlFor="prod-name" className="block text-sm font-bold text-slate-800 mb-1">
                Nama Barang *
              </label>
              <input
                type="text"
                id="prod-name"
                required
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="Misal: Pupuk Phonska Plus 25kg"
                className="w-full px-3.5 py-3 text-base font-semibold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label htmlFor="prod-category" className="block text-sm font-bold text-slate-800 mb-1">
                Kategori *
              </label>
              <SelectSheet
                id="prod-category"
                label="Kategori"
                value={category}
                options={catOptions}
                onChange={handleCategoryChange}
                className="w-full px-3.5 py-2.5 text-base font-semibold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25"
              />
              {category === '__custom__' && (
                <input
                  type="text"
                  maxLength={30}
                  required
                  value={customCategory}
                  onChange={(e) => setCustomCategory(e.target.value)}
                  placeholder="Ketik nama kategori baru"
                  className="mt-2 w-full px-3.5 py-3 text-base font-semibold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:bg-white"
                />
              )}
            </div>

            <div>
              <label htmlFor="prod-unit" className="block text-sm font-bold text-slate-800 mb-1">
                Satuan Kemasan *
              </label>
              <SelectSheet
                id="prod-unit"
                label="Satuan Kemasan"
                value={unit}
                options={unitOptions}
                onChange={setUnit}
                className="w-full px-3.5 py-2.5 text-base font-semibold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25"
              />
              {unit === '__custom__' && (
                <input
                  type="text"
                  maxLength={30}
                  required
                  value={customUnit}
                  onChange={(e) => setCustomUnit(e.target.value)}
                  placeholder="Ketik satuan baru, mis. drum"
                  className="mt-2 w-full px-3.5 py-3 text-base font-semibold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:bg-white"
                />
              )}
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label htmlFor="prod-cost" className="block text-sm font-bold text-slate-800 mb-1">
                Harga Modal / Beli (Rp) *
              </label>
              <input
                type="number"
                inputMode="numeric"
                id="prod-cost"
                min="0"
                step="1"
                required
                value={cost}
                onChange={(e) => setCost(e.target.value)}
                placeholder="115000"
                className="w-full px-3.5 py-3 text-base font-bold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white tabular-nums"
              />
            </div>
            <div>
              <label htmlFor="prod-price" className="block text-sm font-bold text-slate-800 mb-1">
                Harga Jual Toko (Rp) *
              </label>
              <input
                type="number"
                inputMode="numeric"
                id="prod-price"
                min="0"
                step="1"
                required
                value={price}
                onChange={(e) => setPrice(e.target.value)}
                placeholder="135000"
                className="w-full px-3.5 py-3 text-base font-bold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white tabular-nums"
              />
            </div>
          </div>

          {isSellingBelowCost && (
            <div className="flex items-start gap-2.5 px-3.5 py-2.5 rounded-xl bg-amber-50 border border-amber-200 text-xs text-amber-900">
              <AlertTriangle className="w-4 h-4 text-amber-700 shrink-0 mt-0.5" />
              <span>
                Perhatian: Harga jual ({formatRupiah(numPrice)}) lebih rendah dari harga modal ({formatRupiah(numCost)}).
              </span>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label htmlFor="prod-stock" className="block text-sm font-bold text-slate-800 mb-1">
                Stok Saat Ini *
              </label>
              <input
                type="number"
                inputMode="decimal"
                id="prod-stock"
                min="0"
                step="any"
                required
                value={stock}
                onChange={(e) => setStock(e.target.value)}
                placeholder="20"
                className="w-full px-3.5 py-3 text-base font-bold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white tabular-nums"
              />
            </div>
            <div>
              <label htmlFor="prod-min-stock" className="block text-sm font-bold text-slate-800 mb-1">
                Batas Stok Minimum (Peringatan) *
              </label>
              <input
                type="number"
                inputMode="decimal"
                id="prod-min-stock"
                min="0"
                step="any"
                required
                value={minStock}
                onChange={(e) => setMinStock(e.target.value)}
                placeholder="5"
                className="w-full px-3.5 py-3 text-base font-bold bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white tabular-nums"
              />
            </div>
          </div>

          <div>
            <label htmlFor="prod-location" className="block text-sm font-bold text-slate-800 mb-1">
              Catatan Lokasi Rak / Gudang
            </label>
            <input
              type="text"
              id="prod-location"
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              placeholder="Contoh: Rak Gudang A1 / Etalase Depan"
              className="w-full px-3.5 py-3 text-base bg-slate-50 border border-slate-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-[#14532D]/25 focus:border-[#14532D] focus:bg-white"
            />
          </div>

          <div className="pt-3 flex items-center justify-end gap-3 border-t border-slate-200 pb-[env(safe-area-inset-bottom,0px)]">
            <motion.button
              whileHover={{ scale: 1.02 }}
              whileTap={{ scale: 0.94 }}
              transition={{ type: 'spring', stiffness: 500, damping: 26 }}
              type="button"
              onClick={onClose}
              className="px-5 py-3 min-h-[44px] rounded-xl font-bold text-slate-700 bg-slate-100 hover:bg-slate-200 transition"
            >
              Batal
            </motion.button>
            <motion.button
              whileHover={{ scale: 1.02 }}
              whileTap={{ scale: 0.94 }}
              transition={{ type: 'spring', stiffness: 500, damping: 26 }}
              type="submit"
              disabled={duplicateSku}
              className="px-6 py-3 min-h-[44px] rounded-xl font-extrabold text-white bg-[#166534] hover:bg-[#14532D] disabled:opacity-50 shadow-sm transition"
            >
              Simpan Barang
            </motion.button>
          </div>
            </form>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
};
