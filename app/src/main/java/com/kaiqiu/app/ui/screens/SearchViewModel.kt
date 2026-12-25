package com.kaiqiu.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.ArenaSummary
import com.kaiqiu.app.data.EventSummary
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.SessionStore
import com.kaiqiu.app.data.UserSummary
import com.kaiqiu.app.data.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class SearchTab(val label: String) {
    EVENTS("赛事"),
    ARENAS("球馆"),
    PLAYERS("选手"),
}

data class SearchFilters(
    val city: String = "成都市",
    val distance: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val tags: Set<String> = emptySet(),
) {
    val hasDateRange: Boolean get() = startDate != null || endDate != null
    val extraFilterCount: Int
        get() = (if (hasDateRange) 1 else 0) + (if (distance.isNotBlank()) 1 else 0) + tags.size
}

data class SearchUiState(
    val tab: SearchTab = SearchTab.EVENTS,
    val query: String = "",
    val filters: SearchFilters = SearchFilters(),
    val events: List<EventSummary> = emptyList(),
    val arenas: List<ArenaSummary> = emptyList(),
    val players: List<UserSummary> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val endReached: Boolean = false,
    val page: Int = 1,
    val hasSearched: Boolean = false,
    val history: List<String> = emptyList(),
) {
    val hasRows: Boolean
        get() = when (tab) {
            SearchTab.EVENTS -> events.isNotEmpty()
            SearchTab.ARENAS -> arenas.isNotEmpty()
            SearchTab.PLAYERS -> players.isNotEmpty()
        }
}

class SearchViewModel(
    private val repository: KaiqiuRepository,
    private val session: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SearchUiState(
            filters = SearchFilters(city = session.city.value.name),
            history = session.playerHistory.value,
        ),
    )
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var cityManuallySelected = false

    init {
        viewModelScope.launch {
            session.playerHistory.collect { history ->
                _uiState.update { it.copy(history = history) }
            }
        }
        viewModelScope.launch {
            session.city.map { it.name }.distinctUntilChanged().collect { cityName ->
                if (!cityManuallySelected && _uiState.value.filters.city != cityName) {
                    _uiState.update { it.copy(filters = it.filters.copy(city = cityName)) }
                    if (_uiState.value.tab == SearchTab.EVENTS) search(reset = true)
                }
            }
        }
        search(reset = true)
    }

    fun setTab(tab: SearchTab) {
        if (_uiState.value.tab == tab) return
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                tab = tab,
                query = "",
                events = emptyList(),
                arenas = emptyList(),
                players = emptyList(),
                loading = false,
                loadingMore = false,
                error = null,
                endReached = false,
                page = 1,
                hasSearched = false,
            )
        }
        if (tab != SearchTab.PLAYERS) search(reset = true)
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun clearQuery() {
        _uiState.update { it.copy(query = "") }
    }

    fun submitSearch() {
        val state = _uiState.value
        val keyword = state.query.trim()
        if (state.tab == SearchTab.PLAYERS) {
            if (keyword.isEmpty()) {
                activeJob?.cancel()
                _uiState.update {
                    it.copy(
                        players = emptyList(),
                        loading = false,
                        loadingMore = false,
                        error = null,
                        hasSearched = false,
                    )
                }
                return
            }
            session.addPlayerHistory(keyword)
        }
        search(reset = true)
    }

    fun applyHistory(keyword: String) {
        _uiState.update { it.copy(query = keyword) }
        submitSearch()
    }

    fun removeHistory(keyword: String) {
        session.removePlayerHistory(keyword)
    }

    fun clearHistory() {
        session.clearPlayerHistory()
    }

    fun applyFilters(filters: SearchFilters) {
        _uiState.update { it.copy(filters = filters) }
        if (_uiState.value.tab == SearchTab.EVENTS) search(reset = true)
    }

    fun setCity(cityName: String) {
        cityManuallySelected = true
        _uiState.update { it.copy(filters = it.filters.copy(city = cityName)) }
        if (_uiState.value.tab == SearchTab.EVENTS) search(reset = true)
    }

    fun clearExtraFilters() {
        val state = _uiState.value
        applyFilters(state.filters.copy(distance = "", startDate = null, endDate = null, tags = emptySet()))
    }

    fun retry() {
        search(reset = true)
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.loading || state.loadingMore || state.endReached) return
        search(reset = false)
    }

    private fun search(reset: Boolean) {
        val snapshot = _uiState.value
        val keyword = snapshot.query.trim()
        if (snapshot.tab == SearchTab.PLAYERS && keyword.isEmpty()) return
        if (!reset && (snapshot.loading || snapshot.loadingMore || snapshot.endReached)) return

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            val page = if (reset) 1 else snapshot.page + 1
            _uiState.update {
                it.copy(
                    loading = reset,
                    loadingMore = !reset,
                    error = null,
                    endReached = if (reset) false else it.endReached,
                    hasSearched = true,
                    page = if (reset) 1 else it.page,
                    events = if (reset && it.tab == SearchTab.EVENTS) emptyList() else it.events,
                    arenas = if (reset && it.tab == SearchTab.ARENAS) emptyList() else it.arenas,
                    players = if (reset && it.tab == SearchTab.PLAYERS) emptyList() else it.players,
                )
            }
            try {
                when (snapshot.tab) {
                    SearchTab.EVENTS -> {
                        val rows = repository.searchEvents(
                            query = keyword,
                            page = page,
                            cityName = snapshot.filters.city,
                            distance = snapshot.filters.distance,
                            startDate = snapshot.filters.startDate,
                            endDate = snapshot.filters.endDate,
                            tags = snapshot.filters.tags,
                        )
                        _uiState.update { state ->
                            val merged = if (reset) rows else (state.events + rows).distinctBy { it.id }
                            state.copy(
                                events = merged,
                                loading = false,
                                loadingMore = false,
                                error = null,
                                page = page,
                                endReached = rows.size < PAGE_SIZE_EVENTS,
                            )
                        }
                    }
                    SearchTab.ARENAS -> {
                        val rows = repository.searchArenas(keyword, page)
                        _uiState.update { state ->
                            val merged = if (reset) rows else (state.arenas + rows).distinctBy { it.id }
                            state.copy(
                                arenas = merged,
                                loading = false,
                                loadingMore = false,
                                error = null,
                                page = page,
                                endReached = rows.size < PAGE_SIZE_ARENAS,
                            )
                        }
                    }
                    SearchTab.PLAYERS -> {
                        val rows = repository.searchPlayers(keyword, page, snapshot.filters.city)
                        _uiState.update { state ->
                            val merged = if (reset) rows else (state.players + rows).distinctBy { it.uid }
                            state.copy(
                                players = merged,
                                loading = false,
                                loadingMore = false,
                                error = null,
                                page = page,
                                endReached = rows.size < PAGE_SIZE_PLAYERS,
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        loading = false,
                        loadingMore = false,
                        error = e.toUserMessage(),
                        hasSearched = true,
                    )
                }
            }
        }
    }

    companion object {
        private const val PAGE_SIZE_EVENTS = 10
        private const val PAGE_SIZE_ARENAS = 10
        private const val PAGE_SIZE_PLAYERS = 20
    }
}
