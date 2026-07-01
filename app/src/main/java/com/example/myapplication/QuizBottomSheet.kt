package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class QuizBottomSheet : BottomSheetDialogFragment() {

    companion object {
        fun newInstance(quizMetni: String): QuizBottomSheet {
            return QuizBottomSheet().apply {
                arguments = Bundle().apply { putString("quiz", quizMetni) }
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.bottom_sheet_quiz, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val quizMetni = arguments?.getString("quiz") ?: return
        val container = view.findViewById<LinearLayout>(R.id.quizContainer)


        val sorular = parseQuiz(quizMetni)

        sorular.forEachIndexed { index, soru ->
            val soruView = layoutInflater.inflate(R.layout.item_quiz_soru, container, false)

            soruView.findViewById<TextView>(R.id.tvSoruMetni).text = "${index + 1}. ${soru.soru}"

            val sikButtons = listOf(
                soruView.findViewById<Button>(R.id.btnSikA),
                soruView.findViewById<Button>(R.id.btnSikB),
                soruView.findViewById<Button>(R.id.btnSikC),
                soruView.findViewById<Button>(R.id.btnSikD)
            )

            soru.siklar.forEachIndexed { i, sik ->
                if (i < sikButtons.size) sikButtons[i].text = sik
            }

            val tvSonuc = soruView.findViewById<TextView>(R.id.tvSoruSonuc)

            sikButtons.forEachIndexed { i, btn ->
                btn.setOnClickListener {
                    val secilen = listOf("A", "B", "C", "D")[i]
                    if (secilen == soru.cevap) {
                        tvSonuc.text = "✅ Doğru!"
                        tvSonuc.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
                    } else {
                        tvSonuc.text = "❌ Yanlış! Doğru: ${soru.cevap}"
                        tvSonuc.setTextColor(android.graphics.Color.parseColor("#F44336"))
                    }
                    tvSonuc.visibility = View.VISIBLE
                    sikButtons.forEach { it.isEnabled = false }
                }
            }

            container.addView(soruView)
        }
    }

    data class Soru(val soru: String, val siklar: List<String>, val cevap: String)

    private fun parseQuiz(metin: String): List<Soru> {
        val sorular = mutableListOf<Soru>()

        val soruRegex = Regex(
            """SORU\s*\d+\s*:\s*(.+?)\nA\)\s*(.+?)\nB\)\s*(.+?)\nC\)\s*(.+?)\nD\)\s*(.+?)\nCEVAP\s*:\s*([ABCD])""",
            RegexOption.DOT_MATCHES_ALL
        )
        soruRegex.findAll(metin).forEach { match ->
            sorular.add(
                Soru(
                    soru = match.groupValues[1].trim(),
                    siklar = listOf(
                        "A) " + match.groupValues[2].trim(),
                        "B) " + match.groupValues[3].trim(),
                        "C) " + match.groupValues[4].trim(),
                        "D) " + match.groupValues[5].trim()
                    ),
                    cevap = match.groupValues[6].trim()
                )
            )
        }
        return sorular
    }
}