package com.keepsake.server.api.automation

import com.keepsake.server.api.userId
import com.keepsake.server.domain.automation.AutomationService
import com.keepsake.server.domain.automation.completeReminder
import com.keepsake.server.domain.automation.dismissNotification
import com.keepsake.server.domain.automation.dismissReminder
import com.keepsake.server.domain.automation.listNotifications
import com.keepsake.server.domain.automation.listReminders
import com.keepsake.server.domain.automation.markNotificationRead
import com.keepsake.server.domain.automation.snoozeReminder
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/automation")
@Tag(name = "Automation")
class AutomationReminderController(private val service: AutomationService) {
    @GetMapping("/reminders")
    fun reminders(authentication: Authentication) = service.listReminders(authentication.userId())

    @PostMapping("/reminders/{id}/complete")
    fun complete(authentication: Authentication, @PathVariable id: String) =
        service.completeReminder(authentication.userId(), id)

    @PostMapping("/reminders/{id}/dismiss")
    fun dismiss(authentication: Authentication, @PathVariable id: String) =
        service.dismissReminder(authentication.userId(), id)

    @PostMapping("/reminders/{id}/snooze")
    fun snooze(authentication: Authentication, @PathVariable id: String, @RequestBody request: SnoozeRequest) =
        service.snoozeReminder(authentication.userId(), id, request.until)

    @GetMapping("/notifications")
    fun notifications(authentication: Authentication) = service.listNotifications(authentication.userId())

    @PostMapping("/notifications/{id}/read")
    fun read(authentication: Authentication, @PathVariable id: String) =
        service.markNotificationRead(authentication.userId(), id)

    @PostMapping("/notifications/{id}/dismiss")
    fun dismissNotification(authentication: Authentication, @PathVariable id: String) =
        service.dismissNotification(authentication.userId(), id)
}
