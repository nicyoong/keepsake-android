package com.keepsake.server.api.storage

import com.keepsake.server.domain.storage.DocumentVersion
import com.keepsake.server.domain.storage.StorageUsage
import com.keepsake.server.domain.storage.UploadPart
import com.keepsake.server.domain.storage.UploadSession
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID
