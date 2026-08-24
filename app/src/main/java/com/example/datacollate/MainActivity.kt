@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.datacollate

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.datacollate.ui.theme.DATACOLLATETheme
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt
import androidx.compose.runtime.LaunchedEffect
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale

val PrimaryBlue = Color(0xFF2962FF)
val PrimaryBlueDark = Color(0xFF1746C7)
val PrimaryBlueLight = Color(0xFFEAF1FF)
val ScreenBackground = Color(0xFFF5F8FF)
val CardWhite = Color.White
val PrimaryText = Color(0xFF182033)
val SecondaryText = Color(0xFF6B7280)
val SuccessGreen = Color(0xFF2E7D32)

enum class RootScreen {
    HOME, DATA, SETTINGS
}

data class SensorValues(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
)

data class RecordingMeta(
    val nama: String,
    val umur: String,
    val aktivitas: String,
    val postur: String,
    val title: String
)

data class RecordingItem(
    val id: String,
    val title: String,
    val createdAt: Long,
    val durationMs: Long,
    val uriString: String,
    val displayPath: String,
    val nama: String,
    val umur: String,
    val aktivitas: String,
    val postur: String,
    val accelerometer: Boolean,
    val gyroscope: Boolean,
    val magnetometer: Boolean,
    val tags: String = ""
)

data class SensorGraphPoint(
    val second: Float,
    val x: Float,
    val y: Float,
    val z: Float
)

data class SettingItem(
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val onClick: () -> Unit = {}
)

data class RecordingWorkflowSettings(
    val autoStopEnabled: Boolean = false,
    val autoStopDurationMinutes: Int = 5,
    val autoFileName: Boolean = true,
    val saveFolder: String = "Downloads/DataCollate",
    val notifyOnFinish: Boolean = true
)

class RecordingStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("recording_store", Context.MODE_PRIVATE)
    private val key = "recordings"

    fun load(): List<RecordingItem> {
        val raw = prefs.getString(key, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<RecordingItem>()

        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                RecordingItem(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    createdAt = obj.getLong("createdAt"),
                    durationMs = obj.getLong("durationMs"),
                    uriString = obj.getString("uriString"),
                    displayPath = obj.getString("displayPath"),
                    nama = obj.getString("nama"),
                    umur = obj.getString("umur"),
                    aktivitas = obj.getString("aktivitas"),
                    postur = obj.getString("postur"),
                    accelerometer = obj.getBoolean("accelerometer"),
                    gyroscope = obj.getBoolean("gyroscope"),
                    magnetometer = obj.getBoolean("magnetometer"),
                    tags = obj.optString("tags", "")
                )
            )
        }

        return list.sortedByDescending { it.createdAt }
    }

    fun save(list: List<RecordingItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("createdAt", item.createdAt)
                put("durationMs", item.durationMs)
                put("uriString", item.uriString)
                put("displayPath", item.displayPath)
                put("nama", item.nama)
                put("umur", item.umur)
                put("aktivitas", item.aktivitas)
                put("postur", item.postur)
                put("accelerometer", item.accelerometer)
                put("gyroscope", item.gyroscope)
                put("magnetometer", item.magnetometer)
                put("tags", item.tags)
            }
            arr.put(obj)
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }
}

class CsvSessionWriter(private val context: Context) {
    private var writer: BufferedWriter? = null
    private var fileUri: Uri? = null
    private var displayPath: String = ""

    fun startFile(title: String): Pair<Boolean, String> {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                return Pair(false, "Fitur ini difokuskan untuk Android 10+")
            }

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val safeTitle = sanitizeFileName(title.ifBlank { "Recording" })
            val fileName = "${safeTitle}_$timeStamp.csv"

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DOWNLOADS}/DataCollate/"
                )
            }

            val uri = context.contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                values
            ) ?: return Pair(false, "Gagal membuat file CSV")

            val outputStream = context.contentResolver.openOutputStream(uri, "w")
                ?: return Pair(false, "Gagal membuka file CSV")

            writer = BufferedWriter(OutputStreamWriter(outputStream))
            fileUri = uri
            displayPath = "Downloads/DataCollate/$fileName"

            writer?.append(
                "session_id,recorded_at_ms,recorded_at_datetime,elapsed_ms,elapsed_seconds,elapsed_minutes,minute_index,sensor_timestamp_ns,title,nama,umur,aktivitas,postur,sensor,x,y,z\n"
            )
            writer?.flush()

            Pair(true, displayPath)
        } catch (e: Exception) {
            Pair(false, "Gagal membuat file: ${e.message}")
        }
    }

    fun appendRow(row: String) {
        try {
            writer?.append(row)
        } catch (_: Exception) {
        }
    }

    fun stopFile(): Pair<Uri?, String> {
        try {
            writer?.flush()
            writer?.close()
        } catch (_: Exception) {
        }

        val result = Pair(fileUri, displayPath)
        writer = null
        fileUri = null
        displayPath = ""
        return result
    }

    private fun sanitizeFileName(text: String): String {
        return text.replace(Regex("[^A-Za-z0-9_\\-]"), "_")
    }
}

