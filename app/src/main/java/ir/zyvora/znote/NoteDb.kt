package ir.zyvora.znote

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class NoteDb(private val context: Context) : SQLiteOpenHelper(context, "znote.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) { db.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, body TEXT NOT NULL, updated INTEGER NOT NULL)") }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun all(): List<Note> {
        val out = mutableListOf<Note>(); readableDatabase.rawQuery("SELECT id,title,body,updated FROM notes ORDER BY updated DESC", null).use { c ->
            while (c.moveToNext()) out.add(Note(c.getLong(0), CryptoBox.decrypt(context, c.getString(1)), CryptoBox.decrypt(context, c.getString(2)), c.getLong(3)))
        }; return out
    }
    fun save(id: Long?, title: String, body: String) {
        val v = ContentValues().apply { put("title", CryptoBox.encrypt(context, title)); put("body", CryptoBox.encrypt(context, body)); put("updated", System.currentTimeMillis()) }
        if (id == null) writableDatabase.insert("notes", null, v) else writableDatabase.update("notes", v, "id=?", arrayOf(id.toString()))
    }
}
data class Note(val id: Long, val title: String, val body: String, val updated: Long)
