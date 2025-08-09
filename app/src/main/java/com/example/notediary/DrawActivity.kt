package com.example.notediary

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class DrawActivity : AppCompatActivity() {

    private lateinit var drawingView: DrawingView
    private lateinit var btnSave: ImageButton
    private lateinit var btnClear: ImageButton
    private lateinit var btnBack: ImageButton
    private lateinit var btnUndo: ImageButton
    private lateinit var btnRedo: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_draw)

        setupViews()
        setupClickListeners()
    }

    private fun setupViews() {
        drawingView = findViewById(R.id.drawing_view)
        btnSave = findViewById(R.id.btn_save_drawing)
        btnClear = findViewById(R.id.btn_clear_drawing)
        btnBack = findViewById(R.id.btn_back_drawing)
        btnUndo = findViewById(R.id.btn_undo_drawing)
        btnRedo = findViewById(R.id.btn_redo_drawing)

        // Set up undo/redo callback
        drawingView.setUndoRedoCallback { canUndo, canRedo ->
            btnUndo.isEnabled = canUndo
            btnRedo.isEnabled = canRedo
            btnUndo.alpha = if (canUndo) 1.0f else 0.5f
            btnRedo.alpha = if (canRedo) 1.0f else 0.5f
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener { finish() }
        btnClear.setOnClickListener { drawingView.clearCanvas() }
        btnSave.setOnClickListener { saveDrawing() }
        btnUndo.setOnClickListener { drawingView.undo() }
        btnRedo.setOnClickListener { drawingView.redo() }
    }

    private fun saveDrawing() {
        val bitmap = drawingView.getBitmap()
        val drawingDir = File(filesDir, "drawings")
        if (!drawingDir.exists()) {
            drawingDir.mkdirs()
        }

        val fileName = "drawing_${System.currentTimeMillis()}.png"
        val file = File(drawingDir, fileName)

        try {
            val outputStream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            outputStream.close()

            // Return the file path to AddNoteActivity
            val resultIntent = Intent().apply {
                putExtra("drawing_path", file.absolutePath)
            }
            setResult(Activity.RESULT_OK, resultIntent)
            finish()

        } catch (e: IOException) {
            e.printStackTrace()
            setResult(Activity.RESULT_CANCELED)
            finish()
        }
    }
}

class DrawingView(context: android.content.Context, attrs: android.util.AttributeSet) : View(context, attrs) {

    private var path = Path()
    private var paint = Paint().apply {
        color = Color.BLACK
        strokeWidth = 8f
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }
    private var canvas: Canvas? = null
    private var bitmap: Bitmap? = null

    // Undo/Redo functionality
    private val undoStack = mutableListOf<Bitmap>()
    private val redoStack = mutableListOf<Bitmap>()
    private val maxHistorySize = 20
    private var undoRedoCallback: ((Boolean, Boolean) -> Unit)? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        canvas = Canvas(bitmap!!)
        canvas?.drawColor(Color.WHITE)

        // Save initial state
        saveState()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        bitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        canvas.drawPath(path, paint)
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        val x = event?.x ?: 0f
        val y = event?.y ?: 0f

        when (event?.action) {
            MotionEvent.ACTION_DOWN -> {
                // Save state BEFORE starting to draw
                saveState()
                path.moveTo(x, y)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                path.lineTo(x, y)
            }
            MotionEvent.ACTION_UP -> {
                canvas?.drawPath(path, paint)
                path.reset()
            }
        }
        invalidate()
        return true
    }

    fun clearCanvas() {
        canvas?.drawColor(Color.WHITE)
        invalidate()
        // Save state after clearing
        saveState()
    }

    fun getBitmap(): Bitmap {
        val resultBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val resultCanvas = Canvas(resultBitmap)
        resultCanvas.drawColor(Color.WHITE)
        draw(resultCanvas)
        return resultBitmap
    }

    fun setUndoRedoCallback(callback: (Boolean, Boolean) -> Unit) {
        undoRedoCallback = callback
        updateUndoRedoButtons()
    }

    private fun saveState() {
        bitmap?.let { currentBitmap ->
            // Create a copy of current bitmap
            val bitmapCopy = currentBitmap.copy(currentBitmap.config, false)

            // Add to undo stack
            undoStack.add(bitmapCopy)

            // Clear redo stack when new action is performed
            redoStack.clear()

            // Limit history size to prevent memory issues
            if (undoStack.size > maxHistorySize) {
                undoStack.removeAt(0)
            }

            updateUndoRedoButtons()
        }
    }

    fun undo() {
        if (undoStack.size > 1) { // Keep at least one state (initial state)
            // Move current state to redo stack
            val currentState = undoStack.removeAt(undoStack.size - 1)
            redoStack.add(currentState)

            // Restore previous state
            val previousState = undoStack.last()
            restoreState(previousState)

            updateUndoRedoButtons()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            // Get state from redo stack
            val nextState = redoStack.removeAt(redoStack.size - 1)

            // Add current state to undo stack
            undoStack.add(nextState)

            // Restore next state
            restoreState(nextState)

            updateUndoRedoButtons()
        }
    }

    private fun restoreState(stateBitmap: Bitmap) {
        canvas?.let { c ->
            c.drawColor(Color.WHITE)
            c.drawBitmap(stateBitmap, 0f, 0f, null)
            invalidate()
        }
    }

    private fun updateUndoRedoButtons() {
        val canUndo = undoStack.size > 1
        val canRedo = redoStack.isNotEmpty()
        undoRedoCallback?.invoke(canUndo, canRedo)
    }
}
