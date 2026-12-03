package com.example.guarantykeep

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WarrantyViewModel(application: Application) : AndroidViewModel(application) {

    private val warrantyDao: WarrantyDao = AppDatabase.getDatabase(application).warrantyDao()

    fun getWarrantiesByUser(userId: String): LiveData<List<WarrantyItem>> {
        return warrantyDao.getAllWarrantiesByUser(userId)
    }

    fun insert(item: WarrantyItem) = viewModelScope.launch(Dispatchers.IO) {
        warrantyDao.insertWarranty(item)
    }

    fun update(item: WarrantyItem) = viewModelScope.launch(Dispatchers.IO) {
        warrantyDao.updateWarranty(item)
    }

    fun delete(item: WarrantyItem) = viewModelScope.launch(Dispatchers.IO) {
        warrantyDao.deleteWarranty(item)
    }
}