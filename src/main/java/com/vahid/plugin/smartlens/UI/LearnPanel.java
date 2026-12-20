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
package com.vahid.plugin.smartlens.UI;

import com.intellij.openapi.project.Project;
import com.intellij.util.ui.ColumnInfo;
import com.vahid.plugin.smartlens.dto.LearningItemDto;
import com.vahid.plugin.smartlens.dto.SmartLensReportDto;

import java.util.List;

/**
 * "Learn" tab: features (APIs, language features, annotations) the AI agents used that never appear in the developer's own commits.
 */
public class LearnPanel extends ReportTablePanel<LearningItemDto> {

    @SuppressWarnings("unchecked")
    public LearnPanel(Project project) {
        super(project, new ColumnInfo[]{
                TableColumns.<LearningItemDto>text("Feature", LearningItemDto::feature),
                TableColumns.<LearningItemDto>text("Category", item -> item.category().getDisplayName()),
                TableColumns.<LearningItemDto>number("Uses by agent", LearningItemDto::occurrences),
                TableColumns.<LearningItemDto>text("What it is", LearningItemDto::description),
                TableColumns.<LearningItemDto>text("Example", item -> item.source() + " · " + displayPath(project, item.examplePath()))
        }, "No new features found yet. Let an AI agent work on the project, then refresh.");
    }

    @Override
    protected List<LearningItemDto> rows(SmartLensReportDto report) {
        return report.learningItems();
    }

    @Override
    protected String summary(SmartLensReportDto report) {
        return String.format("%d features used by AI agents are new to you (%d of %d commits were agent-assisted)",
                report.learningItems().size(), report.agentCommits(), report.analyzedCommits());
    }

    @Override
    protected void open(LearningItemDto item) {
        openFile(item.examplePath());
    }
}
