package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FatwaRepository
import com.example.data.model.FatwaRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SavedFilter(val labelAr: String) {
    ALL("الكل"),
    FAVORITES("المفضلة"),
}

data class SavedScreenState(
    val filter: SavedFilter = SavedFilter.ALL,
    val searchQuery: String = "",
    val items: List<FatwaRecord> = emptyList(),
    val totalCount: Int = 0,
    val favoriteCount: Int = 0,
)

class SavedViewModel(
    private val repository: FatwaRepository,
) : ViewModel() {

    private val _filter = MutableStateFlow(SavedFilter.ALL)
    private val _searchQuery = MutableStateFlow("")

    private val _selectedFatwa = MutableStateFlow<FatwaRecord?>(null)
    val selectedFatwa: StateFlow<FatwaRecord?> = _selectedFatwa.asStateFlow()

    val state: StateFlow<SavedScreenState> = combine(
        repository.observeAll(),
        _filter,
        _searchQuery,
    ) { allItems, filter, query ->
        val normalizedQuery = query.trim()
        val filtered = allItems
            .asSequence()
            .filter { item ->
                if (filter == SavedFilter.FAVORITES) item.isFavorite else true
            }
            .filter { item ->
                if (normalizedQuery.isEmpty()) {
                    true
                } else {
                    item.question.contains(normalizedQuery, ignoreCase = true) ||
                        item.title.contains(normalizedQuery, ignoreCase = true) ||
                        item.rulingSummary.contains(normalizedQuery, ignoreCase = true) ||
                        item.categoryLabel.contains(normalizedQuery, ignoreCase = true)
                }
            }
            .toList()

        // Keep open detail synced if favorite toggled or item deleted
        val openId = _selectedFatwa.value?.id
        if (openId != null) {
            _selectedFatwa.value = allItems.find { it.id == openId }
        }

        SavedScreenState(
            filter = filter,
            searchQuery = query,
            items = filtered,
            totalCount = allItems.size,
            favoriteCount = allItems.count { it.isFavorite },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedScreenState(),
    )

    fun setFilter(filter: SavedFilter) {
        _filter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFatwa(record: FatwaRecord?) {
        _selectedFatwa.value = record
    }

    fun toggleFavorite(record: FatwaRecord, onChanged: (Long, Boolean) -> Unit = { _, _ -> }) {
        val next = !record.isFavorite
        viewModelScope.launch {
            repository.setFavorite(record.id, next)
            onChanged(record.id, next)
        }
    }

    fun deleteFatwa(id: Long, onDeleted: (Long) -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteById(id)
            if (_selectedFatwa.value?.id == id) {
                _selectedFatwa.value = null
            }
            onDeleted(id)
        }
    }

    fun clearNonFavorites() {
        viewModelScope.launch {
            repository.clearNonFavorites()
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            repository.clearAll()
            _selectedFatwa.value = null
        }
    }
}
