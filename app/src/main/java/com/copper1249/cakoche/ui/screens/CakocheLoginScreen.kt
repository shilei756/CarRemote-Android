package com.copper1249.cakoche.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.copper1249.cakoche.AppState
import com.copper1249.cakoche.data.AuthService
import com.copper1249.cakoche.ui.theme.WebColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 登录页（对标 iOS CarRemote LoginView，网页彩色风）。
 * 网站白名单校验：登录前先 check_phone_exists，未授权 / 封禁一律拒绝，
 * App 内不提供注册入口。账号 / 控车码 / 授权均由站主网站统一校验。
 */
@Composable
fun CakocheLoginScreen(appState: AppState) {
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)

    Box(modifier = Modifier.fillMaxSize().background(WebColors.bg0).statusBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(80.dp))
            Text("长安控车", color = WebColors.blue, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text("远程控车 · 网站授权用户专用", color = WebColors.muted, fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(48.dp))

            OutlinedTextField(
                value = phone, onValueChange = { if (it.length <= 11) phone = it.filter { c -> c.isDigit() } },
                label = { Text("手机号") }, placeholder = { Text("11 位手机号") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(), textStyle = TextStyle(fontSize = 16.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = WebColors.txt, unfocusedTextColor = WebColors.txt,
                    cursorColor = WebColors.blue, focusedBorderColor = WebColors.blue,
                    unfocusedBorderColor = WebColors.border, focusedContainerColor = WebColors.card,
                    unfocusedContainerColor = WebColors.card)
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = pin, onValueChange = { pin = it },
                label = { Text("控车码") }, placeholder = { Text("请输入控车码") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(), textStyle = TextStyle(fontSize = 16.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = WebColors.txt, unfocusedTextColor = WebColors.txt,
                    cursorColor = WebColors.blue, focusedBorderColor = WebColors.blue,
                    unfocusedBorderColor = WebColors.border, focusedContainerColor = WebColors.card,
                    unfocusedContainerColor = WebColors.card)
            )

            appState.errorMessage?.takeIf { it.isNotEmpty() }?.let { msg ->
                Spacer(Modifier.height(16.dp))
                Text(msg, color = WebColors.red, fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(28.dp))
            val canSubmit = phone.length == 11 && pin.isNotEmpty() && !busy
            Box(
                modifier = Modifier.fillMaxWidth().height(50.dp).background(
                    if (canSubmit) WebColors.blue else WebColors.track, shape)
                    .clickable(enabled = canSubmit) {
                        busy = true
                        appState.showError(null)
                        CoroutineScope(Dispatchers.Main).launch {
                            try {
                                // 1) 网站白名单校验（未授权 / 封禁一律拒绝）
                                val check = AuthService.checkPhone(phone)
                                if (check.blocked) {
                                    appState.showError(check.message ?: "该手机号已被限制使用"); return@launch
                                }
                                if (check.unauthorized) {
                                    appState.showError(check.message ?: "该手机号未授权，请联系站长开通"); return@launch
                                }
                                // 2) 控车码登录（网站校验）
                                val creds = AuthService.login(phone, pin)
                                appState.loginCompleted(creds)
                            } catch (e: Exception) {
                                appState.showError(e.localizedMessage ?: "登录失败")
                            } finally {
                                busy = false
                            }
                        }
                    }, contentAlignment = Alignment.Center
            ) {
                Text(if (busy) "校验中…" else "登录", color = if (canSubmit) Color.White else WebColors.faint,
                    fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(WebColors.amber, RoundedCornerShape(50)))
                Spacer(Modifier.width(6.dp))
                Text("仅限网站白名单用户 · 非授权账号禁止登录", color = WebColors.muted, fontSize = 11.sp)
            }
            Text("账号、控车码与车辆授权均由站主网站统一校验，本 App 不提供注册入口。",
                color = WebColors.faint, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp))
            Spacer(Modifier.height(40.dp))
        }
    }
}