class SensorRecorderManager(
    private val context: Context,
    private val settingsStore: SettingsStore,
    private val onSensorUpdate: (String, Float, Float, Float) -> Unit,
    private val onRowRecorded: () -> Unit,
    private val onAutoStop: () -> Unit = {}
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val csvWriter = CsvSessionWriter(context)

    private var meta = RecordingMeta("-", "-", "-", "-", "Recording")
    private var sessionId = ""
    private var sessionStartMs = 0L
    private var useAccelerometer = false
    private var useGyroscope = false
    private var useMagnetometer = false

    private var autoStopEnabled: Boolean = false
    private var autoStopDurationMs: Long = 0L


    var isRecording: Boolean = false
        private set

    @Volatile private var latestAcc = SensorValues()
    @Volatile private var latestGyro = SensorValues()
    @Volatile private var latestMag = SensorValues()

    private var writerThread: android.os.HandlerThread? = null
    private var writerHandler: android.os.Handler? = null
    private val sampleIntervalMs = 20L // 1000ms / 50Hz = 20ms

    private val readableDateFormat =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())

    private fun hzToDelayUs(hzText: String): Int {
        val hz = hzText.toIntOrNull()?.coerceIn(1, 200) ?: 50
        return 1_000_000 / hz
    }

    private val sessionDateFormat =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())

    fun setAutoStop(enabled: Boolean, durationMinutes: Int) {
        autoStopEnabled = enabled
        autoStopDurationMs = durationMinutes * 60 * 1000L
    }

    fun startRecording(
        nama: String,
        umur: String,
        aktivitas: String,
        postur: String,
        accelerometer: Boolean,
        gyroscope: Boolean,
        magnetometer: Boolean
    ): Pair<Boolean, String> {
        // Auto-calibration disabled for now (causing crashes)
        // Will re-enable after fixing issues

        if (isRecording) return Pair(false, "Recording sudah berjalan")

        if (!accelerometer && !gyroscope && !magnetometer) {
            return Pair(false, "Pilih minimal satu sensor")
        }

        val generatedTitle = generateTitle(nama, aktivitas, postur)

        meta = RecordingMeta(
            nama = if (nama.isBlank()) "-" else nama,
            umur = if (umur.isBlank()) "-" else umur,
            aktivitas = aktivitas,
            postur = postur,
            title = generatedTitle
        )

        sessionId = sessionDateFormat.format(Date())
        sessionStartMs = System.currentTimeMillis()
        useAccelerometer = accelerometer
        useGyroscope = gyroscope
        useMagnetometer = magnetometer

        val fileResult = csvWriter.startFile(meta.title)
        if (!fileResult.first) return fileResult

        var registered = 0
        try {
            val accDelayUs = hzToDelayUs(settingsStore.accHz)
            val gyroDelayUs = hzToDelayUs(settingsStore.gyroHz)
            val magDelayUs = hzToDelayUs(settingsStore.magHz)

            if (accelerometer) {
                sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)?.let {
                    sensorManager.registerListener(this, it, accDelayUs)
                    registered++
                    Log.d("SENSOR_DEBUG", "Accelerometer registered ${settingsStore.accHz} Hz delay=$accDelayUs us")
                }
            }

            if (gyroscope) {
                sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
                    sensorManager.registerListener(this, it, gyroDelayUs)
                    registered++
                    Log.d("SENSOR_DEBUG", "Gyroscope registered ${settingsStore.gyroHz} Hz delay=$gyroDelayUs us")
                }
            }

            if (magnetometer) {
                sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
                    sensorManager.registerListener(this, it, magDelayUs)
                    registered++
                    Log.d("SENSOR_DEBUG", "Magnetometer registered ${settingsStore.magHz} Hz delay=$magDelayUs us")
                }
            }

        } catch (e: Exception) {
            Log.e("SENSOR_ERR", "Sensor registration failed: $e")
            csvWriter.stopFile()
            return Pair(false, "Gagal registrasi sensor: ${e.message}")
        }

        if (registered == 0) {
            csvWriter.stopFile()
            return Pair(false, "Sensor yang dipilih tidak tersedia")
        }

        writerThread = android.os.HandlerThread("CsvWriterThread").apply { start() }
        writerHandler = android.os.Handler(writerThread!!.looper)

        isRecording = true

        targetTickCount = if (autoStopEnabled && autoStopDurationMs > 0) {
            autoStopDurationMs / sampleIntervalMs
        } else {
            Long.MAX_VALUE // gak ada batas, kalau auto-stop nggak aktif
        }

        samplingStartUptimeMs = android.os.SystemClock.uptimeMillis()
        tickCount = 0L
        writerHandler?.postAtTime(samplingRunnable, samplingStartUptimeMs)

        return Pair(true, "Recording dimulai")

    }

    fun stopRecording(): RecordingItem? {
        if (!isRecording) return null

        writerHandler?.removeCallbacks(samplingRunnable)
        writerThread?.quitSafely()
        writerThread = null
        writerHandler = null

        sensorManager.unregisterListener(this)
        val duration = System.currentTimeMillis() - sessionStartMs
        val fileResult = csvWriter.stopFile()
        isRecording = false

        val uri = fileResult.first ?: return null
        val path = fileResult.second

        return RecordingItem(
            id = sessionId,
            title = meta.title,
            createdAt = sessionStartMs,
            durationMs = duration,
            uriString = uri.toString(),
            displayPath = path,
            nama = meta.nama,
            umur = meta.umur,
            aktivitas = meta.aktivitas,
            postur = meta.postur,
            accelerometer = useAccelerometer,
            gyroscope = useGyroscope,
            magnetometer = useMagnetometer,
            tags = ""
        )
    }

    private fun calibrateAccelerometer() {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION) ?: return

        val samples = mutableListOf<FloatArray>()
        val startTime = System.currentTimeMillis()
        val sampleDurationMs = 10000 // 10 seconds for more samples
        val skipFirstSamples = 50 // Skip first 50 samples for stabilization

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (System.currentTimeMillis() - startTime < sampleDurationMs) {
                    samples.add(event.values.copyOf())
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_FASTEST)

        try {
            Thread.sleep(10100)
        } catch (e: InterruptedException) {}
        sensorManager.unregisterListener(listener)

        val validSamples = if (samples.size > skipFirstSamples) {
            samples.drop(skipFirstSamples)
        } else {
            samples
        }

        if (validSamples.isNotEmpty()) {
            val sortedByX = validSamples.sortedBy { it[0] }
            val sortedByY = validSamples.sortedBy { it[1] }
            val sortedByZ = validSamples.sortedBy { it[2] }

            val avgX = sortedByX.drop(5).take(validSamples.size - 10).map { it[0] }.average().toFloat()
            val avgY = sortedByY.drop(5).take(validSamples.size - 10).map { it[1] }.average().toFloat()
            val avgZ = sortedByZ.drop(5).take(validSamples.size - 10).map { it[2] }.average().toFloat()

            settingsStore.accCalOffsetX = -avgX
            settingsStore.accCalOffsetY = -avgY
            settingsStore.accCalOffsetZ = 9.8f - avgZ
            settingsStore.accCalibrated = true

            android.util.Log.d("CALIBRATION", "Calibrated! samples=${validSamples.size}, offsetX=${-avgX}, offsetY=${-avgY}, offsetZ=${9.8f - avgZ}")
        }
    }

    private fun calibrateGyroscope() {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) ?: return

        val samples = mutableListOf<FloatArray>()
        val startTime = System.currentTimeMillis()
        val sampleDurationMs = 30000
        val skipFirstSamples = 150

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (System.currentTimeMillis() - startTime < sampleDurationMs) {
                    samples.add(event.values.copyOf())
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_FASTEST)

        try { Thread.sleep(30100) } catch (e: InterruptedException) {}
        sensorManager.unregisterListener(listener)

        val validSamples = if (samples.size > skipFirstSamples) samples.drop(skipFirstSamples) else samples

        if (validSamples.isNotEmpty()) {
            val trimPercent = 0.15f
            val trimCount = (validSamples.size * trimPercent).toInt().coerceAtLeast(1)

            val sortedX = validSamples.map { it[0] }.sorted()
            val sortedY = validSamples.map { it[1] }.sorted()
            val sortedZ = validSamples.map { it[2] }.sorted()

            val trimmedX = sortedX.drop(trimCount).dropLast(trimCount)
            val trimmedY = sortedY.drop(trimCount).dropLast(trimCount)
            val trimmedZ = sortedZ.drop(trimCount).dropLast(trimCount)

            val meanX = if (trimmedX.isNotEmpty()) trimmedX.average().toFloat() else 0f
            val meanY = if (trimmedY.isNotEmpty()) trimmedY.average().toFloat() else 0f
            val meanZ = if (trimmedZ.isNotEmpty()) trimmedZ.average().toFloat() else 0f

            settingsStore.gyroCalOffsetX = -meanX
            settingsStore.gyroCalOffsetY = -meanY
            settingsStore.gyroCalOffsetZ = -meanZ
            settingsStore.gyroCalibrated = true

            android.util.Log.d("GYRO_CALIB", "Calibrated! meanX=$meanX, meanY=$meanY, meanZ=$meanZ, samples=${validSamples.size}")
        }
    }

    private fun calibrateMagnetometer() {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) ?: return

        val samples = mutableListOf<FloatArray>()
        val startTime = System.currentTimeMillis()
        val sampleDurationMs = 30000
        val skipFirstSamples = 150

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (System.currentTimeMillis() - startTime < sampleDurationMs) {
                    samples.add(event.values.copyOf())
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_FASTEST)

        try { Thread.sleep(30100) } catch (e: InterruptedException) {}
        sensorManager.unregisterListener(listener)

        val validSamples = if (samples.size > skipFirstSamples) samples.drop(skipFirstSamples) else samples

        if (validSamples.isNotEmpty()) {
            val meanX = validSamples.map { it[0] }.average().toFloat()
            val meanY = validSamples.map { it[1] }.average().toFloat()
            val meanZ = validSamples.map { it[2] }.average().toFloat()

            val offsetX = -meanX
            val offsetY = -meanY
            val offsetZ = -meanZ

            val stdX = kotlin.math.sqrt(validSamples.map { (it[0] - meanX) * (it[0] - meanX) }.average()).toFloat()
            val stdY = kotlin.math.sqrt(validSamples.map { (it[1] - meanY) * (it[1] - meanY) }.average()).toFloat()
            val stdZ = kotlin.math.sqrt(validSamples.map { (it[2] - meanZ) * (it[2] - meanZ) }.average()).toFloat()

            val refMag = 50f
            val avgStd = (stdX + stdY + stdZ) / 3

            val scaleX = if (stdX > 0.1f) (refMag / 2) / stdX else 1f
            val scaleY = if (stdY > 0.1f) (refMag / 2) / stdY else 1f
            val scaleZ = if (stdZ > 0.1f) (refMag / 2) / stdZ else 1f

            settingsStore.magCalOffsetX = offsetX
            settingsStore.magCalOffsetY = offsetY
            settingsStore.magCalOffsetZ = offsetZ
            settingsStore.magCalScaleX = scaleX
            settingsStore.magCalScaleY = scaleY
            settingsStore.magCalScaleZ = scaleZ
            settingsStore.magCalibrated = true

            android.util.Log.d("MAG_CALIB", "Calibrated! meanX=$meanX, meanY=$meanY, meanZ=$meanZ, stdX=$stdX, stdY=$stdY, stdZ=$stdZ, scaleX=$scaleX, scaleY=$scaleY, scaleZ=$scaleZ, samples=${validSamples.size}")
        }
    }


    override fun onSensorChanged(event: SensorEvent) {
        if (!isRecording) return

        val sensorName = when (event.sensor.type) {
            Sensor.TYPE_LINEAR_ACCELERATION -> "Accelerometer"
            Sensor.TYPE_GYROSCOPE -> "Gyroscope"
            Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
            else -> "Unknown"
        }

        val rawX = event.values.getOrElse(0) { 0f }
        val rawY = event.values.getOrElse(1) { 0f }
        val rawZ = event.values.getOrElse(2) { 0f }

        val calibrated = calibrateSensorValue(
            sensorName, rawX, rawY, rawZ,
            settingsStore.accCalibrated,
            settingsStore.accCalOffsetX,
            settingsStore.accCalOffsetY,
            settingsStore.accCalOffsetZ,
            settingsStore.gyroCalibrated,
            settingsStore.gyroCalOffsetX,
            settingsStore.gyroCalOffsetY,
            settingsStore.gyroCalOffsetZ,
            settingsStore.magCalibrated,
            settingsStore.magCalOffsetX,
            settingsStore.magCalOffsetY,
            settingsStore.magCalOffsetZ,
            settingsStore.magCalScaleX,
            settingsStore.magCalScaleY,
            settingsStore.magCalScaleZ
        )

        when (sensorName) {
            "Accelerometer" -> latestAcc = calibrated
            "Gyroscope" -> latestGyro = calibrated
            "Magnetometer" -> latestMag = calibrated
        }

        onSensorUpdate(sensorName, calibrated.x, calibrated.y, calibrated.z)
    }

    private fun writeSampleRow() {
        if (!isRecording) return

        val currentTimeMs = System.currentTimeMillis()
        val readableTime = readableDateFormat.format(Date(currentTimeMs))
        val elapsedMs = currentTimeMs - sessionStartMs
        val elapsedSeconds = elapsedMs.toDouble() / 1000.0
        val elapsedMinutes = elapsedMs.toDouble() / 60000.0
        val minuteIndex = elapsedMs / 60000L
        val sensorTimestampNs = System.nanoTime()

        fun buildRow(sensorName: String, v: SensorValues): String {
            return buildString {
                append(csvEscape(sessionId)); append(",")
                append(currentTimeMs); append(",")
                append(csvEscape(readableTime)); append(",")
                append(elapsedMs); append(",")
                append(String.format(Locale.US, "%.3f", elapsedSeconds)); append(",")
                append(String.format(Locale.US, "%.6f", elapsedMinutes)); append(",")
                append(minuteIndex); append(",")
                append(sensorTimestampNs); append(",")
                append(csvEscape(meta.title)); append(",")
                append(csvEscape(meta.nama)); append(",")
                append(csvEscape(meta.umur)); append(",")
                append(csvEscape(meta.aktivitas)); append(",")
                append(csvEscape(meta.postur)); append(",")
                append(csvEscape(sensorName)); append(",")
                append(String.format(Locale.US, "%.6f", v.x)); append(",")
                append(String.format(Locale.US, "%.6f", v.y)); append(",")
                append(String.format(Locale.US, "%.6f", v.z)); append("\n")
            }
        }

        if (useAccelerometer) {
            csvWriter.appendRow(buildRow("Accelerometer", latestAcc))
            onRowRecorded()
        }
        if (useGyroscope) {
            csvWriter.appendRow(buildRow("Gyroscope", latestGyro))
            onRowRecorded()
        }
        if (useMagnetometer) {
            csvWriter.appendRow(buildRow("Magnetometer", latestMag))
            onRowRecorded()
        }
    }

    private var samplingStartUptimeMs = 0L
    private var tickCount = 0L
    private var targetTickCount = 0L

    private val samplingRunnable = object : Runnable {
        override fun run() {
            if (!isRecording) return

            if (tickCount >= targetTickCount) {
                // Target tercapai — hentikan penjadwalan, jangan lanjut tick lagi
                triggerAutoStop()
                return
            }

            writeSampleRow()
            tickCount++

            val nextTickTime = samplingStartUptimeMs + (tickCount * sampleIntervalMs)
            writerHandler?.postAtTime(this, nextTickTime)
        }
    }

    private fun triggerAutoStop() {
        // Pindah ke main thread biar unregisterListener aman (sesuai thread saat registrasi)
        android.os.Handler(context.mainLooper).post {
            sensorManager.unregisterListener(this)
            onAutoStop()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun csvEscape(text: String): String {
        val escaped = text.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun generateTitle(nama: String, aktivitas: String, postur: String): String {
        val namePart = if (nama.isBlank()) "Recording" else nama.trim().replace(" ", "_")
        val actPart = if (aktivitas == "Aktif") "Aktif" else "TidakAktif"
        val posturePart = postur.replace(" ", "_")
        return "${namePart}_${actPart}_${posturePart}"
    }
}

fun calibrateSensorValue(
    sensorName: String,
    rawX: Float,
    rawY: Float,
    rawZ: Float,
    accCalibrated: Boolean = false,
    accCalOffsetX: Float = 0f,
    accCalOffsetY: Float = 0f,
    accCalOffsetZ: Float = 0f,
    gyroCalibrated: Boolean = false,
    gyroCalOffsetX: Float = 0f,
    gyroCalOffsetY: Float = 0f,
    gyroCalOffsetZ: Float = 0f,
    magCalibrated: Boolean = false,
    magCalOffsetX: Float = 0f,
    magCalOffsetY: Float = 0f,
    magCalOffsetZ: Float = 0f,
    magCalScaleX: Float = 1f,
    magCalScaleY: Float = 1f,
    magCalScaleZ: Float = 1f
): SensorValues {
    return when (sensorName) {

        "Accelerometer" -> {
            SensorValues(
                    x = rawX,
                    y = rawY,
                    z = rawZ
                )
            }

        "Gyroscope" -> {
            SensorValues(
                x = rawX,
                y = rawY,
                z = rawZ
            )
        }

        "Magnetometer" -> {
            SensorValues(
                x = rawX,
                y = rawY,
                z = rawZ
            )
        }


        else -> SensorValues(rawX, rawY, rawZ)
    }
}
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    var autoStopEnabled: Boolean
        get() = prefs.getBoolean("auto_stop_enabled", false)
        set(value) = prefs.edit().putBoolean("auto_stop_enabled", value).apply()

    var autoStopDuration: String
        get() = prefs.getString("auto_stop_duration", "5") ?: "5"
        set(value) = prefs.edit().putString("auto_stop_duration", value).apply()

    var autoFileName: Boolean
        get() = prefs.getBoolean("auto_file_name", true)
        set(value) = prefs.edit().putBoolean("auto_file_name", value).apply()

    var notifyOnFinish: Boolean
        get() = prefs.getBoolean("notify_on_finish", true)
        set(value) = prefs.edit().putBoolean("notify_on_finish", value).apply()

    // Sensor aktif
    var accEnabled: Boolean
        get() = prefs.getBoolean("acc_enabled", true)
        set(value) = prefs.edit().putBoolean("acc_enabled", value).apply()

    var gyroEnabled: Boolean
        get() = prefs.getBoolean("gyro_enabled", true)
        set(value) = prefs.edit().putBoolean("gyro_enabled", value).apply()

    var magEnabled: Boolean
        get() = prefs.getBoolean("mag_enabled", true)
        set(value) = prefs.edit().putBoolean("mag_enabled", value).apply()

    // Frekuensi sampling
    var accFreq: String
        get() = prefs.getString("acc_freq", "Normal") ?: "Normal"
        set(value) = prefs.edit().putString("acc_freq", value).apply()

    var gyroFreq: String
        get() = prefs.getString("gyro_freq", "Normal") ?: "Normal"
        set(value) = prefs.edit().putString("gyro_freq", value).apply()

    var magFreq: String
        get() = prefs.getString("mag_freq", "Normal") ?: "Normal"
        set(value) = prefs.edit().putString("mag_freq", value).apply()

    // Unit pengukuran
    var accUnit: String
        get() = prefs.getString("acc_unit", "m/s²") ?: "m/s²"
        set(value) = prefs.edit().putString("acc_unit", value).apply()

    var gyroUnit: String
        get() = prefs.getString("gyro_unit", "rad/s") ?: "rad/s"
        set(value) = prefs.edit().putString("gyro_unit", value).apply()

    var magUnit: String
        get() = prefs.getString("mag_unit", "µT") ?: "µT"
        set(value) = prefs.edit().putString("mag_unit", value).apply()

    var accHz: String
        get() = prefs.getString("acc_hz", "50") ?: "50"
        set(value) = prefs.edit().putString("acc_hz", value).apply()

    var gyroHz: String
        get() = prefs.getString("gyro_hz", "50") ?: "50"
        set(value) = prefs.edit().putString("gyro_hz", value).apply()

    var magHz: String
        get() = prefs.getString("mag_hz", "50") ?: "50"
        set(value) = prefs.edit().putString("mag_hz", value).apply()

    // Accelerometer calibration offsets
    var accCalOffsetX: Float
        get() = prefs.getFloat("acc_cal_offset_x", 0f)
        set(value) = prefs.edit().putFloat("acc_cal_offset_x", value).apply()

    var accCalOffsetY: Float
        get() = prefs.getFloat("acc_cal_offset_y", 0f)
        set(value) = prefs.edit().putFloat("acc_cal_offset_y", value).apply()

    var accCalOffsetZ: Float
        get() = prefs.getFloat("acc_cal_offset_z", 0f)
        set(value) = prefs.edit().putFloat("acc_cal_offset_z", value).apply()

    var accCalibrated: Boolean
        get() = prefs.getBoolean("acc_calibrated", false)
        set(value) = prefs.edit().putBoolean("acc_calibrated", value).apply()

    // Gyroscope calibration offsets
    var gyroCalOffsetX: Float
        get() = prefs.getFloat("gyro_cal_offset_x", 0f)
        set(value) = prefs.edit().putFloat("gyro_cal_offset_x", value).apply()

    var gyroCalOffsetY: Float
        get() = prefs.getFloat("gyro_cal_offset_y", 0f)
        set(value) = prefs.edit().putFloat("gyro_cal_offset_y", value).apply()

    var gyroCalOffsetZ: Float
        get() = prefs.getFloat("gyro_cal_offset_z", 0f)
        set(value) = prefs.edit().putFloat("gyro_cal_offset_z", value).apply()

    var gyroCalibrated: Boolean
        get() = prefs.getBoolean("gyro_calibrated", false)
        set(value) = prefs.edit().putBoolean("gyro_calibrated", value).apply()

    // Magnetometer calibration offsets
    var magCalOffsetX: Float
        get() = prefs.getFloat("mag_cal_offset_x", 0f)
        set(value) = prefs.edit().putFloat("mag_cal_offset_x", value).apply()

    var magCalOffsetY: Float
        get() = prefs.getFloat("mag_cal_offset_y", 0f)
        set(value) = prefs.edit().putFloat("mag_cal_offset_y", value).apply()

    var magCalOffsetZ: Float
        get() = prefs.getFloat("mag_cal_offset_z", 0f)
        set(value) = prefs.edit().putFloat("mag_cal_offset_z", value).apply()

    var magCalibrated: Boolean
        get() = prefs.getBoolean("mag_calibrated", false)
        set(value) = prefs.edit().putBoolean("mag_calibrated", value).apply()

    // Magnetometer scale factors
    var magCalScaleX: Float
        get() = prefs.getFloat("mag_cal_scale_x", 1f)
        set(value) = prefs.edit().putFloat("mag_cal_scale_x", value).apply()

    var magCalScaleY: Float
        get() = prefs.getFloat("mag_cal_scale_y", 1f)
        set(value) = prefs.edit().putFloat("mag_cal_scale_y", value).apply()

    var magCalScaleZ: Float
        get() = prefs.getFloat("mag_cal_scale_z", 1f)
        set(value) = prefs.edit().putFloat("mag_cal_scale_z", value).apply()
}class LiveSensorPreviewManager(
    private val context: Context,
    private val settingsStore: SettingsStore,
    private val onSensorUpdate: (String, Float, Float, Float) -> Unit
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private var isPreviewRunning = false

    fun startPreview(
        accelerometer: Boolean,
        gyroscope: Boolean,
        magnetometer: Boolean
    ) {
        stopPreview()

        var registered = 0

        if (accelerometer) {
            sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
                registered++
                Log.d("LIVE_SENSOR", "Accelerometer preview aktif")
            }
        }

        if (gyroscope) {
            sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
                registered++
                Log.d("LIVE_SENSOR", "Gyroscope preview aktif")
            }
        }

        if (magnetometer) {
            sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
                registered++
                Log.d("LIVE_SENSOR", "Magnetometer preview aktif")
            }
        }

        isPreviewRunning = registered > 0
    }

    fun stopPreview() {
        if (isPreviewRunning) {
            sensorManager.unregisterListener(this)
            isPreviewRunning = false
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val sensorName = when (event.sensor.type) {
            Sensor.TYPE_LINEAR_ACCELERATION -> "Accelerometer"
            Sensor.TYPE_GYROSCOPE -> "Gyroscope"
            Sensor.TYPE_MAGNETIC_FIELD -> "Magnetometer"
            else -> return
        }



        val rawX = event.values.getOrElse(0) { 0f }
        val rawY = event.values.getOrElse(1) { 0f }
        val rawZ = event.values.getOrElse(2) { 0f }

        val calibrated = calibrateSensorValue(
            sensorName = sensorName,
            rawX = rawX,
            rawY = rawY,
            rawZ = rawZ,
            accCalibrated = settingsStore.accCalibrated,
            accCalOffsetX = settingsStore.accCalOffsetX,
            accCalOffsetY = settingsStore.accCalOffsetY,
            accCalOffsetZ = settingsStore.accCalOffsetZ,
            gyroCalibrated = settingsStore.gyroCalibrated,
            gyroCalOffsetX = settingsStore.gyroCalOffsetX,
            gyroCalOffsetY = settingsStore.gyroCalOffsetY,
            gyroCalOffsetZ = settingsStore.gyroCalOffsetZ,
            magCalibrated = settingsStore.magCalibrated,
            magCalOffsetX = settingsStore.magCalOffsetX,
            magCalOffsetY = settingsStore.magCalOffsetY,
            magCalOffsetZ = settingsStore.magCalOffsetZ,
            magCalScaleX = settingsStore.magCalScaleX,
            magCalScaleY = settingsStore.magCalScaleY,
            magCalScaleZ = settingsStore.magCalScaleZ
        )

        onSensorUpdate(sensorName, calibrated.x, calibrated.y, calibrated.z)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val recordingStore = remember { RecordingStore(context) }

    var currentScreen by remember { mutableStateOf(RootScreen.HOME) }
    var selectedRecordingId by remember { mutableStateOf<String?>(null) }
    var selectedSensorName by remember { mutableStateOf<String?>(null) }

    var nama by remember { mutableStateOf("") }
    var umur by remember { mutableStateOf("") }
    var aktivitas by remember { mutableStateOf("Tidak Aktif") }
    var postur by remember { mutableStateOf("Berdiri") }

    var accelerometerEnabled by remember { mutableStateOf(false) }
    var gyroscopeEnabled by remember { mutableStateOf(false) }
    var magnetometerEnabled by remember { mutableStateOf(false) }

    var accelerometerValues by remember { mutableStateOf(SensorValues()) }
    var gyroscopeValues by remember { mutableStateOf(SensorValues()) }
    var magnetometerValues by remember { mutableStateOf(SensorValues()) }

    var isRecording by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Belum recording") }
    var rowsRecorded by remember { mutableStateOf(0) }


    var showRecordingWorkflow by remember { mutableStateOf(false) }
    var showSensorConfig by remember { mutableStateOf(false) }
    var showSamplingFreq by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }


    val recordings = remember {
        mutableStateListOf<RecordingItem>().apply {
            addAll(recordingStore.load())
        }
    }

    var renameTarget by remember { mutableStateOf<RecordingItem?>(null) }
    var renameText by remember { mutableStateOf("") }

    var deleteTarget by remember { mutableStateOf<RecordingItem?>(null) }

    val settingsStore = remember { SettingsStore(context) }
    var pendingAutoStop by remember { mutableStateOf(false) }

    val livePreviewManager = remember(context) {
        LiveSensorPreviewManager(
            context = context,
            settingsStore = settingsStore,
            onSensorUpdate = { sensorName, x, y, z ->
                when (sensorName) {
                    "Accelerometer" -> accelerometerValues = SensorValues(x, y, z)
                    "Gyroscope" -> gyroscopeValues = SensorValues(x, y, z)
                    "Magnetometer" -> magnetometerValues = SensorValues(x, y, z)
                }
            }
        )
    }

    val recorder = remember(context) {
        SensorRecorderManager(
            context = context,
            settingsStore = settingsStore,
            onSensorUpdate = { sensorName, x, y, z ->
                when (sensorName) {
                    "Accelerometer" -> accelerometerValues = SensorValues(x, y, z)
                    "Gyroscope" -> gyroscopeValues = SensorValues(x, y, z)
                    "Magnetometer" -> magnetometerValues = SensorValues(x, y, z)
                }
            },
            onRowRecorded = { rowsRecorded += 1 },
            onAutoStop = {
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    pendingAutoStop = true
                }
            }
        )
    }

    LaunchedEffect(
        accelerometerEnabled,
        gyroscopeEnabled,
        magnetometerEnabled,
        isRecording
    ) {
        if (!isRecording) {
            if (accelerometerEnabled || gyroscopeEnabled || magnetometerEnabled) {
                livePreviewManager.startPreview(
                    accelerometer = accelerometerEnabled,
                    gyroscope = gyroscopeEnabled,
                    magnetometer = magnetometerEnabled
                )
            } else {
                livePreviewManager.stopPreview()
            }
        } else {
            livePreviewManager.stopPreview()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            livePreviewManager.stopPreview()
            if (recorder.isRecording) recorder.stopRecording()
        }
    }

    fun saveRecordings() {
        recordingStore.save(recordings.toList())
    }

    fun shareRecording(item: RecordingItem) {
        val zipUri = createSeparatedZipFromRecording(context, item)

        if (zipUri == null) {
            return
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, zipUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "Export ZIP"))
    }

    fun deleteRecording(item: RecordingItem) {
        try {
            context.contentResolver.delete(Uri.parse(item.uriString), null, null)
        } catch (_: Exception) {
        }

        recordings.removeAll { it.id == item.id }
        saveRecordings()
        selectedRecordingId = null
        selectedSensorName = null
    }

    LaunchedEffect(pendingAutoStop) {
        if (pendingAutoStop) {
            pendingAutoStop = false
            val item = recorder.stopRecording()
            isRecording = false
            if (item != null) {
                recordings.add(0, item)
                saveRecordings()
                statusMessage = "Recording selesai otomatis (auto-stop)"
                currentScreen = RootScreen.DATA
                selectedRecordingId = null
                selectedSensorName = null
                if (settingsStore.notifyOnFinish) {
                    showRecordingFinishedNotification(context, item.title)
                }
            }
        }
    }

    Scaffold(
        containerColor = ScreenBackground,
        bottomBar = {
            if (selectedSensorName == null) {
                BottomNav(
                    currentScreen = currentScreen,
                    onScreenSelected = {
                        currentScreen = it
                        if (it != RootScreen.DATA) {
                            selectedRecordingId = null
                            selectedSensorName = null
                        }
                    }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(ScreenBackground)
        ) {
            when (currentScreen) {
                RootScreen.HOME -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        item { Header() }
                        item {
                            HomeContent(
                                nama = nama,
                                onNamaChange = { nama = it },
                                umur = umur,
                                onUmurChange = { umur = it },
                                aktivitas = aktivitas,
                                onAktivitasChange = { aktivitas = it },
                                postur = postur,
                                onPosturChange = { postur = it },
                                accelerometerEnabled = accelerometerEnabled,
                                onAccelerometerChange = { accelerometerEnabled = it },
                                gyroscopeEnabled = gyroscopeEnabled,
                                onGyroscopeChange = { gyroscopeEnabled = it },
                                magnetometerEnabled = magnetometerEnabled,
                                onMagnetometerChange = { magnetometerEnabled = it },
                                isRecording = isRecording,
                                statusMessage = statusMessage,
                                rowsRecorded = rowsRecorded,
                                accelerometerValues = accelerometerValues,
                                gyroscopeValues = gyroscopeValues,
                                magnetometerValues = magnetometerValues,
                                onStartStop = {
                                    if (!isRecording) {
                                        rowsRecorded = 0
                                        recorder.setAutoStop(
                                            enabled = settingsStore.autoStopEnabled,
                                            durationMinutes = settingsStore.autoStopDuration.toIntOrNull() ?: 5
                                        )

                                        val result = recorder.startRecording(
                                            nama = nama,
                                            umur = umur,
                                            aktivitas = aktivitas,
                                            postur = postur,
                                            accelerometer = accelerometerEnabled,
                                            gyroscope = gyroscopeEnabled,
                                            magnetometer = magnetometerEnabled
                                        )
                                        statusMessage = result.second
                                        if (result.first) isRecording = true

                                    } else {
                                        val item = recorder.stopRecording()
                                        isRecording = false
                                        if (item != null) {
                                            recordings.add(0, item)
                                            saveRecordings()
                                            statusMessage = "Recording selesai dan tersimpan"
                                            currentScreen = RootScreen.DATA
                                            selectedRecordingId = null
                                            selectedSensorName = null
                                            if (settingsStore.notifyOnFinish) {
                                                showRecordingFinishedNotification(context, item.title)
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                RootScreen.DATA -> {
                    if (selectedRecordingId == null) {
                        RecordingsScreen(
                            recordings = recordings,
                            onItemClick = {
                                selectedRecordingId = it.id
                                selectedSensorName = null
                            }
                        )
                    } else {
                        val item = recordings.firstOrNull { it.id == selectedRecordingId }

                        if (item == null) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Recording tidak ditemukan", color = SecondaryText)
                            }
                        } else {
                            if (selectedSensorName != null) {
                                SensorGraphScreen(
                                    item = item,
                                    sensorName = selectedSensorName!!,
                                    onBack = { selectedSensorName = null },
                                    onShare = { shareRecording(item) }
                                )
                            } else {
                                RecordingDetailScreen(
                                    item = item,
                                    onBack = {
                                        selectedRecordingId = null
                                        selectedSensorName = null
                                    },
                                    onRename = {
                                        renameTarget = item
                                        renameText = item.title
                                    },
                                    onExport = {
                                        shareRecording(item)
                                    },
                                    onDelete = {
                                        deleteTarget = item
                                    },
                                    onSensorClick = { sensor ->
                                        selectedSensorName = sensor
                                    }
                                )
                            }
                        }
                    }
                }
                RootScreen.SETTINGS -> {
                    when {
                        showRecordingWorkflow -> RecordingWorkflowScreen(onBack = { showRecordingWorkflow = false })
                        showSensorConfig -> SensorConfigScreen(onBack = { showSensorConfig = false })
                        showSamplingFreq -> SamplingFreqScreen(onBack = { showSamplingFreq = false })
                        showAbout -> AboutScreen(onBack = { showAbout = false })
                        else -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Header()
                                SettingsScreen(onItemClick = { title ->
                                    when (title) {
                                        "Recording & Workflow" -> showRecordingWorkflow = true
                                        "Sensor Configuration" -> showSensorConfig = true
                                        "Sampling Frequencies" -> showSamplingFreq = true
                                        "About" -> showAbout = true
                                    }
                                })
                            }
                        }
                    }
                }
            }
        }
    }

    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = renameTarget

                        if (target != null) {
                            val index = recordings.indexOfFirst { it.id == target.id }

                            if (index != -1) {
                                recordings[index] = recordings[index].copy(
                                    title = renameText.ifBlank { target.title }
                                )
                                saveRecordings()
                            }
                        }

                        renameTarget = null
                    }
                ) {
                    Text("Simpan", color = PrimaryBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Batal", color = SecondaryText)
                }
            },
            title = { Text("Rename Recording", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        )
    }

    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget?.let { deleteRecording(it) }
                        deleteTarget = null
                    }
                ) {
                    Text("Hapus", color = PrimaryBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Batal", color = SecondaryText)
                }
            },
            title = { Text("Delete Recording", fontWeight = FontWeight.Bold) },
            text = { Text("Yakin ingin menghapus recording ini?") }
        )
    }
}

