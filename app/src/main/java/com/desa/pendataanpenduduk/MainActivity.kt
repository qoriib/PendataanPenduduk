package com.desa.pendataanpenduduk

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.desa.pendataanpenduduk.model.Penduduk
import com.desa.pendataanpenduduk.util.DatabaseHelper
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    // List View Components
    private lateinit var searchInput: EditText
    private lateinit var listViewPenduduk: ListView
    private lateinit var dataKosongText: TextView
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var btnLogout: Button

    // Form Components
    private lateinit var nikInput: EditText
    private lateinit var namaInput: EditText
    private lateinit var alamatInput: EditText
    private lateinit var rtInput: EditText
    private lateinit var rwInput: EditText
    private lateinit var fasilitatorInput: EditText
    private lateinit var kategoriSpinner: Spinner
    private lateinit var btnSave: Button
    private lateinit var btnDownload: Button

    private val kategoriOptions = arrayOf("MS", "TMS", "Lainnya")
    private var allData: List<Penduduk> = emptyList()
    private var filteredList: List<Penduduk> = emptyList()
    private lateinit var csvContentToSave: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)

        // === List Component Bindings ===
        searchInput = findViewById(R.id.searchInput)
        listViewPenduduk = findViewById(R.id.listViewPenduduk)
        dataKosongText = findViewById(R.id.dataKosongText)
        btnLogout = findViewById(R.id.btnLogout)

        // === Form Component Bindings ===
        nikInput = findViewById(R.id.nikInput)
        namaInput = findViewById(R.id.namaInput)
        alamatInput = findViewById(R.id.alamatInput)
        rtInput = findViewById(R.id.rtInput)
        rwInput = findViewById(R.id.rwInput)
        fasilitatorInput = findViewById(R.id.fasilitatorInput)
        kategoriSpinner = findViewById(R.id.kategoriSpinner)
        btnSave = findViewById(R.id.btnSave)
        btnDownload = findViewById(R.id.btnDownload)

        kategoriSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, kategoriOptions)


        // ==== LIST HANDLER ====
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                filterList(s.toString())
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        listViewPenduduk.setOnItemClickListener { _, _, position, _ ->
            val selectedPenduduk = filteredList[position]
            fillForm(selectedPenduduk)
        }

        // ==== FORM HANDLER ====
        nikInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val nik = s.toString().trim()
                if (nik.isNotEmpty()) {
                    val existing = dbHelper.getByNik(nik)
                    if (existing != null) {
                        // Isi otomatis form
                        namaInput.setText(existing.nama)
                        alamatInput.setText(existing.alamat)
                        rtInput.setText(existing.rt)
                        rwInput.setText(existing.rw)
                        fasilitatorInput.setText(existing.fasilitator)
                        val index = kategoriOptions.indexOf(existing.kategori)
                        if (index >= 0) kategoriSpinner.setSelection(index)
                    } else {
                        clearForm(excludeNik = true)
                    }
                } else {
                    clearForm(excludeNik = true)
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        btnSave.setOnClickListener {
            val penduduk = Penduduk(
                nik = nikInput.text.toString(),
                nama = namaInput.text.toString(),
                alamat = alamatInput.text.toString(),
                rt = rtInput.text.toString(),
                rw = rwInput.text.toString(),
                fasilitator = fasilitatorInput.text.toString(),
                kategori = kategoriSpinner.selectedItem.toString()
            )

            dbHelper.save(penduduk)
            Toast.makeText(this, R.string.alert_data_saved, Toast.LENGTH_SHORT).show()
            clearForm()
            loadData()
        }

        btnDownload.setOnClickListener {
            val fasilitator = fasilitatorInput.text.toString().trim()
            if (fasilitator.isEmpty()) {
                Toast.makeText(this, getString(R.string.alert_empty_fasilitator), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val dataByFasilitator = dbHelper.getAll().filter { it.fasilitator.equals(fasilitator, ignoreCase = true) }

            if (dataByFasilitator.isEmpty()) {
                Toast.makeText(this, getString(R.string.alert_no_data_for_fasilitator), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val csvHeader = getString(R.string.csv_header)
            val csvBody = dataByFasilitator.joinToString("\n") {
                "\"${it.nik}\",\"${it.nama}\",\"${it.alamat}\",\"${it.rt}\",\"${it.rw}\",\"${it.fasilitator}\",\"${it.kategori}\""
            }

            csvContentToSave = "$csvHeader\n$csvBody"

            val suggestedFileName = "data_fasilitator_${fasilitator}.csv"
            createCsvLauncher.launch(suggestedFileName)
        }

        btnLogout.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        allData = dbHelper.getAll()
        filterList(searchInput.text.toString())
    }

    private fun filterList(keyword: String) {
        val data = if (keyword.isBlank()) allData else dbHelper.getByName(keyword)
        setListData(data)
    }

    private fun setListViewHeightBasedOnChildren(listView: ListView) {
        val listAdapter = listView.adapter ?: return

        var totalHeight = 0
        for (i in 0 until listAdapter.count) {
            val listItem = listAdapter.getView(i, null, listView)
            listItem.measure(
                View.MeasureSpec.makeMeasureSpec(listView.width, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            totalHeight += listItem.measuredHeight
        }

        val params = listView.layoutParams
        params.height = totalHeight + (listView.dividerHeight * (listAdapter.count - 1))
        listView.layoutParams = params
        listView.requestLayout()
    }

    private fun setListData(data: List<Penduduk>) {
        filteredList = data
        val displayList = data.map { "${it.nama} (${it.nik})" }

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayList)
        listViewPenduduk.adapter = adapter

        setListViewHeightBasedOnChildren(listViewPenduduk)

        dataKosongText.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
        listViewPenduduk.visibility = if (data.isEmpty()) View.GONE else View.VISIBLE
    }

    private val createCsvLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let {
            contentResolver.openOutputStream(it)?.use { output ->
                output.write(csvContentToSave.toByteArray())
                Toast.makeText(this, getString(R.string.toast_csv_saved, it.path), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun fillForm(penduduk: Penduduk) {
        nikInput.setText(penduduk.nik)
        namaInput.setText(penduduk.nama)
        alamatInput.setText(penduduk.alamat)
        rtInput.setText(penduduk.rt)
        rwInput.setText(penduduk.rw)
        fasilitatorInput.setText(penduduk.fasilitator)

        val index = kategoriOptions.indexOf(penduduk.kategori)
        if (index >= 0) kategoriSpinner.setSelection(index)
    }

    private fun clearForm(excludeNik: Boolean = false) {
        if (!excludeNik) nikInput.setText("")
        namaInput.setText("")
        alamatInput.setText("")
        rtInput.setText("")
        rwInput.setText("")
        fasilitatorInput.setText("")
        kategoriSpinner.setSelection(0)
    }
}