package com.jetbrains.aspire.unit.actions.dashboard

import com.intellij.openapi.actionSystem.DataKey
import com.intellij.openapi.actionSystem.DataMap

internal class TestDataMap(private val values: Map<out DataKey<*>, Any>) : DataMap {
    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> get(key: DataKey<T>): T? = values[key] as T?
}
