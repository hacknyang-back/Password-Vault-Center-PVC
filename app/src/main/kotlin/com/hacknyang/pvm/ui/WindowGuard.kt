package com.hacknyang.pvm.ui

import android.os.Build
import android.view.Window
import android.view.WindowManager

/**
 * Every window of this app: no screenshots or recordings, and no other app's window over it. From
 * Android 12 the system hides such windows while this one is on screen; before that, taps that
 * come through one are thrown away.
 */
fun Window.guardContents() {
    setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setHideOverlayWindows(true) else decorView.filterTouchesWhenObscured = true
}
