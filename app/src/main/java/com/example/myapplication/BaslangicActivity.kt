package com.example.myapplication

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

class BaslangicActivity : Activity() {

    private val PICK_PDF_CODE = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_baslangic)

        val imgPdfSec = findViewById<ImageView>(R.id.img_pdfSec)
        val loadIcon = findViewById<ImageView>(R.id.load)
        val backgroundImg = findViewById<ImageView>(R.id.background_img)


        val breatheAnim = AnimationUtils.loadAnimation(this, R.anim.breathe)
        backgroundImg.startAnimation(breatheAnim)

        imgPdfSec.setOnClickListener { view ->

            view.animate()
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(100)
                .withEndAction {
                    view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start()


                    loadIcon.visibility = View.VISIBLE
                    val anim = AnimationUtils.loadAnimation(this, R.anim.anim1)
                    loadIcon.startAnimation(anim)

                    val intent = Intent(Intent.ACTION_GET_CONTENT)
                    intent.type = "application/pdf"
                    intent.addCategory(Intent.CATEGORY_OPENABLE)
                    startActivityForResult(Intent.createChooser(intent, "PDF Seç"), PICK_PDF_CODE)
                }.start()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        val loadIcon = findViewById<ImageView>(R.id.load)
        loadIcon.clearAnimation()
        loadIcon.visibility = View.GONE

        if (requestCode == PICK_PDF_CODE && resultCode == RESULT_OK) {
            data?.data?.let { uri ->
                val fizikselYol = kopyalaDahiliHafizaya(uri)
                if (fizikselYol != null) {
                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("pdf_yolu", fizikselYol)
                    startActivity(intent)
                } else {
                    Toast.makeText(this, "Dosya hazırlanamadı!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun kopyalaDahiliHafizaya(uri: Uri): String? {
        return try {
            val dosyaAdi = getFileName(uri) ?: "belge_${System.currentTimeMillis()}.pdf"
            val dosya = File(filesDir, dosyaAdi)
            if (!dosya.exists()) {
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dosya).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            dosya.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun getFileName(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (index != -1) result = it.getString(index)
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) result = result?.substring(cut + 1)
        }
        return result
    }
}