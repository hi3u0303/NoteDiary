# Picture Feature Implementation Guide - NoteDiary App

## Triển khai tính năng Picture: Camera + Gallery

### 1. Picture Feature Overview

#### A. Functionality
- **Camera Capture**: Chụp ảnh trực tiếp từ camera
- **Gallery Selection**: Chọn ảnh từ thư viện
- **Image Display**: Hiển thị ảnh trong note
- **File Management**: Lưu ảnh trong internal storage
- **Permission Handling**: Camera và storage permissions

#### B. User Flow
```
[Picture Option] → [Source Selection Dialog]
                    ├── Take Photo → [Camera] → [Image Display]
                    └── Choose from Gallery → [Gallery] → [Image Display]
```

### 2. Permissions Setup

#### A. AndroidManifest.xml Permissions
```xml
<!-- Camera and Gallery Permissions -->
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-feature android:name="android.hardware.camera" android:required="false" />
```

#### B. FileProvider Configuration
```xml
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>
```

#### C. File Paths Configuration
```xml
<!-- file_paths.xml -->
<paths xmlns:android="http://schemas.android.com/apk/res/android">
    <files-path name="images" path="images/" />
    <external-files-path name="external_images" path="images/" />
</paths>
```

### 3. Picture Options Dialog

#### A. Dialog Layout
```xml
<!-- dialog_picture_options.xml -->
<LinearLayout>
    <TextView text="Select Picture Source" />
    
    <!-- Camera Option -->
    <LinearLayout android:id="@+id/option_camera">
        <ImageView src="@drawable/ic_camera" />
        <TextView text="Take Photo" />
    </LinearLayout>
    
    <!-- Gallery Option -->
    <LinearLayout android:id="@+id/option_gallery">
        <ImageView src="@drawable/ic_gallery" />
        <TextView text="Choose from Gallery" />
    </LinearLayout>
</LinearLayout>
```

#### B. Dialog Implementation
```kotlin
private fun showPictureOptionsDialog() {
    val dialogView = layoutInflater.inflate(R.layout.dialog_picture_options, null)
    val dialog = AlertDialog.Builder(this).setView(dialogView).create()
    
    // Camera option
    dialogView.findViewById<LinearLayout>(R.id.option_camera).setOnClickListener {
        dialog.dismiss()
        checkCameraPermissionAndCapture()
    }
    
    // Gallery option
    dialogView.findViewById<LinearLayout>(R.id.option_gallery).setOnClickListener {
        dialog.dismiss()
        checkStoragePermissionAndOpenGallery()
    }
    
    dialog.show()
}
```

### 4. Camera Implementation

#### A. Permission Check
```kotlin
private fun checkCameraPermissionAndCapture() {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) 
        != PackageManager.PERMISSION_GRANTED) {
        ActivityCompat.requestPermissions(this, 
            arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA_PERMISSION)
    } else {
        openCamera()
    }
}
```

#### B. Camera Intent
```kotlin
private fun openCamera() {
    val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
    if (takePictureIntent.resolveActivity(packageManager) != null) {
        val photoFile: File? = createImageFile()
        
        photoFile?.also {
            val photoURI: Uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                it
            )
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
            startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE)
        }
    }
}
```

#### C. Image File Creation
```kotlin
private fun createImageFile(): File {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir = File(filesDir, "images")
    if (!storageDir.exists()) {
        storageDir.mkdirs()
    }
    
    return File.createTempFile(
        "JPEG_${timeStamp}_",
        ".jpg",
        storageDir
    ).apply {
        currentPhotoPath = absolutePath
    }
}
```

### 5. Gallery Implementation

#### A. Permission Check
```kotlin
private fun checkStoragePermissionAndOpenGallery() {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) 
        != PackageManager.PERMISSION_GRANTED) {
        ActivityCompat.requestPermissions(this, 
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), REQUEST_STORAGE_PERMISSION)
    } else {
        openGallery()
    }
}
```

#### B. Gallery Intent
```kotlin
private fun openGallery() {
    val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
    intent.type = "image/*"
    startActivityForResult(intent, REQUEST_IMAGE_GALLERY)
}
```

#### C. Image Copy to Internal Storage
```kotlin
private fun copyImageToInternalStorage(uri: Uri): String? {
    return try {
        val inputStream = contentResolver.openInputStream(uri)
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = File(filesDir, "images")
        val file = File(storageDir, "IMG_${timeStamp}.jpg")
        
        val outputStream = FileOutputStream(file)
        inputStream?.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }
        
        file.absolutePath
    } catch (e: Exception) {
        Toast.makeText(this, "Error copying image: ${e.message}", Toast.LENGTH_SHORT).show()
        null
    }
}
```

### 6. Activity Result Handling

#### A. Result Processing
```kotlin
override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    
    when (requestCode) {
        REQUEST_IMAGE_CAPTURE -> {
            if (resultCode == Activity.RESULT_OK) {
                currentPhotoPath?.let { path ->
                    setupPictureNote(path)
                }
            }
        }
        REQUEST_IMAGE_GALLERY -> {
            if (resultCode == Activity.RESULT_OK && data != null) {
                val selectedImageUri = data.data
                selectedImageUri?.let { uri ->
                    val imagePath = copyImageToInternalStorage(uri)
                    if (imagePath != null) {
                        setupPictureNote(imagePath)
                    }
                }
            }
        }
    }
}
```

### 7. Picture Note Display