@Composable
fun Header() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PrimaryBlue)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Sensor Data Logger",
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Sistem Pengenalan Aktivitas Pengelasan",
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Image(
            painter = painterResource(id = R.drawable.logo_ppns),
            contentDescription = "Logo PPNS",
            modifier = Modifier
                .size(48.dp)
                .background(Color.White, RoundedCornerShape(8.dp))
                .padding(4.dp),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun HomeContent(
    nama: String,
    onNamaChange: (String) -> Unit,
    umur: String,
    onUmurChange: (String) -> Unit,
    aktivitas: String,
    onAktivitasChange: (String) -> Unit,
    postur: String,
    onPosturChange: (String) -> Unit,
    accelerometerEnabled: Boolean,
    onAccelerometerChange: (Boolean) -> Unit,
    gyroscopeEnabled: Boolean,
    onGyroscopeChange: (Boolean) -> Unit,
    magnetometerEnabled: Boolean,
    onMagnetometerChange: (Boolean) -> Unit,
    isRecording: Boolean,
    statusMessage: String,
    rowsRecorded: Int,
    accelerometerValues: SensorValues,
    gyroscopeValues: SensorValues,
    magnetometerValues: SensorValues,
    onStartStop: () -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {

        SectionCard(title = "Data Pengguna") {
            OutlinedTextField(
                value = nama,
                onValueChange = onNamaChange,
                placeholder = { Text("Masukkan nama") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = umur,
                onValueChange = onUmurChange,
                placeholder = { Text("Masukkan umur") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        SectionCard(title = "Label Aktivitas") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = aktivitas == "Aktif",
                    onClick = { onAktivitasChange("Aktif") },
                    colors = RadioButtonDefaults.colors(selectedColor = PrimaryBlue)
                )
                Text("Pengelasan Aktif", color = PrimaryText)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = aktivitas == "Tidak Aktif",
                    onClick = { onAktivitasChange("Tidak Aktif") },
                    colors = RadioButtonDefaults.colors(selectedColor = PrimaryBlue)
                )
                Text("Tidak Aktif", color = PrimaryText)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        SectionCard(title = "Postur") {
            listOf("Berdiri", "Duduk", "Berbaring").forEach { itemPostur ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = postur == itemPostur,
                        onClick = { onPosturChange(itemPostur) },
                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryBlue)
                    )
                    Text(itemPostur, color = PrimaryText)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Sensor",
            color = PrimaryText,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        SensorCard(
            title = "Accelerometer",
            subtitle = "Merekam gerakan X, Y, Z",
            enabled = accelerometerEnabled,
            onCheckedChange = onAccelerometerChange
        )

        SensorCard(
            title = "Gyroscope",
            subtitle = "Merekam rotasi perangkat",
            enabled = gyroscopeEnabled,
            onCheckedChange = onGyroscopeChange
        )

        SensorCard(
            title = "Magnetometer",
            subtitle = "Merekam medan magnet",
            enabled = magnetometerEnabled,
            onCheckedChange = onMagnetometerChange
        )

        Spacer(modifier = Modifier.height(16.dp))

        RealtimeSensorDisplay(
            accelerometerEnabled = accelerometerEnabled,
            gyroscopeEnabled = gyroscopeEnabled,
            magnetometerEnabled = magnetometerEnabled,
            accelerometerValues = accelerometerValues,
            gyroscopeValues = gyroscopeValues,
            magnetometerValues = magnetometerValues
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onStartStop,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRecording) PrimaryBlueDark else PrimaryBlue,
                contentColor = Color.White
            )
        ) {
            Text(
                text = if (isRecording) "Stop Recording" else "Start Recording",
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = if (isRecording) Color(0xFFE8F5E9) else CardWhite)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = statusMessage,
                    color = if (isRecording) SuccessGreen else SecondaryText,
                    fontWeight = FontWeight.SemiBold
                )

                if (isRecording) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Baris data tersimpan: $rowsRecorded",
                        color = SecondaryText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ACC: X=${String.format("%.2f", accelerometerValues.x)} Y=${String.format("%.2f", accelerometerValues.y)} Z=${String.format("%.2f", accelerometerValues.z)}",
                        color = PrimaryBlue,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "GYRO: X=${String.format("%.3f", gyroscopeValues.x)} Y=${String.format("%.3f", gyroscopeValues.y)} Z=${String.format("%.3f", gyroscopeValues.z)}",
                        color = PrimaryBlue,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "MAG: X=${String.format("%.1f", magnetometerValues.x)} Y=${String.format("%.1f", magnetometerValues.y)} Z=${String.format("%.1f", magnetometerValues.z)}",
                        color = PrimaryBlue,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(3.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = PrimaryText,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            content()
        }
    }
}

@Composable
fun RealtimeSensorDisplay(
    accelerometerEnabled: Boolean,
    gyroscopeEnabled: Boolean,
    magnetometerEnabled: Boolean,
    accelerometerValues: SensorValues,
    gyroscopeValues: SensorValues,
    magnetometerValues: SensorValues
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Nilai Sensor Real-Time",
                color = PrimaryText,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (!accelerometerEnabled && !gyroscopeEnabled && !magnetometerEnabled) {
                Text(
                    text = "Aktifkan sensor untuk melihat nilai X, Y, dan Z.",
                    color = SecondaryText,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (accelerometerEnabled) {
                SensorValueText(
                    title = "Accelerometer",
                    values = accelerometerValues,
                    unit = "m/s²"
                )
            }

            if (gyroscopeEnabled) {
                SensorValueText(
                    title = "Gyroscope",
                    values = gyroscopeValues,
                    unit = "rad/s"
                )
            }

            if (magnetometerEnabled) {
                SensorValueText(
                    title = "Magnetometer",
                    values = magnetometerValues,
                    unit = "µT"
                )
            }
        }
    }
}

@Composable
fun SensorValueText(
    title: String,
    values: SensorValues,
    unit: String
) {
    Spacer(modifier = Modifier.height(8.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PrimaryBlueLight, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(
            text = title,
            color = PrimaryBlue,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "X: ${String.format(Locale.US, "%.4f", values.x)} $unit",
            color = PrimaryText
        )

        Text(
            text = "Y: ${String.format(Locale.US, "%.4f", values.y)} $unit",
            color = PrimaryText
        )

        Text(
            text = "Z: ${String.format(Locale.US, "%.4f", values.z)} $unit",
            color = PrimaryText
        )
    }
}

@Composable
fun SensorCard(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    color = SecondaryText,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Switch(
                checked = enabled,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = PrimaryBlue
                )
            )
        }
    }
}

