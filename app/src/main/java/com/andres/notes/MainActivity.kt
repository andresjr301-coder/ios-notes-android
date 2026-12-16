package com.andres.notes

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvNoteCount: TextView
    private var notes = mutableListOf<Note>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerNotes)
        tvNoteCount = findViewById(R.id.tvNoteCount)
        val btnNewNote: ImageButton = findViewById(R.id.btnNewNote)

        recyclerView.layoutManager = LinearLayoutManager(this)

        btnNewNote.setOnClickListener {
            val newId = UUID.randomUUID().toString()
            val intent = Intent(this, NoteEditorActivity::class.java)
            intent.putExtra("NOTE_ID", newId)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        notes = NoteStorage.getNotes(this)
        notes.sortByDescending { it.timestamp }
        recyclerView.adapter = NotesAdapter(notes)
        tvNoteCount.text = if (notes.size == 1) "1 nota" else "${notes.size} notas"
    }

    inner class NotesAdapter(private val items: List<Note>) :
        RecyclerView.Adapter<NotesAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.tvItemTitle)
            val date: TextView = view.findViewById(R.id.tvItemDate)
            val preview: TextView = view.findViewById(R.id.tvItemPreview)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_note, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val note = items[position]
            val lines = note.content.trim().split("\n")
            holder.title.text = lines.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Nueva nota"
            holder.preview.text = if (lines.size > 1) lines[1] else "Sin texto adicional"

            val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
            holder.date.text = sdf.format(Date(note.timestamp))

            holder.itemView.setOnClickListener {
                val intent = Intent(this@MainActivity, NoteEditorActivity::class.java)
                intent.putExtra("NOTE_ID", note.id)
                startActivity(intent)
            }
        }

        override fun getItemCount() = items.size
    }
}
