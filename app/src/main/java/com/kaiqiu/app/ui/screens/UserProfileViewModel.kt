package com.kaiqiu.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.AuthRequiredException
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.ScorePoint
import com.kaiqiu.app.data.SessionStore
import com.kaiqiu.app.data.UserGame
import com.kaiqiu.app.data.UserProfile
import com.kaiqiu.app.data.UserTag
import com.kaiqiu.app.data.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UserProfileUiState(
    val uid: String,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val authRequired: Boolean = false,
    val profile: UserProfile? = null,
    val tags: List<UserTag> = emptyList(),
    val scores: List<ScorePoint> = emptyList(),
    val games: List<UserGame> = emptyList(),
    val gamesLoading: Boolean = false,
    val gamesError: String? = null,
    val gamesEndReached: Boolean = false,
    val gamesPage: Int = 1,
    val followBusy: Boolean = false,
    val showUnfollowDialog: Boolean = false,
    val message: String? = null,
    val messageId: Long = 0,
)

class UserProfileViewModel(
    private val uid: String,
    private val repository: KaiqiuRepository,
    private val session: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(UserProfileUiState(uid = uid))
    val uiState: StateFlow<UserProfileUiState> = _uiState.asStateFlow()

    private var activeLoad: Job? = null

    init {
        viewModelScope.launch {
            session.token.collectLatest { loadAll() }
        }
    }

    private fun loadAll() {
        activeLoad?.cancel()
        activeLoad = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    loading = it.profile == null,
                    refreshing = it.profile != null,
                    error = null,
                    authRequired = false,
                )
            }
            val profile = try {
                repository.getUserProfile(uid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthRequiredException) {
                _uiState.update {
                    it.copy(loading = false, refreshing = false, authRequired = true, error = null, profile = null)
                }
                return@launch
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(loading = false, refreshing = false, error = e.toUserMessage(), authRequired = false)
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    loading = false,
                    refreshing = false,
                    authRequired = false,
                    error = null,
                    profile = profile,
                )
            }

            val tags = optional { repository.getUserTags(uid) }
            val scores = optional { repository.getUserScores(uid) }
            _uiState.update {
                it.copy(
                    tags = tags ?: it.tags,
                    scores = (scores ?: it.scores).takeLast(40),
                    games = emptyList(),
                    gamesPage = 1,
                    gamesEndReached = false,
                    gamesError = null,
                )
            }
            loadGames(page = 1, append = false)
        }
    }

    private suspend fun loadGames(page: Int, append: Boolean) {
        _uiState.update { it.copy(gamesLoading = true, gamesError = null) }
        try {
            val rows = repository.getUserGames(uid, page)
            _uiState.update { state ->
                val merged = if (append) (state.games + rows).distinctBy { it.gameId } else rows
                state.copy(
                    games = merged,
                    gamesLoading = false,
                    gamesError = null,
                    gamesPage = page,
                    gamesEndReached = rows.size < 10,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AuthRequiredException) {
            session.signOut()
        } catch (e: Exception) {
            _uiState.update { it.copy(gamesLoading = false, gamesError = e.toUserMessage()) }
        }
    }

    fun retry() {
        loadAll()
    }

    fun refresh() {
        loadAll()
    }

    fun loadMoreGames() {
        val state = _uiState.value
        if (state.gamesLoading || state.gamesEndReached) return
        viewModelScope.launch { loadGames(state.gamesPage + 1, append = true) }
    }

    fun retryGames() {
        val state = _uiState.value
        if (state.gamesLoading) return
        viewModelScope.launch { loadGames(state.gamesPage, append = state.games.isNotEmpty()) }
    }

    fun requestUnfollow() {
        val profile = _uiState.value.profile ?: return
        if (_uiState.value.followBusy) return
        if (profile.hasFollowed == 1) {
            _uiState.update { it.copy(showUnfollowDialog = true) }
        }
    }

    fun dismissUnfollowDialog() {
        _uiState.update { it.copy(showUnfollowDialog = false) }
    }

    fun toggleFollow() {
        val state = _uiState.value
        val profile = state.profile ?: return
        if (state.followBusy) return
        if (session.account.value == null) {
            emitMessage("请先登录后再关注")
            return
        }
        if (profile.hasFollowed == 1) {
            _uiState.update { it.copy(showUnfollowDialog = true) }
            return
        }
        performFollow(profile)
    }

    fun confirmUnfollow() {
        _uiState.update { it.copy(showUnfollowDialog = false) }
        val profile = _uiState.value.profile ?: return
        performUnfollow(profile)
    }

    private fun performFollow(profile: UserProfile) {
        _uiState.update { it.copy(followBusy = true) }
        viewModelScope.launch {
            try {
                repository.follow(profile.uid.ifBlank { uid })
                _uiState.update {
                    it.copy(
                        followBusy = false,
                        profile = it.profile?.copy(hasFollowed = 1),
                    )
                }
                emitMessage("已关注 ${profile.displayName}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthRequiredException) {
                session.signOut()
                _uiState.update { it.copy(followBusy = false) }
                emitMessage("登录状态已失效，请重新登录")
            } catch (e: Exception) {
                _uiState.update { it.copy(followBusy = false) }
                emitMessage(e.toUserMessage())
            }
        }
    }

    private fun performUnfollow(profile: UserProfile) {
        _uiState.update { it.copy(followBusy = true) }
        viewModelScope.launch {
            try {
                repository.cancelFollow(profile.uid.ifBlank { uid })
                _uiState.update {
                    it.copy(
                        followBusy = false,
                        profile = it.profile?.copy(hasFollowed = 0),
                    )
                }
                emitMessage("已取消关注")
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthRequiredException) {
                session.signOut()
                _uiState.update { it.copy(followBusy = false) }
                emitMessage("登录状态已失效，请重新登录")
            } catch (e: Exception) {
                _uiState.update { it.copy(followBusy = false) }
                emitMessage(e.toUserMessage())
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun emitMessage(text: String) {
        _uiState.update { it.copy(message = text, messageId = it.messageId + 1) }
    }

    private suspend fun <T> optional(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
