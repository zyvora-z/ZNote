package ir.zyvora.znote

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class NoteDb(private val context: Context) : SQLiteOpenHelper(context, "znote.db", null, 4) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, body TEXT NOT NULL, updated INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE bank_records(id INTEGER PRIMARY KEY AUTOINCREMENT, bank TEXT NOT NULL, owner_type TEXT NOT NULL, account TEXT NOT NULL, card TEXT NOT NULL, holder TEXT NOT NULL, expiry TEXT NOT NULL, updated INTEGER NOT NULL, deleted INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE locations(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, address TEXT NOT NULL, description TEXT NOT NULL, latitude TEXT NOT NULL, longitude TEXT NOT NULL, updated INTEGER NOT NULL, deleted INTEGER NOT NULL DEFAULT 0)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("CREATE TABLE IF NOT EXISTS bank_records(id INTEGER PRIMARY KEY AUTOINCREMENT, bank TEXT NOT NULL, owner_type TEXT NOT NULL, account TEXT NOT NULL, card TEXT NOT NULL, holder TEXT NOT NULL, expiry TEXT NOT NULL, updated INTEGER NOT NULL)")
        if (oldVersion < 3) db.execSQL("CREATE TABLE IF NOT EXISTS locations(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, address TEXT NOT NULL, description TEXT NOT NULL, latitude TEXT NOT NULL, longitude TEXT NOT NULL, updated INTEGER NOT NULL, deleted INTEGER NOT NULL DEFAULT 0)")
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE notes ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE bank_records ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE locations ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0")
        }
    }

    fun all(): List<Note> {
        val out = mutableListOf<Note>()
        readableDatabase.rawQuery("SELECT id,title,body,updated FROM notes WHERE deleted=0 ORDER BY updated DESC", null).use { c ->
            while (c.moveToNext()) out.add(Note(c.getLong(0), dec(c.getString(1)), dec(c.getString(2)), c.getLong(3)))
        }
        return out
    }
    fun getNote(id: Long): Note? = all().firstOrNull { it.id == id }
    fun save(id: Long?, title: String, body: String) {
        val v = ContentValues().apply {
            put("title", enc(title)); put("body", enc(body)); put("updated", System.currentTimeMillis())
        }
        if (id == null) writableDatabase.insert("notes", null, v)
        else writableDatabase.update("notes", v, "id=?", arrayOf(id.toString()))
    }
    fun deleteNote(id: Long) { writableDatabase.update("notes", ContentValues().apply { put("deleted", 1) }, "id=?", arrayOf(id.toString())) }

    fun allBanks(): List<BankRecord> {
        val out = mutableListOf<BankRecord>()
        readableDatabase.rawQuery("SELECT id,bank,owner_type,account,card,holder,expiry,updated FROM bank_records WHERE deleted=0 ORDER BY updated DESC", null).use { c ->
            while (c.moveToNext()) out.add(BankRecord(c.getLong(0), dec(c.getString(1)), dec(c.getString(2)), dec(c.getString(3)), dec(c.getString(4)), dec(c.getString(5)), dec(c.getString(6)), c.getLong(7)))
        }
        return out
    }
    fun getBank(id: Long): BankRecord? = allBanks().firstOrNull { it.id == id }
    fun saveBank(record: BankRecord) {
        val v = ContentValues().apply {
            put("bank", enc(record.bank)); put("owner_type", enc(record.ownerType)); put("account", enc(record.account))
            put("card", enc(record.card)); put("holder", enc(record.holder)); put("expiry", enc(record.expiry))
            put("updated", System.currentTimeMillis())
        }
        if (record.id == null) writableDatabase.insert("bank_records", null, v)
        else writableDatabase.update("bank_records", v, "id=?", arrayOf(record.id.toString()))
    }
    fun deleteBank(id: Long) { writableDatabase.update("bank_records", ContentValues().apply { put("deleted", 1) }, "id=?", arrayOf(id.toString())) }

    fun allLocations(): List<LocationRecord> {
        val out = mutableListOf<LocationRecord>()
        readableDatabase.rawQuery("SELECT id,title,address,description,latitude,longitude,updated FROM locations WHERE deleted=0 ORDER BY updated DESC", null).use { c ->
            while (c.moveToNext()) out.add(LocationRecord(c.getLong(0), dec(c.getString(1)), dec(c.getString(2)), dec(c.getString(3)), dec(c.getString(4)), dec(c.getString(5)), c.getLong(6)))
        }
        return out
    }
    fun getLocation(id: Long): LocationRecord? = allLocations().firstOrNull { it.id == id }
    fun saveLocation(item: LocationRecord) {
        val v = ContentValues().apply {
            put("title", enc(item.title)); put("address", enc(item.address)); put("description", enc(item.description))
            put("latitude", enc(item.latitude)); put("longitude", enc(item.longitude)); put("updated", System.currentTimeMillis())
        }
        if (item.id == null) writableDatabase.insert("locations", null, v)
        else writableDatabase.update("locations", v, "id=?", arrayOf(item.id.toString()))
    }
    fun deleteLocation(id: Long) { writableDatabase.update("locations", ContentValues().apply { put("deleted", 1) }, "id=?", arrayOf(id.toString())) }


    fun trashItems(): List<TrashItem> {
        val out = mutableListOf<TrashItem>()
        readableDatabase.rawQuery("SELECT id,title,updated FROM notes WHERE deleted=1 ORDER BY updated DESC", null).use { c ->
            while(c.moveToNext()) out.add(TrashItem("note", c.getLong(0), dec(c.getString(1)), c.getLong(2)))
        }
        readableDatabase.rawQuery("SELECT id,bank,updated FROM bank_records WHERE deleted=1 ORDER BY updated DESC", null).use { c ->
            while(c.moveToNext()) out.add(TrashItem("bank", c.getLong(0), dec(c.getString(1)), c.getLong(2)))
        }
        readableDatabase.rawQuery("SELECT id,title,updated FROM locations WHERE deleted=1 ORDER BY updated DESC", null).use { c ->
            while(c.moveToNext()) out.add(TrashItem("location", c.getLong(0), dec(c.getString(1)), c.getLong(2)))
        }
        return out.sortedByDescending { it.updated }
    }
    fun restore(type: String, id: Long) {
        writableDatabase.update(tableFor(type), ContentValues().apply { put("deleted", 0) }, "id=?", arrayOf(id.toString()))
    }
    fun permanentlyDelete(type: String, id: Long) {
        writableDatabase.delete(tableFor(type), "id=?", arrayOf(id.toString()))
    }
    fun emptyTrash() {
        writableDatabase.delete("notes", "deleted=1", null)
        writableDatabase.delete("bank_records", "deleted=1", null)
        writableDatabase.delete("locations", "deleted=1", null)
    }
    private fun tableFor(type: String) = when(type) {
        "note" -> "notes"
        "bank" -> "bank_records"
        "location" -> "locations"
        else -> throw IllegalArgumentException("نوع آیتم نامعتبر است")
    }

    private fun enc(v: String) = CryptoBox.encrypt(context, v)
    private fun dec(v: String) = CryptoBox.decrypt(context, v)

    fun exportJson(): String {
        val root = org.json.JSONObject()
        val noteArray = org.json.JSONArray()
        all().forEach { n -> noteArray.put(org.json.JSONObject().put("title", n.title).put("body", n.body).put("updated", n.updated)) }
        val bankArray = org.json.JSONArray()
        allBanks().forEach { b -> bankArray.put(org.json.JSONObject().put("bank", b.bank).put("ownerType", b.ownerType).put("account", b.account).put("card", b.card).put("holder", b.holder).put("expiry", b.expiry).put("updated", b.updated)) }
        val locationArray = org.json.JSONArray()
        allLocations().forEach { l -> locationArray.put(org.json.JSONObject().put("title", l.title).put("address", l.address).put("description", l.description).put("latitude", l.latitude).put("longitude", l.longitude).put("updated", l.updated)) }
        root.put("format", "ZNOTE").put("version", 2).put("notes", noteArray).put("banks", bankArray).put("locations", locationArray)
        return root.toString()
    }

    fun importJson(json: String) {
        val root = org.json.JSONObject(json)
        require(root.optString("format") == "ZNOTE") { "فایل ZNote معتبر نیست" }
        val notes = root.optJSONArray("notes") ?: org.json.JSONArray()
        val banks = root.optJSONArray("banks") ?: org.json.JSONArray()
        val locations = root.optJSONArray("locations") ?: org.json.JSONArray()
        val database = writableDatabase
        database.beginTransaction()
        try {
            for (i in 0 until notes.length()) {
                val n = notes.getJSONObject(i); save(null, n.optString("title"), n.optString("body"))
            }
            for (i in 0 until banks.length()) {
                val b = banks.getJSONObject(i)
                saveBank(BankRecord(null, b.optString("bank"), b.optString("ownerType"), b.optString("account"), b.optString("card"), b.optString("holder"), b.optString("expiry"), b.optLong("updated")))
            }
            for (i in 0 until locations.length()) {
                val l = locations.getJSONObject(i)
                saveLocation(LocationRecord(null, l.optString("title"), l.optString("address"), l.optString("description"), l.optString("latitude"), l.optString("longitude"), l.optLong("updated")))
            }
            database.setTransactionSuccessful()
        } finally { database.endTransaction() }
    }
}

data class Note(val id: Long, val title: String, val body: String, val updated: Long)
data class BankRecord(val id: Long?, val bank: String, val ownerType: String, val account: String, val card: String, val holder: String, val expiry: String, val updated: Long = System.currentTimeMillis())
data class TrashItem(val type: String, val id: Long, val title: String, val updated: Long)
data class LocationRecord(val id: Long?, val title: String, val address: String, val description: String, val latitude: String, val longitude: String, val updated: Long = System.currentTimeMillis())
