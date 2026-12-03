const BOM = '\uFEFF';
const DELIMITER = ';';

const ALIAS: Record<string, string[]> = {
  sku: ['sku', 'kode', 'kode barang', 'kode sku'],
  name: ['nama barang', 'nama', 'nama produk', 'barang', 'produk', 'name'],
  unit: ['satuan', 'unit'],
  qty: ['jumlah', 'qty', 'kuantitas', 'jml'],
  category: ['kategori', 'category'],
  cost: ['harga modal', 'modal', 'hpp', 'harga beli', 'cost'],
  price: ['harga jual', 'jual', 'harga', 'price'],
  minStock: ['stok minimum', 'stok min', 'min stok', 'minimum', 'min stock', 'minstok'],
};

function cell(v: unknown): string {
  const s = v == null ? '' : String(v);
  return /[;"\r\n,]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
}

function normalizeHeader(h: unknown): string {
  return String(h || '')
    .toLowerCase()
    .replace(/[^a-z0-9 ]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function hashText(s: string): string {
  let h = 5381;
  for (let i = 0; i < s.length; i++) {
    h = ((h << 5) + h + s.charCodeAt(i)) | 0;
  }
  return (h >>> 0).toString(16).toUpperCase();
}

export interface ParsedTransferPayload {
  format: 'agro-transfer-v1';
  id: string;
  from: string;
  items: Array<{ sku: string; name: string; unit: string; qty: number }>;
}

export interface ParsedCatalogPayload {
  format: 'agro-catalog-v1';
  from: string;
  items: Array<{
    sku: string;
    name: string;
    category: string;
    unit: string;
    cost?: number;
    price?: number;
    minStock?: number;
  }>;
}

export type ParsedAnyPayload = ParsedTransferPayload | ParsedCatalogPayload | Record<string, unknown> | null;

export const AgroCSV = {
  build(rows: Array<Array<unknown>>): string {
    return BOM + rows.map((r) => r.map(cell).join(DELIMITER)).join('\r\n') + '\r\n';
  },

  parse(text: string): string[][] {
    let clean = String(text).replace(/^\uFEFF/, '');
    const l0 = clean.split(/\r?\n/);
    if (/^sep=.$/i.test(l0[0] || '')) {
      clean = l0.slice(1).join('\n');
    }
    const first = clean.split(/\r?\n/).find((l) => l.trim()) || '';
    const count = (c: string) => first.split(c).length - 1;
    const candidates: Array<[string, number]> = [
      [';', count(';')],
      [',', count(',')],
      ['\t', count('\t')],
    ];
    candidates.sort((a, b) => b[1] - a[1]);
    const delim = candidates[0][0];

    const rows: string[][] = [];
    let row: string[] = [];
    let cur = '';
    let quoted = false;

    for (let i = 0; i < clean.length; i++) {
      const ch = clean[i];
      if (quoted) {
        if (ch === '"') {
          if (clean[i + 1] === '"') {
            cur += '"';
            i++;
          } else {
            quoted = false;
          }
        } else {
          cur += ch;
        }
      } else if (ch === '"') {
        quoted = true;
      } else if (ch === delim) {
        row.push(cur.trim());
        cur = '';
      } else if (ch === '\n') {
        row.push(cur.trim());
        rows.push(row);
        row = [];
        cur = '';
      } else if (ch !== '\r') {
        cur += ch;
      }
    }
    row.push(cur.trim());
    rows.push(row);
    return rows;
  },

  num(raw: unknown): number {
    let s = String(raw == null ? '' : raw)
      .trim()
      .replace(/[^\d.,-]/g, '');
    if (!s) return 0;
    if (/^-?\d{1,3}(\.\d{3})+(,\d+)?$/.test(s)) {
      s = s.replace(/\./g, '').replace(',', '.');
    } else if (/^-?\d+,\d+$/.test(s)) {
      s = s.replace(',', '.');
    } else if (/^-?\d{1,3}(,\d{3})+(\.\d+)?$/.test(s)) {
      s = s.replace(/,/g, '');
    }
    const n = Number(s);
    return Number.isFinite(n) ? n : 0;
  },

  parseAny(text: string): ParsedAnyPayload {
    const trimmed = String(text).replace(/^\uFEFF/, '').trim();
    if (trimmed[0] === '{' || trimmed[0] === '[') {
      try {
        return JSON.parse(trimmed) as Record<string, unknown>;
      } catch {
        return null;
      }
    }

    const rows = AgroCSV.parse(text).filter((r) => r.some((c) => c !== ''));
    let meta: { type: string; id: string; from: string } | null = null;
    if (rows.length && /^#AGRO-/i.test(rows[0][0])) {
      meta = {
        type: rows[0][0].toUpperCase().replace('#AGRO-', ''),
        id: rows[0][1] || '',
        from: (rows[0][2] || '').toLowerCase(),
      };
      rows.shift();
    }

    const header = rows.shift();
    if (!header) return null;

    const map: Record<string, number> = {};
    header.forEach((h, i) => {
      const n = normalizeHeader(h);
      for (const k of Object.keys(ALIAS)) {
        if (map[k] == null && ALIAS[k].includes(n)) {
          map[k] = i;
        }
      }
    });

    if (map.name == null) return null;
    const get = (r: string[], k: string) => (map[k] == null ? '' : r[map[k]] || '');
    const body = rows.filter((r) => get(r, 'name') && !/^\(contoh/i.test(get(r, 'name')));
    const isTransfer = meta
      ? meta.type === 'TRANSFER'
      : map.qty != null && map.price == null && map.category == null;
    const from = meta && meta.from ? meta.from : 'external';

    if (isTransfer) {
      if (map.qty == null) return null;
      return {
        format: 'agro-transfer-v1',
        id: meta && meta.id ? meta.id : `CSV-${hashText(trimmed)}`,
        from,
        items: body.map((r) => ({
          sku: get(r, 'sku'),
          name: get(r, 'name'),
          unit: get(r, 'unit'),
          qty: AgroCSV.num(get(r, 'qty')),
        })),
      };
    }

    const numOpt = (r: string[], k: string) => (map[k] == null ? undefined : AgroCSV.num(get(r, k)));
    return {
      format: 'agro-catalog-v1',
      from,
      items: body.map((r) => ({
        sku: get(r, 'sku'),
        name: get(r, 'name'),
        category: get(r, 'category'),
        unit: get(r, 'unit'),
        cost: numOpt(r, 'cost'),
        price: numOpt(r, 'price'),
        minStock: numOpt(r, 'minStock'),
      })),
    };
  },
};

export function triggerFileDownload(content: string, filename: string, mimeType: string): void {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', filename);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  window.setTimeout(() => URL.revokeObjectURL(url), 1200);
}

export async function shareFileOnAndroid(
  content: string,
  filename: string,
  mimeType: string,
  title: string,
): Promise<boolean> {
  try {
    if (typeof navigator === 'undefined' || !navigator.share || !navigator.canShare) {
      return false;
    }
    const file = new File([content], filename, { type: mimeType });
    if (!navigator.canShare({ files: [file] })) {
      return false;
    }
    await navigator.share({ title, files: [file] });
    return true;
  } catch (err) {
    if (err instanceof Error && err.name === 'AbortError') {
      return true; // User cancelled share sheet intentionally
    }
    return false;
  }
}
