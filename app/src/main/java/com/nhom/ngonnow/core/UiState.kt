package com.nhom.ngonnow.core

/** 3 trạng thái UI bắt buộc: Loading / Success / Error. */
sealed class UiState<out T> {
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

/** Bọc sự kiện chỉ hiện một lần (Toast/Snackbar) để không lặp lại khi xoay màn hình. */
class Event<out T>(private val content: T) {
    private var handled = false
    fun getIfNotHandled(): T? = if (handled) null else { handled = true; content }
}
