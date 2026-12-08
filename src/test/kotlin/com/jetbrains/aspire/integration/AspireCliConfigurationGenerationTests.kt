package com.jetbrains.aspire.integration

import com.intellij.execution.RunManager
import com.jetbrains.aspire.run.cli.AspireCliConfigurationType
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
@Solution("AspireTypeScriptAppHostSolution")
class AspireCliConfigurationGenerationTests : PerClassSolutionTestBase() {
    override val solutionApiFacade: SolutionApiFacade = object : RiderSolutionApiFacade() {
        override fun waitForSolution(params: OpenSolutionParams) {
            // This may sometimes take a long time on CI agents.
            params.projectModelReadyTimeout = params.projectModelReadyTimeout.multipliedBy(10L)

            return super.waitForSolution(params)
        }
    }

    @Test
    fun `An Aspire CLI run configuration should be generated for a TypeScript app host`() {
        waitForAspireCliConfiguration()

        executeWithGold(testGoldFile) { printStream ->
            dumpAspireCliRunConfigurations(project, printStream)
        }
    }

    private fun waitForAspireCliConfiguration() {
        val runManager = RunManager.getInstance(project)
        waitAndPump(Duration.ofSeconds(30), {
            runManager.allSettings.any { it.type.id == AspireCliConfigurationType.ID }
        }) { "The Aspire CLI run configuration wasn't generated" }
    }
}
