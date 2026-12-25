/*
 *  Copyright (c) 2023-2026, Agents-Flex (fuhai999@gmail.com).
 *  <p>
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *  <p>
 *  http://www.apache.org/licenses/LICENSE-2.0
 *  <p>
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package com.agentsflex.skill.tools;

import com.agentsflex.skill.local.LocalSkillRuntime;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SkillRuntimeFileToolsTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void editShowsChangedLineWhenReplacementAlreadyExistsEarlier() throws Exception {
        String prefix = "int a = 200;\n2\n3\n4\n5\n6\n7\n8\n9\n";
        String snippet = editAndCheckFile(prefix + "int b = 100;", "100", "200", false,
            prefix + "int b = 200;");

        assertTrue(snippet, snippet.contains("10\tint b = 200;"));
        assertFalse(snippet, snippet.contains("int a = 200;"));
    }

    @Test
    public void deletionShowsLinesAroundRemovedTextWithCrLf() throws Exception {
        String prefix = "1\r\n2\r\n3\r\n4\r\n5\r\n6\r\n7\r\nbefore\r\n";
        String snippet = editAndCheckFile(prefix + "remove me\r\nafter", "remove me\r\n", "", null,
            prefix + "after");

        assertTrue(snippet, snippet.contains("8\tbefore"));
        assertTrue(snippet, snippet.contains("9\tafter"));
    }

    @Test
    public void replaceAllShowsFirstActualChange() throws Exception {
        String prefix = "already new\n2\n3\n4\n5\n6\n7\n";
        String snippet = editAndCheckFile(prefix + "first old\nsecond old", "old", "new", true,
            prefix + "first new\nsecond new");

        assertTrue(snippet, snippet.contains("8\tfirst new"));
        assertTrue(snippet, snippet.contains("9\tsecond new"));
    }

    private String editAndCheckFile(String original, String oldText, String newText,
                                    Boolean replaceAll, String expected) throws Exception {
        Path path = temporaryFolder.newFile("example.txt").toPath();
        Files.write(path, original.getBytes(StandardCharsets.UTF_8));
        try (LocalSkillRuntime runtime = new LocalSkillRuntime()) {
            String result = new SkillRuntimeFileTools(runtime).edit(path.toString(), oldText, newText, replaceAll);
            assertEquals(expected, new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
            return result;
        }
    }
}
