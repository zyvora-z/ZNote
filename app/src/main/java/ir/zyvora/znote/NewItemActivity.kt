package ir.zyvora.znote

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class NewItemActivity : AppCompatActivity() {
    private lateinit var db: NoteDb
    private lateinit var root: LinearLayout
    private var kind = ""
    private var lat = ""
    private var lon = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = NoteDb(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFFF5F7FC.toInt())
        }
        setContentView(ScrollView(this).apply { addView(root) })
        showChooser()
    }
    private fun header(title: String, subtitle: String) {
        root.removeAllViews()
        root.addView(TextView(this).apply { text = "‹   بازگشت"; textSize = 16f; setTextColor(0xFF2457D6.toInt()); setPadding(0,0,0,24)
            setOnClickListener { if (kind.isEmpty()) finish() else showChooser() } })
        root.addView(TextView(this).apply { text = title; textSize = 26f; setTextColor(0xFF172B4D.toInt()); setTypeface(null, 1) })
        root.addView(TextView(this).apply { text = subtitle; textSize = 14f; setTextColor(0xFF7A869A.toInt()); setPadding(0,8,0,24) })
    }
    private fun showChooser() {
        kind = ""
        header("چه چیزی می‌خواهی بسازی؟", "نوع مورد جدید را انتخاب کن")
        choice("یادداشت جدید", "متن، ایده یا اطلاعات مهم") { kind = "note"; showNoteForm() }
        choice("لوکیشن جدید", "مکان و آدرس موردنظر") { kind = "location"; showLocationForm() }
        choice("کارت یا حساب بانکی", "اطلاعات بانکی رمزگذاری‌شده") { kind = "bank"; showBankForm() }
    }
    private fun choice(title: String, sub: String, action: () -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(22,20,22,20)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        box.addView(TextView(this).apply { text = title; textSize = 19f; setTextColor(0xFF172B4D.toInt()); setTypeface(null,1) })
        box.addView(TextView(this).apply { text = sub; textSize = 13f; setTextColor(0xFF7A869A.toInt()); setPadding(0,6,0,0) })
        root.addView(box, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = 14 })
        box.setOnClickListener { action() }
    }
    private fun field(hintText: String, multiline: Boolean = false): EditText {
        return EditText(this).apply {
            hint = hintText; textSize = 16f; setPadding(16,12,16,12)
            if (multiline) { minLines = 5; gravity = android.view.Gravity.TOP; inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE }
            else isSingleLine = true
            root.addView(this, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = 12 })
        }
    }
    private fun button(label: String, action: () -> Unit) {
        root.addView(Button(this).apply { text = label; setOnClickListener { action() } },
            LinearLayout.LayoutParams(-1,-2).apply { topMargin = 8; bottomMargin = 12 })
    }
    private fun showNoteForm() {
        header("یادداشت جدید", "یادداشتت را بنویس و ذخیره کن")
        val title = field("عنوان یادداشت")
        val body = field("متن یادداشت...", true)
        button("ذخیره یادداشت") {
            if (title.text.isBlank() && body.text.isBlank()) { toast("یادداشت خالی است"); return@button }
            db.save(null, title.text.toString().ifBlank { "بدون عنوان" }, body.text.toString())
            toast("یادداشت ذخیره شد"); finish()
        }
    }
    private fun showLocationForm() {
        header("لوکیشن جدید", "مکان را با آدرس یا GPS ذخیره کن")
        val title = field("نام مکان")
        val address = field("آدرس یا توضیحات مکان")
        val description = field("یادداشت درباره این مکان", true)
        val coords = TextView(this).apply { text = "مختصات: ثبت نشده"; textSize = 13f; setTextColor(0xFF667085.toInt()); setPadding(0,8,0,8) }
        root.addView(coords)
        button("ثبت موقعیت فعلی با GPS") {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (!granted) { ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 52); return@button }
            try {
                val lm = getSystemService(LOCATION_SERVICE) as LocationManager
                val loc: Location? = try { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) } catch (_: Exception) { null }
                    ?: try { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) } catch (_: Exception) { null }
                if (loc == null) toast("موقعیت در دسترس نیست؛ GPS را روشن کن")
                else { lat = loc.latitude.toString(); lon = loc.longitude.toString(); coords.text = "مختصات: $lat, $lon" }
            } catch (_: SecurityException) { toast("دسترسی موقعیت داده نشد") }
        }
        button("ذخیره لوکیشن") {
            if (title.text.isBlank() && address.text.isBlank() && lat.isBlank()) { toast("نام، آدرس یا موقعیت لازم است"); return@button }
            db.saveLocation(LocationRecord(null, title.text.toString().ifBlank { "مکان ذخیره‌شده" }, address.text.toString(), description.text.toString(), lat, lon))
            toast("لوکیشن ذخیره شد"); finish()
        }
    }
    private fun showBankForm() {
        header("کارت یا حساب جدید", "اطلاعات روی دستگاه رمزگذاری می‌شود")
        val bank = field("نام بانک")
        val owner = Spinner(this).apply {
            adapter = ArrayAdapter(this@NewItemActivity, android.R.layout.simple_spinner_dropdown_item, listOf("متعلق به خودم", "متعلق به شخص دیگر"))
            root.addView(this, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = 12 })
        }
        val account = field("شماره حساب / شبا")
        val card = field("شماره کارت").apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        val holder = field("نام صاحب حساب")
        val expiry = field("تاریخ انقضا (اختیاری)")
        root.addView(TextView(this).apply { text = "CVV2 و رمز کارت ذخیره نمی‌شوند."; textSize = 12f; setTextColor(0xFF7A869A.toInt()) })
        button("ذخیره اطلاعات بانکی") {
            if (bank.text.isBlank()) { bank.error = "نام بانک را وارد کن"; return@button }
            db.saveBank(BankRecord(null, bank.text.toString(), if (owner.selectedItemPosition == 1) "شخص دیگر" else "خودم",
                account.text.toString(), card.text.toString(), holder.text.toString(), expiry.text.toString()))
            toast("اطلاعات بانکی ذخیره شد"); finish()
        }
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 52 && grantResults.any { it == PackageManager.PERMISSION_GRANTED }) toast("دوباره روی ثبت موقعیت فعلی بزن")
    }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
