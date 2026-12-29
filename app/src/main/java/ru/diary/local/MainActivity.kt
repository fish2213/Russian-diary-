package ru.diary.local

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "diary_local")
private val GradesKey = stringPreferencesKey("grades_json")
private val DoneKey = stringPreferencesKey("homework_done")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DiaryApp(this) }
    }
}

private val Bg = Color(0xFF09090B)
private val Card = Color(0xFF242428)
private val Nav = Color(0xFF2D2D32)
private val Purple = Color(0xFF8050F2)
private val Muted = Color(0xFF9A9AA1)
private val White = Color(0xFFF5F4F7)
private val Green = Color(0xFF79B78A)
private val Orange = Color(0xFFFF873D)

data class Grade(val subject: String, val value: Int, val detail: String, val date: String)
data class Lesson(val time: String, val room: String, val subject: String, val homework: String, val mark: Int? = null)

private val initialGrades = listOf(
    Grade("Алгебра",3,"Контрольная работа","24 дек"),
    Grade("Биология",3,"Ответ на уроке","23 дек"),
    Grade("Вероятность и статистика",3,"Самостоятельная работа","22 дек"),
    Grade("География",3,"Работа на уроке","22 дек"),
    Grade("Геометрия",3,"Контрольная работа","19 дек"),
    Grade("Изобразительное искусство",4,"Практическая работа","18 дек"),
    Grade("Иностранный (английский) язык",5,"Словарный диктант","18 дек"),
    Grade("Информатика",5,"Комбинированная работа","17 дек"),
    Grade("История",4,"Ответ на уроке","17 дек"),
    Grade("Литература",4,"Работа на уроке","16 дек"),
    Grade("Музыка",4,"Практическая работа","15 дек"),
    Grade("Русский язык",3,"Диктант","15 дек"),
    Grade("Физика",4,"Комбинированная работа","29 дек"),
    Grade("Физическая культура",4,"Норматив","12 дек")
)

private val lessons = listOf(
    Lesson("08:00 – 08:45","406","История","пар.12–13, вопросы стр.64–65"),
    Lesson("08:55 – 09:40","306","Алгебра","задание в тетради"),
    Lesson("10:00 – 10:45","402","Иностранный (английский) язык","повторить лексику модуля 3"),
    Lesson("11:05 – 11:50","211","Физика","Параграф 35, упр. 20(1)",4),
    Lesson("12:00 – 12:45","306","Вероятность и статистика","повторить тему"),
    Lesson("12:55 – 13:40","105","Биология","схема в тетради")
)

@Composable
fun DiaryApp(context: Context) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var grades by remember { mutableStateOf(initialGrades) }
    var week by remember { mutableIntStateOf(0) }
    var gradeView by remember { mutableStateOf("По дате") }
    var compact by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(true) }
    var accent by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(setOf<String>()) }
    var editIndex by remember { mutableIntStateOf(-1) }
    var showAdd by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        context.dataStore.data.collect { prefs ->
            prefs[GradesKey]?.let { raw ->
                try {
                    val arr = JSONArray(raw)
                    val loaded = mutableListOf<Grade>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        loaded.add(Grade(o.getString("subject"),o.getInt("value"),o.getString("detail"),o.getString("date")))
                    }
                    if (loaded.isNotEmpty()) grades = loaded
                } catch (_: Exception) {}
            }
            done = prefs[DoneKey]?.split("|")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
        }
    }

    fun saveGrades(list: List<Grade>) {
        grades = list
        val arr = JSONArray()
        list.forEach { g -> arr.put(JSONObject().put("subject",g.subject).put("value",g.value).put("detail",g.detail).put("date",g.date)) }
        scope.launch { context.dataStore.edit { it[GradesKey] = arr.toString() } }
    }
    fun saveDone(set: Set<String>) {
        done = set
        scope.launch { context.dataStore.edit { it[DoneKey] = set.joinToString("|") } }
    }

    val subjects = grades.map { it.subject }.distinct().sorted()
    val avg = if (grades.isEmpty()) 0.0 else grades.map { it.value }.average()
    val accentColor = when(accent) { 0 -> Purple; 1 -> Color(0xFF4F75F5); else -> Color(0xFFE44887) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = if (dark) Bg else Color(0xFFF3F2F6),
        surface = if (dark) Card else Color.White,
        primary = accentColor,
        onBackground = if (dark) White else Color(0xFF18181B),
        onSurface = if (dark) White else Color(0xFF18181B)
    )) {
        Box(Modifier.fillMaxSize().background(if (dark) Bg else Color(0xFFF3F2F6))) {
            Column(Modifier.fillMaxSize()) {
                when(tab) {
                    0 -> ScheduleScreen(week, { week += it }, compact)
                    1 -> GradesScreen(grades, gradeView, { gradeView = it }, { editIndex = it }, { showAdd = true }, avg)
                    2 -> HomeworkScreen(done, { saveDone(it) })
                    3 -> SchoolScreen(grades, avg)
                    5 -> SettingsScreen(compact, { compact = it }, dark, { dark = it }, accent, { accent = it })
                    6 -> MyDataScreen()
                      else -> ProfileScreen({ tab = 5 }, { tab = 6 }, avg)
                }
                if (tab <= 4) BottomBar(tab, { tab = it }, accentColor)
                else Spacer(Modifier.height(8.dp))
            }
            if (editIndex >= 0) {
                val g = grades[editIndex]
                GradeDialog(g, { value ->
                    val updated = grades.toMutableList()
                    updated[editIndex] = g.copy(value = value)
                    saveGrades(updated); editIndex = -1
                }, { editIndex = -1 }, { 
                    val updated = grades.toMutableList(); updated.removeAt(editIndex)
                    saveGrades(updated); editIndex = -1
                })
            }
            if (showAdd) AddGradeDialog(subjects, { subject, value ->
                saveGrades(grades + Grade(subject,value,"Моя оценка","сегодня")); showAdd = false
            }, { showAdd = false })
        }
    }
}

