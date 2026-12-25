package com.kaiqiu.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kaiqiu.app.AppContainer
import com.kaiqiu.app.KaiqiuApp

val LocalKaiqiuSnackbarHostState = staticCompositionLocalOf<SnackbarHostState> {
    error("Kaiqiu snackbar host not provided")
}

sealed interface LoadState<out T> {
    data object Idle : LoadState<Nothing>
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Failure(val message: String, val authRequired: Boolean = false) : LoadState<Nothing>
}

/**
 * Creates a screen-scoped ViewModel using the tiny AppContainer instead of a DI
 * framework. Keeping this helper inline lets each screen keep its VM constructor
 * private and explicit.
 */
@Composable
inline fun <reified VM : ViewModel> kaiqiuViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> VM,
): VM {
    val container = (LocalContext.current.applicationContext as KaiqiuApp).container
    return viewModel(
        key = key,
        factory = viewModelFactory {
            initializer { create(container) }
        },
    )
}
