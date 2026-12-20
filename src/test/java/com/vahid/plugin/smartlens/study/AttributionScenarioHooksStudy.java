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
package com.vahid.plugin.smartlens.study;

/**
 * {@link AttributionScenarioStudy} with agents that report their edits through the SmartLens hook, so the hook log
 * is the primary signal. Agents not covered by a hook (the in-IDE assistant without hook) stay blind spots.
 */
public class AttributionScenarioHooksStudy extends AttributionScenarioStudy {

    @Override
    protected boolean agentsUseHooks() {
        return true;
    }

    @Override
    protected String variant() {
        return "hooks";
    }
}
