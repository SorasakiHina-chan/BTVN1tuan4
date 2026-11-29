package com.example.btvn1tuan4

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val categories = linkedMapOf("study" to "Học tập", "life" to "Cuộc sống")
val priorities = linkedMapOf("low" to "Thấp", "medium" to "Vừa", "high" to "Cao")
private fun categoryColor(key: String) = if (key == "study") Color(0xFF3B5BDB) else Color(0xFFE8590C)

// ---------- Tiện ích ngày giờ ----------
fun day(offset: Int = 0): String {
    val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)
}

/** "Hôm nay, 14:00" / "Ngày mai, 21:00" / "2026-10-25, 09:00"; thiếu phần nào thì bỏ phần đó. */
private fun Todo.whenLabel(): String {
    val d = when (date) {
        "" -> ""
        day() -> "Hôm nay"
        day(1) -> "Ngày mai"
        else -> date
    }
    return listOf(d, time).filter { it.isNotBlank() }.joinToString(", ")
}

// ---------- Thành phần dùng chung ----------
@Composable
private fun Tag(text: String, color: Color) = Text(
    text,
    Modifier.background(color.copy(alpha = .15f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
    color = color, fontSize = 12.sp
)

@Composable
private fun Avatar(name: String, size: Dp) =
    Box(Modifier.size(size).background(MaterialTheme.colorScheme.primary, CircleShape), Alignment.Center) {
        Text(name.take(1).uppercase(), color = Color.White, fontSize = (size.value / 2.4).sp)
    }

@Composable
private fun InfoRow(label: String, value: String) =
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(label, Modifier.weight(1f))
        Text(value, fontWeight = FontWeight.Bold)
    }

@Composable
private fun TaskRow(t: Todo, onToggle: () -> Unit, onOpen: () -> Unit) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(t.done, { onToggle() })
            Column(Modifier.weight(1f)) {
                Text(t.title, fontWeight = FontWeight.Medium, textDecoration = if (t.done) TextDecoration.LineThrough else null)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tag(categories[t.category] ?: t.category, categoryColor(t.category))
                    Text(t.whenLabel(), fontSize = 12.sp)
                }
            }
            if (t.priority == "high" && !t.done) Tag("Gấp", Color.Red)
        }
    }
}

