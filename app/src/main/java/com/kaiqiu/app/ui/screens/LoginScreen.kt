@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kaiqiu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kaiqiu.app.data.KaiqiuRepository
import com.kaiqiu.app.data.SessionStore
import com.kaiqiu.app.data.toUserMessage
import com.kaiqiu.app.ui.components.BrandMark
import com.kaiqiu.app.ui.components.KaiqiuCard
import com.kaiqiu.app.ui.kaiqiuColors
import com.kaiqiu.app.ui.kaiqiuViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val account: String = "",
    val password: String = "",
    val showPassword: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false,
)

class LoginViewModel(
    private val repository: KaiqiuRepository,
    private val session: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onAccountChange(value: String) {
        _uiState.update { it.copy(account = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    fun toggleShowPassword() {
        _uiState.update { it.copy(showPassword = !it.showPassword) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.loading) return
        val account = state.account.trim()
        when {
            account.isEmpty() -> {
                _uiState.update { it.copy(error = "请输入账号") }
                return
            }
            state.password.isEmpty() -> {
                _uiState.update { it.copy(error = "请输入密码") }
                return
            }
            state.password.length < 6 -> {
                _uiState.update { it.copy(error = "密码长度不能少于 6 位") }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            try {
                val result = repository.login(account, state.password)
                session.signIn(result.token, result.account)
                _uiState.update { it.copy(loading = false, success = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, error = e.toUserMessage()) }
            }
        }
    }
}

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onLoginSuccess: () -> Unit,
) {
    val viewModel: LoginViewModel = kaiqiuViewModel {
        LoginViewModel(it.repository, it.session)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extra = MaterialTheme.kaiqiuColors
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(state.success) {
        if (state.success) onLoginSuccess()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(extra.brandSoft, extra.background),
                    startY = 0f,
                    endY = 900f,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 18.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "返回")
                }
                Spacer(Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)) {
                    Text(
                        "开球网原生版",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.onBrandSoft,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(14.dp))
                BrandMark(side = 62.dp, shape = RoundedCornerShape(20.dp))
                Spacer(Modifier.height(18.dp))
                Text(
                    "欢迎回来",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "登录开球网，继续记录你的每一分进步。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extra.textMuted,
                )
                Spacer(Modifier.height(22.dp))
                KaiqiuCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                        Text("账号登录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(13.dp))
                        Text("账号", style = MaterialTheme.typography.labelMedium, color = extra.textMuted)
                        Spacer(Modifier.height(5.dp))
                        OutlinedTextField(
                            value = state.account,
                            onValueChange = viewModel::onAccountChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(13.dp),
                            placeholder = { Text("请输入开球网账号", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(20.dp))
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = extra.brand,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            ),
                        )
                        Spacer(Modifier.height(13.dp))
                        Text("密码", style = MaterialTheme.typography.labelMedium, color = extra.textMuted)
                        Spacer(Modifier.height(5.dp))
                        OutlinedTextField(
                            value = state.password,
                            onValueChange = viewModel::onPasswordChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(13.dp),
                            placeholder = { Text("请输入密码（至少 6 位）", style = MaterialTheme.typography.bodyMedium) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(19.dp))
                            },
                            trailingIcon = {
                                IconButton(onClick = viewModel::toggleShowPassword) {
                                    Icon(
                                        imageVector = if (state.showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (state.showPassword) "隐藏密码" else "显示密码",
                                        tint = extra.textSubtle,
                                    )
                                }
                            },
                            visualTransformation = if (state.showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                    viewModel.submit()
                                },
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = extra.brand,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            ),
                        )
                        if (state.error != null) {
                            Spacer(Modifier.height(11.dp))
                            Surface(shape = RoundedCornerShape(12.dp), color = extra.dangerSoft) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = extra.danger, modifier = Modifier.size(17.dp))
                                    Text(state.error ?: "", style = MaterialTheme.typography.bodySmall, color = extra.danger)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                viewModel.submit()
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            enabled = !state.loading,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        ) {
                            if (state.loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("登录中…")
                            } else {
                                Text("登录", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            }
                        }
                        Spacer(Modifier.height(11.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = extra.textSubtle, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "密码仅用于本次登录，不会保存在本机",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.textSubtle,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                LoginFeatureRow("同步你的积分、参赛记录与个人资料")
                LoginFeatureRow("关注球友，第一时间看到他们的近期赛事")
                LoginFeatureRow("登录后可查看赛事参赛名单")
            }
        }
    }
}

@Composable
private fun LoginFeatureRow(text: String) {
    val extra = MaterialTheme.kaiqiuColors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = extra.brand, modifier = Modifier.size(17.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = extra.textMuted)
    }
}
