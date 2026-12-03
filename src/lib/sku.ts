const KNOWN_PREFIXES: Array<[string, string]> = [
  ['pupuk', 'PPK'],
  ['alat', 'ALT'],
  ['benih', 'BNH'],
  ['bibit', 'BNH'],
  ['insektisida', 'INS'],
  ['fungisida', 'FNG'],
  ['herbisida', 'HRB'],
  ['pestisida', 'PST'],
  ['obat', 'OBT'],
  ['nutrisi', 'NTR'],
  ['pakan', 'PKN'],
  ['media', 'MDT'],
  ['irigasi', 'IRG'],
];

export const AgroSku = {
  prefix(category: string): string {
    const c = String(category || '').toLowerCase();
    for (const [kw, p] of KNOWN_PREFIXES) {
      if (c.includes(kw)) return p;
    }
    const clean = String(category || '')
      .toUpperCase()
      .replace(/[^A-Z]/g, '');
    if (!clean) return 'BRG';
    let out = clean[0];
    for (const ch of clean.slice(1)) {
      if (out.length < 3 && !'AIUEO'.includes(ch)) out += ch;
    }
    for (const ch of clean.slice(1)) {
      if (out.length < 3 && !out.includes(ch)) out += ch;
    }
    return (out + 'XX').slice(0, 3);
  },

  next(category: string, existingSkus: string[]): string {
    const p = AgroSku.prefix(category);
    const re = new RegExp(`^${p}-(\\d+)$`, 'i');
    const used = new Set((existingSkus || []).map((s) => String(s || '').trim().toUpperCase()));
    let max = 0;
    let width = 2;
    used.forEach((s) => {
      const m = re.exec(s);
      if (m) {
        max = Math.max(max, parseInt(m[1], 10));
        width = Math.max(width, m[1].length);
      }
    });
    let n = max + 1;
    let sku = '';
    do {
      sku = `${p}-${String(n++).padStart(width, '0')}`;
    } while (used.has(sku));
    return sku;
  },
};
