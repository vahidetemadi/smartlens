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
package com.vahid.plugin.smartlens.listener;

import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManagerListener;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Marks documents while the IDE reloads them from disk, so that the document changes of a reload are not taken for
 * developer typing. Precise, unlike a time window: typing right after an agent's change still counts.
 */
public class DocumentReloadListener implements FileDocumentManagerListener {
    private static final Set<Document> RELOADING = ConcurrentHashMap.newKeySet();

    @Override
    public void beforeFileContentReload(@NotNull VirtualFile file, @NotNull Document document) {
        RELOADING.add(document);
    }

    @Override
    public void fileContentReloaded(@NotNull VirtualFile file, @NotNull Document document) {
        RELOADING.remove(document);
    }

    static boolean isReloading(Document document) {
        return RELOADING.contains(document);
    }
}