@Composable
fun RecordingsScreen(
    recordings: SnapshotStateList<RecordingItem>,
    onItemClick: (RecordingItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Recordings",
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.White
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Newest",
                style = MaterialTheme.typography.titleMedium,
                color = SecondaryText,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (recordings.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Belum ada recording", color = SecondaryText)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(recordings) { item ->
                    RecordingListItem(
                        item = item,
                        onClick = { onItemClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
fun RecordingListItem(
    item: RecordingItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = PrimaryBlue,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = formatDate(item.createdAt),
                    color = SecondaryText
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row {
                    SmallChip(item.aktivitas)
                    Spacer(modifier = Modifier.width(8.dp))
                    SmallChip(item.postur)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatDuration(item.durationMs),
                    color = SecondaryText,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = SecondaryText
                )
            }
        }
    }
}

@Composable
fun SmallChip(text: String) {
    Box(
        modifier = Modifier
            .background(PrimaryBlueLight, RoundedCornerShape(30.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = PrimaryBlue,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun RecordingDetailScreen(
    item: RecordingItem,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onSensorClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Details",
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = PrimaryBlue
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.White
            )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = formatDate(item.createdAt),
                            color = SecondaryText,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = formatDuration(item.durationMs),
                            color = PrimaryText,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ActionIconButton("Rename", Icons.Default.Edit, onRename)
                            ActionIconButton("Export", Icons.Default.Share, onExport)
                            ActionIconButton("Delete", Icons.Default.Delete, onDelete)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Sensor Graph",
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (item.accelerometer) {
                item {
                    DetailRow(
                        title = "Accelerometer",
                        subtitle = "Klik untuk melihat grafik X, Y, Z dan Magnitude",
                        onClick = { onSensorClick("Accelerometer") }
                    )
                }
            }

            if (item.gyroscope) {
                item {
                    DetailRow(
                        title = "Gyroscope",
                        subtitle = "Klik untuk melihat grafik X, Y, Z dan Magnitude",
                        onClick = { onSensorClick("Gyroscope") }
                    )
                }
            }

            if (item.magnetometer) {
                item {
                    DetailRow(
                        title = "Magnetometer",
                        subtitle = "Klik untuk melihat grafik X, Y, Z dan Magnitude",
                        onClick = { onSensorClick("Magnetometer") }
                    )
                }
            }

            item {
                Text(
                    text = "Metadata",
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            item { DetailRow("File CSV", item.displayPath) }
            item { DetailRow("Nama", item.nama) }
            item { DetailRow("Umur", item.umur) }
            item { DetailRow("Aktivitas", item.aktivitas) }
            item { DetailRow("Postur", item.postur) }

            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }
}

@Composable
fun ActionIconButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(PrimaryBlueLight, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = PrimaryBlue,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            color = PrimaryBlue,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun DetailRow(
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable { onClick() }
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryText
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = subtitle,
                    color = SecondaryText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = SecondaryText
            )
        }
    }
}

@Composable
fun SensorGraphScreen(
    item: RecordingItem,
    sensorName: String,
    onBack: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    var graphMode by remember { mutableStateOf("Vector") }

    val allPoints = remember(item.uriString, sensorName) {
        readSensorGraphPoints(
            context = context,
            item = item,
            sensorName = sensorName
        )
    }

    val points = remember(allPoints) {
        downSampleGraphPoints(allPoints, 700)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = sensorName,
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = PrimaryBlue
                    )
                }
            },
            actions = {
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        tint = PrimaryBlue
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.White
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            if (allPoints.size > points.size) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PrimaryBlueLight)
                ) {
                    Text(
                        text = "Menampilkan sebagian titik data agar grafik tetap ringan. Total data: ${allPoints.size}",
                        color = PrimaryBlue,
                        modifier = Modifier.padding(14.dp),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PrimaryBlueLight, RoundedCornerShape(18.dp))
                    .padding(5.dp)
            ) {
                GraphModeButton(
                    text = "Vector",
                    selected = graphMode == "Vector",
                    modifier = Modifier.weight(1f),
                    onClick = { graphMode = "Vector" }
                )

                GraphModeButton(
                    text = "Magnitude",
                    selected = graphMode == "Magnitude",
                    modifier = Modifier.weight(1f),
                    onClick = { graphMode = "Magnitude" }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .background(Color.White, RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Data $sensorName belum tersedia di CSV",
                        color = SecondaryText
                    )
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        SensorLineChart(
                            points = points,
                            mode = graphMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        if (graphMode == "Vector") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                GraphLegend("X", Color(0xFF1565C0))
                                Spacer(modifier = Modifier.width(18.dp))
                                GraphLegend("Y", Color(0xFFFF8F00))
                                Spacer(modifier = Modifier.width(18.dp))
                                GraphLegend("Z", Color(0xFF2E7D32))
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                GraphLegend("Magnitude", PrimaryBlue)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InfoMiniCard(
                        title = "Titik Data",
                        value = allPoints.size.toString(),
                        modifier = Modifier.weight(1f)
                    )

                    InfoMiniCard(
                        title = "Durasi",
                        value = formatDuration(item.durationMs),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onShare,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryBlue,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Export CSV",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun GraphModeButton(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .background(
                color = if (selected) Color.White else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) PrimaryBlue else SecondaryText,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun GraphLegend(
    label: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(color, RoundedCornerShape(50))
        )

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = label,
            color = SecondaryText,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun InfoMiniCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                color = SecondaryText,
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = value,
                color = PrimaryText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SensorLineChart(
    points: List<SensorGraphPoint>,
    mode: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val leftPadding = 42f
        val rightPadding = 18f
        val topPadding = 24f
        val bottomPadding = 38f

        val chartWidth = width - leftPadding - rightPadding
        val chartHeight = height - topPadding - bottomPadding

        val maxSecond = (points.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)

        val values = if (mode == "Magnitude") {
            points.map {
                sqrt((it.x * it.x) + (it.y * it.y) + (it.z * it.z))
            }
        } else {
            points.flatMap { listOf(it.x, it.y, it.z) }
        }

        val minValue = values.minOrNull() ?: -1f
        val maxValue = values.maxOrNull() ?: 1f
        val range = if (maxValue - minValue == 0f) 1f else maxValue - minValue

        repeat(5) { i ->
            val y = topPadding + chartHeight * i / 4f

            drawLine(
                color = Color(0xFFE0E6EF),
                start = Offset(leftPadding, y),
                end = Offset(width - rightPadding, y),
                strokeWidth = 1.2f
            )
        }

        repeat(5) { i ->
            val x = leftPadding + chartWidth * i / 4f

            drawLine(
                color = Color(0xFFEEF2F7),
                start = Offset(x, topPadding),
                end = Offset(x, topPadding + chartHeight),
                strokeWidth = 1f
            )
        }

        drawLine(
            color = Color(0xFFCCD6E2),
            start = Offset(leftPadding, topPadding),
            end = Offset(leftPadding, topPadding + chartHeight),
            strokeWidth = 2f
        )

        drawLine(
            color = Color(0xFFCCD6E2),
            start = Offset(leftPadding, topPadding + chartHeight),
            end = Offset(width - rightPadding, topPadding + chartHeight),
            strokeWidth = 2f
        )

        fun mapX(second: Float): Float {
            return leftPadding + (second / maxSecond) * chartWidth
        }

        fun mapY(value: Float): Float {
            return topPadding + chartHeight - ((value - minValue) / range) * chartHeight
        }

        fun drawSeries(
            series: List<Float>,
            color: Color
        ) {
            if (series.size < 2) return

            val path = Path()

            series.forEachIndexed { index, value ->
                val point = points[index]
                val x = mapX(point.second)
                val y = mapY(value)

                if (index == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }

            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 3f)
            )
        }

        if (mode == "Magnitude") {
            val magnitude = points.map {
                sqrt((it.x * it.x) + (it.y * it.y) + (it.z * it.z))
            }

            drawSeries(
                series = magnitude,
                color = PrimaryBlue
            )
        } else {
            drawSeries(
                series = points.map { it.x },
                color = Color(0xFF1565C0)
            )

            drawSeries(
                series = points.map { it.y },
                color = Color(0xFFFF8F00)
            )

            drawSeries(
                series = points.map { it.z },
                color = Color(0xFF2E7D32)
            )
        }
    }
}

@Composable
fun SettingsScreen(onItemClick: (String) -> Unit = {}) {
    val settingItems = listOf(
        SettingItem(
            title = "Recording & Workflow",
            subtitle = "Pengaturan selama, saat selesai, dan setelah sesi recording.",
            icon = Icons.Default.Settings,
            onClick = { onItemClick("Recording & Workflow") }
        ),
        SettingItem(
            title = "Sensor Configuration",
            subtitle = "Pengaturan sensor yang digunakan saat recording.",
            icon = Icons.Default.List,
            onClick = { onItemClick("Sensor Configuration") }
        ),
        SettingItem(
            title = "Sampling Frequencies",
            subtitle = "Kontrol seberapa sering data sensor diambil.",
            icon = Icons.Default.Settings,
            onClick = { onItemClick("Sampling Frequencies") }
        ),
        SettingItem(
            title = "About",
            subtitle = "Informasi aplikasi dan versi.",
            icon = Icons.Default.Home,
            onClick = { onItemClick("About") }
        )
    )

    Column(modifier = Modifier.padding(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(3.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Settings",
                    color = PrimaryText,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(12.dp))

                settingItems.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { item.onClick() }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(PrimaryBlueLight, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = PrimaryText,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = item.subtitle,
                                color = SecondaryText,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = SecondaryText
                        )
                    }

                    if (index < settingItems.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color(0xFFEEF2F7))
                        )
                    }
                }
            }
        }
    }
}

