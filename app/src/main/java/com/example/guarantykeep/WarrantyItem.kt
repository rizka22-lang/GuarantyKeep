package com.example.guarantykeep

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "warranty_items")
data class WarrantyItem(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: String,
    val itemName: String,
    val purchaseDate: String,
    val expiryDate: String,
    val storeName: String,
    val receiptImageUri: String,
    val notes: String
)