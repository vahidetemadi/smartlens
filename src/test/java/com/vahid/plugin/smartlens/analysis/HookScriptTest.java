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
package com.vahid.plugin.smartlens.analysis;

import com.vahid.plugin.smartlens.dto.AgentHookEntryDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the shipped hook script with payloads shaped like Claude Code and Codex PostToolUse input, and reads its
 * log back with {@link HookLogReader}.
 */
@DisabledOnOs(OS.WINDOWS)
class HookScriptTest {

    @Test
    void test_given_agentToolCalls_when_hookRuns_then_logLinesAreReadBack(@TempDir Path project) throws Exception {
        Path script = project.resolve("smartlens-hook.sh");
        try (InputStream in = Objects.requireNonNull(getClass().getResourceAsStream("/hooks/smartlens-hook.sh"))) {
            Files.write(script, in.readAllBytes());
        }
        // Pretty-printed Write with a decoy "file_path" inside the content
        run(script, project, "claude-code", """
                {
                  "hook_event_name": "PostToolUse",
                  "tool_name": "Write",
                  "tool_input": {"file_path": "%s/src/A.java", "content": "String s = \\"file_path\\";"}
                }
                """.formatted(project));
        run(script, project, "claude-code", "{\"tool_name\":\"Bash\",\"tool_input\":{\"command\":\"sed -i s/a/b/ x\"}}");
        run(script, project, "codex", "{\"tool_name\":\"apply_patch\",\"tool_input\":{\"command\":"
                + "\"*** Begin Patch\\n*** Update File: src/B.java\\n@@\\n*** Add File: src/C.java\\n*** End Patch\\n\"}}");

        List<AgentHookEntryDto> entries = HookLogReader.read(project.resolve(".smartlens/agent-edits.jsonl"), project);

        String root = project.toString().replace('\\', '/');
        assertThat(entries).extracting(AgentHookEntryDto::path, AgentHookEntryDto::agent, AgentHookEntryDto::tool)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(root + "/src/A.java", "claude-code", "Write"),
                        org.assertj.core.groups.Tuple.tuple(null, "claude-code", "Bash"),
                        org.assertj.core.groups.Tuple.tuple(root + "/src/B.java", "codex", "apply_patch"),
                        org.assertj.core.groups.Tuple.tuple(root + "/src/C.java", "codex", "apply_patch"));
        assertThat(entries).allSatisfy(entry -> assertThat(entry.epochSeconds()).isPositive());
    }

    private static void run(Path script, Path project, String agent, String payload) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder("sh", script.toString(), agent).directory(project.toFile());
        builder.environment().put("CLAUDE_PROJECT_DIR", project.toString());
        Process process = builder.start();
        process.getOutputStream().write(payload.getBytes(StandardCharsets.UTF_8));
        process.getOutputStream().close();
        assertThat(process.waitFor(30, TimeUnit.SECONDS)).isTrue();
        assertThat(process.exitValue()).isZero();
    }
}