@Composable
fun Header(title: String = "Дневник") {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF20B8C6)), contentAlignment = Alignment.Center) {
                Text("🦭", fontSize = 27.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Ученик", color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Мой дневник", color = Muted, fontSize = 14.sp)
            }
            Icon(Icons.Default.NotificationsNone, null, tint = White)
        }
    }
}

@Composable
fun BottomBar(tab: Int, onTab: (Int) -> Unit, accent: Color) {
    val labels = listOf("Расписание","Оценки","Задания","Школа","Профиль")
    val icons = listOf(Icons.Default.Notifications, Icons.Default.School, Icons.Default.CheckCircle, Icons.Default.CardGiftcard, Icons.Default.Person)
    Row(Modifier.fillMaxWidth().background(Nav).padding(top = 9.dp, bottom = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        labels.forEachIndexed { i, label ->
            Column(Modifier.weight(1f).clickable { onTab(i) }.padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icons[i], null, tint = if (tab == i) accent else Muted, modifier = Modifier.size(25.dp))
                Spacer(Modifier.height(3.dp))
                Text(label, color = if (tab == i) White else Muted, fontSize = 11.sp, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
fun ScreenTitle(title: String) {
    Text(title, color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 25.dp, vertical = 12.dp))
}

@Composable
fun ScheduleScreen(week: Int, moveWeek: (Int) -> Unit, compact: Boolean) {
    var day by remember { mutableIntStateOf(1) }
    Column(Modifier.fillMaxSize().pointerInput(week) {
        var total = 0f
        detectHorizontalDragGestures(onHorizontalDrag = { _, amount -> total += amount }, onDragEnd = {
            if (total < -40) moveWeek(1) else if (total > 40) moveWeek(-1)
            total = 0f
        })
    }) {
        Header()
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("Пн","Вт","Ср","Чт","Пт","Сб","Вс").forEachIndexed { i, s ->
                Column(Modifier.clickable { day = i }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s, color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(7.dp))
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (day == i) Purple else Color.Transparent), contentAlignment = Alignment.Center) {
                        Text("${29 + i - 1 + week * 7}", color = if (day == i) White else Muted, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallPill(if (week == 0) "29 дек – 4 янв" else if (week > 0) "5 – 11 янв" else "22 – 28 дек") { moveWeek(-1) }
            SmallPill("Сегодня") { day = 1 }
        }
        LazyColumn(contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(lessons) { l ->
                Surface(color = Card, shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(17.dp)) {
                        Text("урок  ${l.time}   каб. ${l.room}", color = Muted, fontSize = 13.sp)
                        Spacer(Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(l.subject, color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            l.mark?.let { Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Nav), contentAlignment = Alignment.Center) { Text("$it", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold) } }
                        }
                        if (!compact) {
                            Spacer(Modifier.height(13.dp))
                            Text("⌂  Домашнее задание", color = Muted, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(5.dp))
                            Text(l.homework, color = Muted, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmallPill(text: String, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(13.dp)).background(Card).clickable { onClick() }.padding(horizontal = 16.dp, vertical = 11.dp)) {
        Text(text, color = White, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun GradesScreen(grades: List<Grade>, view: String, setView: (String) -> Unit, edit: (Int) -> Unit, add: () -> Unit, avg: Double) {
    Column(Modifier.fillMaxSize()) {
        Header()
        Row(Modifier.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Оценки", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("Средний: ${"%.2f".format(avg)}", color = Green, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("По дате","По предмету").forEach { label ->
                Box(Modifier.weight(1f).clip(RoundedCornerShape(25.dp)).background(if (view == label) Purple else Nav).clickable { setView(label) }.padding(12.dp), contentAlignment = Alignment.Center) {
                    Text(label, color = White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val ordered = if (view == "По дате") grades.reversed() else grades.sortedBy { it.subject }
            items(ordered) { g ->
                val index = grades.indexOf(g)
                Surface(color = Card, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { edit(index) }) {
                    Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(g.subject, color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text("${g.date} · ${g.detail}", color = Muted, fontSize = 12.sp)
                        }
                        Text("✓  ${g.value}", color = Green, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Button(onClick = add, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp), colors = ButtonDefaults.buttonColors(containerColor = Purple)) { Text("＋ Добавить оценку") }
    }
}

@Composable
fun GradeDialog(g: Grade, save: (Int) -> Unit, close: () -> Unit, delete: () -> Unit) {
    var value by remember(g) { mutableIntStateOf(g.value) }
    AlertDialog(onDismissRequest = close, containerColor = Card,
        title = { Text(g.subject, color = White) },
        text = { Column {
            Text("Оценка хранится только на этом устройстве.", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (2..5).forEach { n -> FilterChip(selected = value == n, onClick = { value = n }, label = { Text("$n") }) }
            }
        } },
        confirmButton = { TextButton(onClick = { save(value) }) { Text("Сохранить") } },
        dismissButton = { Row {
            TextButton(onClick = delete) { Text("Удалить", color = Color(0xFFE56B70)) }
            TextButton(onClick = close) { Text("Отмена") }
        } }
    )
}

@Composable
fun AddGradeDialog(subjects: List<String>, save: (String,Int) -> Unit, close: () -> Unit) {
    var subject by remember { mutableStateOf(subjects.firstOrNull() ?: "Новый предмет") }
    var value by remember { mutableIntStateOf(5) }
    var custom by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = close, containerColor = Card,
        title = { Text("Новая оценка", color = White) },
        text = { Column {
            OutlinedTextField(value = custom, onValueChange = { custom = it }, label = { Text("Предмет") }, placeholder = { Text(subject) }, singleLine = true)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { (2..5).forEach { n -> FilterChip(selected = value == n, onClick = { value = n }, label = { Text("$n") }) } }
        } },
        confirmButton = { TextButton(onClick = { save(custom.ifBlank { subject },value) }) { Text("Добавить") } },
        dismissButton = { TextButton(onClick = close) { Text("Отмена") } }
    )
}

@Composable
fun HomeworkScreen(done: Set<String>, change: (Set<String>) -> Unit) {
    val tasks = listOf("Русский язык" to "задание в тетради", "География" to "Африка: подготовка к опросу по карте", "Биология" to "Схема в тетради", "Физика" to "Повторить тему: давление твёрдых тел")
    Column(Modifier.fillMaxSize()) {
        Header(); ScreenTitle("Задания")
        LazyColumn(contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(tasks) { task ->
                val key = task.first + task.second
                Surface(color = Card, shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.fillMaxWidth().clickable { change(if (key in done) done - key else done + key) }.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = key in done, onCheckedChange = { change(if (it) done + key else done - key) })
                        Column(Modifier.weight(1f)) {
                            Text(task.first, color = White, fontWeight = FontWeight.Bold)
                            Text(task.second, color = Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SchoolScreen(grades: List<Grade>, avg: Double) {
    Column(Modifier.fillMaxSize()) {
        Header(); ScreenTitle("Школа")
        Surface(color = Card, shape = RoundedCornerShape(22.dp), modifier = Modifier.padding(horizontal = 24.dp)) {
            Column(Modifier.padding(20.dp)) {
                Text("СЕРВИСЫ", color = Muted, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(18.dp))
                Text("📘   Предметы", color = White, fontSize = 18.sp)
                Text("⭐   Рейтинг", color = White, fontSize = 18.sp, modifier = Modifier.padding(top = 18.dp))
                Text("📣   Новости", color = White, fontSize = 18.sp, modifier = Modifier.padding(top = 18.dp))
                Spacer(Modifier.height(22.dp))
                Text("МОЙ СРЕДНИЙ БАЛЛ", color = Purple, fontWeight = FontWeight.Bold)
                Text("%.2f".format(avg), color = White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text("Демонстрационные данные", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun ProfileScreen(settings: () -> Unit, data: () -> Unit, avg: Double) {
    Column(Modifier.fillMaxSize()) {
        Header(); ScreenTitle("Профиль")
        Surface(color = Card, shape = RoundedCornerShape(22.dp), modifier = Modifier.padding(horizontal = 24.dp)) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(100.dp).clip(CircleShape).background(Color(0xFF20B8C6)), contentAlignment = Alignment.Center) { Text("🦭", fontSize = 55.sp) }
                Spacer(Modifier.height(14.dp))
                Text("Ученик", color = White, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                Text("Средний балл: %.2f".format(avg), color = Muted)
            }
        }
        Spacer(Modifier.height(18.dp))
        ProfileRow("⚙️","Настройки",settings)
        ProfileRow("👤","Мои данные",data)
        ProfileRow("ℹ️","О приложении") {}
        Text("Версия 3.95.0 · Локальная демоверсия", color = Muted, modifier = Modifier.align(Alignment.CenterHorizontally).padding(18.dp), fontSize = 12.sp)
    }
}

@Composable
fun ProfileRow(icon: String, title: String, action: () -> Unit) {
    Surface(color = Card, shape = RoundedCornerShape(16.dp), modifier = Modifier.padding(horizontal = 24.dp, vertical = 5.dp).fillMaxWidth().clickable { action() }) {
        Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 20.sp); Spacer(Modifier.width(14.dp)); Text(title, color = White, fontSize = 17.sp, modifier = Modifier.weight(1f)); Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable
fun SettingsScreen(compact: Boolean, setCompact: (Boolean) -> Unit, dark: Boolean, setDark: (Boolean) -> Unit, accent: Int, setAccent: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle("Настройки")
        Surface(color = Card, shape = RoundedCornerShape(20.dp), modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("РАЗДЕЛЫ", color = Muted, fontWeight = FontWeight.Bold)
                SettingSwitch("Расписание: компактный вид","Без перемен и текста домашних заданий",compact,setCompact)
                Spacer(Modifier.height(12.dp))
                Text("ТЕМА ПРИЛОЖЕНИЯ", color = Muted, fontWeight = FontWeight.Bold)
                SettingSwitch("Тёмная тема","",dark,setDark)
                Text("Цвет акцента", color = White, modifier = Modifier.padding(top = 12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 10.dp)) {
                    listOf(Color(0xFF4F75F5),Color(0xFF8050F2),Color(0xFFE44887)).forEachIndexed { i,c ->
                        Box(Modifier.size(43.dp).clip(CircleShape).background(c).border(if (accent == i) 3.dp else 0.dp, White, CircleShape).clickable { setAccent(i) })
                    }
                }
            }
        }
        Surface(color = Card, shape = RoundedCornerShape(20.dp), modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            Text("КОД-ПАРОЛЬ И БИОМЕТРИЯ  ›", color = Muted, fontWeight = FontWeight.Bold, modifier = Modifier.padding(20.dp))
        }
    }
}

@Composable
fun SettingSwitch(title: String, desc: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, color = White, fontSize = 16.sp); if (desc.isNotBlank()) Text(desc, color = Muted, fontSize = 13.sp) }
        Switch(checked = checked, onCheckedChange = change)
    }
}

@Composable
fun MyDataScreen() {
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Мои данные")
        Surface(color = Card, shape = RoundedCornerShape(20.dp), modifier = Modifier.padding(24.dp)) {
            Column(Modifier.padding(20.dp)) {
                Text("🦭   Ученик", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(18.dp))
                Text("Личные данные", color = White, fontSize = 17.sp)
                Text("Демонстрационный профиль без подключения к школьному аккаунту.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}
