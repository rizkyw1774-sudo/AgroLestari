export type TabId = 'dashboard' | 'katalog' | 'transaksi' | 'opname' | 'laporan';

export type TransactionType = 'MASUK' | 'KELUAR' | 'OPNAME';

export type StockStatusCode = 'AMAN' | 'MENIPIS' | 'HABIS';

export interface Product {
  id: string;
  sku: string;
  name: string;
  category: string;
  unit: string;
  cost: number;
  price: number;
  stock: number;
  minStock: number;
  location: string;
}

export interface StockTransaction {
  id: string;
  timestamp: number;
  productId: string;
  productSku: string;
  productName: string;
  unit: string;
  type: TransactionType;
  qty: number;
  prevStock: number;
  newStock: number;
  note: string;
}

export interface SyncReminder {
  id: string;
  text: string;
  done: boolean;
}

export interface PersistedAppState {
  products: Product[];
  transactions: StockTransaction[];
  reminders: SyncReminder[];
}

export interface AutoSnapshot {
  ts: number;
  kind: 'auto' | 'manual' | 'safety';
  p: number;
  t: number;
  json: string;
}

export interface AutoBackupState {
  on: boolean;
  last: number;
  snaps: AutoSnapshot[];
}

export interface NotificationConfig {
  iv: number; // interval in minutes (0 = off)
  dev: boolean; // device notifications
  snd: boolean; // audio chime
  last: number;
  snz: Record<string, number>;
}

export interface StockStatusInfo {
  code: StockStatusCode;
  label: string;
  badgeClass: string;
}

export interface ToastAction {
  label: string;
  onClick: () => void;
}

export interface ToastItem {
  id: string;
  message: string;
  type: 'success' | 'error' | 'warning' | 'reminder';
  sub?: string;
  action?: ToastAction;
  duration: number;
}
