package ir.zyvora.znote

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class TrashActivity : AppCompatActivity() {
    private lateinit var db: NoteDb
    private lateinit var list: ListView
    private var items: List<TrashItem> = emptyList()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); db = NoteDb(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20,24,20,20); setBackgroundColor(0xFFF5F7FC.toInt()) }
        root.addView(TextView(this).apply { text = "‹   بازگشت"; textSize = 16f; setTextColor(0xFF2457D6.toInt()); setOnClickListener { finish() } })
        root.addView(TextView(this).apply { text = "سطل زباله"; textSize = 26f; setTypeface(null,1); setTextColor(0xFF172B4D.toInt()); setPadding(0,20,0,8) })
        root.addView(TextView(this).apply { text = "موارد حذف‌شده را بازیابی یا برای همیشه پاک کن."; textSize = 13f; setTextColor(0xFF7A869A.toInt()) })
        root.addView(Button(this).apply { text = "خالی کردن سطل زباله"; setOnClickListener {
            AlertDialog.Builder(this@TrashActivity).setMessage("همه موارد برای همیشه حذف شوند؟").setNegativeButton("انصراف",null)
                .setPositiveButton("حذف دائمی") { _,_ -> db.emptyTrash(); refresh() }.show()
        } }, LinearLayout.LayoutParams(-1,-2).apply { topMargin = 16 })
        list = ListView(this); root.addView(list, LinearLayout.LayoutParams(-1,0,1f)); setContentView(root)
        list.setOnItemClickListener { _,_,p,_ -> val item=items[p]
            AlertDialog.Builder(this).setTitle(item.title).setItems(arrayOf("بازیابی","حذف دائمی")) { _,which ->
                if(which==0) db.restore(item.type,item.id) else AlertDialog.Builder(this).setMessage("این مورد برای همیشه حذف شود؟")
                    .setNegativeButton("انصراف",null).setPositiveButton("حذف") { _,_ -> db.permanentlyDelete(item.type,item.id); refresh() }.show()
                if(which==0) refresh()
            }.setNegativeButton("بستن",null).show()
        }
        refresh()
    }
    private fun refresh() {
        items = db.trashItems()
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_2, android.R.id.text1,
            items.map { (when(it.type) { "note" -> "یادداشت"; "bank" -> "کارت بانکی"; else -> "لوکیشن" }) + " • " + it.title + "\nبرای مدیریت لمس کن" })
    }
}