//    Column(modifier = Modifier.padding(16.dp)) {
//        Card(
//            modifier = Modifier.fillMaxWidth(),
//            shape = RoundedCornerShape(20.dp),
//            colors = CardDefaults.cardColors(containerColor = Color.White),
//            elevation = CardDefaults.cardElevation(3.dp)
//        ) {
//            Column(modifier = Modifier.padding(18.dp)) {
//                Text(
//                    text = "Settings",
//                    color = PrimaryText,
//                    fontWeight = FontWeight.Bold,
//                    style = MaterialTheme.typography.titleLarge
//                )
//
//                Spacer(modifier = Modifier.height(12.dp))
//
//                settingItems.forEachIndexed { index, item ->
//                    Row(
//                        modifier = Modifier
//                            .fillMaxWidth()
//                            .clickable { item.onClick() }
//                            .padding(vertical = 12.dp),
//                        verticalAlignment = Alignment.CenterVertically
//                    ) {
//                        Box(
//                            modifier = Modifier
//                                .size(42.dp)
//                                .background(PrimaryBlueLight, RoundedCornerShape(12.dp)),
//                            contentAlignment = Alignment.Center
//                        ) {
//                            Icon(
//                                imageVector = item.icon,
//                                contentDescription = item.title,
//                                tint = PrimaryBlue,
//                                modifier = Modifier.size(22.dp)
//                            )
//                        }
//
//                        Spacer(modifier = Modifier.width(14.dp))
//
//                        Column(modifier = Modifier.weight(1f)) {
//                            Text(
//                                text = item.title,
//                                color = PrimaryText,
//                                fontWeight = FontWeight.Bold,
//                                style = MaterialTheme.typography.titleSmall
//                            )
//
//                            Spacer(modifier = Modifier.height(2.dp))
//
//                            Text(
//                                text = item.subtitle,
//                                color = SecondaryText,
//                                style = MaterialTheme.typography.bodySmall
//                            )
//                        }
//
//                        Icon(
//                            imageVector = Icons.Default.KeyboardArrowRight,
//                            contentDescription = null,
//                            tint = SecondaryText
//                        )
//                    }
//
//                    // Divider kecuali item terakhir
//                    if (index < settingItems.lastIndex) {
//                        Box(
//                            modifier = Modifier
//                                .fillMaxWidth()
//                                .height(1.dp)
//                                .background(Color(0xFFEEF2F7))
//                        )
//                    }
//                }
//            }
//        }
//    }
//}

