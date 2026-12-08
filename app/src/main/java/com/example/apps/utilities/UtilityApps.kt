package com.example.apps.utilities

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.ClockAlarmEntity
import com.example.core.model.BharatAppId
import com.example.core.model.NotificationCategory
import com.example.core.system.SoundEffectsManager
import com.example.ui.desktop.OsViewModel
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.OutfitDisplay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun CalculatorApp() {
    var expression by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("0") }
    var scientificMode by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<String>() }

    fun evaluateNow(expr: String): String {
        return runCatching {
            val v = MathExpressionParser(expr).parse()
            if (v.isNaN() || v.isInfinite()) "Error"
            else if (v == v.toLong().toDouble()) v.toLong().toString()
            else String.format(Locale.US, "%.8f", v).trimEnd('0').trimEnd('.')
        }.getOrElse { "Syntax Error" }
    }

    fun onKey(key: String) {
        when (key) {
            "C" -> {
                expression = ""
                resultText = "0"
            }
            "⌫" -> {
                if (expression.isNotEmpty()) expression = expression.dropLast(1)
            }
            "=" -> {
                if (expression.isNotBlank()) {
                    val res = evaluateNow(expression)
                    history.add(0, "$expression = $res")
                    if (history.size > 20) history.removeAt(history.lastIndex)
                    resultText = res
                    if (!res.contains("Error")) expression = res
                }
            }
            else -> expression += key
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = !scientificMode, onClick = { scientificMode = false }, label = { Text("Standard") })
            FilterChip(selected = scientificMode, onClick = { scientificMode = true }, label = { Text("Scientific") })
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.End) {
                Text(
                    text = expression.ifBlank { "0" },
                    fontFamily = JetBrainsMono,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = resultText,
                    fontFamily = OutfitDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    modifier = Modifier.testTag("calculator_result")
                )
            }
        }

        if (scientificMode) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("sin(", "cos(", "tan(", "sqrt(", "log(").forEach { fn ->
                    CalcButton(fn, Modifier.weight(1f), isOperator = true) { onKey(fn) }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ln(", "^", "pi", "e", "%").forEach { fn ->
                    CalcButton(fn, Modifier.weight(1f), isOperator = true) { onKey(fn) }
                }
            }
        }

        val rows = listOf(
            listOf("C", "(", ")", "/"),
            listOf("7", "8", "9", "*"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "⌫", "=")
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { row ->
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { key ->
                        CalcButton(
                            label = key,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            isEquals = key == "=",
                            isOperator = key in listOf("/", "*", "-", "+", "C", "(", ")")
                        ) { onKey(key) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcButton(
    label: String,
    modifier: Modifier = Modifier,
    isEquals: Boolean = false,
    isOperator: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            isEquals -> MaterialTheme.colorScheme.primary
            isOperator -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        },
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("calc_btn_$label")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                color = if (isEquals) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

class MathExpressionParser(private val str: String) {
    private var pos = -1
    private var ch = 0

    private fun nextChar() {
        ch = if (++pos < str.length) str[pos].code else -1
    }

    private fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) {
            nextChar()
            return true
        }
        return false
    }

    fun parse(): Double {
        nextChar()
        val x = parseExpression()
        if (pos < str.length) throw IllegalArgumentException("Unexpected char")
        return x
    }

    private fun parseExpression(): Double {
        var x = parseTerm()
        while (true) {
            x = when {
                eat('+'.code) -> x + parseTerm()
                eat('-'.code) -> x - parseTerm()
                else -> return x
            }
        }
    }

    private fun parseTerm(): Double {
        var x = parseFactor()
        while (true) {
            x = when {
                eat('*'.code) -> x * parseFactor()
                eat('/'.code) -> x / parseFactor()
                eat('%'.code) -> x % parseFactor()
                else -> return x
            }
        }
    }

    private fun parseFactor(): Double {
        if (eat('+'.code)) return parseFactor()
        if (eat('-'.code)) return -parseFactor()
        var x: Double
        val startPos = pos
        if (eat('('.code)) {
            x = parseExpression()
            eat(')'.code)
        } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
            while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
            x = str.substring(startPos, pos).toDouble()
        } else if (ch in 'a'.code..'z'.code) {
            while (ch in 'a'.code..'z'.code) nextChar()
            val func = str.substring(startPos, pos)
            if (func == "pi") return Math.PI
            if (func == "e") return Math.E
            x = parseFactor()
            x = when (func) {
                "sqrt" -> sqrt(x)
                "sin" -> sin(Math.toRadians(x))
                "cos" -> cos(Math.toRadians(x))
                "tan" -> kotlin.math.tan(Math.toRadians(x))
                "log" -> log10(x)
                "ln" -> ln(x)
                else -> throw IllegalArgumentException("Unknown function: $func")
            }
        } else {
            throw IllegalArgumentException("Unexpected char")
        }
        if (eat('^'.code)) x = x.pow(parseFactor())
        return x
    }
}

@Composable
fun ClockApp(osViewModel: OsViewModel) {
    val scope = rememberCoroutineScope()
    val alarms by osViewModel.alarms.collectAsStateWithLifecycle()
    var now by remember { mutableStateOf(Date()) }
    var showAddAlarm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000L)
        }
    }

    val worldZones = remember {
        listOf(
            "New Delhi (IST)" to "Asia/Kolkata",
            "UTC" to "UTC",
            "London" to "Europe/London",
            "Dubai" to "Asia/Dubai",
            "Singapore" to "Asia/Singapore",
            "Tokyo" to "Asia/Tokyo",
            "New York" to "America/New_York"
        )
    }

    Row(modifier = Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        // Left: Analog + Digital Local Clock
        Column(
            modifier = Modifier.width(190.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val cal = Calendar.getInstance().apply { time = now }
            val sec = cal.get(Calendar.SECOND)
            val min = cal.get(Calendar.MINUTE)
            val hr = cal.get(Calendar.HOUR)
            val primary = MaterialTheme.colorScheme.primary
            val onSurf = MaterialTheme.colorScheme.onSurface

            Canvas(modifier = Modifier.size(135.dp)) {
                val c = center
                val r = size.minDimension / 2.2f
                drawCircle(color = onSurf.copy(alpha = 0.25f), radius = r, center = c, style = Stroke(3.dp.toPx()))
                val hrAngle = Math.toRadians(((hr + min / 60.0) * 30.0) - 90.0)
                val minAngle = Math.toRadians((min * 6.0) - 90.0)
                val secAngle = Math.toRadians((sec * 6.0) - 90.0)
                drawLine(onSurf, c, Offset(c.x + (r * 0.52f * cos(hrAngle)).toFloat(), c.y + (r * 0.52f * sin(hrAngle)).toFloat()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                drawLine(onSurf.copy(alpha = 0.85f), c, Offset(c.x + (r * 0.74f * cos(minAngle)).toFloat(), c.y + (r * 0.74f * sin(minAngle)).toFloat()), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(primary, c, Offset(c.x + (r * 0.85f * cos(secAngle)).toFloat(), c.y + (r * 0.85f * sin(secAngle)).toFloat()), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(now),
                fontFamily = OutfitDisplay,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
            Text(
                SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(now),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Right: World Clocks & Alarms
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text("World Clock", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(worldZones) { (label, tzId) ->
                val fmt = SimpleDateFormat("hh:mm a • EEE", Locale.getDefault()).apply {
                    timeZone = TimeZone.getTimeZone(tzId)
                }
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                        Text(fmt.format(now), fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Alarms", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showAddAlarm = true }) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Text("Add")
                    }
                }
            }
            items(alarms, key = { it.id }) { alarm ->
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute), fontFamily = OutfitDisplay, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(alarm.label, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = alarm.isEnabled, onCheckedChange = { checked ->
                            scope.launch { osViewModel.repository.upsertAlarm(alarm.copy(isEnabled = checked)) }
                        })
                        IconButton(onClick = { scope.launch { osViewModel.repository.deleteAlarm(alarm.id) } }) {
                            Icon(Icons.Rounded.Delete, "Delete", tint = Color(0xFFEF4444))
                        }
                    }
                }
            }
        }
    }

    if (showAddAlarm) {
        var hr by remember { mutableStateOf("07") }
        var min by remember { mutableStateOf("00") }
        var label by remember { mutableStateOf("Morning Alarm") }
        AlertDialog(
            onDismissRequest = { showAddAlarm = false },
            title = { Text("Add Alarm") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = hr, onValueChange = { hr = it.filter { c -> c.isDigit() }.take(2) }, label = { Text("Hour (0-23)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = min, onValueChange = { min = it.filter { c -> c.isDigit() }.take(2) }, label = { Text("Min (0-59)") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        osViewModel.repository.upsertAlarm(
                            ClockAlarmEntity(
                                hour = (hr.toIntOrNull() ?: 7).coerceIn(0, 23),
                                minute = (min.toIntOrNull() ?: 0).coerceIn(0, 59),
                                label = label.ifBlank { "Alarm" }
                            )
                        )
                    }
                    showAddAlarm = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddAlarm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun StopwatchApp() {
    var running by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<String>() }

    LaunchedEffect(running) {
        var last = System.currentTimeMillis()
        while (running) {
            delay(35L)
            val now = System.currentTimeMillis()
            elapsedMs += (now - last)
            last = now
        }
    }

    val formatted = remember(elapsedMs) {
        val mins = (elapsedMs / 60_000L)
        val secs = (elapsedMs / 1000L) % 60L
        val centis = (elapsedMs % 1000L) / 10L
        String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(formatted, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 42.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { running = !running }) {
                Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                Spacer(Modifier.width(4.dp))
                Text(if (running) "Pause" else "Start")
            }
            OutlinedButton(
                onClick = { laps.add(0, "Lap #${laps.size + 1}  •  $formatted") },
                enabled = elapsedMs > 0
            ) {
                Icon(Icons.Rounded.Flag, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Lap")
            }
            OutlinedButton(onClick = {
                running = false
                elapsedMs = 0L
                laps.clear()
            }) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset")
            }
        }
        HorizontalDivider()
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(laps) { lap ->
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                    Text(lap, fontFamily = JetBrainsMono, modifier = Modifier.padding(10.dp))
                }
            }
        }
    }
}

@Composable
fun TimerApp(osViewModel: OsViewModel) {
    val settings by osViewModel.settings.collectAsStateWithLifecycle()
    var totalSeconds by remember { mutableIntStateOf(300) }
    var remainingSeconds by remember { mutableIntStateOf(300) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            if (remainingSeconds == 0) {
                running = false
                SoundEffectsManager.playNotificationChime(settings.notificationSoundEnabled)
                osViewModel.addNotification("Timer Complete", "Your countdown timer has finished.", BharatAppId.TIMER, NotificationCategory.APP)
            }
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val progress = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds.toFloat() else 0f

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            listOf("1m" to 60, "3m" to 180, "5m" to 300, "10m" to 600, "25m" to 1500).forEach { (label, s) ->
                FilterChip(
                    selected = totalSeconds == s,
                    onClick = {
                        running = false
                        totalSeconds = s
                        remainingSeconds = s
                    },
                    label = { Text(label) }
                )
            }
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(160.dp)) {
            val primary = MaterialTheme.colorScheme.primary
            val track = MaterialTheme.colorScheme.surfaceVariant
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(track, 0f, 360f, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                drawArc(primary, -90f, 360f * progress, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
            }
            Text(
                text = String.format(Locale.US, "%02d:%02d", mins, secs),
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = {
                if (remainingSeconds == 0) remainingSeconds = totalSeconds
                running = !running
            }) {
                Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                Spacer(Modifier.width(4.dp))
                Text(if (running) "Pause" else "Start")
            }
            OutlinedButton(onClick = {
                running = false
                remainingSeconds = totalSeconds
            }) {
                Text("Reset")
            }
        }
    }
}

private data class WeatherCity(val name: String, val lat: Double, val lon: Double)
private data class WeatherForecastDay(val date: String, val maxC: Double, val minC: Double, val code: Int)
private data class WeatherReport(
    val cityName: String,
    val tempC: Double,
    val windKmh: Double,
    val humidityPct: Int,
    val weatherCode: Int,
    val daily: List<WeatherForecastDay>
)

@Composable
fun WeatherApp(osViewModel: OsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by osViewModel.settings.collectAsStateWithLifecycle()

    val cities = remember {
        listOf(
            WeatherCity("New Delhi", 28.6139, 77.2090),
            WeatherCity("Mumbai", 19.0760, 72.8777),
            WeatherCity("Bengaluru", 12.9716, 77.5946),
            WeatherCity("Chennai", 13.0827, 80.2707),
            WeatherCity("Kolkata", 22.5726, 88.3639),
            WeatherCity("Hyderabad", 17.3850, 78.4867),
            WeatherCity("Jaipur", 26.9124, 75.7873),
            WeatherCity("Srinagar", 34.0837, 74.7973)
        )
    }

    var report by remember { mutableStateOf<WeatherReport?>(null) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val client = remember { OkHttpClient() }

    fun fetchWeather(cityName: String, lat: Double, lon: Double) {
        scope.launch {
            loading = true
            errorMsg = null
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto"
                    val req = Request.Builder().url(url).build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        val json = JSONObject(resp.body?.string().orEmpty())
                        val cur = json.getJSONObject("current")
                        val dailyObj = json.getJSONObject("daily")
                        val dates = dailyObj.getJSONArray("time")
                        val maxes = dailyObj.getJSONArray("temperature_2m_max")
                        val mins = dailyObj.getJSONArray("temperature_2m_min")
                        val codes = dailyObj.getJSONArray("weather_code")
                        val days = (0 until dates.length()).map { i ->
                            WeatherForecastDay(dates.getString(i), maxes.getDouble(i), mins.getDouble(i), codes.getInt(i))
                        }
                        WeatherReport(
                            cityName = cityName,
                            tempC = cur.getDouble("temperature_2m"),
                            windKmh = cur.getDouble("wind_speed_10m"),
                            humidityPct = cur.getInt("relative_humidity_2m"),
                            weatherCode = cur.getInt("weather_code"),
                            daily = days
                        )
                    }
                }
            }
            loading = false
            res.onSuccess {
                report = it
                osViewModel.updateSettings { s ->
                    s.copy(
                        weatherCity = cityName,
                        weatherLat = lat,
                        weatherLon = lon,
                        cachedWeatherSummary = "${it.cityName}: ${it.tempC}°C, ${wmoDescription(it.weatherCode)}"
                    )
                }
            }.onFailure {
                errorMsg = "Offline or network unreachable (${it.message})"
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun useDeviceCoarseLocation() {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val loc = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        if (loc != null) {
            fetchWeather("Device Location", loc.latitude, loc.longitude)
        } else {
            errorMsg = "Last known coarse location unavailable; select an Indian city above."
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) useDeviceCoarseLocation()
        else errorMsg = "Location permission denied; showing selected city forecast."
    }

    LaunchedEffect(Unit) {
        fetchWeather(settings.weatherCity, settings.weatherLat, settings.weatherLon)
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Bharat Weather • Open-Meteo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row {
                IconButton(onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (granted) useDeviceCoarseLocation()
                    else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }) {
                    Icon(Icons.Rounded.MyLocation, "Use Device Location")
                }
                IconButton(onClick = { fetchWeather(settings.weatherCity, settings.weatherLat, settings.weatherLon) }) {
                    Icon(Icons.Rounded.Refresh, "Refresh Weather")
                }
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            cities.forEach { c ->
                FilterChip(
                    selected = settings.weatherCity == c.name,
                    onClick = { fetchWeather(c.name, c.lat, c.lon) },
                    label = { Text(c.name) }
                )
            }
        }

        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            report != null -> {
                val r = report!!
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(r.cityName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("${r.tempC}°C", fontFamily = OutfitDisplay, fontWeight = FontWeight.Bold, fontSize = 38.sp)
                            Text(wmoDescription(r.weatherCode), style = MaterialTheme.typography.bodyMedium)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(if (r.weatherCode <= 2) Icons.Rounded.WbSunny else Icons.Rounded.Cloud, null, tint = Color(0xFFFF9933), modifier = Modifier.size(40.dp))
                            Text("Humidity: ${r.humidityPct}%", style = MaterialTheme.typography.labelMedium)
                            Text("Wind: ${r.windKmh} km/h", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Text("7-Day Forecast", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(r.daily) { day ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(day.date, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelMedium)
                                Text(wmoDescription(day.code), style = MaterialTheme.typography.bodySmall)
                                Text("${day.minC}° / ${day.maxC}°C", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (settings.cachedWeatherSummary.isNotBlank()) {
                        Text("Last Cached: ${settings.cachedWeatherSummary}", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(errorMsg ?: "Unable to load weather", color = Color(0xFFEF4444))
                }
            }
        }
    }
}

private fun wmoDescription(code: Int): String = when (code) {
    0 -> "Clear Sky"
    1, 2 -> "Partly Cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog / Mist"
    51, 53, 55 -> "Drizzle"
    61, 63, 65 -> "Rain"
    71, 73, 75 -> "Snow"
    80, 81, 82 -> "Rain Showers"
    95, 96, 99 -> "Thunderstorm"
    else -> "Atmospheric"
}
