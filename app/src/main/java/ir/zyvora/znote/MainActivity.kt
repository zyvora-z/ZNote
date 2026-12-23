package ir.zyvora.znote

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var db: NoteDb
    private lateinit var title: EditText
    private lateinit var body: EditText
    private lateinit var list: ListView
    private var selectedId: Long? = null
    private var notes: List<Note> = emptyList()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); setContentView(R.layout.activity_main)
        db = NoteDb(this); title = findViewById(R.id.titleInput); body = findViewById(R.id.bodyInput); list = findViewById(R.id.notesList)
        findViewById<Button>(R.id.saveButton).setOnClickListener { save() }
        findViewById<Button>(R.id.newButton).setOnClickListener { clearEditor() }
        findViewById<Button>(R.id.locationButton).setOnClickListener { addLocation() }
        list.setOnItemClickListener { _, _, position, _ -> val n = notes[position]; selectedId = n.id; title.setText(n.title); body.setText(n.body) }
        refresh()
    }
    private fun save() {
        val t = title.text.toString().trim(); val b = body.text.toString()
        if (t.isEmpty() && b.isBlank()) { Toast.makeText(this, "یادداشت خالی است", Toast.LENGTH_SHORT).show(); return }
        db.save(selectedId, t.ifEmpty { "بدون عنوان" }, b); clearEditor(); refresh(); Toast.makeText(this, "ذخیره شد", Toast.LENGTH_SHORT).show()
    }
    private fun clearEditor() { selectedId = null; title.setText(""); body.setText(""); title.requestFocus() }
    private fun refresh() { notes = db.all(); list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, notes.map { it.title.ifBlank { "بدون عنوان" } }) }
    private fun addLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) { ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 41); return }
        try {
            val lm = getSystemService(LOCATION_SERVICE) as LocationManager
            val loc: Location? = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            if (loc == null) Toast.makeText(this, "موقعیت در دسترس نیست؛ GPS را روشن کنید", Toast.LENGTH_LONG).show()
            else body.append("\n\nموقعیت: ${loc.latitude}, ${loc.longitude}")
        } catch (_: SecurityException) { Toast.makeText(this, "دسترسی موقعیت داده نشد", Toast.LENGTH_SHORT).show() }
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) { super.onRequestPermissionsResult(requestCode, permissions, grantResults); if (requestCode == 41 && grantResults.any { it == PackageManager.PERMISSION_GRANTED }) addLocation() }
}
