package com.hust.hanpath.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Chữ mà ViewModel muốn hiện lên màn hình.
 *
 * ViewModel không giữ Context nên không gọi được getString(). Thay vào đó nó trả về
 * mã chuỗi (R.string.xxx) kèm tham số, và giao diện đổi thành chữ bằng [asString].
 * Nhờ vậy mọi chữ vẫn nằm trong res/values/strings.xml (Bài 4–5) và unit test so sánh được mã chuỗi.
 */
sealed interface UiText {
    /** Chữ lấy từ dữ liệu (tên bài, nghĩa của từ...), không cần dịch. */
    data class Raw(val value: String) : UiText

    /** Chữ lấy từ strings.xml. */
    data class Res(@param:StringRes val id: Int, val args: List<Any>) : UiText {
        constructor(@StringRes id: Int, vararg args: Any) : this(id, args.toList())
    }
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Raw -> value
    is UiText.Res -> stringResource(id, *args.toTypedArray())
}
