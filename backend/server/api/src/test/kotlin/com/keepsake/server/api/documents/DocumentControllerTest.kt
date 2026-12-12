package com.keepsake.server.api.documents

import com.keepsake.server.api.TestMvc

import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.PageResult
import com.keepsake.server.domain.documents.DocumentMetadata
import com.keepsake.server.domain.documents.DocumentService
import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.documents.ProcessingStatus
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
