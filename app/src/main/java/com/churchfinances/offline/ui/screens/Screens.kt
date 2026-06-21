package com.churchfinances.offline.ui.screens

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.DismissDirection
import androidx.compose.material.DismissValue
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.SwipeToDismiss
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.rememberDismissState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.churchfinances.offline.R
import com.churchfinances.offline.data.local.entity.GiverEntity
import com.churchfinances.offline.data.local.entity.GivingEntity
import com.churchfinances.offline.data.local.entity.ServiceEntity
import com.churchfinances.offline.data.repository.BackupPayload
import com.churchfinances.offline.data.repository.IntegrityReport
import com.churchfinances.offline.data.repository.OfflineFinanceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val bgGradient = Brush.verticalGradient(
    listOf(Color(0xFF060C14), Color(0xFF091624), Color(0xFF07111D))
)

private val chipBackground = Color(0x2225D5FF)
private val fixedServiceOptions = listOf("Sunday AM", "Sunday PM", "Wednesday PM")
private val fixedCategoryOptions = listOf(
    "Tithes and Offering",
    "Pledge",
    "Mission",
    "Conference Pledge"
)
private const val appCurrency = "₱"
private const val allocationNotePrefix = "__allocation_target__:"

@Composable
private fun glassCardColors() = CardDefaults.cardColors(
    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
)

private data class AllocationEntry(val name: String, val percent: Int)
private data class TrendPoint(val date: Long, val total: Double)

private fun defaultAllocations(): MutableList<AllocationEntry> = mutableListOf(
    AllocationEntry("PastoralTithe", 20),
    AllocationEntry("ElectricBill", 20),
    AllocationEntry("MissionMyanmar", 20),
    AllocationEntry("ConferencePledge", 10),
    AllocationEntry("Fellowship", 10)
)

private fun parseAllocationJson(json: String): MutableList<AllocationEntry> {
    if (json.isBlank()) return defaultAllocations()
    return runCatching {
        val obj = JSONObject(json)
        val keys = obj.keys()
        val list = mutableListOf<AllocationEntry>()
        while (keys.hasNext()) {
            val key = keys.next()
            list.add(AllocationEntry(name = key, percent = obj.optInt(key, 0)))
        }
        if (list.isEmpty()) defaultAllocations() else list
    }.getOrElse { defaultAllocations() }
}

private fun allocationsToJson(items: List<AllocationEntry>): String {
    val obj = JSONObject()
    items.filter { it.name.isNotBlank() }.forEach {
        obj.put(it.name.trim(), it.percent.coerceAtLeast(0))
    }
    return obj.toString()
}

private fun isTithesAndOffering(category: String): Boolean =
    category.equals("Tithes and Offering", ignoreCase = true)

private fun encodeAllocationNotes(allocationTarget: String?, notes: String = ""): String {
    val cleanedTarget = allocationTarget?.trim().orEmpty()
    val cleanedNotes = notes.trimEnd()
    if (cleanedTarget.isBlank()) {
        return cleanedNotes
    }
    return buildString {
        append(allocationNotePrefix)
        append(cleanedTarget)
        if (cleanedNotes.isNotBlank()) {
            append('\n')
            append(cleanedNotes)
        }
    }
}

private fun parseAllocationTarget(notes: String): String? {
    val firstLine = notes.lineSequence().firstOrNull().orEmpty()
    if (!firstLine.startsWith(allocationNotePrefix)) return null
    return firstLine.removePrefix(allocationNotePrefix).trim().ifBlank { null }
}

private fun stripAllocationMetadata(notes: String): String {
    val lines = notes.lines()
    if (lines.isEmpty()) return notes
    val firstLine = lines.first()
    if (!firstLine.startsWith(allocationNotePrefix)) return notes
    return lines.drop(1).joinToString("\n").trimEnd()
}

private fun formatDate(ts: Long, pattern: String = "dd MMM yyyy") =
    SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ts))

private fun formatAmount(value: Double): String {
    val formatter = DecimalFormat("#,##0.##")
    return formatter.format(value)
}

private fun rangeBounds(mode: String, monthOffset: Int = 0): Pair<Long, Long> {
    val now = Calendar.getInstance()
    val end = now.timeInMillis + 1
    when (mode) {
        "Today" -> {
            now.set(Calendar.HOUR_OF_DAY, 0)
            now.set(Calendar.MINUTE, 0)
            now.set(Calendar.SECOND, 0)
            now.set(Calendar.MILLISECOND, 0)
            return now.timeInMillis to end
        }
        "Week" -> {
            now.set(Calendar.DAY_OF_WEEK, now.firstDayOfWeek)
            now.set(Calendar.HOUR_OF_DAY, 0)
            now.set(Calendar.MINUTE, 0)
            now.set(Calendar.SECOND, 0)
            now.set(Calendar.MILLISECOND, 0)
            return now.timeInMillis to end
        }
        "Month" -> {
            val startCal = Calendar.getInstance()
            startCal.set(Calendar.DAY_OF_MONTH, 1)
            startCal.set(Calendar.HOUR_OF_DAY, 0)
            startCal.set(Calendar.MINUTE, 0)
            startCal.set(Calendar.SECOND, 0)
            startCal.set(Calendar.MILLISECOND, 0)
            startCal.add(Calendar.MONTH, monthOffset)

            val endCal = startCal.clone() as Calendar
            endCal.add(Calendar.MONTH, 1)
            return startCal.timeInMillis to endCal.timeInMillis
        }
        else -> {
            now.add(Calendar.YEAR, -10)
            return now.timeInMillis to end
        }
    }
}

private fun reportRangeLabel(mode: String, monthOffset: Int = 0): String {
    val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    val cal = Calendar.getInstance()
    return when (mode) {
        "Month" -> {
            cal.add(Calendar.MONTH, monthOffset)
            fmt.format(cal.time)
        }
        "Today" -> "Today"
        "Week" -> "This Week"
        else -> "All Time"
    }
}

private fun vibrateIfEnabled(context: Context, enabled: Boolean) {
    if (!enabled) return
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    vibrator.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
}

@Composable
private fun AppBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        content()
    }
}

