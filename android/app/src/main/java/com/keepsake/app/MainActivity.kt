package com.keepsake.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.keepsake.app.navigation.KeepsakeNavHost
import com.keepsake.app.navigation.LibraryRoute
import com.keepsake.app.navigation.TopDestination
import com.keepsake.core.reminders.ReminderIntents
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.feature.ingest.importer.SharedImportQueue
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sharedImports: SharedImportQueue

    private val openEventId = androidx.compose.runtime.mutableStateOf<String?>(null)
    private val openDocumentId = androidx.compose.runtime.mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        secureWindow(window)
        enableEdgeToEdge()
        sharedImports.offer(sharedUris(intent))
        readReminderIntent(intent)
        val start = if (sharedImports.hasPending()) LibraryRoute() else TopDestination.start.route
        setContent {
            KeepsakeTheme {
                KeepsakeNavHost(
                    modifier = Modifier.fillMaxSize(),
                    startDestination = start,
                    openEventId = openEventId.value,
                    openDocumentId = openDocumentId.value,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedImports.offer(sharedUris(intent))
        readReminderIntent(intent)
    }

    private fun readReminderIntent(intent: Intent?) {
        openEventId.value = intent?.getStringExtra(ReminderIntents.EXTRA_EVENT_ID)
        openDocumentId.value = intent?.getStringExtra(ReminderIntents.EXTRA_DOCUMENT_ID)
    }

    private fun sharedUris(intent: Intent?): List<String> = when (intent?.action) {
        Intent.ACTION_SEND ->
            listOfNotNull(intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
                .map(Uri::toString)
        Intent.ACTION_SEND_MULTIPLE ->
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                .orEmpty()
                .map(Uri::toString)
        else -> emptyList()
    }
}
