/*
 * Copyright (c) 2026 Vahid Etemadi
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.vahid.plugin.smartlens.action;

import com.intellij.notification.NotificationType;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.vahid.plugin.smartlens.UI.SmartLensNotifier;
import com.vahid.plugin.smartlens.service.AgentHookSetup;
import git4idea.repo.GitRepository;
import git4idea.repo.GitRepositoryManager;
import org.jetbrains.annotations.NotNull;

import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Installs the SmartLens agent hook for Claude Code in this project (local files only) and copies the Codex
 * configuration snippet to the clipboard. With the hook in place, attribution follows what the agents report.
 */
public class SetUpAgentHooksAction extends SmartLensAction {
    private static final Logger LOG = Logger.getInstance(SetUpAgentHooksAction.class);

    @Override
    protected boolean isEnabled(@NotNull Project project) {
        return project.getBasePath() != null;
    }

    @Override
    protected void perform(@NotNull Project project) {
        Path base = Path.of(Objects.requireNonNull(project.getBasePath()));
        int answer = Messages.showYesNoDialog(project, """
                        SmartLens will write these local files in this project:
                          • %s (the hook script)
                          • %s (adds a PostToolUse hook for Claude Code)
                          • .git/info/exclude (keeps .smartlens/ out of Git)

                        The Codex configuration snippet will be copied to the clipboard; paste it into
                        ~/.codex/config.toml or a trusted project's .codex/config.toml.""".formatted(
                        AgentHookSetup.SCRIPT_PATH, AgentHookSetup.CLAUDE_SETTINGS_PATH),
                "Set Up SmartLens Agent Hooks", Messages.getQuestionIcon());
        if (answer != Messages.YES) {
            return;
        }
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                install(project, base);
                CopyPasteManager.getInstance().setContents(new StringSelection(AgentHookSetup.codexSnippet()));
                SmartLensNotifier.notify(project, "Agent hook installed for Claude Code. The Codex snippet is on the clipboard.",
                        NotificationType.INFORMATION);
            } catch (IOException | RuntimeException e) {
                LOG.warn("Cannot set up the SmartLens agent hook", e);
                SmartLensNotifier.notify(project, "Agent hook setup failed: " + e.getMessage(), NotificationType.ERROR);
            }
        });
    }

    private static void install(Project project, Path base) throws IOException {
        // Hook script
        Path script = base.resolve(AgentHookSetup.SCRIPT_PATH);
        Files.createDirectories(script.getParent());
        try (InputStream in = Objects.requireNonNull(SetUpAgentHooksAction.class.getResourceAsStream(AgentHookSetup.SCRIPT_RESOURCE))) {
            Files.write(script, in.readAllBytes());
        }
        script.toFile().setExecutable(true);

        // Claude Code settings (personal, not committed)
        Path claudeSettings = base.resolve(AgentHookSetup.CLAUDE_SETTINGS_PATH);
        String existing = Files.isRegularFile(claudeSettings) ? Files.readString(claudeSettings, StandardCharsets.UTF_8) : null;
        String merged = AgentHookSetup.mergeClaudeSettings(existing);
        Files.createDirectories(claudeSettings.getParent());
        Files.writeString(claudeSettings, merged, StandardCharsets.UTF_8);

        // Keep the hook folder and log out of Git, locally
        for (GitRepository repository : GitRepositoryManager.getInstance(project).getRepositories()) {
            Path root = Path.of(repository.getRoot().getPath());
            if (!base.startsWith(root)) {
                continue;
            }
            Path exclude = root.resolve(".git/info/exclude");
            if (!Files.isDirectory(root.resolve(".git"))) {
                continue;
            }
            String current = Files.isRegularFile(exclude) ? Files.readString(exclude, StandardCharsets.UTF_8) : null;
            String updated = AgentHookSetup.addGitExclude(current, root.relativize(base).toString().replace('\\', '/'));
            if (!updated.equals(current)) {
                Files.createDirectories(exclude.getParent());
                Files.writeString(exclude, updated, StandardCharsets.UTF_8);
            }
        }
        LocalFileSystem.getInstance().refreshNioFiles(java.util.List.of(script, claudeSettings));
    }
}
