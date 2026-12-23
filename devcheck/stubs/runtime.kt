package androidx.compose.runtime
import kotlin.reflect.KProperty
import kotlinx.coroutines.CoroutineScope
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.TYPE, AnnotationTarget.TYPE_PARAMETER, AnnotationTarget.PROPERTY_GETTER)
annotation class Composable
interface State<out T> { val value: T }
interface MutableState<T> : State<T> { override var value: T }
interface MutableIntState : MutableState<Int>
interface MutableLongState : MutableState<Long>
fun <T> mutableStateOf(value: T): MutableState<T> = TODO()
fun mutableIntStateOf(value: Int): MutableIntState = TODO()
fun mutableLongStateOf(value: Long): MutableLongState = TODO()
operator fun <T> State<T>.getValue(thisObj: Any?, property: KProperty<*>): T = value
operator fun <T> MutableState<T>.setValue(thisObj: Any?, property: KProperty<*>, value: T) { this.value = value }
@Composable inline fun <T> remember(calculation: () -> T): T = calculation()
@Composable inline fun <T> remember(key1: Any?, calculation: () -> T): T = calculation()
@Composable fun LaunchedEffect(key1: Any?, block: suspend CoroutineScope.() -> Unit) {}
@Composable fun LaunchedEffect(key1: Any?, key2: Any?, block: suspend CoroutineScope.() -> Unit) {}
@Composable fun rememberCoroutineScope(): CoroutineScope = TODO()
class ProvidableCompositionLocal<T> { val current: T @Composable get() = TODO() }

interface MutableFloatState : MutableState<Float>
fun mutableFloatStateOf(value: Float): MutableFloatState = TODO()
@Composable fun <T> rememberUpdatedState(newValue: T): State<T> = TODO()
suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R = TODO()
@Composable inline fun <T> remember(key1: Any?, key2: Any?, calculation: () -> T): T = calculation()
@Composable inline fun <T> key(vararg keys: Any?, block: @Composable () -> T): T = block()
interface DisposableEffectResult
class DisposableEffectScope { inline fun onDispose(crossinline onDisposeEffect: () -> Unit): DisposableEffectResult = TODO() }
@Composable fun DisposableEffect(key1: Any?, effect: DisposableEffectScope.() -> DisposableEffectResult) {}
@Composable fun DisposableEffect(key1: Any?, key2: Any?, effect: DisposableEffectScope.() -> DisposableEffectResult) {}
@Composable fun <T> kotlinx.coroutines.flow.StateFlow<T>.collectAsState(): State<T> = TODO()
@Composable fun SideEffect(effect: () -> Unit) {}
@Composable inline fun <T> remember(key1: Any?, key2: Any?, key3: Any?, calculation: () -> T): T = calculation()
@Composable inline fun <T> remember(key1: Any?, key2: Any?, key3: Any?, key4: Any?, calculation: () -> T): T = calculation()
