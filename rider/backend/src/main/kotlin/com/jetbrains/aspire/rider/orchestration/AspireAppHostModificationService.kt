@file:Suppress("UnstableApiUsage")

package com.jetbrains.aspire.rider.orchestration

import VerboseIndentingLogger
import com.intellij.openapi.application.readAndEdtWriteAction
import com.intellij.openapi.command.writeCommandAction
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.debug
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.editor.Document
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.openapi.vfs.findDocument
import com.intellij.openapi.vfs.findPsiFile
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiFile
import com.intellij.workspaceModel.ide.toPath
import com.jetbrains.aspire.rider.AspireRiderBundle
import com.jetbrains.aspire.rider.util.getProjectType
import com.jetbrains.rider.languages.fileTypes.csharp.kotoparser.PsiTreeWalker
import com.jetbrains.rider.languages.fileTypes.csharp.kotoparser.RiderTextContent
import com.jetbrains.rider.languages.fileTypes.csharp.kotoparser.lexer.CSharpTokenType
import com.jetbrains.rider.languages.fileTypes.csharp.kotoparser.session.CsIndentingNaiveRulesSet
import com.jetbrains.rider.languages.fileTypes.csharp.kotoparser.session.RiderIndentingEditorSettings
import com.jetbrains.rider.languages.fileTypes.csharp.kotoparser.session.calculateCsIndent
import com.jetbrains.rider.languages.fileTypes.csharp.lexer.CSharpLexer
import com.jetbrains.rider.projectView.workspace.ProjectModelEntity
import java.nio.file.Path
import kotlin.io.path.exists

@Service(Service.Level.PROJECT)
internal class AspireAppHostModificationService(private val project: Project) {
    companion object {
        fun getInstance(project: Project): AspireAppHostModificationService = project.service()
        private val LOG = logger<AspireAppHostModificationService>()

        private const val APP_HOST_FILE = "AppHost.cs"
        private const val PROGRAM_FILE = "Program.cs"
        private val PROJECT_REGISTRATION = Regex("""\.\s*(?:AddDotnetProject|AddProject|AddAzureFunctionsProject|AddMauiProject)\s*[(<]""")
        private val CREATE_BUILDER = Regex("""\.\s*CreateBuilder\s*\(""")
    }

    /**
     * Modify the `AppHost` project in the Aspire solution.
     *
     * This method can install required nuget packages and modify the `AppHost` project main file.
     *
     * @param appHostEntity an AppHost entity that should be modified
     * @param projectEntities a list of project entities with which the `AppHost` should be modified
     * @return a flag whether the `AppHost` was modified
     */
    suspend fun modifyAppHost(appHostEntity: ProjectModelEntity, projectEntities: List<ProjectModelEntity>): Boolean {
        if (projectEntities.isEmpty()) return false

        val appHostProjectPath = appHostEntity.url?.toPath()
        if (appHostProjectPath == null) {
            LOG.warn("AppHost project URL is null, cannot modify AppHost")
            return false
        }
        val appHostFile = findAppHostFile(appHostProjectPath)
        if (appHostFile == null) {
            LOG.warn("Unable to find AppHost.cs (or Program.cs) file in the host project")
            return false
        }

        val linesToInsert = modifyAppHostWithHandlers(appHostEntity, projectEntities)

        return readAndEdtWriteAction {
            val document = appHostFile.findDocument()
            if (document == null) {
                LOG.warn("Unable to find AppHost.cs (or Program.cs) file document")
                return@readAndEdtWriteAction value(false)
            }

            val text = document.immutableCharSequence
            val insertionSemicolon = findInsertionSemicolon(text)
            if (insertionSemicolon == null) {
                LOG.info("Unable to find a statement after which to insert project registrations")
                return@readAndEdtWriteAction value(false)
            }

            val psiFile = appHostFile.findPsiFile(project)

            writeCommandAction(project, AspireRiderBundle.message("write.command.insert.into.app.host")) {
                val indent =
                    if (psiFile != null) calculateIndent(psiFile, document, insertionSemicolon)
                    else ""

                var semicolonIndex = insertionSemicolon
                var methodsWereInserted = false
                for (lineToInsert in linesToInsert) {
                    if (text.contains(lineToInsert)) continue

                    val textToInsert = buildString {
                        append('\n')
                        append('\n')
                        append(indent)
                        append(lineToInsert)
                    }
                    document.insertString(semicolonIndex + 1, textToInsert)
                    semicolonIndex += textToInsert.length
                    methodsWereInserted = true
                }

                return@writeCommandAction methodsWereInserted
            }
        }
    }

