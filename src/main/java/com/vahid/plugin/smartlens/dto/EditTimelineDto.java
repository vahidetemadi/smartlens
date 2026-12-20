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
package com.vahid.plugin.smartlens.dto;

import java.util.List;

/**
 * Edits observed for one file since its last commit, as epoch milliseconds.
 *
 * @param externalChanges changes made on disk from outside the IDE, outside Git operations
 * @param vcsChanges      changes made on disk from outside the IDE while a Git operation was in progress
 * @param developerEdits  edits made through the IDE editor (document reloads from disk excluded)
 */
public record EditTimelineDto(List<Long> externalChanges, List<Long> vcsChanges, List<Long> developerEdits) {
    public static final EditTimelineDto EMPTY = new EditTimelineDto(List.of(), List.of(), List.of());
}