// ---------- Trang chủ ----------
@Composable
fun Home(
    user: FirebaseUser, todos: List<Todo>,
    onToggle: (Todo) -> Unit, onOpen: (Todo) -> Unit, onCategory: (String) -> Unit, onSeeAll: () -> Unit
) {
    val today = todos.filter { it.date == day() }
    val done = today.count { it.done }
    val pct = if (today.isEmpty()) 0 else done * 100 / today.size
    val cheer = when {
        pct == 100 -> "Tuyệt vời, xong hết rồi!"
        pct >= 50 -> "Đã hơn nửa chặng, cố lên!"
        pct > 0 -> "Cố lên, bạn làm được!"
        else -> "Bắt đầu thôi nào!"
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(SimpleDateFormat("EEEE, d 'tháng' M", Locale.forLanguageTag("vi")).format(Date()))
                    Text("Chào ${user.name}!", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Avatar(user.name, 44.dp)
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(vertical = 16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tiến độ hôm nay")
                        Text("$done/${today.size} việc", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text(cheer, fontSize = 13.sp)
                    }
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(progress = { pct / 100f }, color = Color.White, trackColor = Color.White.copy(alpha = .3f))
                        Text("$pct%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                categories.forEach { (key, name) ->
                    Card(onClick = { onCategory(key) }, modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(name, fontWeight = FontWeight.Bold)
                            Text("${todos.count { it.category == key && !it.done }} việc còn lại", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Việc hôm nay", Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                TextButton(onSeeAll) { Text("Xem tất cả") }
            }
        }
        if (today.isEmpty()) item { Text("Hôm nay chưa có việc nào. Bấm + để thêm!") }
        items(today, key = { it.id }) { t -> TaskRow(t, { onToggle(t) }, { onOpen(t) }) }
    }
}

// ---------- Danh sách: tìm kiếm + lọc + nhóm Cần làm / Đã xong ----------
@Composable
fun TaskList(todos: List<Todo>, filter: String?, onFilter: (String?) -> Unit, onToggle: (Todo) -> Unit, onOpen: (Todo) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = todos.filter { (filter == null || it.category == filter) && it.title.contains(query.trim(), ignoreCase = true) }
    val (finished, pending) = shown.partition { it.done }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
        item {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Danh sách", Modifier.weight(1f), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("${todos.count { !it.done }} việc chưa xong", fontSize = 12.sp)
            }
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(vertical = 12.dp),
                placeholder = { Text("Tìm công việc") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(filter == null, { onFilter(null) }, { Text("Tất cả") })
                categories.forEach { (key, name) -> FilterChip(filter == key, { onFilter(key) }, { Text(name) }) }
            }
        }
        section("CẦN LÀM", pending, onToggle, onOpen)
        section("ĐÃ XONG", finished, onToggle, onOpen)
        if (shown.isEmpty()) item { Text("Không có công việc phù hợp", Modifier.padding(top = 24.dp)) }
    }
}

private fun LazyListScope.section(title: String, list: List<Todo>, onToggle: (Todo) -> Unit, onOpen: (Todo) -> Unit) {
    if (list.isEmpty()) return
    item { Text(title, Modifier.padding(top = 16.dp, bottom = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold) }
    items(list, key = { it.id }) { t -> TaskRow(t, { onToggle(t) }, { onOpen(t) }) }
}

// ---------- Chi tiết ----------
@Composable
fun Detail(t: Todo, onBack: () -> Unit, onEdit: () -> Unit, onSave: (Todo) -> Unit, onDelete: () -> Unit) {
    BackHandler(onBack = onBack)
    var newSub by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val doneSubs = t.subtasks.count { it.done }
    fun setSubs(list: List<Sub>) = onSave(t.copy(subtasks = list))

    Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onBack) { Text("‹ Quay lại") }
            Spacer(Modifier.weight(1f))
            TextButton(onEdit) { Text("Sửa") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tag(categories[t.category] ?: t.category, categoryColor(t.category))
            Tag("Ưu tiên ${(priorities[t.priority] ?: t.priority).lowercase()}", Color.Gray)
        }
        Text(t.title, Modifier.padding(vertical = 12.dp), fontSize = 26.sp, fontWeight = FontWeight.Bold,
            textDecoration = if (t.done) TextDecoration.LineThrough else null)
        InfoRow("Hạn chót", t.whenLabel().ifBlank { "Chưa đặt" })
        InfoRow("Nhắc nhở", if (t.remind) "Trước 15 phút" else "Tắt")
        Text("Ghi chú", Modifier.padding(top = 12.dp), fontWeight = FontWeight.Bold)
        Text(t.note.ifBlank { "Không có ghi chú" }, Modifier.padding(vertical = 8.dp))
        Row(Modifier.padding(top = 12.dp)) {
            Text("Việc nhỏ", Modifier.weight(1f), fontWeight = FontWeight.Bold)
            Text("$doneSubs/${t.subtasks.size}")
        }
        LinearProgressIndicator(progress = { if (t.subtasks.isEmpty()) 0f else doneSubs / t.subtasks.size.toFloat() },
            Modifier.fillMaxWidth().padding(vertical = 8.dp))
        t.subtasks.forEachIndexed { i, s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(s.done, { setSubs(t.subtasks.toMutableList().also { it[i] = s.copy(done = !s.done) }) })
                Text(s.title, Modifier.weight(1f), textDecoration = if (s.done) TextDecoration.LineThrough else null)
                TextButton({ editing = i }) { Text("✏️") }
                TextButton({ setSubs(t.subtasks.filterIndexed { n, _ -> n != i }) }) { Text("🗑") }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(newSub, { newSub = it }, Modifier.weight(1f), placeholder = { Text("Thêm việc nhỏ") }, singleLine = true)
            TextButton({ if (newSub.isNotBlank()) { setSubs(t.subtasks + Sub(newSub.trim())); newSub = "" } }) { Text("Thêm") }
        }
        Button({ onSave(t.copy(done = !t.done)) }, Modifier.fillMaxWidth().padding(top = 24.dp).height(52.dp)) {
            Text(if (t.done) "Đánh dấu chưa xong" else "Đánh dấu hoàn thành")
        }
        TextButton({ confirmDelete = true }, Modifier.align(Alignment.CenterHorizontally)) {
            Text("Xoá công việc", color = MaterialTheme.colorScheme.error)
        }
    }

    editing?.let { i ->
        TextDialog("Sửa việc nhỏ", t.subtasks.getOrNull(i)?.title.orEmpty(), { editing = null }) { text ->
            t.subtasks.getOrNull(i)?.let { s -> setSubs(t.subtasks.toMutableList().also { it[i] = s.copy(title = text) }) }
            editing = null
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Xoá công việc?") },
        text = { Text("Hành động này không thể hoàn tác.") },
        confirmButton = { TextButton(onDelete) { Text("Xoá") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Huỷ") } }
    )
}

@Composable
private fun TextDialog(title: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(text, { text = it }, singleLine = true) },
        confirmButton = { TextButton({ if (text.isNotBlank()) onSave(text.trim()) }) { Text("Lưu") } },
        dismissButton = { TextButton(onDismiss) { Text("Huỷ") } }
    )
}

// ---------- Thêm mới / Sửa (dùng chung 1 form) ----------
@Composable
fun TaskForm(initial: Todo?, onSave: (Todo) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(initial?.note.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initial?.category ?: "study") }
    var date by rememberSaveable { mutableStateOf(initial?.date ?: day()) }
    var time by rememberSaveable { mutableStateOf(initial?.time.orEmpty()) }
    var priority by rememberSaveable { mutableStateOf(initial?.priority ?: "medium") }
    var remind by rememberSaveable { mutableStateOf(initial?.remind ?: true) }
    var invalid by rememberSaveable { mutableStateOf(false) }

    fun pickDate() {
        val c = Calendar.getInstance()
        android.app.DatePickerDialog(ctx, { _, y, m, d -> date = "%04d-%02d-%02d".format(Locale.US, y, m + 1, d) },
            c[Calendar.YEAR], c[Calendar.MONTH], c[Calendar.DAY_OF_MONTH]).show()
    }
    fun pickTime() {
        val c = Calendar.getInstance()
        android.app.TimePickerDialog(ctx, { _, h, m -> time = "%02d:%02d".format(Locale.US, h, m) },
            c[Calendar.HOUR_OF_DAY], c[Calendar.MINUTE], true).show()
    }

    val full = Modifier.fillMaxWidth().padding(top = 12.dp)
    Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onBack) { Text("‹ Huỷ") }
            Text(if (initial == null) "Công việc mới" else "Sửa công việc", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(title, { title = it }, full, label = { Text("Tên công việc") }, singleLine = true,
            isError = invalid && title.isBlank(), supportingText = { if (invalid && title.isBlank()) Text("Vui lòng nhập tên công việc") })
        Text("Danh mục", Modifier.padding(top = 16.dp, bottom = 4.dp), fontWeight = FontWeight.Bold)
        Choices(categories, category) { category = it }
        Text("Độ ưu tiên", Modifier.padding(top = 16.dp, bottom = 4.dp), fontWeight = FontWeight.Bold)
        Choices(priorities, priority) { priority = it }
        Row(full, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ pickDate() }, Modifier.weight(1f)) { Text("📅 ${date.ifBlank { "Chọn ngày" }}") }
            OutlinedButton({ pickTime() }, Modifier.weight(1f)) { Text("⏰ ${time.ifBlank { "Chọn giờ" }}") }
        }
        Row(full, verticalAlignment = Alignment.CenterVertically) {
            Text("Nhắc trước 15 phút", Modifier.weight(1f))
            Switch(remind, { remind = it })
        }
        OutlinedTextField(note, { note = it }, full, label = { Text("Ghi chú") }, minLines = 3)
        Button({
            if (title.isBlank()) {
                invalid = true
            } else {
                onSave((initial ?: Todo()).copy(title = title.trim(), note = note.trim(), category = category,
                    date = date, time = time, priority = priority, remind = remind))
            }
        }, full.height(52.dp)) { Text("Lưu") }
    }
}

@Composable
private fun Choices(options: Map<String, String>, selected: String, onSelect: (String) -> Unit) =
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (key, name) -> FilterChip(selected == key, { onSelect(key) }, { Text(name) }) }
    }

// ---------- Hồ sơ ----------
@Composable
fun Profile(user: FirebaseUser, todos: List<Todo>) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val done = todos.count { it.done }
    val pct = if (todos.isEmpty()) 0 else done * 100 / todos.size
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(user.name, 80.dp)
        Text(user.name, Modifier.padding(top = 12.dp), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(user.email.orEmpty())
        Row(Modifier.fillMaxWidth().padding(vertical = 24.dp), Arrangement.SpaceEvenly) {
            Stat("${todos.size}", "Tổng việc")
            Stat("${todos.size - done}", "Đang làm")
            Stat("$pct%", "Hoàn thành")
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton({ scope.launch { AuthRepo.signOut(ctx) } }, Modifier.fillMaxWidth()) { Text("Đăng xuất") }
    }
}

@Composable
private fun Stat(value: String, label: String) =
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(label)
    }
