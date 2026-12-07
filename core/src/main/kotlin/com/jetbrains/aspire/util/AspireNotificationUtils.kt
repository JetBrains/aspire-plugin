package com.jetbrains.aspire.util

import com.intellij.notification.Notification
import com.intellij.openapi.actionSystem.ActionManager

/**
 * Adds the action with [actionId] to the notification if the action is registered.
 *
 * Use it for actions from optional modules. For example, `core.frontend` isn't loaded in the backend product mode
 * (Remote Development), so its actions aren't registered there.
 */
internal fun Notification.addActionIfRegistered(actionId: String): Notification {
    val action = ActionManager.getInstance().getAction(actionId) ?: return this
    return addAction(action)
}
