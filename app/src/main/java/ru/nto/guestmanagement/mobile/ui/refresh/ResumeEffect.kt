package ru.nto.guestmanagement.mobile.ui.refresh

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Вызывает [onResume] при первом открытии экрана и при каждом возвращении на него, в том числе из фона.
 */
@Composable
fun ResumeEffect(onResume: () -> Unit) {
    val callback by rememberUpdatedState(onResume)
    LifecycleResumeEffect(Unit) {
        callback()
        onPauseOrDispose { }
    }
}
