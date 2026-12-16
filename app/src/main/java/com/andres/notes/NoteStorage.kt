package com.andres.notes

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class DrawPoint(
    val x: Float,
    val y: Float
)

data class StrokeData(
    val tool: String, // "PEN", "MARKER", "HIGHLIGHTER"
    val color: Int,
    val strokeWidth: Float,
    val alpha: Int,
    val points: List<DrawPoint>
)

data class Note(
    val id: String,
    var content: String,
    var timestamp: Long,
    var strokes: MutableList<StrokeData> = mutableListOf()
)

object NoteStorage {
    private const val PREFS_NAME = "ios_notes_prefs"
    private const val KEY_NOTES = "notes_list"
    private val gson = Gson()

    fun getNotes(context: Context): MutableList<Note> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_NOTES, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<Note>>() {}.type
        val list: MutableList<Note> = gson.fromJson(json, type) ?: mutableListOf()
        list.forEach { if (it.strokes == null) it.strokes = mutableListOf() }
        return list
    }

    fun saveNotes(context: Context, notes: List<Note>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_NOTES, gson.toJson(notes)).apply()
    }
}
