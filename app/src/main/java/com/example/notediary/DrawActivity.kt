package com.example.notediary

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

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
    private lateinit var btnEraser: ImageButton
    private lateinit var btnPalette: ImageButton

    private var existingDrawingPath: String? = null

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveMode()
    }

    private fun enableImmersiveMode() {
        // Enable edge-to-edge with transparent status bar
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_draw)

        enableImmersiveMode()

        // Apply status bar margin to the main toolbar container
        val mainToolbar = findViewById<View>(R.id.main_toolbar)
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(mainToolbar)

        // Read existing drawing path if provided
        existingDrawingPath = intent.getStringExtra("existing_drawing_path")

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
        btnEraser = findViewById(R.id.btn_eraser)
        btnPalette = findViewById(R.id.btn_palette)

        // If editing an existing drawing, load it into the canvas
        existingDrawingPath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                val bmp = BitmapFactory.decodeFile(path)
                if (bmp != null) {
                    drawingView.loadBitmap(bmp)
                }
            }
        }

        // Set up undo/redo callback
        drawingView.setUndoRedoCallback { canUndo, canRedo ->
            btnUndo.isEnabled = canUndo
            btnRedo.isEnabled = canRedo
            btnUndo.alpha = if (canUndo) 1.0f else 0.5f
            btnRedo.alpha = if (canRedo) 1.0f else 0.5f
        }

        // Set draw mode as default and highlight draw button
        drawingView.setEraserMode(false)
        updateToolTints(active = btnPalette)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener { finish() }
        btnClear.setOnClickListener { drawingView.clearCanvas() }
        btnSave.setOnClickListener { saveDrawing() }
        btnUndo.setOnClickListener { drawingView.undo() }
        btnRedo.setOnClickListener { drawingView.redo() }

        // Eraser: set paint color to background (white)
        btnEraser.setOnClickListener {
            drawingView.setEraserMode(true)
            updateToolTints(active = btnEraser)
        }
        // Draw/Palette: set to draw mode and open color chooser
        btnPalette.setOnClickListener {
            drawingView.setEraserMode(false)
            updateToolTints(active = btnPalette)
            showColorPaletteDialog()
        }
    }

    private fun saveDrawing() {
        val bitmap = drawingView.getBitmap()
        val drawingDir = File(filesDir, "drawings")
        if (!drawingDir.exists()) {
            drawingDir.mkdirs()
        }

        // If we're editing an existing drawing, overwrite it; otherwise create a new file
        val file = existingDrawingPath?.let { File(it) } ?: run {
            val fileName = "drawing_${System.currentTimeMillis()}.png"
            File(drawingDir, fileName)
        }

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

    private fun showColorPaletteDialog() {
        val colors = intArrayOf(
            Color.BLACK, Color.DKGRAY, Color.GRAY, Color.LTGRAY,
            Color.RED, Color.GREEN, Color.BLUE, Color.CYAN, Color.MAGENTA, Color.YELLOW,
            0xFF8B4513.toInt() /* brown */, 0xFFFFA500.toInt() /* orange */
        )
        val labels = arrayOf(
            getString(R.string.color_black),
            getString(R.string.color_dark_gray),
            getString(R.string.color_gray),
            getString(R.string.color_light_gray),
            getString(R.string.color_red),
            getString(R.string.color_green),
            getString(R.string.color_blue),
            getString(R.string.color_cyan),
            getString(R.string.color_magenta),
            getString(R.string.color_yellow),
            getString(R.string.color_brown),
            getString(R.string.color_orange)
        )

        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.choose_pen_color))
            .setItems(labels) { dialog, which ->
                drawingView.setEraserMode(false)
                drawingView.setColor(colors[which])
                updateToolTints(active = btnPalette)
                dialog.dismiss()
            }
        builder.show()
    }

    private fun updateToolTints(active: ImageButton) {
        val activeAlpha = 1.0f
        val inactiveAlpha = 0.6f
        listOf(btnEraser, btnPalette).forEach { btn ->
            btn.alpha = if (btn == active) activeAlpha else inactiveAlpha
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
    private var isEraser = false
    private val backgroundColor = Color.WHITE
    private var canvas: Canvas? = null
    private var bitmap: Bitmap? = null
    private var pendingBitmap: Bitmap? = null

    // Undo/Redo functionality
    private val undoStack = mutableListOf<Bitmap>()
    private val redoStack = mutableListOf<Bitmap>()
    private val maxHistorySize = 20
    private var undoRedoCallback: ((Boolean, Boolean) -> Unit)? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (bitmap == null) {
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            canvas = Canvas(bitmap!!)
            // Start with white background
            canvas?.drawColor(Color.WHITE)
            // If there's a pending bitmap (loaded before size known), draw it now
            pendingBitmap?.let { bmp ->
                canvas?.drawBitmap(bmp, 0f, 0f, null)
                pendingBitmap = null
            }
            // Save initial state (after optional load)
            saveState()
        } else {
            // If we already have a bitmap (loaded from file), ensure canvas is set
            canvas = Canvas(bitmap!!)
        }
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
        canvas?.drawColor(backgroundColor)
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

    fun loadBitmap(src: Bitmap) {
        if (width == 0 || height == 0) {
            // View size not determined yet; store and apply in onSizeChanged
            pendingBitmap = src
            invalidate()
            return
        }
        // Initialize bitmap if needed
        if (bitmap == null || bitmap?.width != width || bitmap?.height != height) {
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        }
        canvas = Canvas(bitmap!!)
        // Clear to white, then draw source
        canvas?.drawColor(Color.WHITE)
        canvas?.drawBitmap(src, 0f, 0f, null)
        // Reset path and history
        path.reset()
        undoStack.clear()
        redoStack.clear()
        // Save current state as base for undo
        saveState()
        invalidate()
    }

    fun setUndoRedoCallback(callback: (Boolean, Boolean) -> Unit) {
        undoRedoCallback = callback
        updateUndoRedoButtons()
    }

    fun setColor(color: Int) {
        isEraser = false
        paint.color = color
        paint.xfermode = null
    }

    fun setEraserMode(enable: Boolean) {
        isEraser = enable
        if (enable) {
            // Simple eraser by drawing with background color
            paint.color = backgroundColor
            paint.xfermode = null
        }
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
