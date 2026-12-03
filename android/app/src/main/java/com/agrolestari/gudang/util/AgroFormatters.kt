package com.agrolestari.gudang.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.agrolestari.gudang.data.model.ProductEntity
import com.agrolestari.gudang.data.model.StockStatus
import com.agrolestari.gudang.data.model.StockTransactionEntity
import com.agrolestari.gudang.data.model.SyncReminderEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

object AgroFormatters {
    private val idLocale = Locale("id", "ID")
    private val idSymbols = DecimalFormatSymbols(idLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val intFmt = DecimalFormat("#,##0", idSymbols)
    private val decFmt = DecimalFormat("#,##0.###", idSymbols)

    fun formatRupiah(amount: Long): String {
        val absText = intFmt.format(abs(amount))
        return if (amount < 0) "-Rp $absText" else "Rp $absText"
    }

    fun formatNumber(value: Double): String {
        val rounded = (value * 1000.0).roundToLong() / 1000.0
        return decFmt.format(rounded)
    }

    fun formatDateTime(ts: Long): String {
        val date = Date(ts)
        val dateStr = SimpleDateFormat("dd MMM yyyy", idLocale).format(date)
        val timeStr = SimpleDateFormat("HH:mm", idLocale).format(date)
        return "$dateStr · $timeStr"
    }

    fun formatShortTime(ts: Long): String {
        val date = Date(ts)
        val now = Date()
        val sameDay = SimpleDateFormat("yyyyMMdd", idLocale).format(date) ==
            SimpleDateFormat("yyyyMMdd", idLocale).format(now)
        val timeStr = SimpleDateFormat("HH.mm", idLocale).format(date)
        return if (sameDay) {
            "pukul $timeStr"
        } else {
            "${SimpleDateFormat("d MMM", idLocale).format(date)} $timeStr"
        }
    }

    fun generateId(prefix: String): String {
        return "$prefix-${UUID.randomUUID().toString().take(8)}"
    }

    fun getStockStatus(product: ProductEntity): StockStatus {
        return when {
            product.stock <= 0.0 -> StockStatus.HABIS
            product.stock <= product.minStock -> StockStatus.MENIPIS
            else -> StockStatus.AMAN
        }
    }

    fun stockStatusLabel(product: ProductEntity): String {
        return when {
            product.stock < 0.0 -> "Minus"
            product.stock == 0.0 -> "Habis"
            product.stock <= product.minStock -> "Menipis"
            else -> "Aman"
        }
    }
}

object AgroSku {
    private val knownPrefixes = listOf(
        "pupuk" to "PPK",
        "alat" to "ALT",
        "benih" to "BNH",
        "bibit" to "BNH",
        "insektisida" to "INS",
        "fungisida" to "FNG",
        "herbisida" to "HRB",
        "pestisida" to "PST",
        "obat" to "OBT",
        "nutrisi" to "NTR",
        "pakan" to "PKN",
        "media" to "MDT",
        "irigasi" to "IRG"
    )

    fun prefix(category: String): String {
        val lower = category.lowercase()
        for ((kw, p) in knownPrefixes) {
            if (lower.contains(kw)) return p
        }
        val clean = category.uppercase().replace(Regex("[^A-Z]"), "")
        if (clean.isEmpty()) return "BRG"
        var out = clean.first().toString()
        for (ch in clean.drop(1)) {
            if (out.length < 3 && ch !in "AIUEO") out += ch
        }
        for (ch in clean.drop(1)) {
            if (out.length < 3 && ch !in out) out += ch
        }
        return (out + "XX").take(3)
    }

    fun next(category: String, existingSkus: List<String>): String {
        val p = prefix(category)
        val regex = Regex("^${Regex.escape(p)}-(\\d+)$", RegexOption.IGNORE_CASE)
        val used = existingSkus.map { it.trim().uppercase() }.toSet()
        var max = 0
        var width = 2
        for (s in used) {
            val match = regex.find(s)
            if (match != null) {
                val num = match.groupValues[1].toIntOrNull() ?: 0
                if (num > max) max = num
                if (match.groupValues[1].length > width) width = match.groupValues[1].length
            }
        }
        var n = max + 1
        while (true) {
            val candidate = "$p-${n.toString().padStart(width, '0')}"
            n++
            if (candidate !in used) return candidate
        }
    }
}

sealed interface ParsedCsvPayload {
    data class Transfer(
        val id: String,
        val from: String,
        val items: List<TransferCsvItem>
    ) : ParsedCsvPayload