@Composable
private fun TopSnackbarHost(hostState: SnackbarHostState) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        SnackbarHost(
            hostState = hostState,
            modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp),
            snackbar = { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (data.visuals.message.contains("Could not", ignoreCase = true)) {
                        Color(0xFF4C1C27)
                    } else {
                        Color(0xFF123246)
                    },
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp)
                )
            }
        )
    }
}

@Composable
private fun HeaderCard(title: String, subtitle: String) {
    Card(
        colors = glassCardColors(),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
            Text(text = subtitle, color = Color(0xFFBDEADF), fontSize = 13.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SectionTopBar(
    title: String,
    subtitle: String = ""
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.logo_adaptive),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, color = Color(0xFF7D97AC), fontSize = 12.sp)
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    repository: OfflineFinanceRepository,
    paddingValues: PaddingValues,
    onDone: () -> Unit
) {
    var churchName by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var saving by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AppBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { SectionTopBar("Church Setup") }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeaderCard("Welcome", "Offline first setup for one church")

                OutlinedTextField(value = churchName, onValueChange = { churchName = it }, label = { Text("Church name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact") }, modifier = Modifier.fillMaxWidth())

                error?.let { Text(it, color = Color(0xFFFF9F9F)) }

                Button(
                    onClick = {
                        if (churchName.isBlank()) {
                            error = "Church name is required"
                            return@Button
                        }
                        scope.launch {
                            saving = true
                            repository.createOrUpdateChurchProfile(
                                name = churchName.trim(),
                                currency = appCurrency,
                                address = address.trim(),
                                contact = contact.trim()
                            )
                            saving = false
                            onDone()
                        }
                    },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (saving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Save and Continue")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    repository: OfflineFinanceRepository,
    paddingValues: PaddingValues,
    onRecord: () -> Unit,
    onReport: () -> Unit,
    onViewRecent: () -> Unit
) {
    var churchName by remember { mutableStateOf("-") }
    var currency by remember { mutableStateOf(appCurrency) }
    var today by remember { mutableStateOf(0.0) }
    var week by remember { mutableStateOf(0.0) }
    var month by remember { mutableStateOf(0.0) }
    var allTime by remember { mutableStateOf(0.0) }
    var monthOffset by rememberSaveable { mutableStateOf(0) }
    var trend by remember { mutableStateOf(listOf<TrendPoint>()) }
    var monthServiceCount by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            val profile = repository.getChurchProfile() ?: return@launch
            churchName = profile.name
            currency = appCurrency

            val todayRange = rangeBounds("Today")
            val weekRange = rangeBounds("Week")
            val monthRange = rangeBounds("Month", monthOffset)
            today = repository.totalGivingInRange(profile.id, todayRange.first, todayRange.second)
            week = repository.totalGivingInRange(profile.id, weekRange.first, weekRange.second)
            month = repository.totalGivingInRange(profile.id, monthRange.first, monthRange.second)
            monthServiceCount = repository.listServices(profile.id)
                .count { it.serviceDate in monthRange.first until monthRange.second }

            val allRange = rangeBounds("All")
            allTime = repository.totalGivingInRange(profile.id, allRange.first, allRange.second)

            val values = mutableListOf<TrendPoint>()
            val current = Calendar.getInstance().apply {
                timeInMillis = monthRange.first
            }
            while (current.timeInMillis < monthRange.second) {
                val start = current.timeInMillis
                val dayEnd = Calendar.getInstance().apply {
                    timeInMillis = start
                    add(Calendar.DAY_OF_MONTH, 1)
                }.timeInMillis
                val dayTotal = repository.totalGivingInRange(profile.id, start, dayEnd)
                if (dayTotal > 0.0) {
                    values.add(TrendPoint(start, dayTotal))
                }
                current.timeInMillis = dayEnd
            }
            trend = if (values.isEmpty()) listOf(TrendPoint(monthRange.first, 0.0)) else values
        }
    }

    LaunchedEffect(monthOffset) { reload() }

    AppBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                SectionTopBar(
                    title = if (churchName != "-") "Dashboard - $churchName" else "Dashboard"
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(innerPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(colors = glassCardColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { monthOffset -= 1 }) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month", tint = Color(0xFFBDEADF))
                        }
                        Text(
                            text = reportRangeLabel("Month", monthOffset),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(onClick = { monthOffset += 1 }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next month", tint = Color(0xFFBDEADF))
                        }
                    }
                }

                DashboardHeroCard(
                    currency = currency,
                    monthTotal = month,
                    monthServiceCount = monthServiceCount,
                    trend = trend,
                    monthLabel = reportRangeLabel("Month", monthOffset),
                    onRecord = onRecord,
                    onReport = onReport
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryBox("Today", "$currency ${formatAmount(today)}", Modifier.weight(1f))
                    SummaryBox("Week", "$currency ${formatAmount(week)}", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryBox("Month", "$currency ${formatAmount(month)}", Modifier.weight(1f))
                    SummaryBox("All", "$currency ${formatAmount(allTime)}", Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }
}

@Composable
private fun DashboardHeroCard(
    currency: String,
    monthTotal: Double,
    monthServiceCount: Int,
    trend: List<TrendPoint>,
    monthLabel: String,
    onRecord: () -> Unit,
    onReport: () -> Unit
) {
    Card(colors = glassCardColors(), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Tithes & Offering · $monthLabel",
                color = Color(0xFFBDEADF),
                fontSize = 12.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "$currency ${formatAmount(monthTotal)}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x2212D6A2))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("${monthServiceCount} services", color = Color(0xFF6CF0CF), fontSize = 12.sp)
                }
            }

            TrendLine(
                values = trend,
                currency = currency,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ActionButton("Record", onRecord, Modifier.weight(1f), icon = Icons.Default.Edit)
                ActionButton("Report", onReport, Modifier.weight(1f), icon = Icons.Default.BarChart)
            }
        }
    }
}

