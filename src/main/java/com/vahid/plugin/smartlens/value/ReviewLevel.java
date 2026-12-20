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
package com.vahid.plugin.smartlens.value;

/**
 * Review priority as a level that reads faster than the raw score (0-100).
 * With the weights of the review priority, a change made only by an agent starts at 50 points, so agent-only
 * changes of any real size in unfamiliar code are High, while small edits the developer typed themselves are Low.
 */
public enum ReviewLevel {
    HIGH("High", 60.0),
    MEDIUM("Medium", 30.0),
    LOW("Low", 0.0);

    private final String displayName;
    private final double threshold;

    ReviewLevel(String displayName, double threshold) {
        this.displayName = displayName;
        this.threshold = threshold;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getThreshold() {
        return threshold;
    }

    /**
     * @param priority review priority between 0 and 100
     * @return the highest level whose threshold the priority reaches
     */
    public static ReviewLevel of(double priority) {
        if (priority >= HIGH.threshold) {
            return HIGH;
        } else if (priority >= MEDIUM.threshold) {
            return MEDIUM;
        }
        return LOW;
    }
}
