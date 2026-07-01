package com.artifex.mupdfdemo

import android.graphics.RectF

class Ext {
    companion object {
        var onClick: ((x: Float, y: Float, rectF: RectF) -> Unit)? = null

        // Bu değişken false ise kütüphane asla MainActivity'ye sızamaz!
        var metinAlAktif = false
    }
}