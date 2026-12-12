package com.keepsake.server.api.auth

import com.keepsake.server.api.TestMvc

import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.UnauthorizedException
import com.keepsake.server.domain.account.AccountStatus
import com.keepsake.server.domain.account.User
import com.keepsake.server.security.AuthResult
import com.keepsake.server.security.AuthService
import io.mockk.every
import io.mockk.mockk
