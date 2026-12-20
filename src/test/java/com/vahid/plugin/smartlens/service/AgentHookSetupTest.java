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
package com.vahid.plugin.smartlens.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgentHookSetupTest {

    @Test
    void test_given_noSettings_when_merged_then_postToolUseHookIsAdded() {
        JsonObject settings = JsonParser.parseString(AgentHookSetup.mergeClaudeSettings(null)).getAsJsonObject();

        JsonObject group = settings.getAsJsonObject("hooks").getAsJsonArray("PostToolUse").get(0).getAsJsonObject();
        assertThat(group.get("matcher").getAsString()).isEqualTo("Edit|Write|MultiEdit|NotebookEdit|Bash");
        JsonObject command = group.getAsJsonArray("hooks").get(0).getAsJsonObject();
        assertThat(command.get("type").getAsString()).isEqualTo("command");
        assertThat(command.get("command").getAsString())
                .isEqualTo("sh \"$CLAUDE_PROJECT_DIR/.smartlens/hooks/smartlens-hook.sh\" claude-code");
    }

    @Test
    void test_given_existingSettingsAndHooks_when_merged_then_keptAndHookAddedOnce() {
        String existing = """
                {"permissions": {"allow": ["Bash(ls)"]},
                 "hooks": {"PostToolUse": [{"matcher": "Write", "hooks": [{"type": "command", "command": "echo hi"}]}],
                           "Stop": [{"hooks": [{"type": "command", "command": "echo done"}]}]}}
                """;
        String once = AgentHookSetup.mergeClaudeSettings(existing);
        String twice = AgentHookSetup.mergeClaudeSettings(once);

        JsonObject settings = JsonParser.parseString(twice).getAsJsonObject();
        assertThat(settings.getAsJsonObject("permissions").getAsJsonArray("allow").get(0).getAsString()).isEqualTo("Bash(ls)");
        assertThat(settings.getAsJsonObject("hooks").getAsJsonArray("Stop")).hasSize(1);
        assertThat(settings.getAsJsonObject("hooks").getAsJsonArray("PostToolUse")).hasSize(2);
        assertThat(twice).isEqualTo(once);
    }

    @Test
    void test_given_malformedSettings_when_merged_then_rejectedInsteadOfOverwritten() {
        assertThatThrownBy(() -> AgentHookSetup.mergeClaudeSettings("[1, 2]")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AgentHookSetup.mergeClaudeSettings("{\"hooks\": 3}")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AgentHookSetup.mergeClaudeSettings("{not json")).isInstanceOf(RuntimeException.class);
    }

    @Test
    void test_given_gitExclude_when_added_then_onceAndRelativeToRepositoryRoot() {
        assertThat(AgentHookSetup.addGitExclude(null, "")).endsWith("/.smartlens/\n");
        String existing = "# ignore\n/build";
        String added = AgentHookSetup.addGitExclude(existing, "");
        assertThat(added).startsWith("# ignore\n/build\n").contains("/.smartlens/\n");
        assertThat(AgentHookSetup.addGitExclude(added, "")).isEqualTo(added);
        assertThat(AgentHookSetup.addGitExclude("", "app/")).contains("/app/.smartlens/\n");
    }

    @Test
    void test_given_codexSnippet_when_built_then_enablesHooksAndRunsScriptForEditsAndShell() {
        assertThat(AgentHookSetup.codexSnippet())
                .contains("hooks = true")
                .contains("[[hooks.PostToolUse]]")
                .contains("apply_patch")
                .contains(".smartlens/hooks/smartlens-hook.sh\" codex");
    }
}
