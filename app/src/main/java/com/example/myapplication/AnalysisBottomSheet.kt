package com.example.myapplication

import android.os.Bundle
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.os.postDelayed
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.Handler
class AnalysisBottomSheet : BottomSheetDialogFragment() {

    private val gemini = GeminiRepository()
    private var annotationId: Int = -1

    companion object {
        private const val ARG_METIN = "metin"
        private const val ARG_ID = "annotation_id"

        fun newInstance(metin: String, annotationId: Int = -1): AnalysisBottomSheet {
            return AnalysisBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_METIN, metin)
                    putInt(ARG_ID, annotationId)
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.bottom_sheet_analysis, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val metin = arguments?.getString(ARG_METIN) ?: return
        annotationId = arguments?.getInt(ARG_ID, -1) ?: -1

        val tvSeciliMetin = view.findViewById<TextView>(R.id.tvSeciliMetin)
        val btnOzetle = view.findViewById<Button>(R.id.btnOzetle)
        val btnAcikla = view.findViewById<Button>(R.id.btnAcikla)
        val btnQuiz = view.findViewById<Button>(R.id.btnQuiz)

        val btnCevir = view.findViewById<Button>(R.id.btnCevir)

        val progressBar = view.findViewById<ProgressBar>(R.id.progressBar)
        val layoutSonuc = view.findViewById<LinearLayout>(R.id.layoutSonuc)
        val tvSonucBaslik = view.findViewById<TextView>(R.id.tvSonucBaslik)
        val tvSonucIcerik = view.findViewById<TextView>(R.id.tvSonucIcerik)
        val btnKaydet = view.findViewById<Button>(R.id.btnKaydet)


        tvSeciliMetin.text = if (metin.length > 120) metin.take(120) + "..." else metin

        var sonucMetin = ""


        fun showLoading(show: Boolean) {
            progressBar.visibility = if (show) View.VISIBLE else View.GONE
            btnOzetle.isEnabled = !show
            btnAcikla.isEnabled = !show
            btnQuiz.isEnabled = !show
            btnCevir.isEnabled = !show
        }

        fun showSonuc(baslik: String, icerik: String) {
            sonucMetin = icerik
            tvSonucBaslik.text = baslik
            tvSonucIcerik.text = icerik
            layoutSonuc.visibility = View.VISIBLE
            btnKaydet.visibility = if (annotationId != -1) View.VISIBLE else View.GONE
        }

        btnOzetle.setOnClickListener {
            showLoading(true)
            layoutSonuc.visibility = View.GONE
            CoroutineScope(Dispatchers.IO).launch {
                val result = gemini.ozetle(metin)
                withContext(Dispatchers.Main) {
                    showLoading(false)
                    result.fold(
                        onSuccess = { showSonuc("📝 Özet", it) },
                        onFailure = { showSonuc("❌ Hata", "Bağlantı hatası: ${it.message}") }
                    )
                }
            }
        }

        btnAcikla.setOnClickListener {
            showLoading(true)
            layoutSonuc.visibility = View.GONE
            CoroutineScope(Dispatchers.IO).launch {
                val result = gemini.acikla(metin)
                withContext(Dispatchers.Main) {
                    showLoading(false)
                    result.fold(
                        onSuccess = { showSonuc("💡 Açıklama", it) },
                        onFailure = { showSonuc("❌ Hata", "Bağlantı hatası: ${it.message}") }
                    )
                }
            }
        }

        btnQuiz.setOnClickListener {
            showLoading(true)
            layoutSonuc.visibility = View.GONE
            CoroutineScope(Dispatchers.IO).launch {
                val result = gemini.quizUret(metin)
                withContext(Dispatchers.Main) {
                    showLoading(false)
                    result.fold(
                        onSuccess = {
                            dismiss()
                            val quizSheet = QuizBottomSheet.newInstance(it)
                            quizSheet.show(parentFragmentManager, "quiz")
                        },
                        onFailure = { showSonuc("❌ Hata", "Bağlantı hatası: ${it.message}") }
                    )
                }
            }
        }


        btnCevir.setOnClickListener {
            showLoading(true)
            layoutSonuc.visibility = View.GONE
            CoroutineScope(Dispatchers.IO).launch {
                val result = gemini.cevir(metin)
                withContext(Dispatchers.Main) {
                    showLoading(false)
                    result.fold(
                        onSuccess = { showSonuc("🌐 Çeviri", it) },
                        onFailure = { showSonuc("❌ Hata", "Bağlantı hatası: ${it.message}") }
                    )
                }
            }
        }

        btnKaydet.setOnClickListener {
            if (sonucMetin.isBlank() || annotationId == -1) return@setOnClickListener
            btnKaydet.text = "⏳ Kaydediliyor..."
            btnKaydet.isEnabled = false
            CoroutineScope(Dispatchers.IO).launch {
                val db = AppDatabase.getDatabase(requireContext())
                db.annotationDao().aiNotGuncelle(annotationId, sonucMetin)
                withContext(Dispatchers.Main) {
                    btnKaydet.text = "✅ Kaydedildi!"
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        if (isAdded) dismiss()
                    }, 2000)
                }
            }
        }
    }
}