package com.andres.notes

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class NoteEditorActivity : AppCompatActivity() {

    private lateinit var etContent: EditText
    private lateinit var drawingView: DrawingView
    private lateinit var drawingToolbar: LinearLayout
    private lateinit var optionsPanel: LinearLayout
    private lateinit var btnToggleMode: TextView
    private var noteId: String = ""
    private var isDrawingMode: Boolean = false

    private val quickColors = listOf(
        Color.BLACK,
        Color.parseColor("#FFCC00"), // Amarillo iOS
        Color.parseColor("#FF3B30"), // Rojo iOS
        Color.parseColor("#007AFF"), // Azul iOS
        Color.parseColor("#34C759"), // Verde iOS
        Color.parseColor("#FF9500"), // Naranja iOS
        Color.parseColor("#AF52DE"), // Morado iOS
        Color.parseColor("#5AC8FA"), // Celeste iOS
        Color.parseColor("#8E8E93")  // Gris iOS
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editor)

        etContent = findViewById(R.id.etNoteContent)
        drawingView = findViewById(R.id.drawingView)
        drawingToolbar = findViewById(R.id.drawingToolbar)
        optionsPanel = findViewById(R.id.optionsPanel)
        btnToggleMode = findViewById(R.id.btnToggleMode)

        val btnBack: TextView = findViewById(R.id.btnBack)
        val btnDone: TextView = findViewById(R.id.btnDone)

        noteId = intent.getStringExtra("NOTE_ID") ?: return
        val existingNote = NoteStorage.getNotes(this).find { it.id == noteId }
        if (existingNote != null) {
            etContent.setText(existingNote.content)
            drawingView.setStrokes(existingNote.strokes)
        }

        etContent.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                autoSave()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        drawingView.onStrokesChanged = {
            autoSave()
        }

        btnToggleMode.setOnClickListener {
            setDrawingMode(!isDrawingMode)
        }

        findViewById<Button>(R.id.btnToolPen).setOnClickListener {
            selectTool(DrawingTool.PEN)
        }
        findViewById<Button>(R.id.btnToolMarker).setOnClickListener {
            selectTool(DrawingTool.MARKER)
        }
        findViewById<Button>(R.id.btnToolHighlighter).setOnClickListener {
            selectTool(DrawingTool.HIGHLIGHTER)
        }
        findViewById<Button>(R.id.btnToolEraser).setOnClickListener {
            drawingView.currentTool = DrawingTool.ERASER
            optionsPanel.visibility = View.GONE
        }
        findViewById<Button>(R.id.btnColorOptions).setOnClickListener {
            optionsPanel.visibility =
                if (optionsPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        findViewById<Button>(R.id.btnUndo).setOnClickListener {
            drawingView.undo()
        }

        findViewById<Button>(R.id.btnSizeThin).setOnClickListener {
            drawingView.sizeMultiplier = 0.6f
        }
        findViewById<Button>(R.id.btnSizeMed).setOnClickListener {
            drawingView.sizeMultiplier = 1.0f
        }
        findViewById<Button>(R.id.btnSizeThick).setOnClickListener {
            drawingView.sizeMultiplier = 1.8f
        }

        findViewById<Button>(R.id.btnStabOff).setOnClickListener {
            drawingView.stabilizerStrength = 0f
        }
        findViewById<Button>(R.id.btnStabLow).setOnClickListener {
            drawingView.stabilizerStrength = 0.35f
        }
        findViewById<Button>(R.id.btnStabMed).setOnClickListener {
            drawingView.stabilizerStrength = 0.60f
        }
        findViewById<Button>(R.id.btnStabHigh).setOnClickListener {
            drawingView.stabilizerStrength = 0.82f
        }

        setupColorPalette()

        btnBack.setOnClickListener {
            autoSave()
            finish()
        }
        btnDone.setOnClickListener {
            etContent.clearFocus()
            optionsPanel.visibility = View.GONE
            autoSave()
        }
    }

    private fun setDrawingMode(enable: Boolean) {
        isDrawingMode = enable
        if (enable) {
            etContent.clearFocus()
            drawingView.visibility = View.VISIBLE
            drawingToolbar.visibility = View.VISIBLE
            btnToggleMode.text = "Texto"
        } else {
            drawingView.visibility = View.GONE
            drawingToolbar.visibility = View.GONE
            optionsPanel.visibility = View.GONE
            btnToggleMode.text = "Dibujar"
        }
    }

    private fun selectTool(tool: DrawingTool) {
        val alreadySelected = (drawingView.currentTool == tool && drawingView.visibility == View.VISIBLE)
        drawingView.currentTool = tool
        if (alreadySelected) {
            optionsPanel.visibility =
                if (optionsPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
    }

    private fun setupColorPalette() {
        val row = findViewById<LinearLayout>(R.id.colorPaletteRow)
        row.removeAllViews()

        for (colorInt in quickColors) {
            val swatch = View(this)
            val sizePx = (34 * resources.displayMetrics.density).toInt()
            val marginPx = (6 * resources.displayMetrics.density).toInt()
            val params = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                setMargins(0, 0, marginPx, 0)
            }
            swatch.layoutParams = params
            swatch.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(colorInt)
                setStroke(3, Color.parseColor("#C6C6C8"))
            }
            swatch.setOnClickListener {
                drawingView.currentColor = colorInt
                if (drawingView.currentTool == DrawingTool.ERASER) {
                    drawingView.currentTool = DrawingTool.PEN
                }
            }
            row.addView(swatch)
        }

        val btnCustom = Button(this).apply {
            text = "+ RGB/HEX"
            textSize = 11f
            setOnClickListener { showCustomColorDialog() }
        }
        row.addView(btnCustom)
    }

    private fun showCustomColorDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 12)
        }

        val sbRed = SeekBar(this).apply { max = 255; progress = Color.red(drawingView.currentColor) }
        val sbGreen = SeekBar(this).apply { max = 255; progress = Color.green(drawingView.currentColor) }
        val sbBlue = SeekBar(this).apply { max = 255; progress = Color.blue(drawingView.currentColor) }

        val preview = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 70)
            setBackgroundColor(drawingView.currentColor)
        }

        val etHex = EditText(this).apply {
            hint = "O escribe HEX ej: #FF2D55"
            setText(String.format("#%06X", 0xFFFFFF and drawingView.currentColor))
        }

        val updatePreviewFromSliders = {
            val c = Color.rgb(sbRed.progress, sbGreen.progress, sbBlue.progress)
            preview.setBackgroundColor(c)
            etHex.setText(String.format("#%06X", 0xFFFFFF and c))
        }

        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) updatePreviewFromSliders()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }

        sbRed.setOnSeekBarChangeListener(listener)
        sbGreen.setOnSeekBarChangeListener(listener)
        sbBlue.setOnSeekBarChangeListener(listener)

        container.addView(preview)
        container.addView(TextView(this).apply { text = "Rojo" })
        container.addView(sbRed)
        container.addView(TextView(this).apply { text = "Verde" })
        container.addView(sbGreen)
        container.addView(TextView(this).apply { text = "Azul" })
        container.addView(sbBlue)
        container.addView(etHex)

        AlertDialog.Builder(this)
            .setTitle("Elegir color")
            .setView(container)
            .setPositiveButton("Aplicar") { _, _ ->
                val chosenColor = try {
                    Color.parseColor(etHex.text.toString().trim())
                } catch (_: Exception) {
                    Color.rgb(sbRed.progress, sbGreen.progress, sbBlue.progress)
                }
                drawingView.currentColor = chosenColor
                if (drawingView.currentTool == DrawingTool.ERASER) {
                    drawingView.currentTool = DrawingTool.PEN
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun onPause() {
        super.onPause()
        autoSave()
    }

    private fun autoSave() {
        val text = etContent.text.toString()
        val strokes = drawingView.getStrokes()
        val notes = NoteStorage.getNotes(this)
        val index = notes.indexOfFirst { it.id == noteId }

        if (text.isBlank() && strokes.isEmpty()) {
            if (index != -1) notes.removeAt(index)
        } else {
            val updated = Note(noteId, text, System.currentTimeMillis(), strokes)
            if (index != -1) notes[index] = updated else notes.add(updated)
        }
        NoteStorage.saveNotes(this, notes)
    }
}
