package androidx.compose.foundation.text
import androidx.compose.ui.text.input.ImeAction
interface KeyboardActionScope
class KeyboardOptions(imeAction: ImeAction = ImeAction.Default) { companion object { val Default = KeyboardOptions() } }
class KeyboardActions(val onDone: (KeyboardActionScope.() -> Unit)? = null, val onGo: (KeyboardActionScope.() -> Unit)? = null) { companion object { val Default = KeyboardActions() } }
