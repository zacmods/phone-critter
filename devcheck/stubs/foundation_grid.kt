package androidx.compose.foundation.lazy.grid
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
interface GridCells { class Adaptive(minSize: Dp) : GridCells; class Fixed(count: Int) : GridCells }
interface LazyGridScope
interface LazyGridItemScope
@Composable fun LazyVerticalGrid(columns: GridCells, modifier: Modifier = Modifier, verticalArrangement: Arrangement.Vertical = Arrangement.Top, horizontalArrangement: Arrangement.Horizontal = Arrangement.Start, content: LazyGridScope.() -> Unit) {}
inline fun <T> LazyGridScope.items(items: List<T>, noinline key: ((item: T) -> Any)? = null, crossinline itemContent: @Composable LazyGridItemScope.(item: T) -> Unit) {}
