package com.jetbrains.aspire.cli

import com.intellij.ide.BrowserUtil
import com.intellij.notification.Notification
import com.intellij.notification.NotificationAction
import com.intellij.notification.NotificationType
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.StringUtil
import com.jetbrains.aspire.AspireCoreBundle
import com.jetbrains.aspire.util.addActionIfRegistered

internal object AspireCliNotifications {
    private const val NOTIFICATION_GROUP = "Aspire"
    private const val INSTALL_URL = "https://aspire.dev/get-started/install-cli/"
    private const val SETTINGS_ACTION_ID = "Aspire.Settings"
    private const val INSTALL_ACTION_ID = "Aspire.InstallCli"

    /**
     * Notifies that the Aspire CLI could not be found and offers to configure its path, read the installation guide,
     * or install it.
     */
    fun notifyCliNotFound(project: Project) {
        Notification(
            NOTIFICATION_GROUP,
            AspireCoreBundle.message("notification.aspire.cli.not.installed.title"),
            AspireCoreBundle.message("notification.aspire.cli.not.installed.content"),
            NotificationType.WARNING,
        )
            .addActionIfRegistered(SETTINGS_ACTION_ID)
            .addAction(
                NotificationAction.createSimple(AspireCoreBundle.message("notification.aspire.cli.how.to.install.action")) {
                    BrowserUtil.browse(INSTALL_URL)
                }
            )
            .addActionIfRegistered(INSTALL_ACTION_ID)
            .notify(project)
    }

    /**
     * Notifies that the configured Aspire CLI path is invalid and offers to change it in the settings.
     */
    fun notifyInvalidCliPath(project: Project, e: AspireCliInvalidPathException) {
        Notification(
            NOTIFICATION_GROUP,
            AspireCoreBundle.message("notification.aspire.cli.invalid.path.title"),
            AspireCoreBundle.message("aspire.cli.invalid.path", StringUtil.escapeXmlEntities(e.configuredPath)),
            NotificationType.WARNING,
        )
            .addActionIfRegistered(SETTINGS_ACTION_ID)
            .notify(project)
    }
}
