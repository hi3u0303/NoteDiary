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
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener { finish() }
        btnClear.setOnClickListener { drawingView.clearCanvas() }
        btnSave.setOnClickListener { saveDrawing() }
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

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        canvas = Canvas(bitmap!!)
        canvas?.drawColor(Color.WHITE)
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
    }

    fun getBitmap(): Bitmap {
        val resultBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val resultCanvas = Canvas(resultBitmap)
        resultCanvas.drawColor(Color.WHITE)
        draw(resultCanvas)
        return resultBitmap
    }
}
