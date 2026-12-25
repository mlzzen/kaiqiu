package com.kaiqiu.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.EventState
import com.kaiqiu.app.data.EventSummary
import com.kaiqiu.app.data.KaiqiuRepository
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

data class HomeUiState(
    val cityName: String = "成都市",
    val events: List<EventSummary> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val loadMoreError: String? = null,
    val endReached: Boolean = false,
    val page: Int = 1,
    val filter: EventState? = null,
)

class HomeViewModel(
    private val repository: KaiqiuRepository,
    private val session: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState(cityName = session.city.value.name))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            session.city
                .map { it.name }
                .distinctUntilChanged()
                .collectLatest { cityName ->
                    _uiState.value = HomeUiState(cityName = cityName, loading = true)
                    fetchPage(cityName = cityName, page = 1, append = false)
                }
        }
    }

    private suspend fun fetchPage(cityName: String, page: Int, append: Boolean) {
        try {
            val rows = repository.getHomeEvents(cityName, page)
            if (_uiState.value.cityName != cityName) return
            _uiState.update { state ->
                val merged = if (append) (state.events + rows).distinctBy { it.id } else rows
                state.copy(
                    events = merged,
                    loading = false,
                    loadingMore = false,
                    refreshing = false,
                    error = null,
                    loadMoreError = null,
                    page = page,
                    endReached = rows.size < PAGE_SIZE,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (_uiState.value.cityName != cityName) return
            val message = e.toUserMessage()
            _uiState.update { state ->
                if (state.events.isEmpty()) {
                    state.copy(loading = false, loadingMore = false, refreshing = false, error = message)
                } else {
                    state.copy(
                        loadingMore = false,
                        refreshing = false,
                        loadMoreError = if (append) message else null,
                    )
                }
            }
        }
    }

    fun refresh() {
        val snapshot = _uiState.value
        if (snapshot.refreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(refreshing = true, loadMoreError = null) }
            val cityName = snapshot.cityName
            try {
                val rows = repository.getHomeEvents(cityName, 1)
                if (_uiState.value.cityName != cityName) return@launch
                _uiState.update {
                    it.copy(
                        events = rows,
                        page = 1,
                        endReached = rows.size < PAGE_SIZE,
                        refreshing = false,
                        loading = false,
                        error = null,
                        loadMoreError = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = e.toUserMessage()
                _uiState.update {
                    it.copy(
                        refreshing = false,
                        loading = false,
                        error = if (it.events.isEmpty()) message else it.error,
                        loadMoreError = if (it.events.isNotEmpty()) message else null,
                    )
                }
            }
        }
    }

    fun loadMore() {
        val snapshot = _uiState.value
        if (snapshot.loading || snapshot.loadingMore || snapshot.endReached) return
        _uiState.update { it.copy(loadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            fetchPage(snapshot.cityName, snapshot.page + 1, append = true)
        }
    }

    fun retry() {
        val cityName = _uiState.value.cityName
        viewModelScope.launch {
            _uiState.update {
                it.copy(loading = true, error = null, loadMoreError = null, events = emptyList(), page = 1, endReached = false)
            }
            fetchPage(cityName, 1, append = false)
        }
    }

    fun setFilter(filter: EventState?) {
        _uiState.update { it.copy(filter = filter) }
    }

    companion object {
        private const val PAGE_SIZE = 10
    }
}
