package ir.zyvora.znote

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class NoteDb(private val context: Context) : SQLiteOpenHelper(context, "znote.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, body TEXT NOT NULL, updated INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE bank_records(id INTEGER PRIMARY KEY AUTOINCREMENT, bank TEXT NOT NULL, owner_type TEXT NOT NULL, account TEXT NOT NULL, card TEXT NOT NULL, holder TEXT NOT NULL, expiry TEXT NOT NULL, updated INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("CREATE TABLE IF NOT EXISTS bank_records(id INTEGER PRIMARY KEY AUTOINCREMENT, bank TEXT NOT NULL, owner_type TEXT NOT NULL, account TEXT NOT NULL, card TEXT NOT NULL, holder TEXT NOT NULL, expiry TEXT NOT NULL, updated INTEGER NOT NULL)")
    }

    fun all(): List<Note> {
        val out = mutableListOf<Note>()
        readableDatabase.rawQuery("SELECT id,title,body,updated FROM notes ORDER BY updated DESC", null).use { c ->
            while (c.moveToNext()) out.add(Note(c.getLong(0), CryptoBox.decrypt(context, c.getString(1)), CryptoBox.decrypt(context, c.getString(2)), c.getLong(3)))
        }
        return out
    }

    fun save(id: Long?, title: String, body: String) {
        val v = ContentValues().apply {
            put("title", CryptoBox.encrypt(context, title))
            put("body", CryptoBox.encrypt(context, body))
            put("updated", System.currentTimeMillis())
        }
        if (id == null) writableDatabase.insert("notes", null, v)
        else writableDatabase.update("notes", v, "id=?", arrayOf(id.toString()))
    }

    fun deleteNote(id: Long) { writableDatabase.delete("notes", "id=?", arrayOf(id.toString())) }

    fun allBanks(): List<BankRecord> {
        val out = mutableListOf<BankRecord>()
        readableDatabase.rawQuery("SELECT id,bank,owner_type,account,card,holder,expiry,updated FROM bank_records ORDER BY updated DESC", null).use { c ->
            while (c.moveToNext()) out.add(BankRecord(c.getLong(0), dec(c.getString(1)), dec(c.getString(2)), dec(c.getString(3)), dec(c.getString(4)), dec(c.getString(5)), dec(c.getString(6)), c.getLong(7)))
        }
        return out
    }

    private fun dec(value: String) = CryptoBox.decrypt(context, value)

    fun saveBank(record: BankRecord) {
        val v = ContentValues().apply {
            put("bank", CryptoBox.encrypt(context, record.bank))
            put("owner_type", CryptoBox.encrypt(context, record.ownerType))
            put("account", CryptoBox.encrypt(context, record.account))
            put("card", CryptoBox.encrypt(context, record.card))
            put("holder", CryptoBox.encrypt(context, record.holder))
            put("expiry", CryptoBox.encrypt(context, record.expiry))
            put("updated", System.currentTimeMillis())
        }
        if (record.id == null) writableDatabase.insert("bank_records", null, v)
        else writableDatabase.update("bank_records", v, "id=?", arrayOf(record.id.toString()))
    }

    fun deleteBank(id: Long) { writableDatabase.delete("bank_records", "id=?", arrayOf(id.toString())) }

    fun exportJson(): String {
        val root = org.json.JSONObject()
        val noteArray = org.json.JSONArray()
        all().forEach { n -> noteArray.put(org.json.JSONObject().put("title", n.title).put("body", n.body).put("updated", n.updated)) }
        val bankArray = org.json.JSONArray()
        allBanks().forEach { b ->
            bankArray.put(org.json.JSONObject().put("bank", b.bank).put("ownerType", b.ownerType).put("account", b.account).put("card", b.card).put("holder", b.holder).put("expiry", b.expiry).put("updated", b.updated))
        }
        root.put("format", "ZNOTE").put("version", 1).put("notes", noteArray).put("banks", bankArray)
        return root.toString()
    }

    fun importJson(json: String) {
        val root = org.json.JSONObject(json)
        require(root.optString("format") == "ZNOTE") { "فایل ZNote معتبر نیست" }
        val notes = root.getJSONArray("notes")
        val banks = root.getJSONArray("banks")
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (i in 0 until notes.length()) {
                val n = notes.getJSONObject(i)
                save(null, n.optString("title"), n.optString("body"))
            }
            for (i in 0 until banks.length()) {
                val b = banks.getJSONObject(i)
                saveBank(BankRecord(null, b.optString("bank"), b.optString("ownerType"), b.optString("account"), b.optString("card"), b.optString("holder"), b.optString("expiry"), b.optLong("updated")))
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
}

data class Note(val id: Long, val title: String, val body: String, val updated: Long)
data class BankRecord(val id: Long?, val bank: String, val ownerType: String, val account: String, val card: String, val holder: String, val expiry: String, val updated: Long = System.currentTimeMillis())
