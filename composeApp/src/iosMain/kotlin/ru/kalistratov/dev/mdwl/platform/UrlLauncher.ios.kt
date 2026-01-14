package ru.kalistratov.dev.mdwl.platform

import platform.UIKit.UIApplication
import platform.Foundation.NSURL

/**
 * iOS реализация открытия URL в браузере.
 */
actual fun openUrl(url: String) {
    val nsUrl = NSURL.URLWithString(url)
    if (nsUrl != null) {
        UIApplication.sharedApplication.openURL(nsUrl)
    }
}

