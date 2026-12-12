package com.keepsake.server.persistence

import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.context.annotation.Configuration
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/**
 * JPA lives only in this module. Schema creation stays with Flyway, so Hibernate is
 * configured for validation and never for automatic updates.
 */
@Configuration(proxyBeanMethods = false)
@EntityScan("com.keepsake.server.persistence")
@EnableJpaRepositories("com.keepsake.server.persistence")
class PersistenceConfig
