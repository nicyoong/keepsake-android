package com.keepsake.server.domain.account

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AccountServiceTest {
