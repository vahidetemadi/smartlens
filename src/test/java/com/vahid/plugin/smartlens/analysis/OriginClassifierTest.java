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

import com.vahid.plugin.smartlens.dto.EditTimelineDto;
import com.vahid.plugin.smartlens.value.ChangeOrigin;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OriginClassifierTest {
    private static final long T = 1_800_000_000_000L;

    private static EditTimelineDto timeline(List<Long> external, List<Long> vcs, List<Long> developer) {
        return new EditTimelineDto(external, vcs, developer);
    }

    @Test
    void test_given_heuristicMode_when_classified_then_diskChangesAreAgentEditsAndGitChangesAreIgnored() {
        assertThat(OriginClassifier.heuristic(timeline(List.of(T), List.of(), List.of()), false)).isEqualTo(ChangeOrigin.AGENT);
        assertThat(OriginClassifier.heuristic(timeline(List.of(T), List.of(), List.of(T + 5_000)), false)).isEqualTo(ChangeOrigin.MIXED);
        assertThat(OriginClassifier.heuristic(timeline(List.of(), List.of(T), List.of(T + 5_000)), false)).isEqualTo(ChangeOrigin.DEVELOPER);
        assertThat(OriginClassifier.heuristic(timeline(List.of(), List.of(), List.of(T)), true)).isEqualTo(ChangeOrigin.MIXED);
        assertThat(OriginClassifier.heuristic(EditTimelineDto.EMPTY, false)).isEqualTo(ChangeOrigin.UNKNOWN);
    }

    @Test
    void test_given_diskChangeFollowedByHookOfFile_when_classifiedWithHooks_then_agent() {
        assertThat(OriginClassifier.withHooks(timeline(List.of(T), List.of(), List.of()), List.of(T + 1_000), List.of()))
                .isEqualTo(ChangeOrigin.AGENT);
    }

    @Test
    void test_given_diskChangeFollowedByShellCommand_when_classifiedWithHooks_then_agent() {
        // e.g. the agent ran sed -i through its shell tool: no file in the hook entry
        assertThat(OriginClassifier.withHooks(timeline(List.of(T), List.of(), List.of()), List.of(), List.of(T + 30_000)))
                .isEqualTo(ChangeOrigin.AGENT);
    }

    @Test
    void test_given_diskChangeNoHookExplains_when_classifiedWithHooks_then_developersOwnTool() {
        // An external formatter, or Git: no hooked agent was active
        assertThat(OriginClassifier.withHooks(timeline(List.of(T), List.of(), List.of()), List.of(), List.of()))
                .isEqualTo(ChangeOrigin.DEVELOPER);
        assertThat(OriginClassifier.withHooks(timeline(List.of(), List.of(T), List.of(T + 4_000)), List.of(), List.of()))
                .isEqualTo(ChangeOrigin.DEVELOPER);
        // A hook long after the change does not explain it
        assertThat(OriginClassifier.withHooks(timeline(List.of(T), List.of(), List.of()), List.of(), List.of(T + 300_000)))
                .isEqualTo(ChangeOrigin.DEVELOPER);
    }

    @Test
    void test_given_editorEditsBeforeHookWithoutDiskChange_when_classifiedWithHooks_then_inIdeAgent() {
        assertThat(OriginClassifier.withHooks(timeline(List.of(), List.of(), List.of(T)), List.of(T + 1_000), List.of()))
                .isEqualTo(ChangeOrigin.AGENT);
    }

    @Test
    void test_given_agentDiskEditAndDeveloperTyping_when_classifiedWithHooks_then_mixed() {
        // Developer types right after the agent wrote to disk: the hook is explained by the disk change
        assertThat(OriginClassifier.withHooks(timeline(List.of(T), List.of(), List.of(T + 500)), List.of(T + 1_000), List.of()))
                .isEqualTo(ChangeOrigin.MIXED);
        // Developer typed long before an in-IDE agent's edit
        assertThat(OriginClassifier.withHooks(timeline(List.of(), List.of(), List.of(T - 60_000, T)), List.of(T + 1_000), List.of()))
                .isEqualTo(ChangeOrigin.MIXED);
    }

    @Test
    void test_given_onlyHookEntry_when_classifiedWithHooks_then_agent() {
        assertThat(OriginClassifier.withHooks(EditTimelineDto.EMPTY, List.of(T), List.of())).isEqualTo(ChangeOrigin.AGENT);
        assertThat(OriginClassifier.withHooks(EditTimelineDto.EMPTY, List.of(), List.of(T))).isEqualTo(ChangeOrigin.UNKNOWN);
    }
}
