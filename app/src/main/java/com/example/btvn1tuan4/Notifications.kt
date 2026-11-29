package com.example.btvn1tuan4

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------- Model ----------
enum class NoticeType(val icon: String, val tint: Color) {
    DueSoon("⏰", Color(0xFF3B5BDB)),
    Overdue("⚠️", Color(0xFFE03131)),
    Done("✅", Color(0xFF2F9E44)),
    Reminder("⏰", Color(0xFF3B5BDB))
}

data class AppNotification(
    val id: Int, val type: NoticeType, val title: String,
    val message: String, val time: String, val read: Boolean = false
)

private fun sampleNotifications() = listOf(
    AppNotification(1, NoticeType.DueSoon, "Sắp đến hạn", "Ôn chương 3 – Cấu trúc dữ liệu lúc 14:00.", "13:45"),
    AppNotification(2, NoticeType.Overdue, "Đã quá hạn", "Bài đọc tham khảo môn Mạng máy tính chưa xong.", "10:10"),
    AppNotification(3, NoticeType.Done, "Làm tốt lắm!", "Bạn đã xong 2 việc trong sáng nay.", "11:30", read = true),
    AppNotification(4, NoticeType.Reminder, "Nhắc việc", "Họp nhóm đồ án trong tuần này.", "Hôm qua", read = true)
)

// ---------- ViewModel: tạo danh sách thông báo, sau 10 giây cho về rỗng ----------
class NotificationViewModel : ViewModel() {
    private val _items = MutableStateFlow(sampleNotifications())
    val items: StateFlow<List<AppNotification>> = _items.asStateFlow()

    init {
        viewModelScope.launch {
            delay(10_000)
            _items.value = emptyList()
        }
    }

    fun markAllRead() = _items.update { list -> list.map { it.copy(read = true) } }
}

// ---------- View ----------
@Composable
fun NotificationScreen(onAdd: () -> Unit, onSettings: () -> Unit, vm: NotificationViewModel = viewModel()) {
    val list by vm.items.collectAsState()
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Thông báo", Modifier.weight(1f), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            if (list.isNotEmpty()) TextButton(vm::markAllRead) { Text("Đánh dấu đã đọc") }
        }
        if (list.isEmpty()) {
            EmptyView(onAdd, onSettings)
        } else {
            LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                items(list, key = { it.id }) { NoticeRow(it) }
            }
        }
    }
}

@Composable
private fun NoticeRow(n: AppNotification) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(n.type.tint.copy(alpha = .15f), CircleShape), Alignment.Center) {
                Text(n.type.icon)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(n.title, fontWeight = FontWeight.Bold)
                Text(n.message, fontSize = 13.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(n.time, fontSize = 12.sp)
                if (!n.read) {
                    Box(Modifier.padding(top = 6.dp).size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                }
            }
        }
    }
}

@Composable
private fun EmptyView(onAdd: () -> Unit, onSettings: () -> Unit) =
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Box(Modifier.size(120.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = .1f), CircleShape), Alignment.Center) {
            Text("🔔", fontSize = 48.sp)
        }
        Text("Chưa có thông báo nào", Modifier.padding(top = 24.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Khi có việc sắp đến hạn, quá hạn hoặc lời nhắc, bạn sẽ thấy chúng ở đây.",
            Modifier.padding(vertical = 12.dp), textAlign = TextAlign.Center
        )
        Button(onAdd) { Text("+ Thêm việc cần làm") }
        TextButton(onSettings) { Text("Cài đặt nhắc việc") }
    }
