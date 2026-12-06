package io.snakeorcamel.agentterminal;

import com.intellij.notification.*;
import com.intellij.openapi.project.Project;

final class AgentNotifications {
    private AgentNotifications() {}

    static Notification show(Project project, String message) {
        Notification notification = NotificationGroupManager.getInstance()
                .getNotificationGroup("SnakeOrCamel Agent Terminal")
                .createNotification("Agent Terminal", message, NotificationType.INFORMATION);
        notification.notify(project);
        return notification;
    }
}
