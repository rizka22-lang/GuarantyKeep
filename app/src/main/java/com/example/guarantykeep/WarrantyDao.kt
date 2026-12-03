package com.example.guarantykeep

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface WarrantyDao {

    @Query("SELECT * FROM warranty_items WHERE userId = :userId ORDER BY id DESC")
    fun getAllWarrantiesByUser(userId: String): LiveData<List<WarrantyItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWarranty(item: WarrantyItem)

    @Update
    suspend fun updateWarranty(item: WarrantyItem)

    @Delete
    suspend fun deleteWarranty(item: WarrantyItem)
}