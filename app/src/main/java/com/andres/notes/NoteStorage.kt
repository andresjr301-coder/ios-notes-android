package com.andres.notes

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class Note(
    val id: String,
    var content: String,
    var timestamp: Long
)

object NoteStorage {
    private const val PREFS_NAME = "ios_notes_prefs"
    private const val KEY_NOTES = "notes_list"
    private val gson = Gson()

    fun getNotes(context: Context): MutableList<Note> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_NOTES, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<Note>>() {}.type
        return gson.fromJson(json, type)
    }

    fun saveNotes(context: Context, notes: List<Note>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_NOTES, gson.toJson(notes)).apply()
    }
}
