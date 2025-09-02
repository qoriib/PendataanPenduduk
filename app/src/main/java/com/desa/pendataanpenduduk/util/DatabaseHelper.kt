package com.desa.pendataanpenduduk.util

import android.content.Context
import com.desa.pendataanpenduduk.model.Penduduk
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import androidx.core.content.edit

class DatabaseHelper(context: Context) {

    companion object {
        private const val PREF_NAME = "penduduk_storage"
        private const val KEY_DATA = "penduduk_data"
    }

    private val sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun save(p: Penduduk) {
        val list = getAll().toMutableList()
        val index = list.indexOfFirst { it.nik == p.nik }

        if (index >= 0) {
            list[index] = p // update
        } else {
            list.add(p) // insert
        }

        val json = gson.toJson(list)
        sharedPreferences.edit { putString(KEY_DATA, json) }
    }

    fun getAll(): List<Penduduk> {
        val json = sharedPreferences.getString(KEY_DATA, null) ?: return emptyList()
        val type = object : TypeToken<List<Penduduk>>() {}.type
        return gson.fromJson(json, type)
    }

    fun getByNik(nik: String): Penduduk? {
        return getAll().find { it.nik == nik }
    }

    fun getByName(name: String): List<Penduduk> {
        return getAll().filter { it.nama.contains(name, ignoreCase = true) }
    }

    fun clearAll() {
        sharedPreferences.edit { remove(KEY_DATA) }
    }
}