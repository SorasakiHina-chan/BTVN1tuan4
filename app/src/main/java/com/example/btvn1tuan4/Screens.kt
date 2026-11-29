package com.example.btvn1tuan4

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import com.google.firebase.analytics.FirebaseAnalytics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val pages = listOf(
    Triple("📝", "Quản lý công việc", "Ghi lại mọi việc cần làm và sắp xếp chúng gọn gàng mỗi ngày."),
    Triple("⭐", "Theo dõi tiến độ", "Đánh dấu hoàn thành để biết mình đã làm được bao nhiêu."),
    Triple("⏰", "Nhắc nhở đúng lúc", "Không bỏ lỡ việc quan trọng. Hãy bắt đầu ngay nào!")
)

@Composable
fun Splash(onDone: () -> Unit) {
    LaunchedEffect(Unit) { delay(1500); onDone() }
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("✅", fontSize = 64.sp)
        Text("UTH Todo", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text("Quản lý công việc thông minh", color = Color.White)
    }
}

@Composable
fun Onboarding(onDone: () -> Unit) {
    var i by rememberSaveable { mutableIntStateOf(0) }
    val (icon, title, desc) = pages[i]
    val primary = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(onDone, Modifier.align(Alignment.End)) { Text("Bỏ qua") }
        Column(Modifier.weight(1f), Arrangement.Center, Alignment.CenterHorizontally) {
            Text(icon, fontSize = 90.sp)
            Text(title, Modifier.padding(top = 24.dp), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(desc, Modifier.padding(top = 12.dp), textAlign = TextAlign.Center)
        }
        Row {
            repeat(pages.size) { n ->
                Box(Modifier.padding(4.dp).size(if (n == i) 22.dp else 8.dp, 8.dp)
                    .background(if (n == i) primary else primary.copy(alpha = .25f), CircleShape))
            }
        }
        Button({ if (i == pages.lastIndex) onDone() else i++ }, Modifier.fillMaxWidth().padding(top = 24.dp).height(52.dp)) {
            Text(if (i == pages.lastIndex) "Bắt đầu" else "Tiếp tục")
        }
    }
}

@Composable
fun Login() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var signUp by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    // Chạy 1 phương thức đăng nhập: thành công -> ghi Analytics, lỗi -> hiện thông báo lỗi.
    fun submit(method: String, block: suspend () -> Unit) {
        scope.launch {
            busy = true; error = null
            try {
                block()
                FirebaseAnalytics.getInstance(ctx).logEvent(FirebaseAnalytics.Event.LOGIN, bundleOf(FirebaseAnalytics.Param.METHOD to method))
            } catch (e: Exception) {
                error = e.toMessage()
            } finally {
                busy = false
            }
        }
    }

    val full = Modifier.fillMaxWidth().padding(top = 12.dp)
    Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("Chào mừng đến với UTH Todo", fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        OutlinedTextField(email, { email = it }, full, label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        OutlinedTextField(pass, { pass = it }, full, label = { Text("Mật khẩu") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation())
        error?.let { Text(it, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error) }
        Button({ submit("email") { AuthRepo.email(email.trim(), pass, signUp) } }, full, enabled = !busy) {
            Text(if (signUp) "Đăng ký" else "Đăng nhập")
        }
        OutlinedButton({ submit("google") { AuthRepo.google(ctx) } }, full, enabled = !busy) { Text("Tiếp tục với Google") }
        TextButton({ signUp = !signUp; error = null }) {
            Text(if (signUp) "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký")
        }
    }
}

// ---------- Nâng cao 01: 3 hộp thoại xin quyền (Vị trí, Thông báo, Camera) ----------
private class Perm(val icon: String, val title: String, val text: String, val allow: String, val name: String) {
    /** Cần hỏi khi hệ điều hành có quyền này và người dùng chưa cấp. */
    fun needed(ctx: Context) =
        (name != Manifest.permission.POST_NOTIFICATIONS || Build.VERSION.SDK_INT >= 33) &&
                ContextCompat.checkSelfPermission(ctx, name) != PackageManager.PERMISSION_GRANTED
}

private val perms = listOf(
    Perm("📍", "Vị trí", "Cho phép ứng dụng truy cập vị trí của bạn khi đang sử dụng app?", "Cho phép", Manifest.permission.ACCESS_FINE_LOCATION),
    Perm("🔔", "Thông báo", "Bật thông báo để nhận cập nhật và nhắc nhở công việc.", "Bật", Manifest.permission.POST_NOTIFICATIONS),
    Perm("📷", "Camera", "Cần quyền truy cập camera để quét mã QR.", "Bật", Manifest.permission.CAMERA)
)

/** Hiện lần lượt từng hộp thoại; "Để sau", đóng hộp thoại hoặc trả lời hệ thống đều chuyển sang quyền kế tiếp. */
@Composable
fun PermissionFlow(onDone: () -> Unit) {
    val ctx = LocalContext.current
    var i by rememberSaveable { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { i++ }
    val p = perms.getOrNull(i)
    when {
        p == null -> LaunchedEffect(Unit) { onDone() }
        !p.needed(ctx) -> LaunchedEffect(i) { i++ }
        else -> Dialog(onDismissRequest = { i++ }) {
            Surface(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(p.icon, fontSize = 56.sp)
                    Text(p.title, Modifier.padding(top = 8.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(p.text, Modifier.padding(vertical = 12.dp), textAlign = TextAlign.Center)
                    Button({ launcher.launch(p.name) }, Modifier.fillMaxWidth()) { Text(p.allow) }
                    OutlinedButton({ i++ }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Để sau") }
                }
            }
        }
    }
}
