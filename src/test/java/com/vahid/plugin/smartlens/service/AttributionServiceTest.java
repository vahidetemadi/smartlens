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

import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.vahid.plugin.smartlens.dto.EditTimelineDto;

import java.util.Set;

public class AttributionServiceTest extends BasePlatformTestCase {

    @Override
    protected void tearDown() throws Exception {
        try {
            AttributionService.getInstance(getProject()).clear();
        } finally {
            super.tearDown();
        }
    }

    public void test_given_externalAndDeveloperEdits_when_timelineRequested_then_recordedPerFileAndKind() {
        AttributionService service = AttributionService.getInstance(getProject());
        service.recordExternalChange("/p/A.java", false);
        service.recordExternalChange("/p/A.java", true);
        service.recordDeveloperEdit("/p/A.java");
        // Typing within a second is one edit
        service.recordDeveloperEdit("/p/A.java");

        EditTimelineDto timeline = service.timeline("/p/A.java");
        assertEquals(1, timeline.externalChanges().size());
        assertEquals(1, timeline.vcsChanges().size());
        assertEquals(1, timeline.developerEdits().size());
        assertEquals(EditTimelineDto.EMPTY, service.timeline("/p/Other.java"));
    }

    public void test_given_committedFiles_when_retainOnly_then_theirRecordsAreDropped() {
        AttributionService service = AttributionService.getInstance(getProject());
        service.recordExternalChange("/p/Committed.java", false);
        service.recordExternalChange("/p/Pending.java", false);

        service.retainOnly(Set.of("/p/Pending.java"));

        assertEquals(EditTimelineDto.EMPTY, service.timeline("/p/Committed.java"));
        assertEquals(1, service.timeline("/p/Pending.java").externalChanges().size());
        assertEquals(Set.of("/p/Pending.java"), service.getState().records.keySet());
    }

    public void test_given_manyChanges_when_recorded_then_onlyTheLatestAreKept() {
        AttributionService service = AttributionService.getInstance(getProject());
        for (int i = 0; i < AttributionService.MAX_EVENTS_PER_FILE + 20; i++) {
            service.recordExternalChange("/p/Busy.java", false);
        }
        assertEquals(AttributionService.MAX_EVENTS_PER_FILE, service.timeline("/p/Busy.java").externalChanges().size());
    }

    public void test_given_vcsOperation_when_marked_then_quietPeriodIsActive() {
        AttributionService service = AttributionService.getInstance(getProject());
        service.markVcsOperation();

        assertTrue(service.isInVcsQuietPeriod());
    }
}
