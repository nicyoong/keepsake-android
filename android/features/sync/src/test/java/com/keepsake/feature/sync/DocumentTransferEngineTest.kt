package com.keepsake.feature.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.DocumentEntity
import com.keepsake.core.network.DocumentVersionDto
import com.keepsake.core.network.DownloadTicketDto
import com.keepsake.core.network.StorageUsageDto
import com.keepsake.core.network.UploadPartResponseDto
import com.keepsake.core.network.UploadSessionDto
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.security.MessageDigest
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class DocumentTransferEngineTest {

    private lateinit var db: AppDatabase
    private lateinit var root: File
    private lateinit var remote: FakeRemote
    private lateinit var engine: DocumentTransferEngine

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java,
        ).build()
        root = Files.createTempDirectory("keepsake-transfer").toFile()
        remote = FakeRemote()
        engine = DocumentTransferEngine(db, remote, TransferFileStore(root))
    }

    @After
    fun tearDown() {
        db.close()
        root.deleteRecursively()
    }
