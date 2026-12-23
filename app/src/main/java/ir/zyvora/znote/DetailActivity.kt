package ir.zyvora.znote

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class DetailActivity : AppCompatActivity() {
    private lateinit var db: NoteDb
    private lateinit var root: LinearLayout
    private lateinit var type: String
    private var itemId: Long = -1
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = NoteDb(this); type = intent.getStringExtra("type") ?: ""; itemId = intent.getLongExtra("id", -1)
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,24,24,24); setBackgroundColor(0xFFF5F7FC.toInt()) }
        setContentView(ScrollView(this).apply { addView(root) })
        render()
    }
    private fun render() {
        root.removeAllViews()
        root.addView(TextView(this).apply { text = "‹   بازگشت"; textSize = 16f; setTextColor(0xFF2457D6.toInt()); setOnClickListener { finish() }; setPadding(0,0,0,24) })
        when(type) {
            "note" -> db.getNote(itemId)?.let { n ->
                val title = EditText(this).apply { setText(n.title); textSize = 22f; setTypeface(null,1); hint = "عنوان" }
                val body = EditText(this).apply { setText(n.body); minLines = 8; gravity = android.view.Gravity.TOP; hint = "متن یادداشت" }
                root.addView(title); root.addView(body)
                action("ذخیره تغییرات") {
                    if (title.text.isBlank() && body.text.isBlank()) { toast("یادداشت خالی است"); return@action }
                    db.save(itemId, title.text.toString().ifBlank { "بدون عنوان" }, body.text.toString()); toast("ذخیره شد"); finish()
                }
                action("حذف یادداشت") { confirmDelete("note") }
            }
            "bank" -> db.getBank(itemId)?.let { b ->
                heading(b.bank)
                line("مالکیت: " + b.ownerType); line("حساب: " + b.account); line("شماره کارت: " + b.card)
                line("صاحب حساب: " + b.holder); line("انقضا: " + b.expiry)
                action("کپی اطلاعات") {
                    val text = "بانک: ${b.bank}\nمالکیت: ${b.ownerType}\nحساب: ${b.account}\nکارت: ${b.card}\nصاحب حساب: ${b.holder}\nانقضا: ${b.expiry}"
                    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("ZNote", text)); toast("کپی شد")
                }
                action("حذف کارت / حساب") { confirmDelete("bank") }
            }
            "location" -> db.getLocation(itemId)?.let { l ->
                heading(l.title); line(l.address); line(l.description)
                if (l.latitude.isNotBlank()) line("مختصات: ${l.latitude}, ${l.longitude}")
                action("کپی مختصات") {
                    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("ZNote", "${l.latitude}, ${l.longitude}")); toast("کپی شد")
                }
                action("حذف لوکیشن") { confirmDelete("location") }
            }
        }
    }
    private fun confirmDelete(t: String) {
        AlertDialog.Builder(this).setTitle("انتقال به سطل زباله").setMessage("این مورد به سطل زباله منتقل شود؟")
            .setNegativeButton("انصراف", null).setPositiveButton("انتقال") { _, _ ->
                when(t) { "note" -> db.deleteNote(itemId); "bank" -> db.deleteBank(itemId); "location" -> db.deleteLocation(itemId) }
                toast("به سطل زباله منتقل شد"); finish()
            }.show()
    }
    private fun heading(v: String) { root.addView(TextView(this).apply { text = v; textSize = 24f; setTextColor(0xFF172B4D.toInt()); setTypeface(null,1); setPadding(0,0,0,20) }) }
    private fun line(v: String) { root.addView(TextView(this).apply { text = v; textSize = 16f; setTextColor(0xFF344054.toInt()); setPadding(0,8,0,8) }) }
    private fun action(v: String, click: () -> Unit) { root.addView(Button(this).apply { text = v; setOnClickListener { click() } }, LinearLayout.LayoutParams(-1,-2).apply { topMargin = 12 }) }
    private fun toast(v: String) = Toast.makeText(this, v, Toast.LENGTH_SHORT).show()
}
