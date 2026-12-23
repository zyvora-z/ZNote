package ir.zyvora.znote

import android.Manifest
import android.app.Activity
import android.content.*
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.text.*
import android.text.InputType
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var db: NoteDb
    private lateinit var title: EditText
    private lateinit var body: EditText
    private lateinit var search: EditText
    private lateinit var notesList: ListView
    private lateinit var banksList: ListView
    private var selectedId: Long? = null
    private var visibleNotes: List<Note> = emptyList()
    private var banks: List<BankRecord> = emptyList()
    private var pendingExport: ByteArray? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        db = NoteDb(this)
        title = findViewById(R.id.titleInput)
        body = findViewById(R.id.bodyInput)
        search = findViewById(R.id.searchInput)
        notesList = findViewById(R.id.notesList)
        banksList = findViewById(R.id.banksList)
        findViewById<Button>(R.id.saveButton).setOnClickListener { save() }
        findViewById<Button>(R.id.newButton).setOnClickListener { clearEditor() }
        findViewById<Button>(R.id.locationButton).setOnClickListener { addLocation() }
        findViewById<Button>(R.id.deleteButton).setOnClickListener { deleteSelectedNote() }
        findViewById<Button>(R.id.addBankButton).setOnClickListener { showBankDialog(null) }
        findViewById<Button>(R.id.exportButton).setOnClickListener { beginExport() }
        findViewById<Button>(R.id.importButton).setOnClickListener { chooseImport() }
        notesList.setOnItemClickListener { _, _, p, _ ->
            val n = visibleNotes[p]; selectedId = n.id; title.setText(n.title); body.setText(n.body)
        }
        banksList.setOnItemClickListener { _, _, p, _ -> copyBank(banks[p]) }
        banksList.setOnItemLongClickListener { _, _, p, _ ->
            val item = banks[p]
            AlertDialog.Builder(this).setTitle(item.bank)
                .setItems(arrayOf("ویرایش", "کپی اطلاعات", "حذف")) { _, choice ->
                    when (choice) {
                        0 -> showBankDialog(item)
                        1 -> copyBank(item)
                        2 -> AlertDialog.Builder(this).setMessage("این مورد حذف شود؟")
                            .setNegativeButton("انصراف", null)
                            .setPositiveButton("حذف") { _, _ -> db.deleteBank(item.id!!); refreshBanks() }.show()
                    }
                }.setNegativeButton("بستن", null).show()
            true
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refreshNotes(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: Editable?) {}
        })
        refresh()
    }

    private fun save() {
        val t = title.text.toString().trim(); val b = body.text.toString()
        if (t.isEmpty() && b.isBlank()) { toast("یادداشت خالی است"); return }
        db.save(selectedId, t.ifEmpty { "بدون عنوان" }, b)
        clearEditor(); refreshNotes(search.text.toString()); toast("یادداشت ذخیره شد")
    }
    private fun clearEditor() { selectedId = null; title.setText(""); body.setText(""); title.requestFocus() }
    private fun deleteSelectedNote() {
        val id = selectedId
        if (id == null) { toast("ابتدا یک یادداشت انتخاب کنید"); return }
        AlertDialog.Builder(this).setTitle("حذف یادداشت").setMessage("این یادداشت حذف شود؟")
            .setNegativeButton("انصراف", null).setPositiveButton("حذف") { _, _ ->
                db.deleteNote(id); clearEditor(); refreshNotes(search.text.toString())
            }.show()
    }
    private fun refresh() { refreshNotes(search.text.toString()); refreshBanks() }
    private fun refreshNotes(q: String) {
        visibleNotes = db.all().filter { it.title.contains(q, true) || it.body.contains(q, true) }
        notesList.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, visibleNotes.map { it.title.ifBlank { "بدون عنوان" } })
    }
    private fun refreshBanks() {
        banks = db.allBanks()
        banksList.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1,
            banks.map { b -> b.bank + " • " + b.ownerType + " • " + mask(if (b.card.isBlank()) b.account else b.card) })
    }
    private fun mask(v: String) = if (v.length <= 4) v else "•••• " + v.takeLast(4)
    private fun toast(v: String) = Toast.makeText(this, v, Toast.LENGTH_SHORT).show()

    private fun showBankDialog(existing: BankRecord?) {
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 8, 48, 4) }
        fun field(h: String, v: String = ""): EditText = EditText(this).apply {
            hint = h; setText(v); isSingleLine = true; panel.addView(this)
        }
        val bank = field("نام بانک", existing?.bank.orEmpty())
        val owner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("متعلق به خودم", "متعلق به شخص دیگر"))
            setSelection(if (existing?.ownerType == "شخص دیگر") 1 else 0)
            panel.addView(this)
        }
        val account = field("شماره حساب / شبا", existing?.account.orEmpty())
        val card = field("شماره کارت", existing?.card.orEmpty()).apply { inputType = InputType.TYPE_CLASS_NUMBER }
        val holder = field("نام صاحب حساب", existing?.holder.orEmpty())
        val expiry = field("تاریخ انقضا (اختیاری)", existing?.expiry.orEmpty())
        panel.addView(TextView(this).apply { text = "CVV2 و رمز کارت ذخیره نمی‌شوند."; textSize = 12f })
        val dialog = AlertDialog.Builder(this).setTitle("اطلاعات بانکی").setView(panel)
            .setNegativeButton("انصراف", null).setPositiveButton("ذخیره", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (bank.text.isBlank()) { bank.error = "نام بانک را وارد کنید"; return@setOnClickListener }
                db.saveBank(BankRecord(existing?.id, bank.text.toString().trim(),
                    if (owner.selectedItemPosition == 1) "شخص دیگر" else "خودم",
                    account.text.toString().trim(), card.text.toString().trim(),
                    holder.text.toString().trim(), expiry.text.toString().trim()))
                refreshBanks(); dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun copyBank(b: BankRecord) {
        val value = "بانک: " + b.bank + "\nمالکیت: " + b.ownerType +
            (if (b.account.isBlank()) "" else "\nحساب: " + b.account) +
            (if (b.card.isBlank()) "" else "\nکارت: " + b.card) +
            (if (b.holder.isBlank()) "" else "\nصاحب حساب: " + b.holder) +
            (if (b.expiry.isBlank()) "" else "\nانقضا: " + b.expiry)
        (getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("ZNote", value))
        toast("اطلاعات کپی شد")
    }

    private fun addLocation() {
        val ok = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!ok) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION), 41)
            return
        }
        try {
            val lm = getSystemService(LOCATION_SERVICE) as LocationManager
            val loc: Location? = try { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) } catch (_: Exception) { null }
                ?: try { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) } catch (_: Exception) { null }
            if (loc == null) toast("موقعیت در دسترس نیست؛ مکان‌یابی را روشن کنید")
            else body.append("\n\nموقعیت: " + loc.latitude + ", " + loc.longitude)
        } catch (_: SecurityException) { toast("دسترسی موقعیت داده نشد") }
    }

    private fun askPassword(titleText: String, action: (CharArray) -> Unit) {
        val input = EditText(this).apply {
            hint = "گذرواژه (حداقل ۸ نویسه)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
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
        askPassword("رمزگذاری پشتیبان") { pass ->
            try {
                pendingExport = BackupCrypto.encrypt(db.exportJson().toByteArray(Charsets.UTF_8), pass)
                pass.fill('\u0000')
                val i = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE); type = "application/octet-stream"
                    putExtra(Intent.EXTRA_TITLE, "ZNote-backup.znote")
                }
                startActivityForResult(i, 81)
            } catch (e: Exception) { toast(e.message ?: "ساخت پشتیبان ناموفق بود") }
        }
    }
    private fun chooseImport() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }
        startActivityForResult(i, 82)
    }
    @Deprecated("Retained for Android 7 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK || data?.data == null) return
        val uri = data.data!!
        if (requestCode == 81) {
            try {
                val bytes = pendingExport ?: return
                contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw Exception("فایل قابل نوشتن نیست")
                pendingExport = null; toast("پشتیبان رمزگذاری‌شده ذخیره شد")
            } catch (e: Exception) { toast(e.message ?: "ذخیره ناموفق بود") }
        } else if (requestCode == 82) {
            try {
                val encrypted = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw Exception("فایل قابل خواندن نیست")
                askPassword("گذرواژه فایل ZNote") { pass ->
                    try {
                        val plain = BackupCrypto.decrypt(encrypted, pass); pass.fill('\u0000')
                        db.importJson(String(plain, Charsets.UTF_8)); refresh(); toast("بازیابی انجام شد")
                    } catch (_: Exception) { toast("گذرواژه اشتباه است یا فایل آسیب دیده") }
                }
            } catch (e: Exception) { toast(e.message ?: "خواندن فایل ناموفق بود") }
        }
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41 && grantResults.any { it == PackageManager.PERMISSION_GRANTED }) addLocation()
    }
}
