package com.example.myapplication

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "annotations")
data class AnnotationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val dosyaAdi: String,
    val dosyaYolu: String,
    val sayfaNo: Int,
    val secilenMetin: String,
    val koordinatX: Float,
    val koordinatY: Float,
    val tarih: Long = System.currentTimeMillis(),
    val aiNot: String = ""
)