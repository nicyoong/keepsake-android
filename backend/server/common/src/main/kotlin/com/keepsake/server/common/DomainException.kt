package com.keepsake.server.common

/**
 * A business failure that the API maps to a stable error code and HTTP status.
 * The message is safe to show to a client; it never contains SQL or stack details.
 */
open class DomainException(
    val code: String,
    override val message: String,
    val status: Int,
) : RuntimeException(message)

class BadRequestException(code: String, message: String) : DomainException(code, message, 400)

class UnauthorizedException(code: String, message: String) : DomainException(code, message, 401)

class ForbiddenException(code: String, message: String) : DomainException(code, message, 403)

class NotFoundException(code: String, message: String) : DomainException(code, message, 404)

class ConflictException(code: String, message: String) : DomainException(code, message, 409)

class RateLimitedException(code: String, message: String) : DomainException(code, message, 429)

class ServiceUnavailableException(code: String, message: String) : DomainException(code, message, 503)
