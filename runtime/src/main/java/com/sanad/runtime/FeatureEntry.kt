package com.sanad.runtime

import android.content.Context
import androidx.compose.runtime.Composable

interface FeatureEntry {
    val apiVersion: Int
    fun validate(context: Context)
    @Composable fun Content(context: Context)
}
