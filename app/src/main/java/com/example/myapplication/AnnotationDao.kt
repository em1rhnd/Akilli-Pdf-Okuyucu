package com.example.myapplication

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface AnnotationDao {
    @Insert
    suspend fun ekle(annotation: AnnotationEntity): Long

    @Query("SELECT * FROM annotations WHERE dosyaYolu = :yol")
    suspend fun dosyayaGoreGetir(yol: String): List<AnnotationEntity>

    @Query("SELECT COUNT(*) FROM annotations WHERE dosyaYolu = :yol")
    suspend fun dosyaKayitliMi(yol: String): Int
    @Query("UPDATE annotations SET aiNot = :not WHERE id = :id")
    suspend fun aiNotGuncelle(id: Int, not: String)
    @Query("DELETE FROM annotations WHERE dosyaYolu = :yol")
    suspend fun dosyayaGoreTemizle(yol: String)
}