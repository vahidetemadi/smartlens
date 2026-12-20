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

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.Nullable;

/**
 * Pure helpers that set up the SmartLens agent hook ({@code hooks/smartlens-hook.sh}) for supported agents.
 */
public final class AgentHookSetup {
    public static final String SCRIPT_RESOURCE = "/hooks/smartlens-hook.sh";
    public static final String SCRIPT_PATH = ".smartlens/hooks/smartlens-hook.sh";
    public static final String CLAUDE_SETTINGS_PATH = ".claude/settings.local.json";
    /** Claude Code tools that change files, plus Bash: its commands may change files the edit tools do not report. */
    static final String CLAUDE_MATCHER = "Edit|Write|MultiEdit|NotebookEdit|Bash";
    static final String CLAUDE_COMMAND = "sh \"$CLAUDE_PROJECT_DIR/" + SCRIPT_PATH + "\" claude-code";
    private static final int TIMEOUT_SECONDS = 10;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private AgentHookSetup() {
    }

    /**
     * Adds the SmartLens PostToolUse hook to Claude Code settings, keeping everything else.
     *
     * @param existing current content of the settings file, null or blank when it does not exist
     * @return the new content, unchanged in substance when the hook is already there
     * @throws IllegalArgumentException when the existing content is not a settings object
     */
    public static String mergeClaudeSettings(@Nullable String existing) {
        JsonObject settings = parseObject(existing);
        JsonObject hooks = child(settings, "hooks");
        JsonArray postToolUse = hooks.has("PostToolUse") ? hooks.get("PostToolUse").getAsJsonArray() : new JsonArray();
        if (!postToolUse.toString().contains("smartlens-hook.sh")) {
            JsonObject command = new JsonObject();
            command.addProperty("type", "command");
            command.addProperty("command", CLAUDE_COMMAND);
            command.addProperty("timeout", TIMEOUT_SECONDS);
            JsonArray commands = new JsonArray();
            commands.add(command);
            JsonObject group = new JsonObject();
            group.addProperty("matcher", CLAUDE_MATCHER);
            group.add("hooks", commands);
            postToolUse.add(group);
        }
        hooks.add("PostToolUse", postToolUse);
        return GSON.toJson(settings) + "\n";
    }

    /**
     * Codex reads hooks from its TOML config, which may already contain a [features] table, so SmartLens does not
     * edit it: the user pastes this snippet into ~/.codex/config.toml or a trusted project's .codex/config.toml.
     */
    public static String codexSnippet() {
        return """
                [features]
                hooks = true

                [[hooks.PostToolUse]]
                matcher = "^(apply_patch|Edit|Write|Bash)$"
                [[hooks.PostToolUse.hooks]]
                type = "command"
                command = 'sh "$(git rev-parse --show-toplevel)/%s" codex'
                timeout = %d
                """.formatted(SCRIPT_PATH, TIMEOUT_SECONDS);
    }

    /**
     * @param exclude          current content of .git/info/exclude, null when the file does not exist
     * @param pathFromRepoRoot the project base relative to the repository root, "" when they are the same
     * @return the content with SmartLens' local folder excluded from Git, unchanged when it already is
     */
    public static String addGitExclude(@Nullable String exclude, String pathFromRepoRoot) {
        String prefix = pathFromRepoRoot.isEmpty() ? "/" : "/" + pathFromRepoRoot.replaceAll("^/+|/+$", "") + "/";
        String pattern = prefix + ".smartlens/";
        String content = exclude == null ? "" : exclude;
        if (content.lines().anyMatch(line -> line.trim().equals(pattern))) {
            return content;
        }
        String separator = content.isEmpty() || content.endsWith("\n") ? "" : "\n";
        return content + separator + "# SmartLens agent hook log (local only)\n" + pattern + "\n";
    }

    private static JsonObject parseObject(@Nullable String json) {
        if (json == null || json.isBlank()) {
            return new JsonObject();
        }
        JsonElement element = JsonParser.parseString(json);
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("Settings file is not a JSON object");
        }
        return element.getAsJsonObject();
    }

    private static JsonObject child(JsonObject parent, String name) {
        if (!parent.has(name)) {
            parent.add(name, new JsonObject());
        } else if (!parent.get(name).isJsonObject()) {
            throw new IllegalArgumentException("\"" + name + "\" is not a JSON object");
        }
        return parent.getAsJsonObject(name);
    }
}
