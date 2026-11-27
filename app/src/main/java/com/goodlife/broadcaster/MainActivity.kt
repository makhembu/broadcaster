package com.goodlife.broadcaster

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.goodlife.broadcaster.ui.BroadcasterScreen
import com.goodlife.broadcaster.ui.BroadcasterViewModel
import com.goodlife.broadcaster.ui.theme.GoodlifeBroadcasterTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BroadcasterViewModel by viewModels()

    // SAF Picker: Multiple audio files
    private val pickFilesLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (!uris.isNullOrEmpty()) {
            viewModel.addAudioFiles(uris)
        }
    }

    // SAF Picker: Entire music directory tree
    private val pickFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.addFolder(treeUri)
        }
    }

    // Permission launcher for Android 13+ notification permission
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        checkPermissions()

        setContent {
            GoodlifeBroadcasterTheme {
                BroadcasterScreen(
                    viewModel = viewModel,
                    onPickFiles = {
                        pickFilesLauncher.launch(
                            arrayOf(
                                "audio/*",
                                "audio/mpeg",
                                "audio/mp3",
                                "audio/aac",
                                "audio/x-m4a",
                                "audio/flac",
                                "audio/wav",
                                "audio/ogg"
                            )
                        )
                    },
                    onPickFolder = {
                        pickFolderLauncher.launch(null)
                    },
                    onShareProfileJson = { jsonString ->
                        shareProfile(jsonString)
                    }
                )
            }
        }
    }

    private fun checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun shareProfile(profileJson: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, profileJson)
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Share Radio Station Profile")
        startActivity(shareIntent)
    }
}
