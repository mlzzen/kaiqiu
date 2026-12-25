package com.kaiqiu.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.EventDetail
import com.kaiqiu.app.data.HonorRow
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.ResultsData
import com.kaiqiu.app.data.ScheduleData
import com.kaiqiu.app.data.ScoreChange
import com.kaiqiu.app.data.toUserMessage
import com.kaiqiu.app.ui.LoadState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EventTab(val label: String) {
    SCHEDULE("赛程"),
    RESULTS("成绩"),
    HONORS("名次"),
    SCORES("积分"),
}

data class EventDetailUiState(
    val eventId: String,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val detail: EventDetail? = null,
    val selectedItemId: String? = null,
    val tab: EventTab = EventTab.SCHEDULE,
    val schedule: LoadState<ScheduleData> = LoadState.Idle,
    val results: LoadState<ResultsData> = LoadState.Idle,
    val honors: LoadState<List<HonorRow>> = LoadState.Idle,
    val scores: LoadState<List<ScoreChange>> = LoadState.Idle,
    val descriptionExpanded: Boolean = false,
)

class EventDetailViewModel(
    private val eventId: String,
    private val repository: KaiqiuRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(EventDetailUiState(eventId = eventId))
    val uiState: StateFlow<EventDetailUiState> = _uiState.asStateFlow()

    init {
        loadDetail(refresh = false)
    }

    fun loadDetail(refresh: Boolean = false) {
        if (refresh && _uiState.value.refreshing) return
        if (!refresh && _uiState.value.loading && _uiState.value.detail != null) return
        viewModelScope.launch {
            val oldItemId = _uiState.value.selectedItemId
            val hadDetail = _uiState.value.detail != null
            _uiState.update {
                it.copy(
                    loading = !hadDetail || !refresh,
                    refreshing = refresh,
                    error = null,
                )
            }
            try {
                val payload = repository.getEventDetail(eventId)
                val detail = payload.detail
                val selected = payload.selectedItemId
                    ?.takeIf { id -> detail.items.any { it.id == id } }
                    ?: _uiState.value.selectedItemId?.takeIf { id -> detail.items.any { it.id == id } }
                    ?: detail.items.firstOrNull()?.id
                val resetTabs = refresh || selected != oldItemId || !hadDetail
                _uiState.update { state ->
                    state.copy(
                        detail = detail,
                        selectedItemId = selected,
                        loading = false,
                        refreshing = false,
                        error = null,
                        schedule = if (resetTabs) LoadState.Idle else state.schedule,
                        results = if (resetTabs) LoadState.Idle else state.results,
                        honors = if (resetTabs) LoadState.Idle else state.honors,
                        scores = if (resetTabs) LoadState.Idle else state.scores,
                    )
                }
                val tab = _uiState.value.tab
                if (selected != null) loadTab(tab, selected, force = resetTabs)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        loading = false,
                        refreshing = false,
                        error = e.toUserMessage(),
                    )
                }
            }
        }
    }

    fun selectTab(tab: EventTab) {
        if (_uiState.value.tab == tab) return
        _uiState.update { it.copy(tab = tab) }
        val itemId = _uiState.value.selectedItemId ?: return
        loadTab(tab, itemId, force = false)
    }

    fun selectItem(itemId: String) {
        val state = _uiState.value
        if (state.selectedItemId == itemId) return
        if (state.detail?.items?.none { it.id == itemId } != false) return
        _uiState.update {
            it.copy(
                selectedItemId = itemId,
                schedule = LoadState.Idle,
                results = LoadState.Idle,
                honors = LoadState.Idle,
                scores = LoadState.Idle,
            )
        }
        loadTab(state.tab, itemId, force = true)
    }

    fun retryDetail() {
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val payload = repository.getEventDetail(eventId)
                val detail = payload.detail
                val selected = payload.selectedItemId
                    ?.takeIf { id -> detail.items.any { it.id == id } }
                    ?: _uiState.value.selectedItemId?.takeIf { id -> detail.items.any { it.id == id } }
                    ?: detail.items.firstOrNull()?.id
                _uiState.update {
                    it.copy(
                        detail = detail,
                        selectedItemId = selected,
                        loading = false,
                        refreshing = false,
                        error = null,
                        schedule = LoadState.Idle,
                        results = LoadState.Idle,
                        honors = LoadState.Idle,
                        scores = LoadState.Idle,
                    )
                }
                val tab = _uiState.value.tab
                if (selected != null) loadTab(tab, selected, force = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, error = e.toUserMessage()) }
            }
        }
    }

    fun retryTab() {
        val state = _uiState.value
        val itemId = state.selectedItemId ?: return
        loadTab(state.tab, itemId, force = true)
    }

    fun refresh() {
        loadDetail(refresh = true)
    }

    fun toggleDescription() {
        _uiState.update { it.copy(descriptionExpanded = !it.descriptionExpanded) }
    }

    private fun loadTab(tab: EventTab, itemId: String, force: Boolean) {
        val state = _uiState.value
        val existing = when (tab) {
            EventTab.SCHEDULE -> state.schedule
            EventTab.RESULTS -> state.results
            EventTab.HONORS -> state.honors
            EventTab.SCORES -> state.scores
        }
        if (!force && (existing is LoadState.Success || existing is LoadState.Loading)) return

        when (tab) {
            EventTab.SCHEDULE -> {
                _uiState.update { it.copy(schedule = LoadState.Loading) }
                viewModelScope.launch {
                    try {
                        val data = repository.getSchedule(eventId, itemId)
                        _uiState.update { s ->
                            if (s.selectedItemId == itemId) s.copy(schedule = LoadState.Success(data)) else s
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update { s ->
                            if (s.selectedItemId == itemId) s.copy(schedule = LoadState.Failure(e.toUserMessage())) else s
                        }
                    }
                }
            }
            EventTab.RESULTS -> {
                _uiState.update { it.copy(results = LoadState.Loading) }
                viewModelScope.launch {
                    try {
                        val data = repository.getResults(eventId, itemId)
                        _uiState.update { s ->
                            if (s.selectedItemId == itemId) s.copy(results = LoadState.Success(data)) else s
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update { s ->
                            if (s.selectedItemId == itemId) s.copy(results = LoadState.Failure(e.toUserMessage())) else s
                        }
                    }
                }
            }
            EventTab.HONORS -> {
                _uiState.update { it.copy(honors = LoadState.Loading) }
                viewModelScope.launch {
                    try {
                        val data = repository.getHonors(eventId, itemId)
                        _uiState.update { s ->
                            if (s.selectedItemId == itemId) s.copy(honors = LoadState.Success(data)) else s
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update { s ->
                            if (s.selectedItemId == itemId) s.copy(honors = LoadState.Failure(e.toUserMessage())) else s
                        }
                    }
                }
            }
            EventTab.SCORES -> {
                _uiState.update { it.copy(scores = LoadState.Loading) }
                viewModelScope.launch {
                    try {
                        val data = repository.getScoreChanges(eventId, itemId)
                        _uiState.update { s ->
                            if (s.selectedItemId == itemId) s.copy(scores = LoadState.Success(data)) else s
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update { s ->
                            if (s.selectedItemId == itemId) s.copy(scores = LoadState.Failure(e.toUserMessage())) else s
                        }
                    }
                }
            }
        }
    }
}
