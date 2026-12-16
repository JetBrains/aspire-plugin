package com.jetbrains.aspire.rider.actions.dashboard

import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataSink
import com.intellij.openapi.actionSystem.DataSnapshot
import com.intellij.openapi.actionSystem.UiDataRule
import com.intellij.openapi.components.serviceIfCreated
import com.jetbrains.aspire.actions.ASPIRE_APP_HOST_DATA
import com.jetbrains.aspire.actions.ASPIRE_RESOURCE_DATA

/**
 * Adds the [ASPIRE_APP_HOST_DATA] and [ASPIRE_RESOURCE_DATA] values to a data context with a Rider project.
 *
 * The platform calls the rule for each data context snapshot, and the rule must be fast.
 * The rule adds a lazy value only if [AspireProjectActionDataMirror] has data.
 * [AspireProjectActionDataLookup] finds the project only when an action reads the value.
 */
internal class AspireProjectActionUiDataRule : UiDataRule {
    override fun uiDataSnapshot(sink: DataSink, snapshot: DataSnapshot) {
        val project = snapshot[CommonDataKeys.PROJECT] ?: return
        val mirror = project.serviceIfCreated<AspireProjectActionDataMirror>() ?: return
        val lookup = mirror.lookup ?: return

        if (lookup.hasAppHosts) {
            sink.lazyValue(ASPIRE_APP_HOST_DATA) { dataMap -> mirror.lookup?.findAppHost(dataMap) }
        }
        if (lookup.hasResources) {
            sink.lazyValue(ASPIRE_RESOURCE_DATA) { dataMap -> mirror.lookup?.findResource(dataMap) }
        }
    }
}
