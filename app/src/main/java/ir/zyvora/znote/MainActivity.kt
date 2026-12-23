package ir.zyvora.znote

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {
    private lateinit var db: NoteDb
    private lateinit var search: EditText
    private lateinit var notesList: ListView
    private lateinit var locationsList: ListView
    private lateinit var cardsList: ListView
    private lateinit var notesTab: TextView
    private lateinit var locationsTab: TextView
    private lateinit var cardsTab: TextView
    private var activeTab = "notes"
    private var visibleNotes: List<Note> = emptyList()
    private var locations: List<LocationRecord> = emptyList()
    private var cards: List<BankRecord> = emptyList()
    private var pendingExport: ByteArray? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        db = NoteDb(this)
        search = findViewById(R.id.searchInput)
        notesList = findViewById(R.id.notesList)
        locationsList = findViewById(R.id.locationsList)
        cardsList = findViewById(R.id.cardsList)
        notesTab = findViewById(R.id.notesTab)
        locationsTab = findViewById(R.id.locationsTab)
        cardsTab = findViewById(R.id.cardsTab)

        notesTab.setOnClickListener { selectTab("notes") }
        locationsTab.setOnClickListener { selectTab("locations") }
        cardsTab.setOnClickListener { selectTab("cards") }
        findViewById<FloatingActionButton>(R.id.addFab).setOnClickListener {
            startActivity(Intent(this, NewItemActivity::class.java))
        }
        findViewById<TextView>(R.id.trashAction).setOnClickListener { startActivity(Intent(this, TrashActivity::class.java)) }
        findViewById<TextView>(R.id.exportAction).setOnClickListener { beginExport() }
        findViewById<TextView>(R.id.importAction).setOnClickListener { chooseImport() }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refreshNotes(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: Editable?) {}
        })
        notesList.setOnItemClickListener { _, _, p, _ -> openDetail("note", visibleNotes[p].id) }
        locationsList.setOnItemClickListener { _, _, p, _ -> openDetail("location", locations[p].id!!) }
        cardsList.setOnItemClickListener { _, _, p, _ -> openDetail("bank", cards[p].id!!) }
        selectTab("notes")
        refreshAll()
    }

    override fun onResume() { super.onResume(); if (::db.isInitialized) refreshAll() }

    private fun openDetail(type: String, id: Long) {
        startActivity(Intent(this, DetailActivity::class.java).putExtra("type", type).putExtra("id", id))
    }
    private fun selectTab(tab: String) {
        activeTab = tab
        notesList.visibility = if (tab == "notes") android.view.View.VISIBLE else android.view.View.GONE
        locationsList.visibility = if (tab == "locations") android.view.View.VISIBLE else android.view.View.GONE
        cardsList.visibility = if (tab == "cards") android.view.View.VISIBLE else android.view.View.GONE
        search.visibility = if (tab == "notes") android.view.View.VISIBLE else android.view.View.GONE
        val active = 0xFF2457D6.toInt()
        val idle = 0xFF667085.toInt()
        notesTab.setTextColor(if (tab == "notes") active else idle)
        locationsTab.setTextColor(if (tab == "locations") active else idle)
        cardsTab.setTextColor(if (tab == "cards") active else idle)
        notesTab.setBackgroundResource(if (tab == "notes") R.drawable.bg_tab_selected else R.drawable.bg_tab)
        locationsTab.setBackgroundResource(if (tab == "locations") R.drawable.bg_tab_selected else R.drawable.bg_tab)
        cardsTab.setBackgroundResource(if (tab == "cards") R.drawable.bg_tab_selected else R.drawable.bg_tab)
        findViewById<TextView>(R.id.pageTitle).text = when(tab) {
            "locations" -> "لوکیشن‌های من"
            "cards" -> "کارت‌ها و حساب‌ها"
            else -> "یادداشت‌های من"
        }
        findViewById<TextView>(R.id.pageSubtitle).text = when(tab) {
            "locations" -> "مکان‌های مهمت را ذخیره کن"
            "cards" -> "اطلاعات بانکی رمزگذاری‌شده"
            else -> "هر چیزی که نباید فراموش کنی"
        }
        findViewById<TextView>(R.id.emptyState).text = when(tab) {
            "locations" -> "هنوز لوکیشنی ذخیره نکردی"
            "cards" -> "هنوز کارتی ثبت نکردی"
            else -> "اولین یادداشتت را بساز"
        }
        updateEmpty()
    }
    private fun refreshAll() {
        refreshNotes(search.text.toString())
        locations = db.allLocations()
        cards = db.allBanks()
        locationsList.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_2, android.R.id.text1,
            locations.map { it.title + "\n" + (it.address.ifBlank { it.description.ifBlank { "لوکیشن ذخیره‌شده" } }) })
        cardsList.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_2, android.R.id.text1,
            cards.map { it.bank + " • " + it.ownerType + "\n" + mask(if (it.card.isBlank()) it.account else it.card) })
        updateEmpty()
    }
    private fun refreshNotes(query: String) {
        if (!::db.isInitialized) return
        visibleNotes = db.all().filter { it.title.contains(query, true) || it.body.contains(query, true) }
        notesList.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_2, android.R.id.text1,
            visibleNotes.map { it.title + "\n" + it.body.replace("\n", " ").take(90) })
        updateEmpty()
    }
    private fun updateEmpty() {
        val count = when(activeTab) { "locations" -> locations.size; "cards" -> cards.size; else -> visibleNotes.size }
        findViewById<TextView>(R.id.emptyState).visibility = if (count == 0) android.view.View.VISIBLE else android.view.View.GONE
    }
    private fun mask(v: String) = if (v.length <= 4) v else "•••• " + v.takeLast(4)

    private fun askPassword(titleText: String, action: (CharArray) -> Unit) {
        val input = EditText(this).apply {
            hint = "گذرواژه (حداقل ۸ نویسه)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val dialog = AlertDialog.Builder(this).setTitle(titleText).setView(input)
            .setNegativeButton("انصراف", null).setPositiveButton("ادامه", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val p = input.text.toString()
                if (p.length < 8) { input.error = "حداقل ۸ نویسه لازم است"; return@setOnClickListener }
                action(p.toCharArray()); input.text.clear(); dialog.dismiss()
            }
        }
        dialog.show()
    }
    private fun beginExport() {
        askPassword("ساخت پشتیبان رمزگذاری‌شده") { pass ->
            try {
                pendingExport = BackupCrypto.encrypt(db.exportJson().toByteArray(Charsets.UTF_8), pass)
                pass.fill('\u0000')
                val i = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE); type = "application/octet-stream"
                    putExtra(Intent.EXTRA_TITLE, "ZNote-backup.znote")
                }
                startActivityForResult(i, 81)
            } catch (e: Exception) { Toast.makeText(this, e.message ?: "ساخت پشتیبان ناموفق بود", Toast.LENGTH_LONG).show() }
        }
    }
    private fun chooseImport() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
        }, 82)
    }
    @Deprecated("Retained for Android 7 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK || data?.data == null) return
        try {
            if (requestCode == 81) {
                val bytes = pendingExport ?: return
                contentResolver.openOutputStream(data.data!!)?.use { it.write(bytes) } ?: throw Exception("فایل قابل نوشتن نیست")
                pendingExport = null
                Toast.makeText(this, "فایل پشتیبان ذخیره شد", Toast.LENGTH_LONG).show()
            } else if (requestCode == 82) {
                val encrypted = contentResolver.openInputStream(data.data!!)?.use { it.readBytes() } ?: throw Exception("فایل قابل خواندن نیست")
                askPassword("گذرواژه فایل ZNote") { pass ->
                    try {
                        val plain = BackupCrypto.decrypt(encrypted, pass); pass.fill('\u0000')
                        db.importJson(String(plain, Charsets.UTF_8)); refreshAll()
                        Toast.makeText(this, "بازیابی انجام شد", Toast.LENGTH_LONG).show()
                    } catch (_: Exception) { Toast.makeText(this, "گذرواژه اشتباه است یا فایل آسیب دیده", Toast.LENGTH_LONG).show() }
                }
            }
        } catch (e: Exception) { Toast.makeText(this, e.message ?: "عملیات ناموفق بود", Toast.LENGTH_LONG).show() }
    }
}
