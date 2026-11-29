package com.nhom.ngonnow.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.nhom.ngonnow.NgonNowApp
import com.nhom.ngonnow.core.UiState
import com.nhom.ngonnow.data.local.CategoryEntity
import com.nhom.ngonnow.data.local.FoodEntity
import com.nhom.ngonnow.data.repo.normalizeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FoodSort { NAME, PRICE_LOW_HIGH, PRICE_HIGH_LOW, RATING, DISTANCE }

data class HomeFilter(
    val query: String = "",
    val category: String = ALL,
    val sort: FoodSort = FoodSort.NAME,
) {
    companion object {
        const val ALL = "Tất cả"
        const val COMBO = "Combo & Deal"
    }
}

/** NGƯỜI 2: danh sách món. Tìm kiếm, lọc, sắp xếp chạy trên dữ liệu trong Room nên dùng được khi offline. */
class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as NgonNowApp).catalogRepository
    private val filter = MutableStateFlow(HomeFilter())

    val selectedCategory: String get() = filter.value.category

    val categories: LiveData<List<CategoryEntity>> = repo.categories.asLiveData()

    val foods: LiveData<List<FoodEntity>> = combine(repo.foods, filter) { rows, f ->
        val query = normalizeText(f.query)
        rows.asSequence()
            .filter {
                when (f.category) {
                    HomeFilter.ALL -> true
                    HomeFilter.COMBO -> it.isCombo
                    else -> it.category == f.category
                }
            }
            .filter { query.isBlank() || it.searchText.contains(query) }
            .let {
                when (f.sort) {
                    FoodSort.NAME -> it.sortedBy { row -> row.dish.lowercase() }
                    FoodSort.PRICE_LOW_HIGH -> it.sortedBy { row -> row.price }
                    FoodSort.PRICE_HIGH_LOW -> it.sortedByDescending { row -> row.price }
                    FoodSort.RATING -> it.sortedByDescending { row -> row.rating }
                    FoodSort.DISTANCE -> it.sortedBy { row -> row.distanceKm }
                }
            }
            .toList()
    }.flowOn(Dispatchers.Default).asLiveData()

    private val _state = MutableLiveData<UiState<Unit>>()
    val state: LiveData<UiState<Unit>> = _state

    init {
        // Lần đầu chưa có dữ liệu trong Room thì tự tải
        viewModelScope.launch { if (repo.foods.first().isEmpty()) refresh() }
    }

    fun setQuery(value: String) = filter.update { it.copy(query = value) }
    fun setCategory(name: String) = filter.update { it.copy(category = name) }
    fun setSort(sort: FoodSort) = filter.update { it.copy(sort = sort) }

    fun refresh() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value = repo.refresh().fold(
                { UiState.Success(Unit) },
                { UiState.Error(it.message ?: "Không tải được menu.") },
            )
        }
    }
}
