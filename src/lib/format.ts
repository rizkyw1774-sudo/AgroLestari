import { Product, StockStatusInfo, StockTransaction, SyncReminder } from '@/src/types/inventory';

export function formatRupiah(angka: number): string {
  const num = Number(angka);
  if (!Number.isFinite(num)) return 'Rp 0';
  const rounded = Math.round(num);
  const absFormatted = Math.abs(rounded)
    .toString()
    .replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  return rounded < 0 ? `-Rp ${absFormatted}` : `Rp ${absFormatted}`;
}

export function formatNumber(angka: number): string {
  const num = Number(angka);
  if (!Number.isFinite(num)) return '0';
  return num.toLocaleString('id-ID', { maximumFractionDigits: 3 });
}

export function formatDateTime(ts: number): string {
  const d = new Date(ts);
  if (Number.isNaN(d.getTime())) return '-';
  return (
    d.toLocaleDateString('id-ID', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    }) +
    ' · ' +
    d.toLocaleTimeString('id-ID', {
      hour: '2-digit',
      minute: '2-digit',
    })
  );
}

export function formatShortTime(ts: number): string {
  const d = new Date(ts);
  if (Number.isNaN(d.getTime())) return '-';
  const now = new Date();
  const timeStr = d
    .toLocaleTimeString('id-ID', { hour: '2-digit', minute: '2-digit' })
    .replace(':', '.');
  return d.toDateString() === now.toDateString()
    ? `pukul ${timeStr}`
    : `${d.toLocaleDateString('id-ID', { day: 'numeric', month: 'short' })} ${timeStr}`;
}

export function toLocalInputDateTime(dateObj = new Date()): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${dateObj.getFullYear()}-${pad(dateObj.getMonth() + 1)}-${pad(dateObj.getDate())}T${pad(
    dateObj.getHours(),
  )}:${pad(dateObj.getMinutes())}`;
}

export function generateId(prefix: string): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return `${prefix}-${crypto.randomUUID().slice(0, 8)}`;
  }
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
}

export function getStockStatus(product: Pick<Product, 'stock' | 'minStock'>): StockStatusInfo {
  const stock = Number(product.stock) || 0;
  const minStock = Number(product.minStock) || 0;
  if (stock <= 0) {
    return {
      code: 'HABIS',
      label: stock < 0 ? 'Minus' : 'Habis',
      badgeClass: 'bg-red-100 text-red-800 border-red-200',
    };
  }
  if (stock <= minStock) {
    return {
      code: 'MENIPIS',
      label: 'Menipis',
      badgeClass: 'bg-amber-100 text-amber-800 border-amber-200',
    };
  }
  return {
    code: 'AMAN',
    label: 'Aman',
    badgeClass: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  };
}

export function sanitizeProduct(raw: unknown): Product | null {
  if (!raw || typeof raw !== 'object') return null;
  const r = raw as Record<string, unknown>;
  const name = String(r.name ?? '').trim();
  if (!name) return null;
  const sku = String(r.sku ?? '').trim().toUpperCase() || generateId('SKU').toUpperCase();
  const stockNum = Number(r.stock);
  const minStockNum = Number(r.minStock);
  const costNum = Number(r.cost);
  const priceNum = Number(r.price);

  return {
    id: String(r.id ?? '').trim() || generateId('prod'),
    sku,
    name,
    category: String(r.category ?? 'Lainnya').trim() || 'Lainnya',
    unit: String(r.unit ?? 'pcs').trim() || 'pcs',
    cost: Number.isFinite(costNum) && costNum >= 0 ? Math.round(costNum) : 0,
    price: Number.isFinite(priceNum) && priceNum >= 0 ? Math.round(priceNum) : 0,
    stock: Number.isFinite(stockNum) ? Math.round(stockNum * 1000) / 1000 : 0,
    minStock: Number.isFinite(minStockNum) && minStockNum >= 0 ? Math.round(minStockNum * 1000) / 1000 : 0,
    location: String(r.location ?? '').trim(),
  };
}

export function sanitizeTransaction(raw: unknown): StockTransaction | null {
  if (!raw || typeof raw !== 'object') return null;
  const r = raw as Record<string, unknown>;
  const productName = String(r.productName ?? '').trim();
  if (!productName) return null;
  const rawType = String(r.type ?? 'MASUK').toUpperCase();
  const type = rawType === 'KELUAR' || rawType === 'OPNAME' ? rawType : 'MASUK';
  const ts = Number(r.timestamp);
  const qty = Number(r.qty);
  const prevStock = Number(r.prevStock);
  const newStock = Number(r.newStock);

  return {
    id: String(r.id ?? '').trim() || generateId('trx'),
    timestamp: Number.isFinite(ts) && ts > 0 ? ts : Date.now(),
    productId: String(r.productId ?? ''),
    productSku: String(r.productSku ?? ''),
    productName,
    unit: String(r.unit ?? 'pcs'),
    type,
    qty: Number.isFinite(qty) ? qty : 0,
    prevStock: Number.isFinite(prevStock) ? prevStock : 0,
    newStock: Number.isFinite(newStock) ? newStock : 0,
    note: String(r.note ?? ''),
  };
}

export function sanitizeReminder(raw: unknown): SyncReminder | null {
  if (!raw || typeof raw !== 'object') return null;
  const r = raw as Record<string, unknown>;
  const text = String(r.text ?? '').trim();
  if (!text) return null;
  return {
    id: String(r.id ?? '').trim() || generateId('rem'),
    text,
    done: Boolean(r.done),
  };
}

export function hapticTap(ms = 8): void {
  try {
    if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
      navigator.vibrate(ms);
    }
  } catch {
    // Ignore vibration errors
  }
}