    private fun findInsertionSemicolon(text: CharSequence): Int? {
        val lexer = CSharpLexer()
        lexer.start(text)
        var builderIndex = -1
        var registrationIndex = -1
        while (lexer.tokenType != null) {
            if (lexer.tokenType == CSharpTokenType.DOT) {
                val offset = lexer.tokenStart
                if (PROJECT_REGISTRATION.matchesAt(text, offset)) registrationIndex = offset
                if (builderIndex == -1 && CREATE_BUILDER.matchesAt(text, offset)) builderIndex = offset
            }
            lexer.advance()
        }

        val statementStart = if (registrationIndex == -1) builderIndex else registrationIndex
        if (statementStart == -1) return null

        lexer.start(text, statementStart, text.length, 0)
        var parentheses = 0
        while (lexer.tokenType != null) {
            when (lexer.tokenType) {
                CSharpTokenType.LPARENTH -> parentheses++
                CSharpTokenType.RPARENTH -> if (parentheses > 0) parentheses--
                CSharpTokenType.SEMICOLON -> if (parentheses == 0) return lexer.tokenStart
            }
            lexer.advance()
        }
        return null
    }

    private fun findAppHostFile(hostProjectPath: Path): VirtualFile? {
        val appHostFilePath = hostProjectPath.parent.resolve(APP_HOST_FILE)
        if (appHostFilePath.exists()) {
            return VirtualFileManager.getInstance().findFileByNioPath(appHostFilePath)
        }

        val programFilePath = hostProjectPath.parent.resolve(PROGRAM_FILE)
        if (programFilePath.exists()) {
            return VirtualFileManager.getInstance().findFileByNioPath(programFilePath)
        }

        return null
    }

    private suspend fun modifyAppHostWithHandlers(
        appHostEntity: ProjectModelEntity,
        projectEntities: List<ProjectModelEntity>
    ): MutableList<String> {
        val linesToInsert = mutableListOf<String>()
        val projectsByType = projectEntities.groupBy { it.getProjectType() }
        for ((projectType, projects) in projectsByType) {
            if (projectType == null) continue
            val handler = AspireProjectOrchestrationHandler.getHandlerForType(projectType)
            if (handler != null) {
                val lines = handler.modifyAppHost(appHostEntity, projects, project)
                linesToInsert.addAll(lines)
            } else {
                LOG.debug { "No handler found for project type: $projectType" }
            }
        }
        return linesToInsert
    }

    private fun calculateIndent(psiFile: PsiFile, document: Document, offset: Int): String {
        val manager = PsiDocumentManager.getInstance(project)
        manager.commitDocument(document)
        val treeWalker = PsiTreeWalker(psiFile)
        val riderTextContent = RiderTextContent(document)
        val indentSettings = RiderIndentingEditorSettings.getUserDefinedSettings(psiFile, psiFile.language)
        val indents = calculateCsIndent(
            CsIndentingNaiveRulesSet,
            treeWalker,
            riderTextContent,
            offset.toLong(),
            offset.toLong() + 1,
            indentSettings,
            VerboseIndentingLogger()
        )

        return indents?.firstOrNull() ?: ""
    }
}
