package com.keepsake.feature.sync

import com.keepsake.core.network.CreateDownloadRequestDto
import com.keepsake.core.network.CreateUploadRequestDto
import com.keepsake.core.network.DocumentVersionDto
import com.keepsake.core.network.DownloadTicketDto
import com.keepsake.core.network.KeepsakeApi
import com.keepsake.core.network.StorageUsageDto
import com.keepsake.core.network.UploadPartResponseDto
import com.keepsake.core.network.UploadSessionDto
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
