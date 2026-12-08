package com.jetbrains.aspire.integration

import com.intellij.execution.RunManager
import com.jetbrains.aspire.rider.run.file.AspireFileConfiguration
import com.jetbrains.rdclient.util.idea.waitAndPump
import com.jetbrains.rider.test.OpenSolutionParams
import com.jetbrains.rider.test.annotations.Solution
import com.jetbrains.rider.test.annotations.TestSettings
import com.jetbrains.rider.test.enums.BuildTool
import com.jetbrains.rider.test.enums.sdk.SdkVersion
import com.jetbrains.rider.test.facades.solution.RiderSolutionApiFacade
import com.jetbrains.rider.test.facades.solution.SolutionApiFacade
import com.jetbrains.rider.test.framework.executeWithGold
import com.jetbrains.rider.test.junit5.base.PerClassSolutionTestBase
import com.jetbrains.rider.test.shared.constants.TeamCityTags
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.time.Duration

@TestSettings(sdkVersion = SdkVersion.AUTODETECT, buildTool = BuildTool.AUTODETECT)
@Tag(TeamCityTags.General.Season)
@Solution("AspireFileBasedSolution")
class AspireFileConfigurationGenerationTests : PerClassSolutionTestBase() {
    override val solutionApiFacade: SolutionApiFacade = object : RiderSolutionApiFacade() {
        override fun waitForSolution(params: OpenSolutionParams) {
            // This may sometimes take a long time on CI agents.
            params.projectModelReadyTimeout = params.projectModelReadyTimeout.multipliedBy(10L)

            return super.waitForSolution(params)
        }
    }

    @Test
    fun `A file-based run configuration should be generated for a single-file app host`() {
        waitForAspireFileConfiguration()

        executeWithGold(testGoldFile) { printStream ->
            dumpAspireFileRunConfigurations(project, printStream)
            printStream.println("---")
            dumpAspireCliRunConfigurations(project, printStream)
        }
    }

    private fun waitForAspireFileConfiguration() {
        val runManager = RunManager.getInstance(project)
        waitAndPump(Duration.ofSeconds(30), {
            runManager.allSettings.any { it.configuration is AspireFileConfiguration }
        }) { "The file-based Aspire run configuration wasn't generated" }
    }
}