    data class Catalog(
        val from: String,
        val items: List<CatalogCsvItem>
    ) : ParsedCsvPayload
}

data class TransferCsvItem(val sku: String, val name: String, val unit: String, val qty: Double)

data class CatalogCsvItem(
    val sku: String,
    val name: String,
    val category: String,
    val unit: String,
    val cost: Long?,
    val price: Long?,
    val minStock: Double?
)

object AgroCsv {
    private const val BOM = "\uFEFF"
    private const val DELIMITER = ";"

    private val aliases = mapOf(
        "sku" to setOf("sku", "kode", "kode barang", "kode sku"),
        "name" to setOf("nama barang", "nama", "nama produk", "barang", "produk", "name"),
        "unit" to setOf("satuan", "unit"),
        "qty" to setOf("jumlah", "qty", "kuantitas", "jml"),
        "category" to setOf("kategori", "category"),
        "cost" to setOf("harga modal", "modal", "hpp", "harga beli", "cost"),
        "price" to setOf("harga jual", "jual", "harga", "price"),
        "minStock" to setOf("stok minimum", "stok min", "min stok", "minimum", "min stock", "minstok")
    )

    private fun escapeCell(v: Any?): String {
        val s = v?.toString() ?: ""
        return if (s.any { it == ';' || it == '"' || it == '\r' || it == '\n' || it == ',' }) {
            "\"${s.replace("\"", "\"\"")}\""
        } else s
    }

    fun build(rows: List<List<Any?>>): String {
        return BOM + rows.joinToString("\r\n") { row -> row.joinToString(DELIMITER) { escapeCell(it) } } + "\r\n"
    }

    fun parseNumber(raw: String?): Double {
        var s = (raw ?: "").trim().replace(Regex("[^\\d.,-]"), "")
        if (s.isEmpty()) return 0.0
        s = when {
            Regex("^-?\\d{1,3}(\\.\\d{3})+(,\\d+)?$").matches(s) -> s.replace(".", "").replace(",", ".")
            Regex("^-?\\d+,\\d+$").matches(s) -> s.replace(",", ".")
            Regex("^-?\\d{1,3}(,\\d{3})+(\\.\\d+)?$").matches(s) -> s.replace(",", "")
            else -> s
        }
        return s.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
    }

    private fun normalizeHeader(h: String): String =
        h.lowercase().replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

    fun parseRows(text: String): List<List<String>> {
        var clean = text.removePrefix("\uFEFF")
        val lines0 = clean.split(Regex("\\r?\\n"))
        if (lines0.isNotEmpty() && Regex("^sep=.$", RegexOption.IGNORE_CASE).matches(lines0[0])) {
            clean = lines0.drop(1).joinToString("\n")
        }
        val firstLine = clean.split(Regex("\\r?\\n")).firstOrNull { it.isNotBlank() } ?: ""
        val delim = listOf(';', ',', '\t').maxByOrNull { c -> firstLine.count { it == c } } ?: ';'

        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cur = StringBuilder()
        var quoted = false
        var i = 0
        while (i < clean.length) {
            val ch = clean[i]
            if (quoted) {
                if (ch == '"') {
                    if (i + 1 < clean.length && clean[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        quoted = false
                    }
                } else {
                    cur.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> quoted = true
                    delim -> {
                        row.add(cur.toString().trim())
                        cur.clear()
                    }
                    '\n' -> {
                        row.add(cur.toString().trim())
                        rows.add(row)
                        row = mutableListOf()
                        cur.clear()
                    }
                    '\r' -> Unit
                    else -> cur.append(ch)
                }
            }
            i++
        }
        row.add(cur.toString().trim())
        rows.add(row)
        return rows.filter { r -> r.any { it.isNotEmpty() } }
    }

    fun parseAny(text: String): ParsedCsvPayload? {
        val rows = parseRows(text).toMutableList()
        if (rows.isEmpty()) return null
        var metaType = ""
        var metaId = ""
        var metaFrom = ""
        if (rows[0].isNotEmpty() && rows[0][0].uppercase().startsWith("#AGRO-")) {
            metaType = rows[0][0].uppercase().removePrefix("#AGRO-")
            metaId = rows[0].getOrNull(1) ?: ""
            metaFrom = (rows[0].getOrNull(2) ?: "").lowercase()
            rows.removeAt(0)
        }
        val header = rows.removeFirstOrNull() ?: return null
        val colMap = mutableMapOf<String, Int>()
        header.forEachIndexed { idx, h ->
            val norm = normalizeHeader(h)
            for ((key, alts) in aliases) {
                if (key !in colMap && norm in alts) {
                    colMap[key] = idx
                }
            }
        }
        val nameIdx = colMap["name"] ?: return null
        fun cell(r: List<String>, key: String): String = colMap[key]?.let { r.getOrNull(it) ?: "" } ?: ""
        val body = rows.filter { r ->
            val nm = r.getOrNull(nameIdx) ?: ""
            nm.isNotEmpty() && !nm.lowercase().startsWith("(contoh")
        }
        val isTransfer = if (metaType.isNotEmpty()) metaType == "TRANSFER"
        else ("qty" in colMap && "price" !in colMap && "category" !in colMap)
        val from = metaFrom.ifEmpty { "external" }

        return if (isTransfer) {
            if ("qty" !in colMap) return null
            val fallbackId = "CSV-${text.hashCode().toUInt().toString(16).uppercase()}"
            ParsedCsvPayload.Transfer(
                id = metaId.ifEmpty { fallbackId },
                from = from,
                items = body.map { r ->
                    TransferCsvItem(
                        sku = cell(r, "sku"),
                        name = cell(r, "name"),
                        unit = cell(r, "unit"),
                        qty = parseNumber(cell(r, "qty"))
                    )
                }
            )
        } else {
            ParsedCsvPayload.Catalog(
                from = from,
                items = body.map { r ->
                    CatalogCsvItem(
                        sku = cell(r, "sku"),
                        name = cell(r, "name"),
                        category = cell(r, "category"),
                        unit = cell(r, "unit"),
                        cost = if ("cost" in colMap) parseNumber(cell(r, "cost")).roundToLong() else null,
                        price = if ("price" in colMap) parseNumber(cell(r, "price")).roundToLong() else null,
                        minStock = if ("minStock" in colMap) parseNumber(cell(r, "minStock")) else null
                    )
                }
            )
        }
    }
}