@Composable
fun BottomNav(
    currentScreen: RootScreen,
    onScreenSelected: (RootScreen) -> Unit
) {
    NavigationBar(
        containerColor = Color.White
    ) {
        NavigationBarItem(
            selected = currentScreen == RootScreen.HOME,
            onClick = { onScreenSelected(RootScreen.HOME) },
            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
            label = { Text("Home") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlue,
                selectedTextColor = PrimaryBlue,
                indicatorColor = PrimaryBlueLight,
                unselectedIconColor = SecondaryText,
                unselectedTextColor = SecondaryText
            )
        )

        NavigationBarItem(
            selected = currentScreen == RootScreen.DATA,
            onClick = { onScreenSelected(RootScreen.DATA) },
            icon = { Icon(Icons.Default.List, contentDescription = "Data") },
            label = { Text("Data") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlue,
                selectedTextColor = PrimaryBlue,
                indicatorColor = PrimaryBlueLight,
                unselectedIconColor = SecondaryText,
                unselectedTextColor = SecondaryText
            )
        )

        NavigationBarItem(
            selected = currentScreen == RootScreen.SETTINGS,
            onClick = { onScreenSelected(RootScreen.SETTINGS) },
            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
            label = { Text("Settings") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlue,
                selectedTextColor = PrimaryBlue,
                indicatorColor = PrimaryBlueLight,
                unselectedIconColor = SecondaryText,
                unselectedTextColor = SecondaryText
            )
        )
    }
}

