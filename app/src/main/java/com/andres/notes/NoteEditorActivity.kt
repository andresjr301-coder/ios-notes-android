package com.andres.notes

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class NoteEditorActivity : AppCompatActivity() {

    private lateinit var etContent: EditText
    private var noteId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editor)

        etContent = findViewById(R.id.etNoteContent)
        val btnBack: TextView = findViewById(R.id.btnBack)
        val btnDone: TextView = findViewById(R.id.btnDone)

        noteId = intent.getStringExtra("NOTE_ID") ?: return
        val existingNote = NoteStorage.getNotes(this).find { it.id == noteId }
        if (existingNote != null) {
            etContent.setText(existingNote.content)
        }

        etContent.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                autoSave()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        btnBack.setOnClickListener { finish() }
        btnDone.setOnClickListener {
            etContent.clearFocus()
            autoSave()
        }
    }

    private fun autoSave() {
        val text = etContent.text.toString()
        val notes = NoteStorage.getNotes(this)
        val index = notes.indexOfFirst { it.id == noteId }

        if (text.isBlank()) {
            if (index != -1) notes.removeAt(index)
        } else {
            val updated = Note(noteId, text, System.currentTimeMillis())
            if (index != -1) notes[index] = updated else notes.add(updated)
        }
        NoteStorage.saveNotes(this, notes)
    }
}
