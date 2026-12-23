package androidx.compose.foundation.pager
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
interface PagerScope
abstract class PagerState { val currentPage: Int get() = 0; abstract val pageCount: Int }
@Composable fun rememberPagerState(initialPage: Int = 0, initialPageOffsetFraction: Float = 0f, pageCount: () -> Int): PagerState = TODO()
@Composable fun HorizontalPager(state: PagerState, modifier: Modifier = Modifier, userScrollEnabled: Boolean = true, key: ((index: Int) -> Any)? = null, pageContent: @Composable PagerScope.(page: Int) -> Unit) {}