fun readSensorGraphPoints(
    context: Context,
    item: RecordingItem,
    sensorName: String
): List<SensorGraphPoint> {
    val result = mutableListOf<SensorGraphPoint>()

    try {
        val uri = Uri.parse(item.uriString)
        val inputStream = context.contentResolver.openInputStream(uri) ?: return emptyList()
        val reader = BufferedReader(InputStreamReader(inputStream))

        val lines = reader.readLines()
        reader.close()

        if (lines.size <= 1) return emptyList()

        val dataLines = lines.drop(1)

        val firstTime = dataLines
            .mapNotNull { line ->
                val columns = parseCsvLine(line)
                columns.getOrNull(1)?.toLongOrNull()
            }
            .minOrNull() ?: item.createdAt

        dataLines.forEach { line ->
            val columns = parseCsvLine(line)

            if (columns.size >= 17) {
                val recordedAtMs = columns[1].toLongOrNull() ?: return@forEach
                val secondsElapsed = columns[4].toFloatOrNull() ?: return@forEach
                val sensor = columns[13]
                val x = columns[14].toFloatOrNull() ?: return@forEach
                val y = columns[15].toFloatOrNull() ?: return@forEach
                val z = columns[16].toFloatOrNull() ?: return@forEach

                if (sensor == sensorName) {
                    result.add(
                        SensorGraphPoint(
                            second = ((recordedAtMs - firstTime).toFloat() / 1000f),
                            x = x,
                            y = y,
                            z = z
                        )
                    )
                }
            }
        }
    } catch (_: Exception) {
        return emptyList()
    }

    return result
}

fun downSampleGraphPoints(
    points: List<SensorGraphPoint>,
    maxPoints: Int
): List<SensorGraphPoint> {
    if (points.size <= maxPoints) return points

    val step = points.size.toFloat() / maxPoints.toFloat()
    val sampled = mutableListOf<SensorGraphPoint>()

    var index = 0f

    while (index < points.size) {
        sampled.add(points[index.toInt()])
        index += step
    }

    return sampled
}

fun parseCsvLine(line: String): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var insideQuotes = false
    var i = 0

    while (i < line.length) {
        val char = line[i]

        when {
            char == '"' -> {
                if (insideQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i++
                } else {
                    insideQuotes = !insideQuotes
                }
            }

            char == ',' && !insideQuotes -> {
                result.add(current.toString())
                current.clear()
            }

            else -> {
                current.append(char)
            }
        }

        i++
    }

    result.add(current.toString())

    return result
}

fun createSeparatedZipFromRecording(
    context: Context,
    item: RecordingItem
): Uri? {
    return try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return null
        }

        val sourceUri = Uri.parse(item.uriString)
        val inputStream = context.contentResolver.openInputStream(sourceUri) ?: return null
        val reader = BufferedReader(InputStreamReader(inputStream))

        val lines = reader.readLines()
        reader.close()

        if (lines.size <= 1) return null

        val dataLines = lines.drop(1)

        val firstTime = dataLines
            .mapNotNull { line ->
                val columns = parseCsvLine(line)
                columns.getOrNull(1)?.toLongOrNull()
            }
            .minOrNull() ?: item.createdAt

        val accelerometerCsv = StringBuilder()
        val gyroscopeCsv = StringBuilder()
        val magnetometerCsv = StringBuilder()
        val totalAccelerationCsv = StringBuilder()
        val metadataCsv = StringBuilder()

        val sensorHeader = "time,seconds_elapsed,x,y,z\n"
        val totalHeader = "time,seconds_elapsed,total_acceleration\n"

        accelerometerCsv.append(sensorHeader)
        gyroscopeCsv.append(sensorHeader)
        magnetometerCsv.append(sensorHeader)
        totalAccelerationCsv.append(totalHeader)

        metadataCsv.append("field,value\n")
        metadataCsv.append("title,${item.title}\n")
        metadataCsv.append("nama,${item.nama}\n")
        metadataCsv.append("umur,${item.umur}\n")
        metadataCsv.append("aktivitas,${item.aktivitas}\n")
        metadataCsv.append("postur,${item.postur}\n")
        metadataCsv.append("created_at,${formatDate(item.createdAt)}\n")
        metadataCsv.append("duration,${formatDuration(item.durationMs)}\n")
        metadataCsv.append("source_file,${item.displayPath}\n")

        dataLines.forEach { line ->
            val columns = parseCsvLine(line)

            if (columns.size >= 17) {
                val recordedAtMs = columns[1].toLongOrNull() ?: return@forEach
                val secondsElapsed = columns[4].toFloatOrNull() ?: return@forEach
                val sensor = columns[13].trim()
                val x = columns[14].toFloatOrNull() ?: return@forEach
                val y = columns[15].toFloatOrNull() ?: return@forEach
                val z = columns[16].toFloatOrNull() ?: return@forEach

                val row = buildString {
                    append(recordedAtMs)
                    append(",")
                    append(String.format(Locale.US, "%.6f", secondsElapsed))
                    append(",")
                    append(String.format(Locale.US, "%.6f", x))
                    append(",")
                    append(String.format(Locale.US, "%.6f", y))
                    append(",")
                    append(String.format(Locale.US, "%.6f", z))
                    append("\n")
                }

                when (sensor) {
                    "Accelerometer" -> {
                        accelerometerCsv.append(row)

                        val totalAcceleration = sqrt((x * x) + (y * y) + (z * z))

                        totalAccelerationCsv.append(recordedAtMs)
                        totalAccelerationCsv.append(",")
                        totalAccelerationCsv.append(String.format(Locale.US, "%.6f", secondsElapsed))
                        totalAccelerationCsv.append(",")
                        totalAccelerationCsv.append(String.format(Locale.US, "%.6f", totalAcceleration))
                        totalAccelerationCsv.append("\n")
                    }

                    "Gyroscope" -> {
                        gyroscopeCsv.append(row)
                    }

                    "Magnetometer" -> {
                        magnetometerCsv.append(row)
                    }
                }
            }
        }

        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val safeTitle = item.title.replace(Regex("[^A-Za-z0-9_\\-]"), "_")
        val zipFileName = "${safeTitle}_$timeStamp.zip"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, zipFileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/DataCollate/"
            )
        }

        val zipUri = context.contentResolver.insert(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            values
        ) ?: return null

        val outputStream = context.contentResolver.openOutputStream(zipUri, "w") ?: return null
        val zipOutputStream = ZipOutputStream(outputStream)

        fun addFileToZip(fileName: String, content: String) {
            zipOutputStream.putNextEntry(ZipEntry(fileName))
            zipOutputStream.write(content.toByteArray(Charsets.UTF_8))
            zipOutputStream.closeEntry()
        }

addFileToZip("ACCELEROMETER.csv", accelerometerCsv.toString())

        addFileToZip("GYROSCOPE.csv", gyroscopeCsv.toString())

        addFileToZip("MAGNETOMETER.csv", magnetometerCsv.toString())
        addFileToZip("TotalAcceleration.csv", totalAccelerationCsv.toString())
        addFileToZip("Metadata.csv", metadataCsv.toString())

        zipOutputStream.close()

        zipUri
    } catch (e: Exception) {
        null
    }
}

fun formatDate(timeMs: Long): String {
    return SimpleDateFormat("HH:mm MMM dd yyyy", Locale.getDefault()).format(Date(timeMs))
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return if (minutes > 0) {
        "$minutes minute${if (minutes > 1) "s" else ""}"
    } else {
        "$seconds.${(durationMs % 1000) / 100} seconds"
    }
}


