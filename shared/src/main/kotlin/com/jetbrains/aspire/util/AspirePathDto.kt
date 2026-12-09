package com.jetbrains.aspire.util

import com.intellij.platform.eel.EelDescriptor
import com.intellij.platform.eel.path.EelPath
import com.intellij.platform.eel.provider.asEelPath
import com.intellij.platform.eel.provider.asNioPath
import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus
import java.nio.file.Path

/**
 * A path that can be transferred between the frontend and the backend.
 *
 * The path is stored as an [EelPath], so it stays valid in the environment where it was created.
 * The receiving side restores it as a NIO path with the [EelDescriptor] of that environment.
 */
@Suppress("UnstableApiUsage")
@ApiStatus.Internal
@Serializable
@JvmInline
value class AspirePathDto private constructor(private val eelPath: String) {
    fun toNioPath(eelDescriptor: EelDescriptor): Path =
        EelPath.parse(eelPath, eelDescriptor).asNioPath()

    override fun toString(): String = eelPath

    companion object {
        fun create(path: Path): AspirePathDto = create(path.asEelPath())

        fun create(path: EelPath): AspirePathDto = AspirePathDto(path.toString())
    }
}
