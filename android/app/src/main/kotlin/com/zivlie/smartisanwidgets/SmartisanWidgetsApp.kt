package com.zivlie.smartisanwidgets

import android.app.Application
import android.webkit.WebView

class SmartisanWidgetsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Required before the first WebView instance is created so offscreen draw(canvas)
        // renders the complete document rather than only the visible window clip.
        WebView.enableSlowWholeDocumentDraw()
    }
}
