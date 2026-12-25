package com.kaiqiu.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.AuthRequiredException
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.ProfileEvent
import com.kaiqiu.app.data.SessionStore
import com.kaiqiu.app.data.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val events: List<ProfileEvent> = emptyList(),
    val loadingEvents: Boolean = false,
    val eventsError: String? = null,
    val eventsPage: Int = 1,
    val eventsEndReached: Boolean = false,
    val refreshing: Boolean = false,
    val signing: Boolean = false,
    val message: String? = null,
    val messageId: Long = 0,
)

class ProfileViewModel(
    private val repository: KaiqiuRepository,
    private val session: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            session.token.collectLatest { token ->
                if (token.isBlank()) {
                    _uiState.update {
                        it.copy(
                            events = emptyList(),
                            loadingEvents = false,
                            eventsError = null,
                            eventsPage = 1,
                            eventsEndReached = false,
                            refreshing = false,
                            signing = false,
                        )
                    }
                } else {
                    refreshAccount(manual = false)
                    loadEvents(reset = true)
                }
            }
        }
    }

    private suspend fun refreshAccount(manual: Boolean) {
        try {
            val account = repository.fetchAccount()
            session.updateAccount(account)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthRequiredException) {
            session.signOut()
        } catch (e: Exception) {
            if (manual) emitMessage(e.toUserMessage())
        }
    }

    private suspend fun loadEvents(reset: Boolean) {
        val state = _uiState.value
        if (!reset && (state.loadingEvents || state.eventsEndReached)) return
        val targetPage = if (reset) 1 else state.eventsPage + 1
        _uiState.update {
            it.copy(
                loadingEvents = true,
                eventsError = null,
                events = if (reset) emptyList() else it.events,
                eventsPage = if (reset) 1 else it.eventsPage,
                eventsEndReached = if (reset) false else it.eventsEndReached,
            )
        }
        try {
            val page = repository.getMyEvents(targetPage)
            _uiState.update { current ->
                val merged = if (reset) page.items else (current.events + page.items).distinctBy { it.id }
                current.copy(
                    events = merged,
                    loadingEvents = false,
                    eventsError = null,
                    eventsPage = targetPage,
                    eventsEndReached = page.items.size < PAGE_SIZE ||
                        (page.total != null && targetPage * PAGE_SIZE >= page.total),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthRequiredException) {
            session.signOut()
            _uiState.update { it.copy(loadingEvents = false) }
            emitMessage("登录状态已失效，请重新登录")
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    loadingEvents = false,
                    eventsError = e.toUserMessage(),
                )
            }
        }
    }

    fun refresh() {
        if (_uiState.value.refreshing) return
        if (session.token.value.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(refreshing = true) }
            try {
                refreshAccount(manual = true)
                if (session.token.value.isNotBlank()) loadEvents(reset = true)
            } finally {
                _uiState.update { it.copy(refreshing = false) }
            }
        }
    }

    fun retryEvents() {
        if (session.token.value.isBlank()) return
        viewModelScope.launch { loadEvents(reset = true) }
    }

    fun loadMore() {
        if (session.token.value.isBlank()) return
        viewModelScope.launch { loadEvents(reset = false) }
    }

    fun signInToday() {
        if (_uiState.value.signing || session.token.value.isBlank()) return
        _uiState.update { it.copy(signing = true) }
        viewModelScope.launch {
            try {
                val message = repository.signInForToday()
                refreshAccount(manual = false)
                emitMessage(message.ifBlank { "签到成功" })
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthRequiredException) {
                session.signOut()
                emitMessage("登录状态已失效，请重新登录")
            } catch (e: Exception) {
                emitMessage(e.toUserMessage())
            } finally {
                _uiState.update { it.copy(signing = false) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            runCatching { repository.logout() }
            session.signOut()
            emitMessage("已退出登录")
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun emitMessage(text: String) {
        _uiState.update { it.copy(message = text, messageId = it.messageId + 1) }
    }

    companion object {
        private const val PAGE_SIZE = 10
    }
}