object AgroBackupSerializer {
    fun toJson(
        products: List<ProductEntity>,
        transactions: List<StockTransactionEntity>,
        reminders: List<SyncReminderEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "AgroLestari")
        root.put("version", "2.0-native")
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))

        val dataObj = JSONObject()
        val pArr = JSONArray()
        for (p in products) {
            pArr.put(JSONObject().apply {
                put("id", p.id)
                put("sku", p.sku)
                put("name", p.name)
                put("category", p.category)
                put("unit", p.unit)
                put("cost", p.cost)
                put("price", p.price)
                put("stock", p.stock)
                put("minStock", p.minStock)
                put("location", p.location)
            })
        }
        val tArr = JSONArray()
        for (t in transactions) {
            tArr.put(JSONObject().apply {
                put("id", t.id)
                put("timestamp", t.timestamp)
                put("productId", t.productId)
                put("productSku", t.productSku)
                put("productName", t.productName)
                put("unit", t.unit)
                put("type", t.type)
                put("qty", t.qty)
                put("prevStock", t.prevStock)
                put("newStock", t.newStock)
                put("note", t.note)
            })
        }
        val rArr = JSONArray()
        for (r in reminders) {
            rArr.put(JSONObject().apply {
                put("id", r.id)
                put("text", r.text)
                put("done", r.done)
            })
        }
        dataObj.put("products", pArr)
        dataObj.put("transactions", tArr)
        dataObj.put("reminders", rArr)
        root.put("data", dataObj)
        return root.toString(2)
    }

    data class ParsedBackup(
        val products: List<ProductEntity>,
        val transactions: List<StockTransactionEntity>,
        val reminders: List<SyncReminderEntity>
    )

    fun parseJson(raw: String): ParsedBackup? {
        return try {
            val root = JSONObject(raw)
            val data = root.optJSONObject("data") ?: root
            val pArr = data.optJSONArray("products") ?: return null
            val products = mutableListOf<ProductEntity>()
            for (i in 0 until pArr.length()) {
                val o = pArr.optJSONObject(i) ?: continue
                val name = o.optString("name", "").trim()
                if (name.isEmpty()) continue
                val sku = o.optString("sku", "").trim().uppercase()
                    .ifEmpty { AgroFormatters.generateId("SKU").uppercase() }
                products.add(
                    ProductEntity(
                        id = o.optString("id", "").trim().ifEmpty { AgroFormatters.generateId("prod") },
                        sku = sku,
                        name = name,
                        category = o.optString("category", "Lainnya").trim().ifEmpty { "Lainnya" },
                        unit = o.optString("unit", "pcs").trim().ifEmpty { "pcs" },
                        cost = o.optLong("cost", 0L).coerceAtLeast(0L),
                        price = o.optLong("price", 0L).coerceAtLeast(0L),
                        stock = ((o.optDouble("stock", 0.0).takeIf { it.isFinite() } ?: 0.0) * 1000.0).roundToLong() / 1000.0,
                        minStock = ((o.optDouble("minStock", 0.0).takeIf { it.isFinite() } ?: 0.0).coerceAtLeast(0.0) * 1000.0).roundToLong() / 1000.0,
                        location = o.optString("location", "").trim()
                    )
                )
            }
            if (products.isEmpty() && pArr.length() > 0) return null

            val tArr = data.optJSONArray("transactions") ?: JSONArray()
            val transactions = mutableListOf<StockTransactionEntity>()
            for (i in 0 until tArr.length()) {
                val o = tArr.optJSONObject(i) ?: continue
                val prodName = o.optString("productName", "").trim()
                if (prodName.isEmpty()) continue
                val rawType = o.optString("type", "MASUK").uppercase()
                val type = if (rawType == "KELUAR" || rawType == "OPNAME") rawType else "MASUK"
                transactions.add(
                    StockTransactionEntity(
                        id = o.optString("id", "").trim().ifEmpty { AgroFormatters.generateId("trx") },
                        timestamp = o.optLong("timestamp", System.currentTimeMillis()).takeIf { it > 0L } ?: System.currentTimeMillis(),
                        productId = o.optString("productId", ""),
                        productSku = o.optString("productSku", ""),
                        productName = prodName,
                        unit = o.optString("unit", "pcs"),
                        type = type,
                        qty = o.optDouble("qty", 0.0).takeIf { it.isFinite() } ?: 0.0,
                        prevStock = o.optDouble("prevStock", 0.0).takeIf { it.isFinite() } ?: 0.0,
                        newStock = o.optDouble("newStock", 0.0).takeIf { it.isFinite() } ?: 0.0,
                        note = o.optString("note", "")
                    )
                )
            }

            val rArr = data.optJSONArray("reminders") ?: JSONArray()
            val reminders = mutableListOf<SyncReminderEntity>()
            for (i in 0 until rArr.length()) {
                val o = rArr.optJSONObject(i) ?: continue
                val text = o.optString("text", "").trim()
                if (text.isEmpty()) continue
                reminders.add(
                    SyncReminderEntity(
                        id = o.optString("id", "").trim().ifEmpty { AgroFormatters.generateId("rem") },
                        text = text,
                        done = o.optBoolean("done", false)
                    )
                )
            }

            ParsedBackup(
                products = products,
                transactions = transactions.sortedByDescending { it.timestamp },
                reminders = reminders
            )
        } catch (_: Exception) {
            null
        }
    }
}

object NativeShareHelper {
    fun shareTextFile(context: Context, filename: String, content: String, mimeType: String, chooserTitle: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, filename)
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
