package com.aayush.tracevoid

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Root [Application] entry point for TraceVoid, initializing Dagger Hilt's dependency graph.
 */
@HiltAndroidApp
class TraceVoidApp : Application()
