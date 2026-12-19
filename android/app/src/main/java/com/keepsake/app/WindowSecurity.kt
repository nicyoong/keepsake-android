package com.keepsake.app

import android.view.Window
import android.view.WindowManager

/** Blocks screenshots, screen recording and thumbnails in the recent apps list. */
fun secureWindow(window: Window) {
    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
}
