package com.example.myapplication

import com.artifex.mupdfdemo.MuPDFReaderView
import com.artifex.mupdfdemo.MuPDFView
import com.artifex.mupdfdemo.MuPDFPageView
import com.artifex.mupdfdemo.PageView
import android.graphics.Color

class DrawingHelper(private val readerView: MuPDFReaderView) {

    private var isDrawingMode = false

    fun toggleDrawingMode(onStatusChanged: (String) -> Unit) {
        isDrawingMode = !isDrawingMode
        val pageView = readerView.displayedView as? MuPDFPageView

        if (isDrawingMode) {

            readerView.setMode(MuPDFReaderView.Mode.Drawing)
            pageView?.setMode(PageView.Mode.Drawing)


            pageView?.setInkColor(Color.RED)
            pageView?.setPaintStrockWidth(12f) // İdeal kalınlık

            onStatusChanged("Boyama Başladı")
        } else {

            saveDrawing(
                onSuccess = { msg -> onStatusChanged("Kaydedildi: $msg") },
                onError = { err -> onStatusChanged("Uyarı: $err") }
            )


            readerView.setMode(MuPDFReaderView.Mode.Viewing)
            pageView?.setMode(PageView.Mode.Viewing)
            onStatusChanged("Boyama Kapandı")
        }


        pageView?.invalidate()
    }

    fun saveDrawing(onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        val pageView = readerView.displayedView as? com.artifex.mupdfdemo.MuPDFPageView
        if (pageView != null) {

            pageView.update()


            val success = pageView.saveDraw()

            if (success) {

                onSuccess("Çizim işlendi.")
            } else {

                onError("Hata: Çizim verisi alınamadı.")
            }
        }
    }
    fun isDrawingMode(): Boolean {
        return isDrawingMode
    }
}