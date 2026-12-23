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

import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.testFramework.PlatformTestUtil;
import com.vahid.plugin.smartlens.SmartLensRepositoryTestCase;

import java.util.List;

/**
 * Opening a file from a SmartLens view (Learn, Risk and Overview all go through
 * {@link ReportTablePanel#openFile(com.intellij.openapi.project.Project, String)}) in a headless IDE.
 */
public class OpenFileTest extends SmartLensRepositoryTestCase {

    @Override
    protected void createRepository() throws Exception {
        git("init", "-q", "-b", "master");
        write("src/A.java", "public class A {\n}\n");
        write("src/B.java", "public class B {\n}\n");
    }

    @Override
    protected void tearDown() throws Exception {
        try {
            FileEditorManager editorManager = FileEditorManager.getInstance(getProject());
            for (VirtualFile file : editorManager.getOpenFiles()) {
                editorManager.closeFile(file);
            }
        } catch (Throwable e) {
            addSuppressedException(e);
        } finally {
            super.tearDown();
        }
    }

    public void test_given_projectFile_when_openedFromAView_then_openAndSelectedInTheEditor() {
        VirtualFile file = open("src/A.java");

        FileEditorManager editorManager = FileEditorManager.getInstance(getProject());
        assertTrue(editorManager.isFileOpen(file));
        assertEquals(List.of(file), List.of(editorManager.getSelectedFiles()));
    }

    public void test_given_secondFile_when_opened_then_editorSwitchesToIt() {
        VirtualFile first = open("src/A.java");
        VirtualFile second = open("src/B.java");

        FileEditorManager editorManager = FileEditorManager.getInstance(getProject());
        assertTrue(editorManager.isFileOpen(first));
        assertTrue(editorManager.isFileOpen(second));
        assertEquals(second, editorManager.getSelectedFiles()[0]);
    }

    public void test_given_missingFile_when_opened_then_nothingHappens() {
        ReportTablePanel.openFile(getProject(), base.resolve("src/Missing.java").toString().replace('\\', '/'));
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue();

        assertEquals(0, FileEditorManager.getInstance(getProject()).getOpenFiles().length);
    }

    private VirtualFile open(String relativePath) {
        String path = base.resolve(relativePath).toString().replace('\\', '/');
        VirtualFile file = LocalFileSystem.getInstance().refreshAndFindFileByPath(path);
        assertNotNull(path, file);
        ReportTablePanel.openFile(getProject(), path);
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue();
        return file;
    }
}
