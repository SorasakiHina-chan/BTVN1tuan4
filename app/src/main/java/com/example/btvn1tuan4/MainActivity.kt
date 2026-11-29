package com.example.btvn1tuan4

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.delay

enum class Stage { Splash, Onboarding, App }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF3B5BDB))) { Root() }
        }
    }
}

/** Điều hướng: Splash -> Onboarding -> (chưa đăng nhập ? Login : Workspace). */
@Composable
private fun Root() {
    val prefs = LocalContext.current.getSharedPreferences("app", Context.MODE_PRIVATE)
    var stage by rememberSaveable { mutableStateOf(Stage.Splash) }
    var user by remember { mutableStateOf(AuthRepo.auth.currentUser) }
    var permissionsAsked by remember { mutableStateOf(prefs.getBoolean("permissionsAsked", false)) }

    // Đăng nhập / đăng xuất ở đâu cũng tự cập nhật `user` -> màn hình tự chuyển.
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }
        AuthRepo.auth.addAuthStateListener(listener)
        onDispose { AuthRepo.auth.removeAuthStateListener(listener) }
    }

    Surface(Modifier.fillMaxSize(), color = if (stage == Stage.Splash) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background) {
        Box(Modifier.safeDrawingPadding()) {
            when (stage) {
                Stage.Splash -> Splash { stage = if (user != null) Stage.App else Stage.Onboarding }
                Stage.Onboarding -> Onboarding { stage = Stage.App }
                Stage.App -> {
                    user?.let { Workspace(it) } ?: Login()
                    // Hỏi quyền đúng 1 lần, hiện đè lên màn hình hiện tại.
                    if (!permissionsAsked) PermissionFlow {
                        prefs.edit { putBoolean("permissionsAsked", true) }
                        permissionsAsked = true
                    }
                }
            }
        }
    }
}

/** Khu vực sau đăng nhập: 3 tab (Trang chủ, Danh sách, Hồ sơ) + màn hình Chi tiết / Thêm-Sửa đè lên trên. */
@Composable
private fun Workspace(user: FirebaseUser) {
    val repo = remember(user.uid) { TodoRepo(user.uid) }
    var todos by remember { mutableStateOf<List<Todo>?>(null) } // null = đang tải
    var loadError by remember { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var formId by rememberSaveable { mutableStateOf<String?>(null) } // "" = thêm mới, khác rỗng = sửa

    DisposableEffect(repo) {
        val stop = repo.listen({ todos = it }, { loadError = it })
        onDispose(stop)
    }
    LaunchedEffect(repo) { repo.saveFcmToken() }
    LaunchedEffect(repo) { // mất mạng + chưa có dữ liệu -> thôi quay mãi, báo cho người dùng
        delay(8000)
        if (todos == null) loadError = "mạng chậm hoặc mất kết nối"
    }
    BackHandler(tab != 0) { tab = 0 }

    val list = todos
    val toggle = { t: Todo -> repo.save(t.copy(done = !t.done)) }
    val show = { t: Todo -> detailId = t.id }
    when {
        list == null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            if (loadError == null) CircularProgressIndicator() else Text("Không tải được dữ liệu: $loadError", Modifier.padding(24.dp))
        }
        formId != null -> TaskForm(list.find { it.id == formId }, { repo.save(it); formId = null }) { formId = null }
        detailId != null -> list.find { it.id == detailId }?.let { t ->
            Detail(t, { detailId = null }, { formId = t.id }, { repo.save(it) }) { repo.delete(t.id); detailId = null }
        } ?: LaunchedEffect(detailId) { detailId = null } // việc đã bị xoá ở nơi khác -> đóng chi tiết
        else -> Scaffold(
            bottomBar = {
                NavigationBar {
                    listOf("🏠" to "Trang chủ", "☰" to "Danh sách", "👤" to "Hồ sơ").forEachIndexed { i, (icon, label) ->
                        NavigationBarItem(tab == i, { tab = i }, { Text(icon) }, label = { Text(label) })
                    }
                }
            },
            floatingActionButton = { FloatingActionButton({ formId = "" }) { Text("+", fontSize = 28.sp) } }
        ) { padding ->
            Box(Modifier.padding(padding)) {
                when (tab) {
                    0 -> Home(user, list, toggle, show, { filter = it; tab = 1 }, { filter = null; tab = 1 })
                    1 -> TaskList(list, filter, { filter = it }, toggle, show)
                    else -> Profile(user, list)
                }
            }
        }
    }
}
