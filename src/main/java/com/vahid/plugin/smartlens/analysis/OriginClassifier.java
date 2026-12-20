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

import java.util.List;

/**
 * Decides who produced the pending changes of a file from its edit timeline.
 * <ul>
 *   <li><b>Heuristic</b>: every change made on disk from outside the IDE (outside Git operations) is an agent edit,
 *       every editor edit is a developer edit.</li>
 *   <li><b>Hooks</b> (agents report their edits to the hook log): the hook log is the primary signal.
 *       A disk change is the agent's when a hook entry for the same file, or a shell command of a hooked agent,
 *       follows it closely; otherwise it comes from the developer's own tools (formatter, Git, build).
 *       Editor edits just before a hook entry that has no disk change behind it were made by an agent working
 *       through the IDE editor.</li>
 * </ul>
 */
public final class OriginClassifier {
    /** A hook fires after its tool finished: the disk change can precede the hook entry by the tool's run time. */
    static final long TOOL_RUN_MILLIS = 120_000L;
    /** Hook timestamps have second precision. */
    static final long CLOCK_SLACK_MILLIS = 2_000L;
    /** Editor edits of an in-IDE agent happen just before its hook entry. */
    static final long EDITOR_AGENT_MILLIS = 10_000L;

    private OriginClassifier() {
    }

    /**
     * @param timeline     edits observed by the IDE
     * @param hookReported whether the hook log names this file since the last commit
     * @return the origin when hooks are only an extra signal (heuristic mode)
     */
    public static ChangeOrigin heuristic(EditTimelineDto timeline, boolean hookReported) {
        int agentEdits = timeline.externalChanges().size() + (hookReported ? 1 : 0);
        return ChangeOrigin.classify(agentEdits, timeline.developerEdits().size());
    }

    /**
     * @param timeline      edits observed by the IDE
     * @param fileHooks     epoch milliseconds of the hook entries that name this file
     * @param shellActivity epoch milliseconds of hook entries without a file (shell commands of hooked agents)
     * @return the origin when the hook log is the primary signal
     */
    public static ChangeOrigin withHooks(EditTimelineDto timeline, List<Long> fileHooks, List<Long> shellActivity) {
        boolean agent = !fileHooks.isEmpty();
        int developer = 0;

        // Disk changes: the agent's when a hook explains them, otherwise the developer's own tools
        for (List<Long> changes : List.of(timeline.externalChanges(), timeline.vcsChanges())) {
            for (long change : changes) {
                if (followedBy(change, fileHooks) || followedBy(change, shellActivity)) {
                    agent = true;
                } else {
                    developer++;
                }
            }
        }

        // Editor edits: the agent's when they precede a hook entry that no disk change explains
        List<Long> diskChanges = new java.util.ArrayList<>(timeline.externalChanges());
        diskChanges.addAll(timeline.vcsChanges());
        List<Long> editorHooks = fileHooks.stream()
                .filter(hook -> diskChanges.stream().noneMatch(change -> isFollowedBy(change, hook)))
                .toList();
        for (long edit : timeline.developerEdits()) {
            boolean byEditorAgent = editorHooks.stream()
                    .anyMatch(hook -> edit >= hook - EDITOR_AGENT_MILLIS && edit <= hook + CLOCK_SLACK_MILLIS);
            if (byEditorAgent) {
                agent = true;
            } else {
                developer++;
            }
        }
        return ChangeOrigin.classify(agent ? 1 : 0, developer);
    }

    private static boolean followedBy(long change, List<Long> hooks) {
        return hooks.stream().anyMatch(hook -> isFollowedBy(change, hook));
    }

    private static boolean isFollowedBy(long change, long hook) {
        return change >= hook - TOOL_RUN_MILLIS && change <= hook + CLOCK_SLACK_MILLIS;
    }
}