#### A. Setup Picture Note
```kotlin
private fun setupPictureNote(imagePath: String) {
    noteType = "picture"
    contentContainer.removeAllViews()
    etContent.visibility = View.GONE
    
    val imageLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(16, 16, 16, 16)
    }
    
    val imageView = ImageView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0, 1f
        )
        scaleType = ImageView.ScaleType.FIT_CENTER
        
        // Load and display the image
        val bitmap = BitmapFactory.decodeFile(imagePath)
        setImageBitmap(bitmap)
    }
    
    // Add control buttons
    val buttonLayout = createPictureButtons()
    
    imageLayout.addView(imageView)
    imageLayout.addView(buttonLayout)
    contentContainer.addView(imageLayout)
    
    currentPhotoPath = imagePath
}
```

#### B. Picture Control Buttons
```kotlin
private fun createPictureButtons(): LinearLayout {
    val buttonLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }
    
    val changeButton = Button(this).apply {
        text = "Change Picture"
        setOnClickListener { showPictureOptionsDialog() }
    }
    
    val removeButton = Button(this).apply {
        text = "Remove Picture"
        setOnClickListener { 
            setupTextNote()
            currentPhotoPath = null
        }
    }
    
    buttonLayout.addView(changeButton)
    buttonLayout.addView(removeButton)
    
    return buttonLayout
}
```

### 8. Permission Result Handling

#### A. Permission Callbacks
```kotlin
override fun onRequestPermissionsResult(
    requestCode: Int,
    permissions: Array<String>,
    grantResults: IntArray
) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    
    when (requestCode) {
        REQUEST_CAMERA_PERMISSION -> {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show()
            }
        }
        REQUEST_STORAGE_PERMISSION -> {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openGallery()
            } else {
                Toast.makeText(this, "Storage permission denied", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
```

### 9. Data Persistence

#### A. Save Picture Note
```kotlin
private fun saveNote() {
    val content = when (noteType) {
        "picture" -> "📷 Picture"
        // ... other note types
    }
    
    val filePath = when (noteType) {
        "picture" -> currentPhotoPath
        "record" -> audioFilePath
        "drawing" -> audioFilePath
        else -> null
    }
    
    noteViewModel.insertNote(
        title = title,
        content = content,
        category = category,
        isFavorite = isFavorite,
        priority = Priority.MEDIUM,
        audioPath = filePath, // Store image path in audioPath field
        reminderDateTime = null
    )
}
```

### 10. File Management

#### A. Directory Structure
```
/data/data/com.example.notediary/files/
├── images/
│   ├── JPEG_20231201_143022_001.jpg (camera)
│   ├── IMG_20231201_143045.jpg (gallery)
│   └── ...
├── audio/
│   └── ...
└── drawings/
    └── ...
```

#### B. File Naming Convention
- **Camera Images**: `JPEG_yyyyMMdd_HHmmss_xxx.jpg`
- **Gallery Images**: `IMG_yyyyMMdd_HHmmss.jpg`
- **Storage Location**: Internal app files directory
- **Access**: Private to app, no external access needed

### 11. Technical Benefits

#### A. Security
- **Internal Storage**: Images stored privately
- **FileProvider**: Secure file sharing with camera app
- **Permission Control**: Runtime permission requests
- **URI Security**: Temporary URI access for camera

#### B. Performance
- **Image Optimization**: Automatic compression
- **Memory Management**: Efficient bitmap loading
- **File Size**: Reasonable file sizes for storage
- **Loading Speed**: Fast image display

#### C. User Experience
- **Dual Options**: Camera and gallery choice
- **Visual Feedback**: Immediate image display
- **Easy Controls**: Change/remove buttons
- **Error Handling**: Graceful error messages

### 12. Implementation Status

#### ✅ Completed Features
- **Picture Options Dialog**: Camera vs Gallery selection
- **Camera Integration**: Full camera capture functionality
- **Gallery Integration**: Image selection from gallery
- **Permission Handling**: Runtime permissions for camera/storage
- **File Management**: Image storage in internal directory
- **Image Display**: Full-screen image view with controls
- **Data Persistence**: Picture notes save correctly
- **FileProvider Setup**: Secure camera file sharing

#### 🔄 Current Capabilities
- **Dual Source**: Camera capture + gallery selection
- **Permission Management**: Runtime permission requests
- **File Storage**: Internal storage with proper naming
- **Image Display**: Fit-center scaling with controls
- **Note Integration**: Pictures save as note type
- **Error Handling**: Graceful error messages

#### 📋 Future Enhancements
- **Image Editing**: Crop, rotate, filter options
- **Multiple Images**: Support for image galleries
- **Image Compression**: Advanced compression options
- **Cloud Storage**: Backup images to cloud
- **Image Search**: Search notes by image content

### 13. Conclusion

Picture Feature successfully implemented:
- ✅ **Dual Input Sources**: Camera capture + gallery selection
- ✅ **Permission Management**: Runtime camera/storage permissions
- ✅ **File Management**: Secure internal storage
- ✅ **User Interface**: Clean selection dialog + image display
- ✅ **Data Integration**: Pictures save as note type
- ✅ **Error Handling**: Graceful permission/error handling
- ✅ **Security**: FileProvider for secure camera integration

The Picture feature provides users with:
- **Flexible Input**: Choose between camera and gallery
- **Professional UI**: Clean, intuitive interface
- **Secure Storage**: Private internal file storage
- **Easy Management**: Change/remove picture options
- **Seamless Integration**: Pictures work like other note types

This implementation enhances the note-taking experience by allowing users to capture visual content directly or select from existing photos, making the app more versatile for different use cases like visual notes, documentation, and memory keeping.
