package androidx.activity.result.contract
import androidx.activity.result.ActivityResult
abstract class ActivityResultContract<I, O>
class ActivityResultContracts {
    class RequestPermission : ActivityResultContract<String, Boolean>()
    class StartActivityForResult : ActivityResultContract<android.content.Intent, ActivityResult>()
    open class OpenDocument : ActivityResultContract<Array<String>, android.net.Uri?>()
}
