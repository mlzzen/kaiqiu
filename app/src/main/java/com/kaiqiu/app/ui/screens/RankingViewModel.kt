package com.kaiqiu.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.RankingBoard
import com.kaiqiu.app.data.RankingCategory
import com.kaiqiu.app.data.SessionStore
import com.kaiqiu.app.data.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RankingUiState(
    val cityName: String = "成都市",
    val categories: List<RankingCategory> = emptyList(),
    val selectedTid: String? = null,
    val board: RankingBoard? = null,
    val loadingCategories: Boolean = true,
    val loadingBoard: Boolean = false,
    val error: String? = null,
    val boardError: String? = null,
) {
    val selectedCategory: RankingCategory?
        get() = categories.firstOrNull { it.tid == selectedTid }
}

class RankingViewModel(
    private val repository: KaiqiuRepository,
    private val session: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(RankingUiState(cityName = session.city.value.name))
    val uiState: StateFlow<RankingUiState> = _uiState.asStateFlow()

    private val boardCache = HashMap<String, RankingBoard>()

    init {
        viewModelScope.launch {
            session.city
                .map { it.name }
                .distinctUntilChanged()
                .collectLatest { cityName ->
                    boardCache.clear()
                    _uiState.value = RankingUiState(cityName = cityName, loadingCategories = true)
                    loadForCity(cityName)
                }
        }
    }

    private suspend fun loadForCity(cityName: String) {
        try {
            val categories = repository.getRankingCategories(cityName)
            if (_uiState.value.cityName != cityName) return
            if (categories.isEmpty()) {
                _uiState.update { it.copy(categories = emptyList(), loadingCategories = false, loadingBoard = false, error = null) }
                return
            }
            val selected = _uiState.value.selectedTid
                ?.takeIf { tid -> categories.any { it.tid == tid } }
                ?: categories.first().tid
            _uiState.update {
                it.copy(
                    categories = categories,
                    selectedTid = selected,
                    loadingCategories = false,
                    error = null,
                )
            }
            loadBoard(cityName, selected)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (_uiState.value.cityName != cityName) return
            _uiState.update {
                it.copy(
                    loadingCategories = false,
                    loadingBoard = false,
                    error = e.toUserMessage(),
                    board = null,
                    boardError = null,
                )
            }
        }
    }

    fun selectTid(tid: String) {
        val state = _uiState.value
        if (state.selectedTid == tid) return
        _uiState.update { it.copy(selectedTid = tid, board = boardCache[tid], boardError = null) }
        if (boardCache[tid] == null) {
            viewModelScope.launch { loadBoard(state.cityName, tid) }
        }
    }

    private suspend fun loadBoard(cityName: String, tid: String) {
        if (_uiState.value.cityName != cityName) return
        _uiState.update { it.copy(loadingBoard = true, boardError = null) }
        try {
            val board = repository.getRankingBoard(cityName, tid)
            if (_uiState.value.cityName != cityName) return
            boardCache[tid] = board
            if (_uiState.value.selectedTid == tid) {
                _uiState.update { it.copy(board = board, loadingBoard = false, boardError = null) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (_uiState.value.cityName == cityName && _uiState.value.selectedTid == tid) {
                _uiState.update { it.copy(loadingBoard = false, boardError = e.toUserMessage()) }
            }
        }
    }

    fun retry() {
        val cityName = _uiState.value.cityName
        viewModelScope.launch {
            boardCache.clear()
            _uiState.update {
                it.copy(
                    loadingCategories = true,
                    error = null,
                    boardError = null,
                    categories = emptyList(),
                    board = null,
                )
            }
            loadForCity(cityName)
        }
    }

    fun retryBoard() {
        val state = _uiState.value
        val tid = state.selectedTid ?: return
        viewModelScope.launch { loadBoard(state.cityName, tid) }
    }

    fun refreshBoard() {
        val state = _uiState.value
        val tid = state.selectedTid ?: return
        if (state.loadingBoard) return
        boardCache.remove(tid)
        viewModelScope.launch { loadBoard(state.cityName, tid) }
    }
}
