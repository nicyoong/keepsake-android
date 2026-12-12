package com.keepsake.server.api.events

import com.keepsake.server.api.TestMvc

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.domain.events.EventCategory
import com.keepsake.server.domain.events.EventRecord
import com.keepsake.server.domain.events.EventService
import io.mockk.every
import io.mockk.mockk
