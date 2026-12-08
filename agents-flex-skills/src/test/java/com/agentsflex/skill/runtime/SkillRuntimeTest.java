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
package com.agentsflex.skill.runtime;

import com.agentsflex.core.model.chat.tool.Tool;
import com.agentsflex.core.model.chat.tool.ToolScanner;
import com.agentsflex.skill.Skill;
import com.agentsflex.skill.SkillsTool;
import com.agentsflex.skill.file.FilePublishRequest;
import com.agentsflex.skill.file.FilePublisher;
import com.agentsflex.skill.file.PublishedFile;
import com.agentsflex.skill.local.LocalSkillRuntime;
import com.agentsflex.skill.tools.SkillRuntimeFilePublishTools;
import com.agentsflex.skill.tools.SkillRuntimeSearchTools;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.ArrayList;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class SkillRuntimeTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void buildToolsRoutesSkillAndBashThroughSameRuntime() throws Exception {
        File skillDirectory = temporaryFolder.newFolder("demo");
        Files.write(new File(skillDirectory, "SKILL.md").toPath(),
            "---\nname: demo\ndescription: demo skill\n---\nRun scripts/run.sh"
                .getBytes(StandardCharsets.UTF_8));
        File secondSkillDirectory = temporaryFolder.newFolder("second");
        Files.write(new File(secondSkillDirectory, "SKILL.md").toPath(),
            "---\nname: second\ndescription: second skill\n---\nSecond skill"
                .getBytes(StandardCharsets.UTF_8));
        RecordingRuntime runtime = new RecordingRuntime();

        List<Tool> tools = SkillsTool.builder()
            .addSkillsDirectory(temporaryFolder.getRoot().getAbsolutePath())
            .runtime(runtime)
            .buildTools();

        assertEquals(0, runtime.prepareCalls);

        Tool skillTool = tool(tools, "skill");
        Tool bashTool = tool(tools, "bash");
        assertEquals(8, tools.size());
        tool(tools, "read");
        tool(tools, "write");
        tool(tools, "edit");
        tool(tools, "ls");
        tool(tools, "glob");
        tool(tools, "grep");
        Object skillResult = skillTool.invoke(Collections.<String, Object>singletonMap("command", "demo"));

        Map<String, Object> bashArgs = new HashMap<>();
        bashArgs.put("command", "/runtime/demo/scripts/run.sh");
        bashArgs.put("timeout", 5000L);
        Object bashResult = bashTool.invoke(bashArgs);

        assertTrue(skillResult.toString().contains("Runtime: recording"));
        assertTrue(skillResult.toString().contains("Base directory for this skill: /runtime/demo"));
        assertEquals(1, runtime.prepareCalls);
        assertEquals(1, runtime.preparedSkillCount);
        assertEquals("/runtime/demo/scripts/run.sh", runtime.lastRequest.getCommand());
        assertEquals("remote output\n", bashResult);
    }

    @Test
    public void fileAndSearchToolsUseRuntimeFileSystem() throws Exception {
        File skillDirectory = temporaryFolder.newFolder("runtime-files");
        Files.write(new File(skillDirectory, "SKILL.md").toPath(),
            "---\nname: files\ndescription: file tools\n---\nUse runtime files".getBytes(StandardCharsets.UTF_8));
        RecordingRuntime runtime = new RecordingRuntime();
        runtime.fileSystem.writeText("/runtime/files/config.txt", "hello runtime\nsecond line\n");

        List<Tool> tools = SkillsTool.builder()
            .addSkillsDirectory(temporaryFolder.getRoot().getAbsolutePath())
            .runtime(runtime)
            .buildTools();

        Map<String, Object> readArgs = new HashMap<>();
        readArgs.put("filePath", "/runtime/files/config.txt");
        assertTrue(tool(tools, "read").invoke(readArgs).toString().contains("hello runtime"));

        Map<String, Object> globArgs = new HashMap<>();
        globArgs.put("pattern", "*.txt");
        globArgs.put("path", "/runtime/files");
        assertEquals("/runtime/files/config.txt", tool(tools, "glob").invoke(globArgs));

        runtime.fileSystem.writeText("/runtime/target/classes/skill.md", "target ancestor is allowed");
        globArgs.put("pattern", "*.md");
        globArgs.put("path", "/runtime/target/classes");
        assertEquals("/runtime/target/classes/skill.md", tool(tools, "glob").invoke(globArgs));

        Map<String, Object> grepArgs = new HashMap<>();
        grepArgs.put("pattern", "runtime");
        grepArgs.put("path", "/runtime/files");
        grepArgs.put("outputMode", "content");
        assertTrue(tool(tools, "grep").invoke(grepArgs).toString().contains("hello runtime"));

        runtime.fileSystem.writeText("/runtime/files/nested/child.txt", "child\n");
        runtime.fileSystem.writeText("/runtime/files/target/generated.txt", "ignored\n");
        Map<String, Object> lsArgs = new HashMap<>();
        lsArgs.put("path", "/runtime/files");
        assertEquals("/runtime/files\n  [dir]  nested\n  [file] config.txt", tool(tools, "ls").invoke(lsArgs));
        lsArgs.put("depth", 2);
        assertEquals("/runtime/files\n  [dir]  nested\n  [file] config.txt\n  [file] nested/child.txt",
            tool(tools, "ls").invoke(lsArgs));
        lsArgs.put("maxResult", 2);
        assertEquals("/runtime/files\n  [dir]  nested\n  [file] config.txt\n"
            + "  ... (limit of 2 reached; use a smaller depth or narrow the path)",
            tool(tools, "ls").invoke(lsArgs));

        Map<String, Object> lsFileArgs = new HashMap<>();
        lsFileArgs.put("path", "/runtime/files/config.txt");
        assertEquals("/runtime/files/config.txt\n  [file] config.txt", tool(tools, "ls").invoke(lsFileArgs));

        Map<String, Object> editArgs = new HashMap<>();
        editArgs.put("filePath", "/runtime/files/config.txt");
        editArgs.put("old_string", "second line");
        editArgs.put("new_string", "updated line");
        tool(tools, "edit").invoke(editArgs);
        assertTrue(runtime.fileSystem.readText("/runtime/files/config.txt", 1000).contains("updated line"));

        Map<String, Object> writeArgs = new HashMap<>();
        writeArgs.put("filePath", "/runtime/files/new.txt");
        writeArgs.put("content", "new file");
        tool(tools, "write").invoke(writeArgs);
        assertEquals("new file", runtime.fileSystem.readText("/runtime/files/new.txt", 1000));
    }

    @Test
    public void configuredFilePublisherAddsToolAndPublishesRuntimeStream() throws Exception {
        File skillDirectory = temporaryFolder.newFolder("attachment-skill");
        Files.write(new File(skillDirectory, "SKILL.md").toPath(),
            "---\nname: attachment\ndescription: publish attachment\n---\nPublish output"
                .getBytes(StandardCharsets.UTF_8));
        RecordingRuntime runtime = new RecordingRuntime();
        runtime.fileSystem.writeText("/runtime/output/report.pptx", "presentation-bytes");
        final AtomicReference<FilePublishRequest> captured = new AtomicReference<>();
        final ByteArrayOutputStream publishedContent = new ByteArrayOutputStream();

        FilePublisher publisher = new FilePublisher() {
            @Override
            public PublishedFile publish(FilePublishRequest request) {
                captured.set(request);
                try {
                    byte[] buffer = new byte[64];
                    int read;
                    while ((read = request.getInputStream().read(buffer)) != -1) {
                        publishedContent.write(buffer, 0, read);
                    }
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
                return PublishedFile.builder()
                    .url("https://files.example.test/attachments/runtime-report.pptx")
                    .fileName(request.getFileName())
                    .contentType(request.getContentType())
                    .contentLength(request.getContentLength())
                    .expiresAt(1893456000000L)
                    .build();
            }
        };

        List<Tool> tools = SkillsTool.builder()
            .addSkillsDirectory(temporaryFolder.getRoot().getAbsolutePath())
            .runtime(runtime)
            .filePublisher(publisher)
            .buildTools();

        assertEquals(9, tools.size());
        Tool publishTool = tool(tools, "publish_file");
        assertTrue(publishTool.getDescription().contains("Use this by default as the final delivery step"));
        assertTrue(publishTool.getDescription().contains("even if the user did not explicitly ask"));
        assertTrue(publishTool.getDescription().contains("send, give, attach, open, download, or share"));
        assertTrue(publishTool.getDescription().contains("Internal runtime paths are not user-accessible"));
        assertTrue(publishTool.getDescription().contains("user explicitly asks you not to"));
        assertTrue(publishTool.getDescription().contains("do not claim that the file was delivered"));
        assertTrue(publishTool.getParameters()[0].getDescription().contains("do not invent a host path"));
        Map<String, Object> args = new HashMap<>();
        args.put("filePath", "/runtime/output/report.pptx");
        args.put("fileName", "runtime-report.pptx");
        args.put("contentType", "application/vnd.openxmlformats-officedocument.presentationml.presentation");
        Object result = publishTool.invoke(args);

        assertEquals("presentation-bytes", new String(publishedContent.toByteArray(), StandardCharsets.UTF_8));
        assertEquals("recording", captured.get().getRuntimeName());
        assertEquals("/runtime/output/report.pptx", captured.get().getSourcePath());
        assertEquals("runtime-report.pptx", captured.get().getFileName());
        assertEquals("application/vnd.openxmlformats-officedocument.presentationml.presentation",
            captured.get().getContentType());
        assertEquals(18, captured.get().getContentLength());
        String publishResult = result.toString();
        assertTrue(publishResult.contains("https://files.example.test/attachments/runtime-report.pptx"));
        assertTrue(publishResult.contains("Valid for: "));
        assertTrue(publishResult.contains("temporary link"));
        // 有效期换算成「还能用多久」后模型才能直接转述给用户；毫秒时间戳不该出现在结果里。
        assertFalse("publish_file 不能把毫秒时间戳直接返回给模型",
            publishResult.contains("1893456000000"));
    }

    /**
     * 失效时间被换算成可读的有效期，而不是原始毫秒值。
     *
     * <p>取「7 天差 1 秒」，覆盖四舍五入到小时后仍然应该算作 7 天，而不是 6 天 23 小时。</p>
     */
    @Test
    public void publishResultReportsRemainingValidityInReadableDays() {
        long sevenDaysLater = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000 - 1000L;

        String result = publishWithExpiry(sevenDaysLater);

        assertTrue(result, result.contains("Valid for: 7 days"));
        assertFalse(result, result.contains("Valid for: 6 days"));
    }

    @Test
    public void publishResultMarksExpiredLink() {
        String result = publishWithExpiry(System.currentTimeMillis() - 1000L);

        assertTrue(result, result.contains("Valid for: expired"));
    }

    @Test
    public void publishResultOmitsValidityWhenExpiryIsUnknown() {
        String result = publishWithExpiry(null);

        assertFalse(result, result.contains("Valid for:"));
    }

    @Test
    public void localRuntimeExecutesInConfiguredWorkingDirectory() throws Exception {
        File directory = temporaryFolder.newFolder("working-directory");
        SkillExecutionResult result = new LocalSkillRuntime().execute(
            new SkillExecutionRequest("pwd", directory.getAbsolutePath(), 5000, Collections.emptyMap()));

        assertEquals(0, result.getExitCode());
        assertEquals(directory.getCanonicalPath(), result.getStdout().trim());
    }

    @Test
    public void localRuntimeScopesFilesAndWorkingDirectoryByConversation() throws Exception {
        File conversations = temporaryFolder.newFolder("local-conversations");
        LocalSkillRuntime runtime = LocalSkillRuntime.builder()
            .conversationsRoot(conversations.getAbsolutePath())
            .conversationId("conversation-a")
            .build();

        String workspace = new File(conversations, "conversation-a").getCanonicalPath();
        assertEquals(workspace, new File(runtime.getDefaultWorkingDirectory()).getCanonicalPath());
        runtime.getFileSystem().writeText("output/report.txt", "conversation-a");
        assertEquals("conversation-a", new String(Files.readAllBytes(
            new File(workspace, "output/report.txt").toPath()), StandardCharsets.UTF_8));

        SkillExecutionResult pwd = runtime.execute(new SkillExecutionRequest(
            "pwd", null, 5000, Collections.<String, String>emptyMap()));
        assertEquals(workspace, new File(pwd.getStdout().trim()).getCanonicalPath());
        assertWorkspacePathRejected(runtime, "../conversation-b/private.txt");
        assertWorkspacePathRejected(runtime, new File(conversations, "conversation-b/private.txt").getAbsolutePath());
        try {
            runtime.execute(new SkillExecutionRequest("pwd", temporaryFolder.getRoot().getAbsolutePath(), 5000,
                Collections.<String, String>emptyMap()));
            fail("Expected working directory outside the conversation workspace to be rejected");
        } catch (SkillRuntimeException expected) {
            assertTrue(expected.getMessage().contains("outside the conversation workspace"));
        }
        runtime.close();
    }

    @Test
    public void conversationWorkspaceAllowsDotsButRejectsDotSegments() throws Exception {
        File conversations = temporaryFolder.newFolder("conversation-id-validation");
        LocalSkillRuntime runtime = LocalSkillRuntime.builder()
            .conversationsRoot(conversations.getAbsolutePath())
            .conversationId("thread.2026-07")
            .build();
        assertTrue(runtime.getDefaultWorkingDirectory().endsWith("thread.2026-07"));
        runtime.close();

        try {
            LocalSkillRuntime.builder().conversationId("..");
            fail("Expected a dot segment conversation ID to be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("conversationId"));
        }
    }

    @Test
    public void scopedLocalRuntimeCopiesSkillAndRunsBootstrapInsideConversation() throws Exception {
        File conversations = temporaryFolder.newFolder("resource-conversations");
        File skillDirectory = temporaryFolder.newFolder("copied-skill");
        File resource = new File(skillDirectory, "resource.txt");
        Files.write(resource.toPath(), "resource".getBytes(StandardCharsets.UTF_8));
        Skill skill = new Skill(skillDirectory.getAbsolutePath(),
            Collections.<String, Object>singletonMap("name", "copied"), "body");
        SkillRuntimeConfig config = SkillRuntimeConfig.builder()
            .bootstrapCommand("printf generated > generated.sh", 5000)
            .build();
        LocalSkillRuntime runtime = LocalSkillRuntime.builder()
            .conversationsRoot(conversations.getAbsolutePath())
            .conversationId("conversation-a")
            .build();

        List<Skill> prepared = runtime.prepare(new SkillPreparationRequest(Collections.singletonList(skill),
            Collections.singletonMap(skill.name(), config)));
        String runtimeBase = prepared.get(0).getBasePath();
        assertTrue(runtimeBase.startsWith(new File(conversations, "conversation-a/skills").toPath()
            .toAbsolutePath().normalize().toString()));
        assertFalse(runtimeBase.equals(skillDirectory.getAbsolutePath()));
        assertEquals("resource", runtime.getFileSystem().readText(runtimeBase + "/resource.txt", 100));
        assertEquals("generated", runtime.getFileSystem().readText(runtimeBase + "/generated.sh", 100));
        assertFalse(new File(skillDirectory, "generated.sh").exists());
        runtime.getFileSystem().writeText(runtimeBase + "/runtime-created.txt", "persisted");
        runtime.close();

        LocalSkillRuntime continued = LocalSkillRuntime.builder()
            .conversationsRoot(conversations.getAbsolutePath())
            .conversationId("conversation-a")
            .build();
        List<Skill> continuedSkills = continued.prepare(new SkillPreparationRequest(
            Collections.singletonList(skill), Collections.<String, SkillRuntimeConfig>emptyMap()));
        assertEquals(runtimeBase, continuedSkills.get(0).getBasePath());
        assertEquals("persisted", continued.getFileSystem().readText(
            runtimeBase + "/runtime-created.txt", 100));
        assertWorkspacePathRejected(continued, resource.getAbsolutePath());
        continued.close();
    }

    @Test
    public void localRuntimePersistsEnvironmentAndBootstrapsOnce() throws Exception {
        File skillDirectory = temporaryFolder.newFolder("configured-local-skill");
        File marker = new File(skillDirectory, "bootstrap.log");
        Skill skill = new Skill(skillDirectory.getAbsolutePath(),
            Collections.<String, Object>singletonMap("name", "configured-local"), "body");
        SkillRuntimeConfig config = SkillRuntimeConfig.builder()
            .environment("SKILL_RUNTIME_VALUE", "configured")
            .bootstrapCommand("printf '%s\\n' \"$SKILL_RUNTIME_VALUE\" >> bootstrap.log", 5000)
            .build();
        SkillPreparationRequest request = new SkillPreparationRequest(
            Collections.singletonList(skill), Collections.singletonMap(skill.name(), config));
        LocalSkillRuntime runtime = new LocalSkillRuntime();

        runtime.prepare(request);
        runtime.prepare(request);
        SkillExecutionResult result = runtime.execute(new SkillExecutionRequest(
            "printf '%s' \"$SKILL_RUNTIME_VALUE\"", skillDirectory.getAbsolutePath(), 5000,
            Collections.<String, String>emptyMap()));

        assertEquals("configured\n", result.getStdout());
        assertEquals("configured\n", new String(Files.readAllBytes(marker.toPath()), StandardCharsets.UTF_8));
        runtime.close();
    }

    @Test
    public void failedLocalBootstrapIsNotMarkedAsPrepared() throws Exception {
        File skillDirectory = temporaryFolder.newFolder("retry-bootstrap-skill");
        Skill skill = new Skill(skillDirectory.getAbsolutePath(),
            Collections.<String, Object>singletonMap("name", "retry-bootstrap"), "body");
        LocalSkillRuntime runtime = new LocalSkillRuntime();
        SkillRuntimeConfig failing = SkillRuntimeConfig.builder()
            .bootstrapCommand("exit 7", 5000)
            .build();

        try {
            runtime.prepare(new SkillPreparationRequest(Collections.singletonList(skill),
                Collections.singletonMap(skill.name(), failing)));
            fail("Expected bootstrap failure");
        } catch (SkillRuntimeException expected) {
            assertTrue(expected.getMessage().contains("exit code 7"));
        }

        SkillRuntimeConfig succeeding = SkillRuntimeConfig.builder()
            .bootstrapCommand("printf ready > bootstrap.ready", 5000)
            .build();
        runtime.prepare(new SkillPreparationRequest(Collections.singletonList(skill),
            Collections.singletonMap(skill.name(), succeeding)));

        assertEquals("ready", new String(Files.readAllBytes(
            new File(skillDirectory, "bootstrap.ready").toPath()), StandardCharsets.UTF_8));
        runtime.close();
    }

    @Test
    public void localRuntimeListsDirectFilesAndDirectories() throws Exception {
        File directory = temporaryFolder.newFolder("local-list");
        File childDirectory = new File(directory, "src");
        assertTrue(childDirectory.mkdir());
        File childFile = new File(directory, "README.md");
        Files.write(childFile.toPath(), "readme".getBytes(StandardCharsets.UTF_8));
        File nestedFile = new File(childDirectory, "Main.java");
        Files.write(nestedFile.toPath(), "class Main {}".getBytes(StandardCharsets.UTF_8));

        List<SkillFileInfo> entries = new LocalSkillRuntime().getFileSystem()
            .listDirectory(directory.getAbsolutePath(), 2, 100);

        assertEquals(3, entries.size());
        Map<String, SkillFileInfo> entriesByPath = new HashMap<>();
        for (SkillFileInfo entry : entries) {
            entriesByPath.put(entry.getPath(), entry);
        }
        assertFalse(entriesByPath.get(childFile.toPath().toAbsolutePath().normalize().toString()).isDirectory());
        assertTrue(entriesByPath.get(childDirectory.toPath().toAbsolutePath().normalize().toString()).isDirectory());
        assertFalse(entriesByPath.get(nestedFile.toPath().toAbsolutePath().normalize().toString()).isDirectory());
    }

    @Test
    public void runtimeFileCanBeReadAsBytesAndDownloadedToLocalPath() throws Exception {
        byte[] expected = new byte[]{0, 1, 2, 3, 127, (byte) 255};
        File source = new File(temporaryFolder.newFolder("runtime-output"), "report.bin");
        Files.write(source.toPath(), expected);
        SkillRuntimeFileSystem files = new LocalSkillRuntime().getFileSystem();

        assertArrayEquals(expected, files.readBytes(source.getAbsolutePath(), 1024));

        File destination = new File(temporaryFolder.newFolder("downloads"), "report.bin");
        assertEquals(destination.getCanonicalFile().toPath(), files.download(
            source.getAbsolutePath(), destination.toPath()).toFile().getCanonicalFile().toPath());
        assertArrayEquals(expected, Files.readAllBytes(destination.toPath()));

        ByteArrayOutputStream thirdPartyDestination = new ByteArrayOutputStream();
        files.download(source.getAbsolutePath(), thirdPartyDestination);
        assertArrayEquals(expected, thirdPartyDestination.toByteArray());
    }

    @Test
    public void remoteUploadPolicyExcludesCommonCredentialFiles() throws Exception {
        File root = temporaryFolder.newFolder("upload-policy");
        File gitDirectory = new File(root, ".git");
        assertTrue(gitDirectory.mkdir());

        assertFalse(SkillRuntimeFiles.shouldVisitDirectory(root.toPath(), gitDirectory.toPath()));
        assertFalse(SkillRuntimeFiles.shouldUploadFile(root.toPath(), new File(root, ".env").toPath()));
        assertFalse(SkillRuntimeFiles.shouldUploadFile(root.toPath(), new File(root, "credentials.json").toPath()));
        assertTrue(SkillRuntimeFiles.shouldUploadFile(root.toPath(), new File(root, "SKILL.md").toPath()));
    }

    /**
     * 用指定的失效时间发布一个 Runtime 文件，返回工具给模型的文本。
     *
     * @param expiresAt 失效时间；{@code null} 表示永久地址或未知
     */
    private static String publishWithExpiry(Long expiresAt) {
        RecordingRuntime runtime = new RecordingRuntime();
        runtime.fileSystem.writeText("/runtime/output/report.txt", "report-bytes");
        FilePublisher publisher = request -> PublishedFile.builder()
            .url("https://files.example.test/attachments/report.txt")
            .fileName(request.getFileName())
            .contentType(request.getContentType())
            .contentLength(request.getContentLength())
            .expiresAt(expiresAt)
            .build();
        Tool publishTool = tool(
            ToolScanner.scan(new SkillRuntimeFilePublishTools(runtime, publisher)), "publish_file");
        Map<String, Object> args = new HashMap<>();
        args.put("filePath", "/runtime/output/report.txt");
        return publishTool.invoke(args).toString();
    }

    /**
     * 只传 {@code offset}、不传 {@code headLimit} 时，跳过前 N 条不能影响后续文件的遍历。
     *
     * <p>{@code headLimit} 缺省为 {@link Integer#MAX_VALUE}，与 {@code offset} 相加会溢出成负数，
     * 旧实现因此读完第一个命中文件就结束遍历，后面的文件被静默漏掉。</p>
     */
    @Test
    public void grepKeepsScanningFilesWhenOnlyOffsetIsProvided() {
        RecordingRuntime runtime = new RecordingRuntime();
        runtime.fileSystem.writeText("/runtime/a.txt", "alpha\n");
        runtime.fileSystem.writeText("/runtime/b.txt", "alpha again\n");
        Tool grepTool = tool(ToolScanner.scan(new SkillRuntimeSearchTools(runtime)), "grep");

        Map<String, Object> args = new HashMap<>();
        args.put("pattern", "alpha");
        args.put("path", "/runtime");
        args.put("offset", 1);

        assertEquals("/runtime/b.txt", grepTool.invoke(args).toString());
    }

    /**
     * 只传 {@code offset} 时，命中条数超过该偏移量也必须能正常截取结果，而不是抛下标越界。
     */
    @Test
    public void grepPagesResultsWithoutIntegerOverflow() {
        RecordingRuntime runtime = new RecordingRuntime();
        for (int i = 1; i <= 3; i++) {
            runtime.fileSystem.writeText("/runtime/file" + i + ".txt", "needle\n");
        }
        Tool grepTool = tool(ToolScanner.scan(new SkillRuntimeSearchTools(runtime)), "grep");

        Map<String, Object> args = new HashMap<>();
        args.put("pattern", "needle");
        args.put("path", "/runtime");
        args.put("offset", 1);

        String result = grepTool.invoke(args).toString();

        assertFalse(result, result.startsWith("Error"));
        assertEquals("/runtime/file2.txt\n/runtime/file3.txt", result);
    }

    private static Tool tool(List<Tool> tools, String name) {
        for (Tool tool : tools) {
            if (name.equals(tool.getName())) {
                return tool;
            }
        }
        throw new AssertionError("Tool not found: " + name);
    }

    private static void assertWorkspacePathRejected(LocalSkillRuntime runtime, String path) {
        try {
            runtime.getFileSystem().readText(path, 100);
            fail("Expected path outside the conversation workspace to be rejected: " + path);
        } catch (SkillRuntimeException expected) {
            assertTrue(expected.getMessage().contains("outside the conversation workspace"));
        }
    }

    private static class RecordingRuntime implements SkillRuntime {

        private SkillExecutionRequest lastRequest;
        private int prepareCalls;
        private int preparedSkillCount;
        private final MemoryFileSystem fileSystem = new MemoryFileSystem();

        @Override
        public String getName() {
            return "recording";
        }

        @Override
        public List<Skill> prepare(SkillPreparationRequest request) {
            prepareCalls++;
            preparedSkillCount = request.getSkills().size();
            List<Skill> prepared = new java.util.ArrayList<>();
            for (Skill skill : request.getSkills()) {
                prepared.add(new Skill("/runtime/" + skill.name(), skill.getFrontMatter(), skill.getContent()));
            }
            return prepared;
        }

        @Override
        public String getDefaultWorkingDirectory() {
            return "/runtime";
        }

        @Override
        public SkillRuntimeFileSystem getFileSystem() {
            return fileSystem;
        }

        @Override
        public SkillExecutionResult execute(SkillExecutionRequest request) {
            this.lastRequest = request;
            return new SkillExecutionResult(0, "remote output\n", "", false);
        }

        @Override
        public void close() {
        }
    }

    private static class MemoryFileSystem implements SkillRuntimeFileSystem {

        private final Map<String, String> values = new LinkedHashMap<>();

        @Override
        public InputStream openInputStream(String path) {
            String value = values.get(path);
            if (value == null) {
                throw new SkillRuntimeException("missing: " + path);
            }
            return new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public String readText(String path, int maxBytes) {
            String value = values.get(path);
            if (value == null) {
                throw new SkillRuntimeException("missing: " + path);
            }
            return value;
        }

        @Override
        public void writeText(String path, String content) {
            values.put(path, content);
        }

        @Override
        public SkillFileInfo stat(String path) {
            if (values.containsKey(path)) {
                return new SkillFileInfo(path, false, values.get(path).length(), 0);
            }
            String prefix = path.endsWith("/") ? path : path + "/";
            for (String file : values.keySet()) {
                if (file.startsWith(prefix)) {
                    return new SkillFileInfo(path, true, 0, 0);
                }
            }
            return null;
        }

        @Override
        public List<SkillFileInfo> listFiles(String path, int maxDepth, int maxResults) {
            List<SkillFileInfo> result = new ArrayList<>();
            String prefix = path.endsWith("/") ? path : path + "/";
            for (Map.Entry<String, String> entry : values.entrySet()) {
                if ((entry.getKey().equals(path) || entry.getKey().startsWith(prefix)) && result.size() < maxResults) {
                    result.add(new SkillFileInfo(entry.getKey(), false, entry.getValue().length(), 0));
                }
            }
            return result;
        }

        @Override
        public List<SkillFileInfo> listDirectory(String path, int maxDepth, int maxResults) {
            List<SkillFileInfo> result = new ArrayList<>();
            if (values.containsKey(path)) {
                result.add(new SkillFileInfo(path, false, values.get(path).length(), 0));
                return result;
            }
            String prefix = path.endsWith("/") ? path : path + "/";
            Map<String, SkillFileInfo> entries = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : values.entrySet()) {
                if (!entry.getKey().startsWith(prefix)) {
                    continue;
                }
                String relative = entry.getKey().substring(prefix.length());
                String[] segments = relative.split("/");
                String current = path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
                for (int i = 0; i < segments.length - 1 && i < maxDepth; i++) {
                    current += "/" + segments[i];
                    entries.put(current, new SkillFileInfo(current, true, 0, 0));
                }
                if (segments.length <= maxDepth) {
                    entries.put(entry.getKey(), new SkillFileInfo(entry.getKey(), false, entry.getValue().length(), 0));
                }
            }
            for (SkillFileInfo info : entries.values()) {
                if (result.size() >= maxResults) {
                    break;
                }
                result.add(info);
            }
            return result;
        }
    }
}
