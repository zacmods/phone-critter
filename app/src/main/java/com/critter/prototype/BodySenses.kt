package com.critter.prototype

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sqrt

// The phone's hardware, translated into the critter's senses.

data class BatteryInfo(val level: Int, val plugged: Boolean)

private fun readBattery(intent: Intent?): BatteryInfo {
    if (intent == null) return BatteryInfo(level = 100, plugged = false)
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
    val percent = if (level >= 0 && scale > 0) level * 100 / scale else 100
    return BatteryInfo(level = percent, plugged = plugged)
}

/** Battery = appetite and energy. Charging = mealtime. Android tells us when it changes. */
@Composable
fun rememberBatteryInfo(): BatteryInfo {
    val context = LocalContext.current
    var info by remember {
        mutableStateOf(readBattery(context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))))
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                info = readBattery(intent)
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    return info
}

/**
 * Accelerometer = feeling itself being moved. Only listens while the critter is on screen,
 * and stops completely when the screen is off or the user is in another app. MotionReader
 * (MotionReading.kt) tells a bump from a swing from a walk.
 */
@Composable
fun MotionSense(enabled: Boolean, onMoved: (Moved) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnMoved by rememberUpdatedState(onMoved)

    DisposableEffect(enabled, lifecycleOwner) {
        if (!enabled) return@DisposableEffect onDispose { }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val reader = MotionReader()

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                reader.feed(sqrt(x * x + y * y + z * z), SystemClock.elapsedRealtime())?.let { currentOnMoved(it) }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> accelerometer?.let {
                    sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
                }
                Lifecycle.Event.ON_PAUSE -> sensorManager.unregisterListener(listener)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager.unregisterListener(listener)
        }
    }
}

/** Calls [onLeave] when the user leaves the critter's screen and [onReturn] with how long they were gone. */
@Composable
fun AwayTracker(onLeave: () -> Unit, onReturn: (awayMillis: Long) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnLeave by rememberUpdatedState(onLeave)
    val currentOnReturn by rememberUpdatedState(onReturn)

    DisposableEffect(lifecycleOwner) {
        var leftAt = 0L
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    leftAt = SystemClock.elapsedRealtime()
                    currentOnLeave()
                }
                Lifecycle.Event.ON_RESUME -> {
                    val away = if (leftAt == 0L) 0L else SystemClock.elapsedRealtime() - leftAt
                    currentOnReturn(away)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

/**
 * The current time, updated once a minute, and only while the critter is on screen.
 * It refreshes immediately whenever the user comes back.
 */
@Composable
fun rememberMinuteClock(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(60_000L - now % 60_000L + 50L)
            }
        }
    }
    return now
}

/**
 * Runs [block] only while the critter's screen is showing, and starts it over
 * whenever the user comes back or [key] changes. Nothing runs in the background.
 */
@Composable
fun WhileOnScreen(key: Any?, block: suspend CoroutineScope.() -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, key) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { block() }
    }
}
