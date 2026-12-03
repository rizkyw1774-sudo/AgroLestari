const DB_NAME = 'agro_lestari_db';
const STORE_NAME = 'kv';
const MIGRATION_FLAG = '__migrated_from_localstorage';

class AgroKVStore {
  private cache = new Map<string, string>();
  private dirty = new Set<string>();
  private db: IDBDatabase | null = null;
  private idbOK = false;
  private flushQueue: Promise<void> = Promise.resolve();
  private initPromise: Promise<void> | null = null;

  private runTx<T>(mode: IDBTransactionMode, fn: (store: IDBObjectStore) => IDBRequest<T>): Promise<T> {
    return new Promise((resolve, reject) => {
      if (!this.db) {
        reject(new Error('Database belum siap'));
        return;
      }
      const tx = this.db.transaction(STORE_NAME, mode);
      const req = fn(tx.objectStore(STORE_NAME));
      tx.oncomplete = () => resolve(req.result);
      tx.onerror = () => reject(tx.error || new Error('IndexedDB transaction error'));
      tx.onabort = () => reject(tx.error || new Error('IndexedDB transaction aborted'));
    });
  }

  private openDB(): Promise<IDBDatabase> {
    return new Promise((resolve, reject) => {
      if (typeof window === 'undefined' || !window.indexedDB) {
        reject(new Error('IndexedDB tidak tersedia'));
        return;
      }
      const timer = window.setTimeout(() => reject(new Error('IndexedDB timeout')), 5000);
      let req: IDBOpenDBRequest;
      try {
        req = window.indexedDB.open(DB_NAME, 1);
      } catch (err) {
        window.clearTimeout(timer);
        reject(err);
        return;
      }
      req.onupgradeneeded = () => {
        if (!req.result.objectStoreNames.contains(STORE_NAME)) {
          req.result.createObjectStore(STORE_NAME);
        }
      };
      req.onsuccess = () => {
        window.clearTimeout(timer);
        resolve(req.result);
      };
      req.onerror = () => {
        window.clearTimeout(timer);
        reject(req.error);
      };
      req.onblocked = () => {
        window.clearTimeout(timer);
        reject(new Error('IndexedDB terblokir'));
      };
    });
  }

  async ready(): Promise<void> {
    if (this.initPromise) return this.initPromise;
    this.initPromise = this.init();
    return this.initPromise;
  }

  private async init(): Promise<void> {
    try {
      this.db = await this.openDB();
      const [keys, vals] = await Promise.all([
        this.runTx('readonly', (s) => s.getAllKeys()),
        this.runTx('readonly', (s) => s.getAll()),
      ]);
      keys.forEach((k, idx) => {
        let v = vals[idx];
        if (v && typeof v === 'object' && 'v' in (v as Record<string, unknown>)) {
          v = (v as { v: unknown }).v;
        }
        if (typeof k === 'string' && v != null) {
          this.cache.set(k, String(v));
        }
      });
      this.idbOK = true;
    } catch (err) {
      console.warn('IndexedDB gagal dimuat, memakai memori sementara:', err);
    }

    if (this.idbOK && !this.cache.has(MIGRATION_FLAG)) {
      try {
        for (let i = 0; i < window.localStorage.length; i++) {
          const k = window.localStorage.key(i);
          if (!k || k.startsWith('__ts:') || k === '__agro_t') continue;
          if (!this.cache.has(k)) {
            const val = window.localStorage.getItem(k);
            if (val !== null) {
              this.cache.set(k, val);
              this.dirty.add(k);
            }
          }
        }
      } catch {
        // Ignore restricted localStorage
      }
      this.cache.set(MIGRATION_FLAG, '1');
      this.dirty.add(MIGRATION_FLAG);
      await this.flush();
    }

    try {
      if (navigator.storage?.persist) {
        await navigator.storage.persist();
      }
    } catch {
      // Optional storage persistence
    }

    if (typeof document !== 'undefined') {
      document.addEventListener('visibilitychange', () => {
        if (document.hidden) void this.flush();
      });
      window.addEventListener('pagehide', () => void this.flush());
    }
  }

  flush(): Promise<void> {
    if (!this.idbOK || !this.db || this.dirty.size === 0) return this.flushQueue;
    // Serialize writes sequentially so rapid updates never race or lose dirty keys
    this.flushQueue = this.flushQueue.then(async () => {
      if (!this.idbOK || !this.db || this.dirty.size === 0) return;
      const keys = Array.from(this.dirty);
      this.dirty.clear();
      const snapshot = keys.map((k) => ({ key: k, has: this.cache.has(k), val: this.cache.get(k) }));
      try {
        await new Promise<void>((resolve, reject) => {
          if (!this.db) {
            reject(new Error('DB missing'));
            return;
          }
          const tx = this.db.transaction(STORE_NAME, 'readwrite');
          const store = tx.objectStore(STORE_NAME);
          for (const item of snapshot) {
            if (item.has && item.val !== undefined) {
              store.put(item.val, item.key);
            } else {
              store.delete(item.key);
            }
          }
          tx.oncomplete = () => resolve();
          tx.onerror = () => reject(tx.error);
          tx.onabort = () => reject(tx.error);
        });
      } catch (err) {
        for (const k of keys) this.dirty.add(k);
        console.warn('Gagal menulis ke IndexedDB:', err);
      }
    });
    return this.flushQueue;
  }

  get persistent(): boolean {
    return this.idbOK;
  }

  get backendLabel(): string {
    return this.idbOK ? 'IndexedDB (Offline Permanen)' : 'Memori Sementara';
  }

  get(key: string): string | null {
    return this.cache.get(key) ?? null;
  }

  set(key: string, value: string): void {
    this.cache.set(key, String(value));
    this.dirty.add(key);
    void this.flush();
  }

  remove(key: string): void {
    this.cache.delete(key);
    this.dirty.add(key);
    void this.flush();
  }
}

export const agKV = new AgroKVStore();
