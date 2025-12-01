package com.arslan.shsna.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.arslan.shsna.data.entity.ReportEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportDao {

    // id'ye göre tek bir rapor getir
    @Query("SELECT * FROM reports WHERE reportId = :reportId LIMIT 1")
    suspend fun getReportById(reportId: Int): ReportEntity?

    // Rapor Ekle
    @Insert
    suspend fun insertReport(report: ReportEntity)

    // --- BURAYI EKLEMEN GEREKİYOR (Admin Paneli İçin) ---

    // Rapor Güncelle (Durum değiştirmek için: AÇIK -> ÇÖZÜLDÜ)
    @Update
    suspend fun updateReport(report: ReportEntity)

    // Rapor Sil (Uygunsuz bildirimi kaldırmak için)
    @Delete
    suspend fun deleteReport(report: ReportEntity)

    // ---------------------------------------------------

    // 1. ana liste (Kronolojik Sıralı - Yeniden Eskiye)
    @Query("SELECT * FROM reports ORDER BY created_at DESC")
    fun getAllReports(): Flow<List<ReportEntity>>

    // 2. arama (Başlık veya Açıklamada geçen kelimeye göre)
    @Query("SELECT * FROM reports WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY created_at DESC")
    fun searchReports(query: String): Flow<List<ReportEntity>>

    // 3. filtreleme (Türe Göre)
    @Query("SELECT * FROM reports WHERE type = :type ORDER BY created_at DESC")
    fun getReportsByType(type: String): Flow<List<ReportEntity>>
}