package com.example.btvn1tuan4

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Calendar
import java.util.Locale
import java.util.UUID

// ---------- Model: trạng thái của form (View chỉ đọc cái này) ----------
data class AddTaskUiState(
    val title: String = "",
    val note: String = "",
    val category: String = "study",
    val date: String = day(),
    val time: String = "19:00",
    val priority: String = "medium",
    val remind: Boolean = true
) {
    val canSave: Boolean get() = title.isNotBlank()
}

// ---------- ViewModel: giữ state, xử lý sự kiện, gọi Repository ----------
class AddTaskViewModel(private val repo: TodoRepo, initial: Todo?) : ViewModel() {
    private val _state = MutableStateFlow(
        initial?.let { AddTaskUiState(it.title, it.note, it.category, it.date, it.time, it.priority, it.remind) }
            ?: AddTaskUiState()
    )
    val state: StateFlow<AddTaskUiState> = _state.asStateFlow()

    fun onTitle(v: String) = _state.update { it.copy(title = v) }
    fun onNote(v: String) = _state.update { it.copy(note = v) }
    fun onCategory(v: String) = _state.update { it.copy(category = v) }
    fun onDate(v: String) = _state.update { it.copy(date = v) }
    fun onTime(v: String) = _state.update { it.copy(time = v) }
    fun onPriority(v: String) = _state.update { it.copy(priority = v) }
    fun onRemind(v: Boolean) = _state.update { it.copy(remind = v) }

    /** Ghi lên Firebase qua Repository. base = việc đang sửa (null = thêm mới). */
    fun save(base: Todo?): Boolean {
        val s = _state.value
        if (!s.canSave) return false
        repo.save(
            (base ?: Todo()).copy(
                title = s.title.trim(), note = s.note.trim(), category = s.category,
                date = s.date, time = s.time, priority = s.priority, remind = s.remind
            )
        )
        return true
    }
}

/** Chủ nhật của tuần hiện tại (tuần bắt đầu từ thứ Hai). */
private fun weekEnd(): String {
    val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) // CN = 1 ... T7 = 7
    return day(if (dow == Calendar.SUNDAY) 0 else 8 - dow)
}

// ---------- View ----------
@Composable
fun AddTaskScreen(repo: TodoRepo, initial: Todo?, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val ctx = LocalContext.current
    // Mỗi lần mở form là 1 ViewModel mới (key riêng); xoay màn hình vẫn giữ nguyên nội dung.
    val key = rememberSaveable { UUID.randomUUID().toString() }
    val vm: AddTaskViewModel = viewModel(key = key, factory = viewModelFactory { initializer { AddTaskViewModel(repo, initial) } })
    val s by vm.state.collectAsState()

    fun save() {
        if (vm.save(initial)) onClose()
    }

    fun pickDate() {
        val p = s.date.split("-").mapNotNull { it.toIntOrNull() }
        val c = Calendar.getInstance()
        val (y, m, d) = if (p.size == 3) Triple(p[0], p[1] - 1, p[2])
        else Triple(c[Calendar.YEAR], c[Calendar.MONTH], c[Calendar.DAY_OF_MONTH])
        android.app.DatePickerDialog(ctx, { _, yy, mm, dd -> vm.onDate("%04d-%02d-%02d".format(Locale.US, yy, mm + 1, dd)) }, y, m, d).show()
    }

    fun pickTime() {
        val p = s.time.split(":").mapNotNull { it.toIntOrNull() }
        val (h, mi) = if (p.size == 2) p[0] to p[1] else 19 to 0
        android.app.TimePickerDialog(ctx, { _, hh, mm -> vm.onTime("%02d:%02d".format(Locale.US, hh, mm)) }, h, mi, true).show()
    }

    val dayKey = when (s.date) {
        day() -> "today"
        day(1) -> "tomorrow"
        weekEnd() -> "week"
        else -> null
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClose) { Text("Hủy") }
            Text(
                if (initial == null) "Việc mới" else "Sửa việc", Modifier.weight(1f),
                textAlign = TextAlign.Center, fontSize = 18.sp, fontWeight = FontWeight.Bold
            )
            TextButton({ save() }, enabled = s.canSave) { Text("Lưu") }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            OutlinedTextField(
                s.title, vm::onTitle, Modifier.fillMaxWidth().padding(top = 8.dp),
                label = { Text("Tên công việc") }, placeholder = { Text("Ví dụ: Ôn chương 4 – Giải thuật") },
                singleLine = true
            )
            OutlinedTextField(
                s.note, vm::onNote, Modifier.fillMaxWidth().padding(top = 12.dp),
                label = { Text("Ghi chú") }, placeholder = { Text("Thêm ghi chú (không bắt buộc)") }, minLines = 2
            )

            SectionLabel("Nhóm")
            Pills(categories.toList(), s.category, vm::onCategory)

            SectionLabel("Ngày")
            Pills(listOf("today" to "Hôm nay", "tomorrow" to "Ngày mai", "week" to "Tuần này"), dayKey) {
                vm.onDate(
                    when (it) {
                        "today" -> day()
                        "tomorrow" -> day(1)
                        else -> weekEnd()
                    }
                )
            }
            TextButton({ pickDate() }) { Text(if (dayKey == null) "📅 ${s.date}" else "📅 Chọn ngày khác") }

            Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⏰ Giờ", Modifier.weight(1f))
                    TextButton({ pickTime() }) { Text(s.time.ifBlank { "Chọn giờ" }, fontWeight = FontWeight.Bold) }
                }
                HorizontalDivider()
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("🔔 Nhắc tôi")
                        Text("Trước 15 phút", fontSize = 12.sp)
                    }
                    Switch(s.remind, vm::onRemind)
                }
            }

            SectionLabel("Mức ưu tiên")
            Pills(priorities.toList(), s.priority, vm::onPriority)
            Spacer(Modifier.height(16.dp))
        }

        Button({ save() }, Modifier.fillMaxWidth().height(52.dp), enabled = s.canSave) { Text("Lưu công việc") }
    }
}

@Composable
private fun SectionLabel(text: String) =
    Text(text, Modifier.padding(top = 20.dp, bottom = 6.dp), fontWeight = FontWeight.Bold)


@Composable
private fun Pills(options: List<Pair<String, String>>, selected: String?, onSelect: (String) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        options.forEach { (key, name) ->
            FilterChip(
                selected == key, { onSelect(key) },
                { Text(name, Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                Modifier.weight(1f)
            )
        }
    }
