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

import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.openapi.components.StoragePathMacros;
import com.intellij.openapi.project.Project;
import com.vahid.plugin.smartlens.config.SmartLensState;
import com.vahid.plugin.smartlens.dto.EditTimelineDto;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Keeps track of when each file was edited since its last commit: on disk from outside the IDE (an AI agent, or
 * the developer's own tools) or through the IDE editor. {@link com.vahid.plugin.smartlens.analysis.OriginClassifier}
 * turns these timelines into an origin. Stored in the workspace file, so it stays local to the developer.
 */
@State(
        name = "SmartLensAttribution",
        storages = {@Storage(StoragePathMacros.WORKSPACE_FILE)}
)
@Service(Service.Level.PROJECT)
public final class AttributionService implements PersistentStateComponent<AttributionService.AttributionState> {
    /** Bursts of typing are stored as one edit per second. */
    private static final long DEVELOPER_EDIT_RESOLUTION_MILLIS = 1_000L;
    /** Upper bound of timestamps kept per file and kind; the oldest are dropped first. */
    static final int MAX_EVENTS_PER_FILE = 500;

    private AttributionState state = new AttributionState();
    private volatile long lastVcsOperationMillis;

    public static AttributionService getInstance(@NotNull Project project) {
        return project.getService(AttributionService.class);
    }

    /**
     * Records a change made on disk from outside the IDE.
     *
     * @param duringVcsOperation whether a Git operation (checkout, rebase, ...) was in progress
     */
    public synchronized void recordExternalChange(String path, boolean duringVcsOperation) {
        EditRecord record = state.records.computeIfAbsent(path, k -> new EditRecord());
        add(duringVcsOperation ? record.vcsChangeMillis : record.externalChangeMillis, System.currentTimeMillis());
    }

    public synchronized void recordDeveloperEdit(String path) {
        EditRecord record = state.records.computeIfAbsent(path, k -> new EditRecord());
        long now = System.currentTimeMillis();
        List<Long> edits = record.developerEditMillis;
        if (edits.isEmpty() || now - edits.get(edits.size() - 1) >= DEVELOPER_EDIT_RESOLUTION_MILLIS) {
            add(edits, now);
        }
    }

    /**
     * Opens a quiet period during which disk changes are attributed to Git (checkout, rebase, ...) and not to agents.
     */
    public void markVcsOperation() {
        lastVcsOperationMillis = System.currentTimeMillis();
    }

    public boolean isInVcsQuietPeriod() {
        long quietMillis = SmartLensState.getInstance().vcsQuietSeconds * 1_000L;
        return System.currentTimeMillis() - lastVcsOperationMillis < quietMillis;
    }

    /**
     * @return a copy of the edits observed for the file since its last commit
     */
    public synchronized EditTimelineDto timeline(String path) {
        EditRecord record = state.records.get(path);
        if (record == null) {
            return EditTimelineDto.EMPTY;
        }
        return new EditTimelineDto(List.copyOf(record.externalChangeMillis), List.copyOf(record.vcsChangeMillis),
                List.copyOf(record.developerEditMillis));
    }

    /**
     * Drops the records of files that no longer have pending changes (committed or reverted).
     */
    public synchronized void retainOnly(Set<String> changedPaths) {
        state.records.keySet().retainAll(changedPaths);
    }

    public synchronized void clear() {
        state.records.clear();
    }

    @Override
    public synchronized @NotNull AttributionState getState() {
        return state;
    }

    @Override
    public synchronized void loadState(@NotNull AttributionState loadedState) {
        this.state = loadedState;
    }

    private static void add(List<Long> events, long millis) {
        events.add(millis);
        if (events.size() > MAX_EVENTS_PER_FILE) {
            events.subList(0, events.size() - MAX_EVENTS_PER_FILE).clear();
        }
    }

    public static final class AttributionState {
        public Map<String, EditRecord> records = new HashMap<>();
    }

    public static final class EditRecord {
        public List<Long> externalChangeMillis = new ArrayList<>();
        public List<Long> vcsChangeMillis = new ArrayList<>();
        public List<Long> developerEditMillis = new ArrayList<>();
    }
}
