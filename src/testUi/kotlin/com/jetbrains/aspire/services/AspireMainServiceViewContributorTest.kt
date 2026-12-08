package com.jetbrains.aspire.services

import com.intellij.driver.sdk.ui.components.common.ideFrame
import com.intellij.driver.sdk.ui.components.common.toolwindows.servicesToolWindow
import com.intellij.driver.sdk.ui.should
import com.jetbrains.aspire.DEFAULT_ASPIRE_APP_HOST
import com.jetbrains.aspire.openServicesToolWindow
import com.jetbrains.aspire.runRiderWithSolution
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.time.Duration.Companion.minutes

internal class AspireMainServiceViewContributorTest {
    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `opening default aspire solution shows app host node in services`() {
        runRiderWithSolution("aspireServicesShowAppHost", tempDir) {
            openServicesToolWindow()

            ideFrame {
                servicesToolWindow {
                    servicesTree.should(
                        message = "AppHost node '$DEFAULT_ASPIRE_APP_HOST' should appear under 'Aspire' in Services",
                        timeout = 2.minutes,
                        errorMessage = { "Services tree:\n" + servicesTree.collectExpandedPathsAsStrings().joinToString("\n") }
                    ) {
                        expandAll()
                        collectExpandedPaths().any { it.path.takeLast(2) == listOf("Aspire", DEFAULT_ASPIRE_APP_HOST) }
                    }
                }
            }
        }
    }
}
