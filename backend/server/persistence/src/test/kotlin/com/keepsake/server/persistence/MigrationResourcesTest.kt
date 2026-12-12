package com.keepsake.server.persistence

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * A database free guard for the migration file. The real execution test needs Docker;
 * this test catches a missing file, a missing table or a missing constraint early.
 */
