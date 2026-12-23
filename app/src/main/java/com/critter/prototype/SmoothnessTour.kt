package com.critter.prototype

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * The smoothness tour (Controls → For testing, 0.27.5): every body in turn on the home screen, about 30 seconds
 * each while it's about, measured apart from everyday use. Until now the readout only saw whichever bodies the
 * owner happened to choose. The owner's own body choice isn't changed: the home screen shows the tour's body
 * while it runs (CritterBrain.shownForm). The screen is kept on, and the critter is called over now and then
 * so it stays about rather than wandering off.
 */
object SmoothnessTour {
    val bodies: List<Form> = Form.entries.filter { it != Form.Classic }

    /** Seconds each body is seen about, and the most to wait for that (if it keeps going away or the face is up). */
    const val SECONDS = 30
    const val MOST_SECONDS = 75

    /** Which body it's on; -1 when it isn't running. */
    var index by mutableIntStateOf(-1)
        private set

    /** It ran to the end, and the banner hasn't been dismissed yet. */
    var finished by mutableStateOf(false)

    val running: Boolean get() = index >= 0
    val form: Form? get() = bodies.getOrNull(index)

    /** About how long the whole tour takes, in minutes. */
    val minutes: Int get() = (bodies.size * (SECONDS + 3) + 59) / 60

    fun start(context: Context) {
        ReadoutKeeper.tourStarted(context)
        ReadoutKeeper.touring = true
        finished = false
        index = 0
    }

    fun stop(context: Context, done: Boolean = false) {
        ReadoutKeeper.touring = false
        ReadoutKeeper.tourEnded(context)
        index = -1
        finished = done
    }

    internal fun next(context: Context) {
        if (index + 1 >= bodies.size) stop(context, done = true) else index++
    }
}

/** Runs the tour's clock while the home screen is up, and shows its banner. Put it over the roaming critter. */
@Composable
fun TourDriver() {
    val context = LocalContext.current
    val view = LocalView.current
    val form = SmoothnessTour.form
    if (form != null) {
        DisposableEffect(Unit) {
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = false }
        }
        WhileOnScreen(key = form) {
            val began = SystemClock.elapsedRealtime()
            var called = 0L
            while (true) {
                delay(1_000L)
                val now = SystemClock.elapsedRealtime()
                // Called over every 8 seconds, so it stays about rather than leaving for a while.
                if (now - called > 8_000L) {
                    RoamRequests.calls++
                    called = now
                }
                ReadoutKeeper.refresh(context)
                val seen = ReadoutKeeper.tourNs(form.label)
                if (seen >= SmoothnessTour.SECONDS * 1_000_000_000L || now - began > SmoothnessTour.MOST_SECONDS * 1_000L) {
                    SmoothnessTour.next(context)
                    break
                }
            }
        }
    }
    if (form == null && !SmoothnessTour.finished) return
    Box(Modifier.fillMaxSize().systemBarsPadding().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
        Surface(shape = RoundedCornerShape(20.dp), tonalElevation = 4.dp) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(start = 14.dp, end = 4.dp),
            ) {
                if (form != null) {
                    Text(
                        "Smoothness tour: ${form.label}, ${SmoothnessTour.index + 1} of ${SmoothnessTour.bodies.size}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = { SmoothnessTour.stop(context) }) { Text("Stop") }
                } else {
                    Text("Tour done: the results are on Controls → For testing.", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { SmoothnessTour.finished = false }) { Text("OK") }
                }
            }
        }
    }
}
