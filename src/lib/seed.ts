import { Product, StockTransaction, SyncReminder } from '@/src/types/inventory';

export const DEFAULT_CATEGORIES = [
  'Pupuk',
  'Benih',
  'Pestisida',
  'Herbisida',
  'Fungisida',
  'Alat Pertanian',
  'Pakan Ternak',
  'Obat Hewan',
  'Media Tanam',
  'Irigasi & Selang',
  'Lainnya',
];

export const CORE_CATEGORIES = ['Pupuk', 'Benih', 'Pestisida', 'Alat Pertanian'];

export const DEFAULT_UNITS = [
  'sak',
  'karung',
  'kg',
  'gram',
  'ons',
  'ton',
  'liter',
  'ml',
  'botol',
  'pouch',
  'sachet',
  'kaleng',
  'jerigen',
  'dus',
  'pak',
  'lusin',
  'rol',
  'meter',
  'pcs',
  'unit',
  'set',
  'ikat',
  'bal',
];

export const INITIAL_PRODUCTS: Product[] = [
  { id: 'prod-1', sku: 'PPK-001', name: 'Pupuk Urea Subsidi 50kg', category: 'Pupuk', unit: 'sak', cost: 115000, price: 135000, stock: 45, minStock: 15, location: 'Rak Gudang A1' },
  { id: 'prod-2', sku: 'PPK-002', name: 'Pupuk NPK Mutiara 16-16-16 (1kg)', category: 'Pupuk', unit: 'kg', cost: 14500, price: 18000, stock: 8, minStock: 15, location: 'Rak Depan B2' },
  { id: 'prod-3', sku: 'BNH-001', name: 'Benih Jagung Hibrida Manggala F1 (Small Pouch)', category: 'Benih', unit: 'pouch', cost: 38000, price: 48000, stock: 24, minStock: 10, location: 'Etalase Benih C1 (Cek stok fisik sebelum proses Shopee)' },
  { id: 'prod-4', sku: 'BNH-002', name: 'Benih Cabai Rawit Dewata 43 F1', category: 'Benih', unit: 'pouch', cost: 28000, price: 35000, stock: 4, minStock: 8, location: 'Etalase Benih C1' },
  { id: 'prod-5', sku: 'BNH-003', name: 'Benih Padi Inpari 32 (5kg)', category: 'Benih', unit: 'sak', cost: 62000, price: 75000, stock: 30, minStock: 10, location: 'Gudang Bawah A3' },
  { id: 'prod-6', sku: 'PST-001', name: 'Herbisida Roundup 486 SL (1 Liter)', category: 'Pestisida', unit: 'liter', cost: 78000, price: 95000, stock: 18, minStock: 10, location: 'Rak Kimia D1' },
  { id: 'prod-7', sku: 'PST-002', name: 'Insektisida Regent 50 SC (100ml)', category: 'Pestisida', unit: 'botol', cost: 32000, price: 40000, stock: 0, minStock: 6, location: 'Rak Kimia D2' },
  { id: 'prod-8', sku: 'PST-003', name: 'Fungisida Antracol 70 WP (250gr)', category: 'Pestisida', unit: 'pcs', cost: 36000, price: 45000, stock: 12, minStock: 5, location: 'Rak Kimia D2' },
  { id: 'prod-9', sku: 'ALT-001', name: 'Tangki Sprayer Elektrik 16 Liter', category: 'Alat Pertanian', unit: 'pcs', cost: 385000, price: 465000, stock: 6, minStock: 3, location: 'Area Pajang Alat E1' },
  { id: 'prod-10', sku: 'ALT-002', name: 'Gunting Pangkas Dahan & Ranting Baja', category: 'Alat Pertanian', unit: 'pcs', cost: 25000, price: 38000, stock: 15, minStock: 5, location: 'Rak Alat E2' },
];

export function createInitialTransactions(): StockTransaction[] {
  const now = Date.now();
  return [
    {
      id: 'trx-101',
      timestamp: now - 86400000 * 2,
      productId: 'prod-1',
      productSku: 'PPK-001',
      productName: 'Pupuk Urea Subsidi 50kg',
      unit: 'sak',
      type: 'MASUK',
      qty: 20,
      prevStock: 25,
      newStock: 45,
      note: 'Distributor Pupuk Kalimantan — Nota #8812',
    },
    {
      id: 'trx-102',
      timestamp: now - 86400000 * 1.5,
      productId: 'prod-3',
      productSku: 'BNH-001',
      productName: 'Benih Jagung Hibrida Manggala F1 (Small Pouch)',
      unit: 'pouch',
      type: 'KELUAR',
      qty: 6,
      prevStock: 30,
      newStock: 24,
      note: 'Pesanan Shopee / Online — Resi SPX9948120',
    },
    {
      id: 'trx-103',
      timestamp: now - 3600000 * 5,
      productId: 'prod-7',
      productSku: 'PST-002',
      productName: 'Insektisida Regent 50 SC (100ml)',
      unit: 'botol',
      type: 'KELUAR',
      qty: 4,
      prevStock: 4,
      newStock: 0,
      note: 'Toko Fisik (Pelanggan Langsung) — Pak Haji Ridwan',
    },
    {
      id: 'trx-104',
      timestamp: now - 3600000 * 2,
      productId: 'prod-2',
      productSku: 'PPK-002',
      productName: 'Pupuk NPK Mutiara 16-16-16 (1kg)',
      unit: 'kg',
      type: 'KELUAR',
      qty: 7,
      prevStock: 15,
      newStock: 8,
      note: 'Toko Fisik (Pelanggan Langsung) — Penjualan pagi',
    },
  ];
}

export const INITIAL_REMINDERS: SyncReminder[] = [
  {
    id: 'rem-1',
    text: 'Cek fisik Benih Jagung Manggala F1 di Etalase C1 sebelum klik "Atur Pengiriman" di Shopee.',
    done: false,
  },
  {
    id: 'rem-2',
    text: 'Order ulang Insektisida Regent 50 SC (Stok Habis) & Pupuk NPK Mutiara 1kg ke sales distributor.',
    done: false,
  },
];

export function uniqCI(arr: string[]): string[] {
  const seen = new Set<string>();
  const out: string[] = [];
  for (const v of arr) {
    const s = String(v ?? '').trim();
    const k = s.toLowerCase();
    if (s && !seen.has(k)) {
      seen.add(k);
      out.push(s);
    }
  }
  return out;
}