@Composable
fun RecordingWorkflowScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settingsStore = remember { SettingsStore(context) }

    var autoStopEnabled by remember { mutableStateOf(settingsStore.autoStopEnabled) }
    var autoStopDuration by remember { mutableStateOf(settingsStore.autoStopDuration) }
    var autoFileName by remember { mutableStateOf(settingsStore.autoFileName) }
    var notifyOnFinish by remember { mutableStateOf(settingsStore.notifyOnFinish) }
    val saveFolder = "Downloads/DataCollate"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Recording & Workflow",
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryBlue)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Auto-Stop",
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-stop setelah durasi tertentu",
                                    color = PrimaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Recording berhenti otomatis sesuai waktu",
                                    color = SecondaryText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(
                                checked = autoStopEnabled,
                                onCheckedChange = { v ->
                                    autoStopEnabled = v
                                    settingsStore.autoStopEnabled = v
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = PrimaryBlue
                                )
                            )
                        }
                        if (autoStopEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Durasi (menit)",
                                color = SecondaryText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = autoStopDuration,
                                onValueChange = { v ->
                                    if (v.all { c -> c.isDigit() }) {
                                        autoStopDuration = v
                                        settingsStore.autoStopDuration = v
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                placeholder = { Text("Contoh: 5") }
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Nama File",
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Nama file otomatis",
                                    color = PrimaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Format: Nama_Aktivitas_Postur_Timestamp",
                                    color = SecondaryText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(
                                checked = autoFileName,
                                onCheckedChange = { v ->
                                    autoFileName = v
                                    settingsStore.autoFileName = v
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = PrimaryBlue
                                )
                            )
                        }
                        if (!autoFileName) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Nama file tidak bisa diubah manual saat ini.",
                                color = SecondaryText,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Notifikasi",
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Notifikasi saat recording selesai",
                                    color = PrimaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tampilkan notifikasi ketika file CSV tersimpan",
                                    color = SecondaryText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(
                                checked = notifyOnFinish,
                                onCheckedChange = { v ->
                                    notifyOnFinish = v
                                    settingsStore.notifyOnFinish = v
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = PrimaryBlue
                                )
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}
@Composable
fun SensorConfigScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settingsStore = remember { SettingsStore(context) }

    var accEnabled by remember { mutableStateOf(settingsStore.accEnabled) }
    var gyroEnabled by remember { mutableStateOf(settingsStore.gyroEnabled) }
    var magEnabled by remember { mutableStateOf(settingsStore.magEnabled) }

    var accUnit by remember { mutableStateOf(settingsStore.accUnit) }
    var gyroUnit by remember { mutableStateOf(settingsStore.gyroUnit) }
    var magUnit by remember { mutableStateOf(settingsStore.magUnit) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Sensor Configuration",
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryBlue)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // SENSOR AKTIF
            item {
                SensorConfigCard(title = "Sensor Aktif") {
                    listOf(
                        Triple("Accelerometer", accEnabled, { v: Boolean ->
                            accEnabled = v
                            settingsStore.accEnabled = v
                        }),
                        Triple("Gyroscope", gyroEnabled, { v: Boolean ->
                            gyroEnabled = v
                            settingsStore.gyroEnabled = v
                        }),
                        Triple("Magnetometer", magEnabled, { v: Boolean ->
                            magEnabled = v
                            settingsStore.magEnabled = v
                        })
                    ).forEachIndexed { index, (name, enabled, onChange) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = name,
                                color = PrimaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = enabled,
                                onCheckedChange = onChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = PrimaryBlue
                                )
                            )
                        }
                        if (index < 2) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color(0xFFEEF2F7))
                            )
                        }
                    }
                }
            }

            // UNIT PENGUKURAN
            item {
                SensorConfigCard(title = "Unit Pengukuran") {
                    listOf(
                        Triple("Accelerometer", listOf("m/s²", "g"), accUnit) to { v: String ->
                            accUnit = v
                            settingsStore.accUnit = v
                        },
                        Triple("Gyroscope", listOf("rad/s", "°/s"), gyroUnit) to { v: String ->
                            gyroUnit = v
                            settingsStore.gyroUnit = v
                        },
                        Triple("Magnetometer", listOf("µT", "mG"), magUnit) to { v: String ->
                            magUnit = v
                            settingsStore.magUnit = v
                        }
                    ).forEachIndexed { index, (triple, onChange) ->
                        val (name, units, currentUnit) = triple
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = name,
                                color = PrimaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                units.forEach { unit ->
                                    val selected = currentUnit == unit
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(
                                                color = if (selected) PrimaryBlue else PrimaryBlueLight,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onChange(unit) }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = unit,
                                            color = if (selected) Color.White else PrimaryBlue,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        if (index < 2) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color(0xFFEEF2F7))
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
fun SensorConfigCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                color = PrimaryText,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun SamplingFreqScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settingsStore = remember { SettingsStore(context) }

    var accHz by remember { mutableStateOf(settingsStore.accHz) }
    var gyroHz by remember { mutableStateOf(settingsStore.gyroHz) }
    var magHz by remember { mutableStateOf(settingsStore.magHz) }

    fun estimasiPerMenit(hz: String): String {
        val n = hz.toIntOrNull() ?: 0
        return "${n * 60} baris/menit"
    }

    fun isHighFreq(hz: String): Boolean {
        val n = hz.toIntOrNull() ?: 0
        return n > 100
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Sampling Frequencies",
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryBlue)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // INFO
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PrimaryBlueLight),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Tentang Frekuensi Sampling",
                            color = PrimaryBlue,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Frekuensi menentukan seberapa sering data sensor diambil per detik (Hz). Frekuensi lebih tinggi = data lebih detail, tapi baterai lebih boros.",
                            color = PrimaryBlue,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // ACCELEROMETER
            item {
                SamplingCard(
                    sensorName = "Accelerometer",
                    hz = accHz,
                    onHzChange = { v ->
                        if (v.all { it.isDigit() } && v.length <= 4) {
                            accHz = v
                            settingsStore.accHz = v
                        }
                    },
                    estimasi = estimasiPerMenit(accHz),
                    isHighFreq = isHighFreq(accHz)
                )
            }

            // GYROSCOPE
            item {
                SamplingCard(
                    sensorName = "Gyroscope",
                    hz = gyroHz,
                    onHzChange = { v ->
                        if (v.all { it.isDigit() } && v.length <= 4) {
                            gyroHz = v
                            settingsStore.gyroHz = v
                        }
                    },
                    estimasi = estimasiPerMenit(gyroHz),
                    isHighFreq = isHighFreq(gyroHz)
                )
            }

            // MAGNETOMETER
            item {
                SamplingCard(
                    sensorName = "Magnetometer",
                    hz = magHz,
                    onHzChange = { v ->
                        if (v.all { it.isDigit() } && v.length <= 4) {
                            magHz = v
                            settingsStore.magHz = v
                        }
                    },
                    estimasi = estimasiPerMenit(magHz),
                    isHighFreq = isHighFreq(magHz)
                )
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
fun SamplingCard(
    sensorName: String,
    hz: String,
    onHzChange: (String) -> Unit,
    estimasi: String,
    isHighFreq: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = sensorName,
                color = PrimaryText,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Frekuensi (Hz)",
                color = SecondaryText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = hz,
                onValueChange = onHzChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Contoh: 50") },
                suffix = { Text("Hz", color = SecondaryText) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Estimasi data per menit
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = PrimaryBlueLight),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Estimasi: $estimasi",
                        color = PrimaryBlue,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Peringatan baterai
            if (isHighFreq) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚠️",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Frekuensi tinggi (>100 Hz) dapat menguras baterai lebih cepat.",
                            color = Color(0xFFE65100),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "About",
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryBlue)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // HEADER APP
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = PrimaryBlue),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(
                                    Color.White.copy(alpha = 0.2f),
                                    RoundedCornerShape(20.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Sensor Data Logger",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Sistem Pengenalan Aktivitas Pengelasan",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .background(
                                    Color.White.copy(alpha = 0.2f),
                                    RoundedCornerShape(30.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Versi 1.0.0",
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // DESKRIPSI
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Deskripsi",
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Aplikasi ini dirancang untuk merekam dan menganalisis data sensor IMU (Accelerometer, Gyroscope, Magnetometer) pada aktivitas pengelasan. Data direkam dalam format CSV dan dapat diekspor untuk keperluan penelitian dan pengembangan model pengenalan aktivitas.",
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // DEVELOPER
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Developer",
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(PrimaryBlueLight, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "HT",
                                    color = PrimaryBlue,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = "HAR TIM",
                                    color = PrimaryText,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Human Activity Recognition Team",
                                    color = SecondaryText,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // TEKNOLOGI
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Teknologi",
                            color = PrimaryText,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        listOf(
                            "Kotlin" to "Bahasa pemrograman utama",
                            "Jetpack Compose" to "Framework UI modern Android",
                            "Android Sensor API" to "Akses data sensor IMU",
                            "MediaStore API" to "Penyimpanan file CSV"
                        ).forEachIndexed { index, (tech, desc) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(PrimaryBlue, RoundedCornerShape(50))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = tech,
                                        color = PrimaryText,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = desc,
                                        color = SecondaryText,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            if (index < 3) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(Color(0xFFEEF2F7))
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
fun PlaceholderSettingScreen(title: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        TopAppBar(
            title = {
                Text(text = title, color = PrimaryBlue, fontWeight = FontWeight.Bold)
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PrimaryBlue)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Halaman $title belum tersedia.", color = SecondaryText)
        }
    }
}

fun showRecordingFinishedNotification(context: Context, title: String) {
    val channelId = "recording_done_v2"  // ID baru, biar setting suara ke-apply

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val soundUri = android.media.RingtoneManager.getDefaultUri(
            android.media.RingtoneManager.TYPE_NOTIFICATION
        )
        val audioAttributes = android.media.AudioAttributes.Builder()
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
            .build()

        val channel = android.app.NotificationChannel(
            channelId,
            "Recording Selesai",
            android.app.NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi saat recording CSV selesai disimpan"
            setSound(soundUri, audioAttributes)
            enableVibration(true)
        }
        val manager = context.getSystemService(android.app.NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Recording Selesai")
        .setContentText("File '$title' berhasil disimpan ke Downloads/DataCollate")
        .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .build()

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    ) {
        androidx.core.app.NotificationManagerCompat.from(context).notify(1001, notification)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Request notifikasi permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1
            )
        }

        setContent {
            DATACOLLATETheme {
                MainScreen()
            }
        }
    }
}