@Composable
private fun TrendLine(values: List<TrendPoint>, currency: String, modifier: Modifier = Modifier) {
    val safeValues = if (values.isEmpty()) listOf(TrendPoint(System.currentTimeMillis(), 0.0)) else values
    val max = safeValues.maxOfOrNull { it.total }?.takeIf { it > 0.0 } ?: 1.0
    var selectedIndex by remember(safeValues) { mutableStateOf((safeValues.size - 1).coerceAtLeast(0)) }

    fun indexForX(x: Float, width: Float): Int {
        if (safeValues.size <= 1) return 0
        val spacingPx = if (safeValues.size > 20) 2.dp.value else 6.dp.value
        val spacing = spacingPx * (width / width.coerceAtLeast(1f))
        val barWidth = ((width - spacing * (safeValues.size - 1)) / safeValues.size).coerceAtLeast(1f)
        val slot = barWidth + spacing
        return (x / slot).toInt().coerceIn(0, safeValues.lastIndex)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        val selected = safeValues[selectedIndex]
        Text(
            text = "${formatDate(selected.date, "dd MMM yyyy")} · $currency ${formatAmount(selected.total)}",
            color = Color(0xFF9FE9D8),
            fontSize = 12.sp
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .pointerInput(safeValues) {
                    detectTapGestures { offset ->
                        selectedIndex = indexForX(offset.x, size.width.toFloat())
                    }
                }
        ) {
            if (safeValues.isEmpty()) return@Canvas

            val spacing = if (safeValues.size > 20) 2.dp.toPx() else 6.dp.toPx()
            val barWidth = ((size.width - spacing * (safeValues.size - 1)) / safeValues.size).coerceAtLeast(1.dp.toPx())
            safeValues.forEachIndexed { index, point ->
                val ratio = (point.total / max).coerceIn(0.0, 1.0).toFloat()
                val barHeight = (size.height * ratio).coerceAtLeast(if (point.total > 0.0) 3.dp.toPx() else 0f)
                val left = index * (barWidth + spacing)
                val top = size.height - barHeight
                drawRoundRect(
                    color = if (index == selectedIndex) Color(0xFF5EEDFF) else Color(0xFF14D9FF),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun SummaryBox(title: String, value: String, modifier: Modifier = Modifier) {
    Card(colors = glassCardColors(), shape = RoundedCornerShape(18.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = Color(0xFFBDEADF), fontSize = 12.sp)
            Text(value, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Button(onClick = onClick, modifier = modifier.height(48.dp)) {
        if (icon != null) {
            Icon(icon, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text)
    }
}

@Composable
private fun TrendCard(values: List<Double>) {
    Card(colors = glassCardColors(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.BarChart, contentDescription = null, tint = Color(0xFF7EE3CD))
                Spacer(modifier = Modifier.width(8.dp))
                Text("7-day trend", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            if (values.isEmpty()) {
                Text("No data yet", color = Color(0xFFBDEADF))
            } else {
                val max = values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                    values.forEach { value ->
                        val h = (value / max).coerceAtLeast(0.08)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((84 * h).dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF12D6A2))
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    repository: OfflineFinanceRepository,
    paddingValues: PaddingValues
) {
    var amount by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(fixedCategoryOptions.first()) }
    var selectedAllocationTarget by rememberSaveable { mutableStateOf("") }
    var giverName by rememberSaveable { mutableStateOf("") }
    var selectedService by rememberSaveable { mutableStateOf(fixedServiceOptions.first()) }
    var dateMillis by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var showDateWheel by rememberSaveable { mutableStateOf(false) }

    var allocationItems by remember { mutableStateOf(defaultAllocations()) }
    var hapticsEnabled by remember { mutableStateOf(true) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    suspend fun reloadReferenceData() {
        val profile = repository.getChurchProfile() ?: return
        val settings = repository.getSettings(profile.id)
        hapticsEnabled = settings?.hapticsEnabled ?: true
        allocationItems = parseAllocationJson(settings?.allocationConfigJson ?: "")
        if (!isTithesAndOffering(selectedCategory)) {
            if (selectedAllocationTarget.isBlank() || allocationItems.none { it.name == selectedAllocationTarget }) {
                selectedAllocationTarget = allocationItems.firstOrNull()?.name.orEmpty()
            }
        } else {
            selectedAllocationTarget = ""
        }
    }

    LaunchedEffect(selectedCategory, allocationItems) {
        if (isTithesAndOffering(selectedCategory)) {
            selectedAllocationTarget = ""
        } else if (selectedAllocationTarget.isBlank() || allocationItems.none { it.name == selectedAllocationTarget }) {
            selectedAllocationTarget = allocationItems.firstOrNull()?.name.orEmpty()
        }
    }

    LaunchedEffect(Unit) { reloadReferenceData() }

    AppBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { SectionTopBar("Record Giving") },
            snackbarHost = { TopSnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(innerPadding)
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeaderCard("New Entry", "Record giving fast with fixed services and allocation categories")

                Text("Giver Name", color = Color.White, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = giverName,
                    onValueChange = { giverName = it },
                    label = { Text("Type giver name") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Amount", color = Color.White, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                ReferencePicker(
                    title = "Service",
                    current = selectedService,
                    options = fixedServiceOptions,
                    onSelect = { index -> selectedService = fixedServiceOptions[index] }
                )

                ReferencePicker(
                    title = "Category",
                    current = selectedCategory,
                    options = fixedCategoryOptions,
                    onSelect = { index ->
                        selectedCategory = fixedCategoryOptions.getOrNull(index) ?: selectedCategory
                    }
                )

                if (!isTithesAndOffering(selectedCategory)) {
                    if (allocationItems.isEmpty()) {
                        Text("No allocations are configured in Settings yet.", color = Color(0xFFBDEADF), fontSize = 12.sp)
                    } else {
                        ReferencePicker(
                            title = "Allocation Target",
                            current = selectedAllocationTarget.ifBlank { allocationItems.firstOrNull()?.name.orEmpty() },
                            options = allocationItems.map { it.name },
                            onSelect = { index ->
                                selectedAllocationTarget = allocationItems.getOrNull(index)?.name.orEmpty()
                            }
                        )
                    }
                }

                Text("Date: ${formatDate(dateMillis, "dd MMM yyyy HH:mm")}", color = Color(0xFFBDEADF))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showDateWheel = true }) {
                        Text("Pick Date", color = Color(0xFF6CF0CF))
                    }
                    TextButton(onClick = { dateMillis = System.currentTimeMillis() }) {
                        Text("Now", color = Color(0xFF6CF0CF))
                    }
                }

                if (showDateWheel) {
                    DateWheelDialog(
                        initialMillis = dateMillis,
                        onDismiss = { showDateWheel = false },
                        onConfirm = {
                            dateMillis = it
                            showDateWheel = false
                        }
                    )
                }

                Button(onClick = {
                    val parsed = amount.toDoubleOrNull()
                    if (parsed == null || parsed <= 0.0) {
                        scope.launch { snackbarHostState.showSnackbar("Enter a valid amount") }
                        return@Button
                    }
                    if (giverName.isBlank()) {
                        scope.launch { snackbarHostState.showSnackbar("Enter giver name") }
                        return@Button
                    }
                    scope.launch {
                        try {
                            val profile = repository.getChurchProfile() ?: return@launch
                            val giverId = repository.resolveOrCreateGiverId(profile.id, giverName)
                            val serviceId = repository.resolveOrCreateServiceId(profile.id, selectedService)
                            val notes = if (isTithesAndOffering(selectedCategory)) {
                                ""
                            } else {
                                encodeAllocationNotes(selectedAllocationTarget.ifBlank { allocationItems.firstOrNull()?.name }, "")
                            }
                            repository.addGiving(
                                churchId = profile.id,
                                amount = parsed,
                                category = selectedCategory,
                                notes = notes,
                                givingDate = dateMillis,
                                serviceId = serviceId,
                                giverId = giverId
                            )
                            amount = ""
                            giverName = ""
                            if (!isTithesAndOffering(selectedCategory)) {
                                selectedAllocationTarget = allocationItems.firstOrNull()?.name.orEmpty()
                            }
                            runCatching { vibrateIfEnabled(context, hapticsEnabled) }
                            snackbarHostState.showSnackbar("Giving record saved")
                        } catch (_: Throwable) {
                            snackbarHostState.showSnackbar("Could not save record")
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Save Giving")
                }
            }
        }
    }
}

@Composable
private fun DateWheelDialog(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val monthNames = remember {
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    }
    val base = remember(initialMillis) { Calendar.getInstance().apply { timeInMillis = initialMillis } }
    var year by remember(initialMillis) { mutableStateOf(base.get(Calendar.YEAR)) }
    var month by remember(initialMillis) { mutableStateOf(base.get(Calendar.MONTH)) }
    var day by remember(initialMillis) { mutableStateOf(base.get(Calendar.DAY_OF_MONTH)) }

    val maxDay = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    LaunchedEffect(maxDay) {
        if (day > maxDay) day = maxDay
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose Date") },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                WheelPicker(
                    value = month,
                    min = 0,
                    max = 11,
                    label = "Month",
                    modifier = Modifier.weight(1f),
                    displayedValues = monthNames.toTypedArray(),
                    onValueChange = { month = it }
                )
                WheelPicker(
                    value = day,
                    min = 1,
                    max = maxDay,
                    label = "Day",
                    modifier = Modifier.weight(1f),
                    onValueChange = { day = it }
                )
                WheelPicker(
                    value = year,
                    min = 1990,
                    max = Calendar.getInstance().get(Calendar.YEAR) + 2,
                    label = "Year",
                    modifier = Modifier.weight(1f),
                    onValueChange = { year = it }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val updated = Calendar.getInstance().apply {
                    timeInMillis = initialMillis
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                onConfirm(updated.timeInMillis)
            }) { Text("Use Date", color = Color(0xFF6CF0CF)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = Color(0xFF112334),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFBDEADF)
    )
}

@Composable
private fun WheelPicker(
    value: Int,
    min: Int,
    max: Int,
    label: String,
    modifier: Modifier = Modifier,
    displayedValues: Array<String>? = null,
    onValueChange: (Int) -> Unit
) {
    val itemHeight = 36.dp
    val values = remember(min, max) { (min..max).toList() }
    if (values.isEmpty()) return
    val labels = remember(values, displayedValues) {
        values.map { v -> displayedValues?.getOrNull(v - min) ?: v.toString() }
    }
    val initialIndex = (value - min).coerceIn(0, values.lastIndex)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val density = LocalDensity.current
    val itemHeightPx = with(density) { itemHeight.roundToPx() }

    LaunchedEffect(value, min, max) {
        val target = (value - min).coerceIn(0, values.lastIndex)
        if (target != listState.firstVisibleItemIndex) {
            listState.scrollToItem(target)
        }
    }

    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, min, max) {
        val nearest = (listState.firstVisibleItemIndex + if (listState.firstVisibleItemScrollOffset > itemHeightPx / 2) 1 else 0)
            .coerceIn(0, values.lastIndex)
        val newValue = values[nearest]
        if (newValue != value) {
            onValueChange(newValue)
        }
    }

    Card(
        colors = glassCardColors(),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, color = Color(0xFF98B8CC), fontSize = 11.sp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight * 5)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = itemHeight * 2)
                ) {
                    items(labels.size) { index ->
                        val isSelected = values[index] == value
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = labels[index],
                                color = if (isSelected) Color(0xFFE8FFF8) else Color(0x668FB0C4),
                                fontSize = if (isSelected) 20.sp else 16.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                ) {
                    Divider(color = Color(0x3348D9B9), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(itemHeight - 2.dp))
                    Divider(color = Color(0x3348D9B9), thickness = 1.dp)
                }
            }
        }
    }
}

@Composable
private fun ReferencePicker(
    title: String,
    current: String,
    options: List<String>,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Text(title, color = Color(0xFF98B8CC), fontSize = 12.sp)
        Card(
            colors = glassCardColors(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Text(current, color = Color.White, modifier = Modifier.weight(1f))
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF12D6A2))
            }
        }
        if (expanded) {
            Card(colors = glassCardColors(), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(6.dp)) {
                    options.forEachIndexed { index, name ->
                        Text(
                            text = name,
                            color = Color(0xFFE2FFF8),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onSelect(index)
                                    expanded = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterialApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    repository: OfflineFinanceRepository,
    paddingValues: PaddingValues
) {
    var items by remember { mutableStateOf(listOf<GivingEntity>()) }
    var givers by remember { mutableStateOf(listOf<GiverEntity>()) }
    var allocationOptions by remember { mutableStateOf(listOf<String>()) }
    var query by rememberSaveable { mutableStateOf("") }
    var dateFilter by rememberSaveable { mutableStateOf("Month") }
    var monthOffset by rememberSaveable { mutableStateOf(0) }
    var swipeTarget by remember { mutableStateOf<GivingEntity?>(null) }
    var editing by remember { mutableStateOf<GivingEntity?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    suspend fun loadAll() {
        val profile = repository.getChurchProfile() ?: return
        givers = repository.listGivers(profile.id)
        items = repository.listGiving(profile.id)
        allocationOptions = parseAllocationJson(repository.getSettings(profile.id)?.allocationConfigJson ?: "").map { it.name }
    }

    LaunchedEffect(Unit) { loadAll() }

    val filtered = remember(items, query, dateFilter, monthOffset) {
        val bounds = rangeBounds(dateFilter, monthOffset)
        items.filter { entry ->
            val queryMatches = query.isBlank() ||
                (givers.firstOrNull { it.id == entry.giverId }?.name ?: "").contains(query, ignoreCase = true)
            val dateMatches = dateFilter == "All" || (entry.givingDate in bounds.first until bounds.second)
            queryMatches && dateMatches
        }
    }

    AppBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { SectionTopBar("History") }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(innerPadding)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search giver") }, modifier = Modifier.fillMaxWidth())
                FilterRow("Range", listOf("All", "Today", "Week", "Month"), dateFilter) {
                    dateFilter = it
                    if (it != "Month") monthOffset = 0
                }

                if (dateFilter == "Month") {
                    Card(colors = glassCardColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { monthOffset -= 1 }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month", tint = Color(0xFFBDEADF))
                            }
                            Text(
                                text = reportRangeLabel("Month", monthOffset),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(onClick = { monthOffset += 1 }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Next month", tint = Color(0xFFBDEADF))
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    EmptyState("No records found", "Adjust filters or add a record from the Record tab.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                        items(filtered, key = { it.id }) { entry ->
                            val dismiss = rememberDismissState(confirmStateChange = { value ->
                                if (value == DismissValue.DismissedToStart || value == DismissValue.DismissedToEnd) {
                                    swipeTarget = entry
                                    false
                                } else {
                                    true
                                }
                            })
                            SwipeToDismiss(
                                state = dismiss,
                                directions = setOf(DismissDirection.EndToStart),
                                background = {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0x66FF5D5D))
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.End
                                    ) { }
                                },
                                dismissContent = {
                                    Card(colors = glassCardColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                val giver = givers.firstOrNull { it.id == entry.giverId }?.name ?: "No name"
                                                Text(giver, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                                Text(
                                                    text = "$appCurrency ${formatAmount(entry.amount)}",
                                                    color = Color(0xFFE8FBFF),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(entry.category, color = Color(0xFF6CF0CF), fontSize = 12.sp)
                                            parseAllocationTarget(entry.notes)?.let { target ->
                                                Text("Allocation: $target", color = Color(0xFF98B8CC), fontSize = 11.sp)
                                            }
                                            Text(formatDate(entry.givingDate, "dd MMM yyyy"), color = Color(0xFF8EA8BA), fontSize = 12.sp)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        editing?.let { editItem ->
            EditGivingDialog(
                item = editItem,
                allocationOptions = allocationOptions,
                onDismiss = { editing = null },
                onSave = { amount, category, allocationTarget, notes ->
                    scope.launch {
                        try {
                            val encodedNotes = if (isTithesAndOffering(category)) {
                                stripAllocationMetadata(notes)
                            } else {
                                encodeAllocationNotes(allocationTarget, stripAllocationMetadata(notes))
                            }
                            repository.updateGiving(editItem.copy(amount = amount, category = category, notes = encodedNotes))
                            editing = null
                            vibrateIfEnabled(context, true)
                            loadAll()
                        } catch (_: Throwable) {
                            editing = null
                        }
                    }
                }
            )
        }

        swipeTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { swipeTarget = null },
                title = { Text("Record actions") },
                text = { Text("Do you want to delete or edit this giving?") },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            repository.deleteGiving(target)
                            swipeTarget = null
                            loadAll()
                        }
                    }) { Text("Delete") }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = {
                            editing = target
                            swipeTarget = null
                        }) { Text("Edit") }
                        TextButton(onClick = { swipeTarget = null }) { Text("Cancel") }
                    }
                }
            )
        }
    }
}

@Composable
private fun FilterRow(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        Text("$title: ", color = Color(0xFFBDEADF), fontSize = 12.sp)
        options.forEach { opt ->
            Box(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (opt == selected) Color(0xFF12D6A2) else chipBackground)
                    .clickable { onSelect(opt) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(opt, color = if (opt == selected) Color(0xFF03251D) else Color(0xFFD8FFF5), fontSize = 12.sp)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
    }
}

@Composable
private fun EmptyState(title: String, subtitle: String) {
    Card(colors = glassCardColors(), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color(0xFFBDEADF), fontSize = 13.sp)
        }
    }
}

@Composable
private fun EditGivingDialog(
    item: GivingEntity,
    allocationOptions: List<String>,
    onDismiss: () -> Unit,
    onSave: (Double, String, String, String) -> Unit
) {
    var amount by rememberSaveable(item.id) { mutableStateOf(item.amount.toString()) }
    var category by rememberSaveable(item.id) { mutableStateOf(item.category) }
    var allocationTarget by rememberSaveable(item.id) { mutableStateOf(parseAllocationTarget(item.notes).orEmpty()) }
    var notes by rememberSaveable(item.id) { mutableStateOf(stripAllocationMetadata(item.notes)) }

    LaunchedEffect(category, allocationOptions) {
        if (isTithesAndOffering(category)) {
            allocationTarget = ""
        } else if (allocationTarget.isBlank() || allocationOptions.none { it == allocationTarget }) {
            allocationTarget = allocationOptions.firstOrNull().orEmpty()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Giving") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                ReferencePicker(
                    title = "Category",
                    current = category,
                    options = fixedCategoryOptions,
                    onSelect = { index -> category = fixedCategoryOptions.getOrNull(index) ?: category }
                )
                if (!isTithesAndOffering(category)) {
                    if (allocationOptions.isNotEmpty()) {
                        ReferencePicker(
                            title = "Allocation Target",
                            current = allocationTarget.ifBlank { allocationOptions.first() },
                            options = allocationOptions,
                            onSelect = { index -> allocationTarget = allocationOptions.getOrNull(index).orEmpty() }
                        )
                    } else {
                        Text("No allocations configured in Settings.", color = Color(0xFFBDEADF), fontSize = 12.sp)
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = amount.toDoubleOrNull() ?: return@TextButton
                if (parsed > 0) onSave(parsed, category.trim().ifBlank { fixedCategoryOptions.first() }, allocationTarget, notes)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    repository: OfflineFinanceRepository,
    paddingValues: PaddingValues
) {
    var range by rememberSaveable { mutableStateOf("Month") }
    var monthOffset by rememberSaveable { mutableStateOf(0) }
    var selectedServiceFilter by rememberSaveable { mutableStateOf("All Services") }
    var total by remember { mutableStateOf(0.0) }
    var byCategory by remember { mutableStateOf(mapOf<String, Double>()) }
    var byService by remember { mutableStateOf(mapOf<String, Double>()) }
    var allocationPills by remember { mutableStateOf(listOf<Triple<String, Int, Double>>()) }
    var serviceOptions by remember { mutableStateOf(listOf("All Services")) }
    var currency by remember { mutableStateOf(appCurrency) }
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            val profile = repository.getChurchProfile() ?: return@launch
            currency = appCurrency
            val bounds = rangeBounds(range, monthOffset)
            val serviceMap = repository.listServices(profile.id).associateBy { it.id }
            serviceOptions = listOf("All Services") + serviceMap.values.map { it.serviceName }.sorted()

            val inRange = repository.listGiving(profile.id).filter { it.givingDate in bounds.first until bounds.second }
            val all = if (selectedServiceFilter == "All Services") {
                inRange
            } else {
                inRange.filter { row -> serviceMap[row.serviceId]?.serviceName == selectedServiceFilter }
            }

            total = all.sumOf { it.amount }
            byCategory = all.groupBy { it.category }.mapValues { e -> e.value.sumOf { it.amount } }

            byService = inRange.groupBy { it.serviceId }.mapValues { e ->
                e.value.sumOf { it.amount }
            }.mapKeys { e ->
                e.key?.let { serviceMap[it]?.serviceName } ?: "No Service"
            }

            val allocationItems = parseAllocationJson(repository.getSettings(profile.id)?.allocationConfigJson ?: "")
            val allocationPercentByName = allocationItems.associate { it.name to it.percent }
            val allocationTotals = linkedMapOf<String, Double>()
            allocationItems.forEach { allocationTotals[it.name] = 0.0 }

            all.forEach { row ->
                if (isTithesAndOffering(row.category)) {
                    allocationItems.forEach { item ->
                        allocationTotals[item.name] = allocationTotals.getValue(item.name) + row.amount * (item.percent.toDouble() / 100.0)
                    }
                } else {
                    val target = parseAllocationTarget(row.notes)
                    if (target.isNullOrBlank()) {
                        allocationTotals["Unallocated"] = allocationTotals.getOrDefault("Unallocated", 0.0) + row.amount
                    } else {
                        allocationTotals[target] = allocationTotals.getOrDefault(target, 0.0) + row.amount
                    }
                }
            }

            allocationPills = allocationTotals.map { (name, amount) ->
                Triple(name, allocationPercentByName[name] ?: 0, amount)
            }
        }
    }

    LaunchedEffect(range, selectedServiceFilter, monthOffset) { reload() }

    AppBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { SectionTopBar("Monthly Report") }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(innerPadding)
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeaderCard("Summary", "Range-based local reports")

                FilterRow("Range", listOf("Today", "Week", "Month", "All"), range) {
                    range = it
                    if (it != "Month") {
                        monthOffset = 0
                    }
                }

                if (range == "Month") {
                    Card(colors = glassCardColors(), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { monthOffset -= 1 }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month", tint = Color(0xFFBDEADF))
                            }
                            Text(
                                text = reportRangeLabel("Month", monthOffset),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(onClick = { monthOffset += 1 }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Next month", tint = Color(0xFFBDEADF))
                            }
                        }
                    }
                }

                FilterRow("Service", serviceOptions, selectedServiceFilter) { selectedServiceFilter = it }

                Text(
                    text = "Showing: ${reportRangeLabel(range, monthOffset)}${if (selectedServiceFilter != "All Services") " • $selectedServiceFilter" else ""}",
                    color = Color(0xFF98B8CC),
                    fontSize = 12.sp
                )

                SummaryBox("Total Collections", "$currency ${formatAmount(total)}", Modifier.fillMaxWidth())

                AllocationPillCard(pills = allocationPills, currency = currency)
                SectionCard("By Category", byCategory.map { "${it.key}: $currency ${formatAmount(it.value)}" })
                SectionCard("By Service", byService.map { "${it.key}: $currency ${formatAmount(it.value)}" })
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }
}

@Composable
private fun AllocationPillCard(pills: List<Triple<String, Int, Double>>, currency: String) {
    if (pills.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Text("Allocation Breakdown", color = Color(0xFFBDEADF), fontSize = 12.sp)
        pills.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { (name, percent, amount) ->
                    Card(
                        colors = glassCardColors(),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("$name ($percent%)", color = Color(0xFFBDEADF), fontSize = 11.sp)
                            Text(
                                "$currency ${formatAmount(amount)}",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, lines: List<String>) {
    Card(colors = glassCardColors(), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            if (lines.isEmpty()) {
                Text("No data", color = Color(0xFFBDEADF), fontSize = 13.sp)
            } else {
                lines.forEach { line ->
                    Text(line, color = Color(0xFFE2FFF8), fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterialApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    repository: OfflineFinanceRepository,
    paddingValues: PaddingValues
) {
    var allocationJson by rememberSaveable { mutableStateOf("{\"general\":100}") }
    var hapticsEnabled by rememberSaveable { mutableStateOf(true) }
    var dateFormat by rememberSaveable { mutableStateOf("dd/MM/yyyy") }
    var churchName by rememberSaveable { mutableStateOf("") }
    var allocations by remember { mutableStateOf(defaultAllocations()) }
    var showAddAllocationDialog by rememberSaveable { mutableStateOf(false) }
    var editingAllocationIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingAllocationIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    suspend fun load() {
        val profile = repository.getChurchProfile() ?: return
        churchName = profile.name
        val settings = repository.getSettings(profile.id)
        if (settings != null) {
            allocationJson = settings.allocationConfigJson
            allocations = parseAllocationJson(allocationJson)
            hapticsEnabled = settings.hapticsEnabled
            dateFormat = settings.dateFormat
        }
    }

    LaunchedEffect(Unit) { load() }

    AppBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { SectionTopBar("Settings") },
            snackbarHost = { TopSnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(innerPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeaderCard("Configuration", "Manage the church profile, theme, and allocation rules")
                val headingColor = MaterialTheme.colorScheme.onSurface
                val subColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)

                Text("Church Profile", color = headingColor, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = churchName, onValueChange = { churchName = it }, label = { Text("Church name") }, modifier = Modifier.fillMaxWidth())
                Text("Currency: $appCurrency", color = subColor, fontSize = 13.sp)

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Allocation Percentages", color = headingColor, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { showAddAllocationDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add allocation", tint = Color(0xFF6CF0CF))
                    }
                }
                Text("Swipe an allocation to edit or delete it.", color = subColor, fontSize = 12.sp)
                val totalPercent = allocations.sumOf { it.percent }
                Text("Total: $totalPercent%", color = if (totalPercent == 100) Color(0xFF6CF0CF) else Color(0xFFFFB86C))

                allocations.forEachIndexed { index, item ->
                    val dismissState = rememberDismissState(confirmStateChange = { value ->
                        if (value == DismissValue.DismissedToStart || value == DismissValue.DismissedToEnd) {
                            pendingAllocationIndex = index
                            false
                        } else {
                            true
                        }
                    })

                    SwipeToDismiss(
                        state = dismissState,
                        directions = setOf(DismissDirection.EndToStart),
                        background = {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color(0x664A2A63))
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0x66D8FFF5))
                            }
                        },
                        dismissContent = {
                            Card(
                                colors = glassCardColors(),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.name, color = headingColor, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                    Text("${item.percent}%", color = Color(0xFF6CF0CF), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    )
                }

                if (showAddAllocationDialog || editingAllocationIndex != null) {
                    val existing = editingAllocationIndex?.let { allocations.getOrNull(it) }
                    AllocationEditorDialog(
                        title = if (existing == null) "Add allocation" else "Edit allocation",
                        initialName = existing?.name.orEmpty(),
                        initialPercent = existing?.percent?.toString().orEmpty(),
                        onDismiss = {
                            showAddAllocationDialog = false
                            editingAllocationIndex = null
                        },
                        onSave = { name, percent ->
                            allocations = allocations.toMutableList().also { list ->
                                if (existing == null) {
                                    list.add(AllocationEntry(name, percent))
                                } else if (editingAllocationIndex != null && editingAllocationIndex!! in list.indices) {
                                    list[editingAllocationIndex!!] = AllocationEntry(name, percent)
                                }
                            }
                            showAddAllocationDialog = false
                            editingAllocationIndex = null
                            scope.launch { snackbarHostState.showSnackbar("Allocation saved") }
                        }
                    )
                }

                pendingAllocationIndex?.let { index ->
                    val item = allocations.getOrNull(index)
                    if (item != null) {
                        AlertDialog(
                            onDismissRequest = { pendingAllocationIndex = null },
                            title = { Text("Allocation actions") },
                            text = { Text("Do you want to edit or delete ${item.name}?") },
                            confirmButton = {
                                TextButton(onClick = {
                                    editingAllocationIndex = index
                                    pendingAllocationIndex = null
                                }) { Text("Edit") }
                            },
                            dismissButton = {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        if (allocations.size <= 1) {
                                            scope.launch { snackbarHostState.showSnackbar("Keep at least one allocation") }
                                        } else {
                                            allocations = allocations.toMutableList().also { list ->
                                                if (index in list.indices) list.removeAt(index)
                                            }
                                            scope.launch { snackbarHostState.showSnackbar("Allocation deleted") }
                                        }
                                        pendingAllocationIndex = null
                                    }) { Text("Delete") }
                                    TextButton(onClick = { pendingAllocationIndex = null }) { Text("Cancel") }
                                }
                            }
                        )
                    }
                }

                OutlinedTextField(value = dateFormat, onValueChange = { dateFormat = it }, label = { Text("Date format") }, modifier = Modifier.fillMaxWidth())

                Button(onClick = {
                    scope.launch {
                        try {
                            val profile = repository.getChurchProfile() ?: return@launch
                            allocationJson = allocationsToJson(allocations)
                            repository.createOrUpdateChurchProfile(
                                id = profile.id,
                                name = churchName.trim(),
                                currency = appCurrency,
                                address = profile.address,
                                contact = profile.contact
                            )
                            repository.upsertSettings(
                                churchId = profile.id,
                                allocationJson = allocationJson,
                                hapticsEnabled = hapticsEnabled,
                                dateFormat = dateFormat
                            )
                            snackbarHostState.showSnackbar("Settings saved")
                        } catch (_: Throwable) {
                            snackbarHostState.showSnackbar("Could not save settings")
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Save Settings") }
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }
}

@Composable
private fun AllocationEditorDialog(
    title: String,
    initialName: String,
    initialPercent: String,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var percentText by remember(initialPercent) { mutableStateOf(initialPercent) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Allocation name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = percentText,
                    onValueChange = { percentText = it },
                    label = { Text("Percent") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = percentText.toIntOrNull() ?: return@TextButton
                if (name.isBlank()) return@TextButton
                onSave(name.trim(), parsed.coerceAtLeast(0))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun BackupPayload.toBackupString(): String {
    val p = profile
    val s = settings
    val b = StringBuilder()
    b.appendLine("PROFILE|${p?.name.orEmpty()}|${p?.currency.orEmpty()}|${p?.address.orEmpty()}|${p?.contact.orEmpty()}|${p?.createdAt ?: 0L}|${p?.updatedAt ?: 0L}")
    b.appendLine("SETTINGS|${s?.allocationConfigJson.orEmpty()}|${s?.hapticsEnabled ?: true}|${s?.dateFormat.orEmpty()}|${s?.updatedAt ?: 0L}")
    givers.forEach { g ->
        b.appendLine("GIVER|${g.name}|${g.contact}|${g.isActive}|${g.createdAt}|${g.updatedAt}")
    }
    services.forEach { sv ->
        b.appendLine("SERVICE|${sv.serviceDate}|${sv.serviceName}|${sv.notes}|${sv.createdAt}|${sv.updatedAt}")
    }
    giving.forEach { gv ->
        b.appendLine("GIVING|${gv.serviceId ?: -1}|${gv.giverId ?: -1}|${gv.amount}|${gv.category}|${gv.notes}|${gv.givingDate}|${gv.createdAt}|${gv.updatedAt}")
    }
    return b.toString()
}

private fun parseBackupPayload(raw: String): BackupPayload? {
    val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
    if (lines.isEmpty()) return null

    var profileName = ""
    var profileCurrency = appCurrency
    var profileAddress = ""
    var profileContact = ""
    var profileCreated = System.currentTimeMillis()
    var profileUpdated = System.currentTimeMillis()

    var allocationJson = "{\"general\":100}"
    var haptics = true
    var dateFormat = "dd/MM/yyyy"
    var settingsUpdated = System.currentTimeMillis()

    val givers = mutableListOf<GiverEntity>()
    val services = mutableListOf<ServiceEntity>()
    val giving = mutableListOf<GivingEntity>()

    lines.forEachIndexed { index, line ->
        val parts = line.split("|")
        when (parts.firstOrNull()) {
            "PROFILE" -> {
                profileName = parts.getOrNull(1).orEmpty()
                profileCurrency = parts.getOrNull(2).orEmpty().ifBlank { appCurrency }
                profileAddress = parts.getOrNull(3).orEmpty()
                profileContact = parts.getOrNull(4).orEmpty()
                profileCreated = parts.getOrNull(5)?.toLongOrNull() ?: profileCreated
                profileUpdated = parts.getOrNull(6)?.toLongOrNull() ?: profileUpdated
            }
            "SETTINGS" -> {
                allocationJson = parts.getOrNull(1).orEmpty().ifBlank { "{\"general\":100}" }
                haptics = parts.getOrNull(2)?.toBooleanStrictOrNull() ?: true
                dateFormat = parts.getOrNull(3).orEmpty().ifBlank { "dd/MM/yyyy" }
                settingsUpdated = parts.getOrNull(4)?.toLongOrNull() ?: settingsUpdated
            }
            "GIVER" -> {
                givers.add(
                    GiverEntity(
                        id = index.toLong() + 1,
                        churchProfileId = 1,
                        name = parts.getOrNull(1).orEmpty(),
                        contact = parts.getOrNull(2).orEmpty(),
                        isActive = parts.getOrNull(3)?.toBooleanStrictOrNull() ?: true,
                        createdAt = parts.getOrNull(4)?.toLongOrNull() ?: System.currentTimeMillis(),
                        updatedAt = parts.getOrNull(5)?.toLongOrNull() ?: System.currentTimeMillis()
                    )
                )
            }
            "SERVICE" -> {
                services.add(
                    ServiceEntity(
                        id = index.toLong() + 1,
                        churchProfileId = 1,
                        serviceDate = parts.getOrNull(1)?.toLongOrNull() ?: System.currentTimeMillis(),
                        serviceName = parts.getOrNull(2).orEmpty(),
                        notes = parts.getOrNull(3).orEmpty(),
                        createdAt = parts.getOrNull(4)?.toLongOrNull() ?: System.currentTimeMillis(),
                        updatedAt = parts.getOrNull(5)?.toLongOrNull() ?: System.currentTimeMillis()
                    )
                )
            }
            "GIVING" -> {
                val serviceId = parts.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0 }
                val giverId = parts.getOrNull(2)?.toLongOrNull()?.takeIf { it > 0 }
                val amount = parts.getOrNull(3)?.toDoubleOrNull() ?: 0.0
                giving.add(
                    GivingEntity(
                        id = index.toLong() + 1,
                        churchProfileId = 1,
                        serviceId = serviceId,
                        giverId = giverId,
                        amount = amount,
                        category = parts.getOrNull(4).orEmpty().ifBlank { "General" },
                        notes = parts.getOrNull(5).orEmpty(),
                        givingDate = parts.getOrNull(6)?.toLongOrNull() ?: System.currentTimeMillis(),
                        createdAt = parts.getOrNull(7)?.toLongOrNull() ?: System.currentTimeMillis(),
                        updatedAt = parts.getOrNull(8)?.toLongOrNull() ?: System.currentTimeMillis()
                    )
                )
            }
        }
    }

    if (profileName.isBlank()) return null

    return BackupPayload(
        profile = com.churchfinances.offline.data.local.entity.ChurchProfileEntity(
            id = 1,
            name = profileName,
            currency = profileCurrency,
            address = profileAddress,
            contact = profileContact,
            createdAt = profileCreated,
            updatedAt = profileUpdated
        ),
        settings = com.churchfinances.offline.data.local.entity.SettingsEntity(
            id = 1,
            churchProfileId = 1,
            allocationConfigJson = allocationJson,
            hapticsEnabled = haptics,
            dateFormat = dateFormat,
            updatedAt = settingsUpdated
        ),
        givers = givers,
        services = services,
        giving = giving
    )
}
