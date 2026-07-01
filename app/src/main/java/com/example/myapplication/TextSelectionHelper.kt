package com.example.myapplication

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import androidx.fragment.app.FragmentManager
import com.artifex.mupdfdemo.MuPDFReaderView
import com.artifex.mupdfdemo.MuPDFView
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TextSelectionHelper(
    private val context: Context,
    private val fragmentManager: FragmentManager? = null
) {

    private val db = AppDatabase.getDatabase(context)

    fun handleTextSelection(
        muPDFReaderView: MuPDFReaderView,
        pageView: MuPDFView,
        x: Float,
        y: Float,
        dosyaAdi: String = "",
        dosyaYolu: String = "",
        sayfaNo: Int = 0,
        geminiAc: Boolean = false
    ) {
        pageView.copySelection()

        Handler(Looper.getMainLooper()).postDelayed({
            try {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                        as android.content.ClipboardManager
                val clipData = clipboard.primaryClip

                if (clipData != null && clipData.itemCount > 0) {
                    val text = clipData.getItemAt(0).text?.toString()?.trim()

                    if (!text.isNullOrEmpty()) {
                        if (dosyaYolu.isNotEmpty()) {
                            CoroutineScope(Dispatchers.IO).launch {
                                val yeniId = db.annotationDao().ekle(
                                    AnnotationEntity(
                                        dosyaAdi = dosyaAdi,
                                        dosyaYolu = dosyaYolu,
                                        sayfaNo = sayfaNo,
                                        secilenMetin = text,
                                        koordinatX = x,
                                        koordinatY = y
                                    )
                                )
                                withContext(Dispatchers.Main) {
                                    if (geminiAc) {
                                        fragmentManager?.let { fm ->
                                            val sheet = AnalysisBottomSheet.newInstance(text, yeniId.toInt())
                                            sheet.show(fm, "analysis")
                                        }
                                    } else {
                                        showSnack(muPDFReaderView, "✅ Kaydedildi! X:${x.toInt()} Y:${y.toInt()}")
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, 250)
    }

    private fun showSnack(view: View, message: String) {
        val snack = Snackbar.make(view, message, Snackbar.LENGTH_SHORT)
        val snackView = snack.view
        val params = snackView.layoutParams as FrameLayout.LayoutParams
        params.gravity = Gravity.BOTTOM
        params.setMargins(24, 0, 24, 270)
        snackView.layoutParams = params
        snackView.elevation = 100f
        snack.show()
        Handler(Looper.getMainLooper()).postDelayed({ snack.dismiss() }, 5000)
    }
}