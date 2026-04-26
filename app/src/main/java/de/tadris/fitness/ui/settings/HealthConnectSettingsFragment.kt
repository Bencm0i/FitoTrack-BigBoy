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

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import androidx.work.WorkInfo
import androidx.work.WorkManager
import de.tadris.fitness.R
import de.tadris.fitness.healthconnect.HealthConnectManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class HealthConnectSettingsFragment : FitoTrackSettingFragment() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var requestPermissionLauncher: ActivityResultLauncher<Set<String>>

    private var enabledPref: SwitchPreferenceCompat? = null
    private var exportAllPref: Preference? = null
    private var manageDataPref: Preference? = null
    private var androidSettingsPref: Preference? = null
    private var disableNoticePref: Preference? = null
    private var syncStatusPref: Preference? = null

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_health_connect, rootKey)

        enabledPref = findPreference(HealthConnectManager.KEY_ENABLED)
        exportAllPref = findPreference("healthConnectExportAll")
        manageDataPref = findPreference("healthConnectManageData")
        androidSettingsPref = findPreference("healthConnectAndroidSettings")
        disableNoticePref = findPreference("healthConnectDisableNotice")
        syncStatusPref = findPreference(HealthConnectManager.KEY_SYNC_STATUS)

        requestPermissionLauncher = registerForActivityResult(
            PermissionController.createRequestPermissionResultContract()
        ) { grantedPermissions ->
            onPermissionsResult(grantedPermissions)
        }

        setupEnableSwitch()
        setupExportAll()
        setupManageDataLink()
        setupAndroidSettingsLink()
        refreshPermissionsAndUi()
    }

    override fun onViewCreated(view: android.view.View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        WorkManager.getInstance(requireContext())
            .getWorkInfosByTagLiveData(HealthConnectManager.WORK_TAG)
            .observe(viewLifecycleOwner) { workInfos ->
                val running = workInfos?.firstOrNull { it.state == WorkInfo.State.RUNNING }
                val progress = running?.progress?.getString(HealthConnectManager.PROGRESS)
                if (progress != null) {
                    updateStatus(progress)
                } else {
                    updateStatus(HealthConnectManager.getStatus(requireContext()))
                }
            }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionsAndUi()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun getTitle(): String = getString(R.string.healthConnect)

    private fun setupEnableSwitch() {
        enabledPref?.setOnPreferenceChangeListener { _, newValue ->
            if (newValue == true) {
                requestEnablePermissions()
                false
            } else {
                HealthConnectManager.setEnabled(requireContext(), false)
                updateUi(false)
                true
            }
        }
    }

    private fun setupExportAll() {
        exportAllPref?.setOnPreferenceClickListener {
            if (!HealthConnectManager.isEnabled(requireContext())) {
                requestEnablePermissions()
                return@setOnPreferenceClickListener true
            }
            HealthConnectManager.enqueueExportAll(requireContext())
            Toast.makeText(requireContext(), R.string.healthConnectExportQueued, Toast.LENGTH_SHORT).show()
            true
        }
    }

    private fun setupManageDataLink() {
        manageDataPref?.setOnPreferenceClickListener {
            try {
                val intent = HealthConnectClient.getHealthConnectManageDataIntent(requireContext())
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT)
                startActivity(intent)
            } catch (e: Exception) {
                showSettingsOpenError()
            }
            true
        }
    }

    private fun setupAndroidSettingsLink() {
        androidSettingsPref?.setOnPreferenceClickListener {
            try {
                val intent = if (Build.VERSION.SDK_INT < 34) {
                    Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS")
                } else {
                    Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
                }
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT)
                startActivity(intent)
            } catch (e: Exception) {
                showSettingsOpenError()
            }
            true
        }
    }

    private fun requestEnablePermissions() {
        val statusMessage = HealthConnectManager.sdkStatusMessage(requireContext())
        if (statusMessage != null) {
            updateStatus(statusMessage)
            return
        }
        requestPermissionLauncher.launch(HealthConnectManager.getRequiredPermissions())
    }

    private fun onPermissionsResult(grantedPermissions: Set<String>) {
        HealthConnectManager.saveGrantedPermissions(requireContext(), grantedPermissions)
        val enabled = HealthConnectManager.hasCorePermission(grantedPermissions)
        HealthConnectManager.setEnabled(requireContext(), enabled)
        updateUi(enabled)

        val message = if (enabled) R.string.healthConnectEnabled else R.string.healthConnectPermissionDenied
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }

    private fun refreshPermissionsAndUi() {
        scope.launch {
            val enabledInPrefs = HealthConnectManager.isEnabled(requireContext())
            val client = HealthConnectManager.client(requireContext())
            if (client == null) {
                updateUi(false)
                HealthConnectManager.sdkStatusMessage(requireContext())?.let(::updateStatus)
                return@launch
            }

            val grantedPermissions = try {
                client.permissionController.getGrantedPermissions()
            } catch (e: Exception) {
                updateUi(false)
                return@launch
            }

            HealthConnectManager.saveGrantedPermissions(requireContext(), grantedPermissions)
            val enabled = enabledInPrefs && HealthConnectManager.hasCorePermission(grantedPermissions)
            if (enabledInPrefs && !enabled) {
                HealthConnectManager.setEnabled(requireContext(), false)
            }
            updateUi(enabled)
        }
    }

    private fun updateUi(enabled: Boolean) {
        enabledPref?.isChecked = enabled
        exportAllPref?.isEnabled = enabled
        disableNoticePref?.isVisible = enabled
        updateStatus(HealthConnectManager.getStatus(requireContext()))
    }

    private fun updateStatus(status: String) {
        syncStatusPref?.summary = status
        syncStatusPref?.isVisible = HealthConnectManager.isEnabled(requireContext()) || status.isNotBlank()
    }

    private fun showSettingsOpenError() {
        updateStatus(getString(R.string.healthConnectSettingsOpenError))
        Toast.makeText(requireContext(), R.string.healthConnectSettingsOpenError, Toast.LENGTH_LONG).show()
    }
}
