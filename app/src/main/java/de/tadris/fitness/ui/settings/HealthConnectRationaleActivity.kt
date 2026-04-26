/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
 *
 * This file is part of FitoTrack
 *
 * FitoTrack is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 */

package de.tadris.fitness.ui.settings

import android.os.Bundle
import android.view.ViewGroup
import android.widget.ScrollView
import android.widget.TextView
import de.tadris.fitness.R
import de.tadris.fitness.ui.FitoTrackActivity

class HealthConnectRationaleActivity : FitoTrackActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupActionBar()
        title = getString(R.string.healthConnectRationaleTitle)

        val padding = (24 * resources.displayMetrics.density).toInt()
        val textView = TextView(this).apply {
            text = getString(R.string.healthConnectRationaleMessage)
            textSize = 16f
            setPadding(padding, padding, padding, padding)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        setContentView(ScrollView(this).apply { addView(textView) })
    }
}
