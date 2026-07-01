package com.example.myapplication

import com.artifex.mupdfdemo.Annotation
import com.artifex.mupdfdemo.MuPDFCore
import com.artifex.mupdfdemo.MuPDFView
import android.os.Bundle
import android.view.View
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.artifex.mupdfdemo.*
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import java.io.File
import java.io.FileOutputStream
import kotlin.concurrent.thread
import android.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity(), MuPDFReaderViewListener, OnPageChangeListener {

    private var muPDFCore: MuPDFCore? = null
    private lateinit var muPDFReaderView: MuPDFReaderView
    private lateinit var textSelectionHelper: TextSelectionHelper
    private lateinit var drawingHelper: DrawingHelper
    private var isSelectingMode = false
    private var isProcessing = false
    private lateinit var pdfPath: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        textSelectionHelper = TextSelectionHelper(this, supportFragmentManager)
        pdfPath = intent.getStringExtra("pdf_yolu") ?: copyFileFromAssetsToInternal("tarihh.pdf")

        // pdfi konrtol edio
        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.getDatabase(applicationContext)
            val kayitSayisi = db.annotationDao().dosyaKayitliMi(pdfPath)

            runOnUiThread {
                if (kayitSayisi > 0) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("PDF Düzenlenmiş")
                        .setMessage("Bu PDF daha önce düzenlenmiş. Eski düzenlemelerle devam etmek ister misiniz?")
                        .setPositiveButton("Evet") { _, _ -> setupMuPDF(0) }
                        .setNegativeButton("Hayır") { _, _ ->
                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    val core = MuPDFCore(applicationContext, pdfPath)
                                    val pageCount = core.countPages()
                                    for (page in 0 until pageCount) {
                                        for (i in 100 downTo 0) {
                                            core.deleteAnnotation(page, i)
                                        }
                                    }
                                    core.save()
                                    core.onDestroy()

                                    val db = AppDatabase.getDatabase(applicationContext)
                                    db.annotationDao().dosyayaGoreTemizle(pdfPath)

                                    runOnUiThread { setupMuPDF(0) }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    runOnUiThread { setupMuPDF(0) }
                                }
                            }
                        }
                        .setCancelable(false)
                        .show()
                } else {
                    setupMuPDF(0)
                }
            }
        }
    }

    private fun setupMuPDF(restorePage: Int) {
        try {
            val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in_fast)

            val mainLayout = findViewById<FrameLayout>(R.id.main)
            val highlightButton = findViewById<FloatingActionButton>(R.id.highlightButton)

            if (::muPDFReaderView.isInitialized) {
                muPDFReaderView.adapter = null
            }

            mainLayout.removeAllViews()
            muPDFCore = MuPDFCore(this, pdfPath)

            if (muPDFCore?.countPages() == 0) {
                showMsg("PDF Yüklenemedi!")
                return
            }

            muPDFReaderView = MuPDFReaderView(this)
            muPDFReaderView.adapter = MuPDFPageAdapter(this, muPDFCore, this)
            muPDFReaderView.setLinksEnabled(true)
            muPDFReaderView.setMode(MuPDFReaderView.Mode.Selecting)
            muPDFReaderView.displayedViewIndex = restorePage
            isSelectingMode = true

            drawingHelper = DrawingHelper(muPDFReaderView)
            mainLayout.addView(muPDFReaderView)

            val searchBarView = layoutInflater.inflate(R.layout.arama_bar, mainLayout, false)
            searchBarView.visibility = View.GONE
            mainLayout.addView(searchBarView)

            val editBarView = layoutInflater.inflate(R.layout.edit_bar, mainLayout, false)
            editBarView.visibility = View.VISIBLE
            mainLayout.addView(editBarView)

            mainLayout.addView(highlightButton)
            highlightButton.hide()

            val layoutMain = editBarView.findViewById<View>(R.id.layoutMainActions)
            val layoutText = editBarView.findViewById<View>(R.id.layoutTextActions)
            val layoutEdit = editBarView.findViewById<View>(R.id.layoutEditActions)

            val iconCancel = editBarView.findViewById<ImageView>(R.id.iconCancelSelection)
            val textCancel = editBarView.findViewById<TextView>(R.id.textCancelSelection)

            iconCancel.setImageResource(android.R.drawable.ic_menu_directions)
            textCancel.text = "Kaydır"

            // boyama + konum alıyo
            editBarView.findViewById<View>(R.id.btnAutoHighlightAndSave).setOnClickListener {
                val pageView = muPDFReaderView.displayedView as? MuPDFView
                if (pageView != null) {
                    val success = pageView.markupSelection(Annotation.Type.HIGHLIGHT)
                    if (success == true) {
                        val x = (pageView as View).width / 2f
                        val y = (pageView as View).height / 2f
                        textSelectionHelper.handleTextSelection(
                            muPDFReaderView,
                            pageView,
                            x,
                            y,
                            dosyaAdi = File(pdfPath).name,
                            dosyaYolu = pdfPath,
                            sayfaNo = muPDFReaderView.displayedViewIndex,
                            geminiAc = false
                        )
                        pageView.deselectText()
                        executeSaveOperation(editBarView, " ")
                    } else {
                        showMsg("Lütfen önce metin seçiniz!")
                    }
                }
            }

// AI
            editBarView.findViewById<View>(R.id.btnGeminiAI).setOnClickListener {
                val pageView = muPDFReaderView.displayedView as? MuPDFView
                if (pageView != null) {
                    val x = (pageView as View).width / 2f
                    val y = (pageView as View).height / 2f
                    textSelectionHelper.handleTextSelection(
                        muPDFReaderView,
                        pageView,
                        x,
                        y,
                        dosyaAdi = File(pdfPath).name,
                        dosyaYolu = pdfPath,
                        sayfaNo = muPDFReaderView.displayedViewIndex,
                        geminiAc = true  // ← Gemini aç
                    )
                }
            }


            editBarView.findViewById<View>(R.id.btnTextCategory).setOnClickListener {
                layoutText.startAnimation(fadeIn)
                layoutMain.visibility = View.GONE
                layoutText.visibility = View.VISIBLE
            }

            editBarView.findViewById<View>(R.id.btnEditCategory).setOnClickListener {
                layoutEdit.startAnimation(fadeIn)
                layoutMain.visibility = View.GONE
                layoutEdit.visibility = View.VISIBLE
            }

            editBarView.findViewById<View>(R.id.btnTextBack).setOnClickListener {
                layoutMain.startAnimation(fadeIn)
                layoutText.visibility = View.GONE
                layoutMain.visibility = View.VISIBLE
            }

            editBarView.findViewById<View>(R.id.btnEditBack).setOnClickListener {
                layoutMain.startAnimation(fadeIn)
                layoutEdit.visibility = View.GONE
                layoutMain.visibility = View.VISIBLE
            }

            // dier butonlar
            editBarView.findViewById<View>(R.id.btnUnderline).setOnClickListener {
                handleMarkupAction(Annotation.Type.UNDERLINE, editBarView)
            }

            editBarView.findViewById<View>(R.id.btnStrikeOut).setOnClickListener {
                handleMarkupAction(Annotation.Type.STRIKEOUT, editBarView)
            }

            editBarView.findViewById<View>(R.id.btnGetTextOnly).setOnClickListener {
                val pageView = muPDFReaderView.displayedView as? MuPDFView
                if (pageView != null) {
                    showMsg("LÜTFEN METİN ALANI SEÇİNİZ")
                    Ext.metinAlAktif = true
                    Ext.onClick = { x, y, _ ->
                        textSelectionHelper.handleTextSelection(muPDFReaderView, pageView, x, y)
                        Ext.onClick = null
                        Ext.metinAlAktif = false
                    }
                    pageView.copySelection()
                }
            }

            editBarView.findViewById<View>(R.id.btnApplyHighlight).setOnClickListener {
                muPDFReaderView.requestDisallowInterceptTouchEvent(false)
                drawingHelper.saveDrawing(
                    onSuccess = { mesaj -> executeSaveOperation(editBarView, mesaj) },
                    onError = { handleMarkupAction(Annotation.Type.HIGHLIGHT, editBarView) }
                )
            }

            editBarView.findViewById<View>(R.id.btnStartDrawing).setOnClickListener {
                if (!drawingHelper.isDrawingMode()) {
                    muPDFReaderView.setMode(MuPDFReaderView.Mode.Drawing)
                    muPDFReaderView.requestDisallowInterceptTouchEvent(true)
                    val pageView = muPDFReaderView.displayedView as? MuPDFPageView
                    pageView?.setInkColor(Color.YELLOW)
                    pageView?.setPaintStrockWidth(18f)
                    drawingHelper.toggleDrawingMode { showMsg("Boyama Modu Açıldı") }
                } else {
                    drawingHelper.saveDrawing(
                        onSuccess = { executeSaveOperation(editBarView, "Boyama Kaydedildi") },
                        onError = { showMsg("Kaydedilemedi") }
                    )
                    drawingHelper.toggleDrawingMode { showMsg("Boyama Kapandı") }
                }
            }

            editBarView.findViewById<View>(R.id.btnOpenSearchInsideEdit).setOnClickListener {
                searchBarView.visibility = View.VISIBLE
                searchBarView.bringToFront()
                editBarView.visibility = View.GONE
            }

            editBarView.findViewById<View>(R.id.btnDeleteAnnotation).setOnClickListener {
                handleDeleteAction(editBarView)
            }


            editBarView.findViewById<View>(R.id.btnCancelSelection).setOnClickListener {
                if (isSelectingMode) {
                    muPDFReaderView.setMode(MuPDFReaderView.Mode.Viewing)
                    muPDFReaderView.requestDisallowInterceptTouchEvent(false)
                    isSelectingMode = false
                    iconCancel.setImageResource(android.R.drawable.ic_menu_mylocation)
                    textCancel.text = "Seç"
                    (muPDFReaderView.displayedView as? MuPDFView)?.deselectText()
                    showMsg("Kaydırma Modu")
                } else {
                    muPDFReaderView.setMode(MuPDFReaderView.Mode.Selecting)
                    isSelectingMode = true
                    iconCancel.setImageResource(android.R.drawable.ic_menu_directions)
                    textCancel.text = "Kaydır"
                    showMsg("Seçim Modu")
                }
            }

            val btnDoSearch = searchBarView.findViewById<View>(R.id.btnDoSearch)
            val btnCloseSearch = searchBarView.findViewById<View>(R.id.btnCloseSearch)
            val editSearchText = searchBarView.findViewById<EditText>(R.id.editSearchText)

            btnDoSearch.setOnClickListener { handleSearchAction(editSearchText.text.toString()) }
            btnCloseSearch.setOnClickListener {
                invokeSearchHighlights(null)
                editSearchText.setText("")
                val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.hideSoftInputFromWindow(editSearchText.windowToken, 0)
                searchBarView.visibility = View.GONE
                editBarView.visibility = View.VISIBLE
            }

            highlightButton.setOnLongClickListener {
                searchBarView.visibility = View.VISIBLE
                searchBarView.bringToFront()
                true
            }

        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun handleMarkupAction(type: Annotation.Type, editBar: View) {
        if (isProcessing) return
        val pageView = muPDFReaderView.displayedView as? MuPDFView
        if (pageView != null) {
            val success = pageView.markupSelection(type)
            if (success == true) {
                pageView.deselectText()
                executeSaveOperation(editBar, "İşlem Kaydedildi")
            } else {
                showMsg("Lütfen önce metin seçiniz!")
            }
        }
    }

    private fun showMsg(message: String) {
        val root = findViewById<View>(android.R.id.content)
        Snackbar.make(root, message, Snackbar.LENGTH_SHORT).apply {
            view.layoutParams = (view.layoutParams as FrameLayout.LayoutParams).apply {
                gravity = android.view.Gravity.BOTTOM
                setMargins(24, 0, 24, 220)
            }
            view.elevation = 100f
            show()
        }
    }

    private fun executeSaveOperation(editBar: View, message: String) {
        isProcessing = true
        muPDFReaderView.setMode(MuPDFReaderView.Mode.Selecting)
        muPDFReaderView.requestDisallowInterceptTouchEvent(false)
        editBar.visibility = View.VISIBLE

        thread {
            try {
                Thread.sleep(300)
                muPDFCore?.save()
                Thread.sleep(600)
                runOnUiThread {
                    val currentPos = muPDFReaderView.displayedViewIndex
                    showMsg(message)
                    muPDFReaderView.adapter = null
                    muPDFCore?.onDestroy()
                    muPDFCore = null
                    setupMuPDF(currentPos)
                    isProcessing = false
                    isSelectingMode = true
                }
            } catch (e: Exception) {
                e.printStackTrace()
                isProcessing = false
            }
        }
    }

    private fun handleSearchAction(searchText: String) {
        if (searchText.isEmpty()) return
        val currentPage = muPDFReaderView.displayedViewIndex
        thread {
            val searchHits = muPDFCore?.searchPage(currentPage, searchText)
            runOnUiThread {
                if (searchHits != null && searchHits.isNotEmpty()) {
                    invokeSearchHighlights(searchHits)
                    muPDFReaderView.displayedView?.invalidate()
                    muPDFReaderView.displayedViewIndex = currentPage
                    showMsg("${searchHits.size} sonuç bulundu")
                } else {
                    invokeSearchHighlights(null)
                    showMsg("Sonuç Bulunamadı")
                }
            }
        }
    }

    private fun invokeSearchHighlights(searchHits: Array<android.graphics.RectF>?) {
        val pageView = muPDFReaderView.displayedView as? View ?: return
        try {
            val method = pageView.javaClass.methods.find { it.name == "setSearchHighlights" }
            method?.let {
                it.isAccessible = true
                it.invoke(pageView, searchHits)
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun handleDeleteAction(editBar: View) {
        if (isProcessing) return
        val currentPage = muPDFReaderView.displayedViewIndex
        try {
            for (i in 100 downTo 0) { muPDFCore?.deleteAnnotation(currentPage, i) }
            executeSaveOperation(editBar, "Sayfa Temizlendi")
        } catch (e: Exception) {
            executeSaveOperation(editBar, "İşlem Tamamlandı")
        }
    }

    private fun copyFileFromAssetsToInternal(fileName: String): String {
        val outFile = File(filesDir, fileName)
        if (!outFile.exists() || outFile.length() == 0L) {
            assets.open(fileName).use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
        }
        return outFile.absolutePath
    }

    override fun onDestroy() {
        muPDFCore?.onDestroy()
        muPDFCore = null
        super.onDestroy()
    }

    override fun onPageChanged(page: Int) {}
    override fun onPageChanged(page: Int, pageView: android.view.View?) {}
    override fun onMoveToChild(i: Int) {}
    override fun onTapMainDocArea() {}
    override fun onDocMotion() {}
    override fun onHit(item: Hit?) {}
    override fun onLongPress() {}
}