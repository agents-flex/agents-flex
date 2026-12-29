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

import com.agentsflex.core.model.chat.tool.annotation.ToolDef;
import com.agentsflex.core.model.chat.tool.annotation.ToolParam;
import com.agentsflex.core.util.StringUtil;
import com.agentsflex.skill.runtime.SkillFileInfo;
import com.agentsflex.skill.runtime.SkillRuntime;
import com.agentsflex.skill.runtime.SkillRuntimeFileSystem;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 基于 Runtime 文件系统原语实现的 ls、glob 和 grep 浏览与搜索工具。
 *
 * <p>搜索过程由 Java 完成，不依赖目标环境预装 {@code grep}、{@code find} 或
 * {@code ripgrep}。工具先通过 {@link SkillRuntimeFileSystem#listFiles(String, int, int)}
 * 获取候选文件，再应用 glob、文件类型、大小和忽略目录规则，使本地与远程 Runtime
 * 获得一致行为。</p>
 */
public class SkillRuntimeSearchTools {

    private static final int DEFAULT_LS_RESULTS = 1000;
    private static final int MAX_DEPTH = 100;
    private static final int MAX_FILES = 5000;
    private static final int MAX_GLOB_RESULTS = 1000;
    private static final int MAX_FILE_BYTES = 2 * 1024 * 1024;
    private static final int MAX_OUTPUT_LENGTH = 100000;
    private static final int MAX_LINE_LENGTH = 10000;
    private static final Set<String> IGNORED_DIRS = new LinkedHashSet<>(Arrays.asList(
        ".git", "node_modules", "target", "build", ".idea", ".vscode", "dist", "__pycache__",
        ".gradle", ".mvn"));
    private static final Map<String, List<String>> TYPE_PATTERNS = typePatterns();

    private final SkillRuntime runtime;
    private final SkillRuntimeFileSystem files;

    /**
     * @param runtime 文件搜索实际发生的 Runtime
     */
    public SkillRuntimeSearchTools(SkillRuntime runtime) {
        if (runtime == null) {
            throw new IllegalArgumentException("runtime must not be null");
        }
        this.runtime = runtime;
        this.files = runtime.getFileSystem();
    }

    /**
     * 按指定深度列出 Runtime 文件或目录内容。
     *
     * @param path      可选目录；为空时使用 Runtime 默认工作目录
     * @param depth     递归深度；为空或非正数时默认为 1
     * @param maxResult 最大返回条目数；为空或非正数时默认为 1000
     * @return 带文件和目录类型标记的相对路径
     */
    @ToolDef(name = "ls", description = "Lists files and directories inside the configured skill runtime. "
        + "Use depth to recurse (default 1) and maxResult to limit entries (default 1000, maximum 5000). "
        + "Skips common noise directories and labels each entry as [dir] or [file].")
    public String ls(
        @ToolParam(name = "path", description = "Optional runtime-visible file or directory", required = false)
        String path,
        @ToolParam(name = "depth", description = "Optional recursion depth; 1 lists immediate children", required = false)
        Integer depth,
        @ToolParam(name = "maxResult", description = "Optional maximum number of entries to return", required = false)
        Integer maxResult) {
        String root = defaultPath(path);
        int maxDepth = depth != null && depth > 0 ? Math.min(depth, MAX_DEPTH) : 1;
        int resultLimit = maxResult != null && maxResult > 0
            ? Math.min(maxResult, MAX_FILES) : DEFAULT_LS_RESULTS;
        try {
            String resolvedRoot = resolveSearchRoot(root);
            List<SkillFileInfo> entries = new ArrayList<>();
            for (SkillFileInfo entry : files.listDirectory(root, maxDepth, MAX_FILES)) {
                if (!isIgnored(entry.getPath(), resolvedRoot)) {
                    entries.add(entry);
                }
            }
            if (entries.isEmpty()) {
                return "Directory is empty: " + root;
            }
            entries.sort(Comparator.comparing(SkillFileInfo::isDirectory).reversed()
                .thenComparing(entry -> relativePath(entry.getPath(), resolvedRoot)));
            StringBuilder result = new StringBuilder();
            result.append(root).append('\n');
            int resultCount = Math.min(entries.size(), resultLimit);
            for (int i = 0; i < resultCount; i++) {
                SkillFileInfo entry = entries.get(i);
                result.append(entry.isDirectory() ? "  [dir]  " : "  [file] ")
                    .append(relativePath(entry.getPath(), resolvedRoot)).append('\n');
            }
            if (entries.size() > resultLimit) {
                result.append("  ... (limit of ").append(resultLimit)
                    .append(" reached; use a smaller depth or narrow the path)");
            }
            return result.toString().trim();
        } catch (RuntimeException e) {
            return "Error listing " + root + " in " + runtime.getName() + " runtime: " + e.getMessage();
        }
    }

    /**
     * 按 glob 模式查找 Runtime 内文件。
     *
     * @param pattern glob 模式，例如“任意目录下的所有 Python 文件”
     * @param path    可选起始目录；为空时使用 Runtime 默认工作目录
     * @return 按修改时间倒序排列的文件路径
     */
    @ToolDef(name = "glob", description = "Finds files by glob pattern inside the configured skill runtime. "
        + "Supports patterns such as **/*.py and never searches the host for a remote runtime.")
    public String glob(
        @ToolParam(name = "pattern", description = "Glob pattern") String pattern,
        @ToolParam(name = "path", description = "Optional runtime-visible directory", required = false) String path) {
        if (StringUtil.noText(pattern)) {
            return "Error: The glob pattern must not be empty";
        }
        String root = defaultPath(path);
        try {
            String resolvedRoot = resolveSearchRoot(root);
            List<SkillFileInfo> matches = new ArrayList<>();
            for (SkillFileInfo file : files.listFiles(root, MAX_DEPTH, MAX_FILES)) {
                if (!file.isDirectory() && !isIgnored(file.getPath(), resolvedRoot)
                    && matchesGlob(file.getPath(), resolvedRoot, pattern.trim())) {
                    matches.add(file);
                }
            }
            if (matches.isEmpty()) {
                return "No files found matching pattern: " + pattern;
            }
            matches.sort(Comparator.comparingLong(SkillFileInfo::getModifiedTimeMillis).reversed()
                .thenComparing(SkillFileInfo::getPath));
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < Math.min(matches.size(), MAX_GLOB_RESULTS); i++) {
                result.append(matches.get(i).getPath()).append('\n');
            }
            return result.toString().trim();
        } catch (RuntimeException e) {
            return "Error executing glob in " + runtime.getName() + " runtime: " + e.getMessage();
        }
    }

    /**
     * 使用 Java 正则表达式搜索 Runtime 内的 UTF-8 文本文件。
     *
     * <p>支持输出匹配内容、仅输出文件名或统计次数，并可按 glob、常见文件类型、上下文
     * 行、大小写和多行模式过滤。二进制文件、无法按文本读取的文件和超过大小限制的文件
     * 会被跳过。</p>
     *
     * @param pattern         Java 正则表达式
     * @param path            可选的 Runtime 文件或目录
     * @param glob            可选 glob 文件过滤器
     * @param outputMode      {@code content}、{@code files_with_matches} 或 {@code count}
     * @param contextBefore   匹配前上下文行数
     * @param contextAfter    匹配后上下文行数
     * @param context         同时设置匹配前后上下文行数
     * @param showLineNumbers 是否显示行号
     * @param caseInsensitive 是否忽略大小写
     * @param type            文件类型快捷过滤，例如 {@code java}、{@code py}、{@code md}
     * @param headLimit       最大结果条数
     * @param offset          跳过的结果条数
     * @param multiline       是否允许正则跨行匹配
     * @return 搜索结果或错误信息
     */
    @ToolDef(name = "grep", description = "Searches UTF-8 file contents with a Java regular expression inside the configured skill runtime. "
        + "Supports content, files_with_matches, and count output modes.")
    public String grep(
        @ToolParam(name = "pattern", description = "Java regular expression") String pattern,
        @ToolParam(name = "path", description = "Optional runtime-visible file or directory", required = false) String path,
        @ToolParam(name = "glob", description = "Optional glob file filter", required = false) String glob,
        @ToolParam(name = "outputMode", description = "content, files_with_matches, or count", required = false)
        String outputMode,
        @ToolParam(name = "contextBefore", description = "Context lines before matches", required = false) Integer contextBefore,
        @ToolParam(name = "contextAfter", description = "Context lines after matches", required = false) Integer contextAfter,
        @ToolParam(name = "context", description = "Context lines before and after matches", required = false) Integer context,
        @ToolParam(name = "showLineNumbers", description = "Show line numbers; defaults to true", required = false)
        Boolean showLineNumbers,
        @ToolParam(name = "caseInsensitive", description = "Case-insensitive search", required = false)
        Boolean caseInsensitive,
        @ToolParam(name = "type", description = "Optional file type such as java, py, js, or md", required = false)
        String type,
        @ToolParam(name = "headLimit", description = "Maximum result entries", required = false) Integer headLimit,
        @ToolParam(name = "offset", description = "Result entries to skip", required = false) Integer offset,
        @ToolParam(name = "multiline", description = "Allow matches across lines", required = false) Boolean multiline) {
        if (StringUtil.noText(pattern)) {
            return "Error: The grep pattern must not be empty";
        }
        int flags = Pattern.MULTILINE;
        if (Boolean.TRUE.equals(caseInsensitive)) {
            flags |= Pattern.CASE_INSENSITIVE;
        }
        if (Boolean.TRUE.equals(multiline)) {
            flags |= Pattern.DOTALL;
        }
        final Pattern regex;
        try {
            regex = Pattern.compile(pattern, flags);
        } catch (RuntimeException e) {
            return "Error: Invalid regex pattern: " + e.getMessage();
        }

        String mode = StringUtil.hasText(outputMode) ? outputMode : "files_with_matches";
        if (!("content".equals(mode) || "files_with_matches".equals(mode) || "count".equals(mode))) {
            return "Error: Unsupported outputMode: " + mode;
        }
        int before = Math.max(0, context != null ? context : contextBefore == null ? 0 : contextBefore);
        int after = Math.max(0, context != null ? context : contextAfter == null ? 0 : contextAfter);
        int skip = Math.max(0, offset == null ? 0 : offset);
        int limit = headLimit != null && headLimit > 0 ? headLimit : Integer.MAX_VALUE;
        // 默认 limit 为 Integer.MAX_VALUE，用 long 计算分页上界，避免加上 offset 后溢出。
        long stopAfter = (long) skip + limit;
        List<String> results = new ArrayList<>();
        String root = defaultPath(path);

        try {
            String resolvedRoot = resolveSearchRoot(root);
            for (SkillFileInfo file : files.listFiles(root, MAX_DEPTH, MAX_FILES)) {
                if (file.isDirectory() || file.getSize() > MAX_FILE_BYTES || isIgnored(file.getPath(), resolvedRoot)
                    || !matchesFilters(file.getPath(), resolvedRoot, glob, type)) {
                    continue;
                }
                String content;
                try {
                    content = files.readText(file.getPath(), MAX_FILE_BYTES);
                } catch (RuntimeException ignored) {
                    continue;
                }
                if (Boolean.TRUE.equals(multiline)) {
                    addMultilineResults(results, file.getPath(), content, regex, mode);
                } else {
                    addLineResults(results, file.getPath(), content, regex, mode, before, after,
                        showLineNumbers == null || showLineNumbers);
                }
                if (results.size() >= stopAfter) {
                    break;
                }
            }
            if (results.isEmpty()) {
                return "No matches found for pattern: " + pattern;
            }
            int from = Math.min(skip, results.size());
            int to = (int) Math.min(results.size(), stopAfter);
            String joined = String.join("\n", results.subList(from, to));
            return joined.length() > MAX_OUTPUT_LENGTH
                ? joined.substring(0, MAX_OUTPUT_LENGTH) + "\n... (output truncated)" : joined;
        } catch (RuntimeException e) {
            return "Error executing grep in " + runtime.getName() + " runtime: " + e.getMessage();
        }
    }

    private void addLineResults(List<String> results, String path, String content, Pattern regex, String mode,
                                int before, int after, boolean lineNumbers) {
        String[] lines = content.split("\\r?\\n", -1);
        Set<Integer> matched = new LinkedHashSet<>();
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].length() <= MAX_LINE_LENGTH) {
                Matcher matcher = regex.matcher(lines[i]);
                boolean found = false;
                while (matcher.find()) {
                    found = true;
                    count++;
                }
                if (found) {
                    matched.add(i);
                }
            }
        }
        if (matched.isEmpty()) {
            return;
        }
        if ("files_with_matches".equals(mode)) {
            results.add(path);
            return;
        }
        if ("count".equals(mode)) {
            results.add(path + ":" + count);
            return;
        }
        int nextLine = 0;
        for (int line : matched) {
            int start = Math.max(nextLine, line - before);
            int end =  (int) Math.min(lines.length - 1, (long) line + after);
            for (int i = start; i <= end; i++) {
                String prefix = lineNumbers ? (i + 1) + (matched.contains(i) ? ":  " : "- ") : "";
                results.add(path + ":" + prefix + lines[i]);
            }
            nextLine = end + 1;
        }
    }

    private void addMultilineResults(List<String> results, String path, String content, Pattern regex, String mode) {
        Matcher matcher = regex.matcher(content);
        int count = 0;
        List<String> snippets = new ArrayList<>();
        while (matcher.find()) {
            count++;
            if ("content".equals(mode)) {
                String value = matcher.group();
                snippets.add(path + ":" + value.substring(0, Math.min(value.length(), MAX_LINE_LENGTH)));
            }
        }
        if (count == 0) {
            return;
        }
        if ("files_with_matches".equals(mode)) {
            results.add(path);
        } else if ("count".equals(mode)) {
            results.add(path + ":" + count);
        } else {
            results.addAll(snippets);
        }
    }

    private String defaultPath(String path) {
        return StringUtil.hasText(path) ? path : runtime.getDefaultWorkingDirectory();
    }

    private String resolveSearchRoot(String root){
        SkillFileInfo info = files.stat(root);
        return info == null ? root : info.getPath();
    }

    private static String relativePath(String path, String root) {
        String normalizedPath = path.replace('\\', '/');
        String normalizedRoot = normalizeRoot(root);
        String prefix = "/".equals(normalizedRoot) ? normalizedRoot : normalizedRoot + "/";
        if (normalizedPath.startsWith(prefix)) {
            return normalizedPath.substring(prefix.length());
        }
        if (normalizedPath.equals(normalizedRoot)) {
            int separator = normalizedPath.lastIndexOf('/');
            return separator >= 0 ? normalizedPath.substring(separator + 1) : normalizedPath;
        }
        return normalizedPath;
    }

    private static boolean matchesFilters(String file, String root, String glob, String type) {
        if (StringUtil.hasText(glob) && !matchesGlob(file, root, glob)) {
            return false;
        }
        if (StringUtil.hasText(type)) {
            List<String> patterns = TYPE_PATTERNS.get(type.toLowerCase());
            if (patterns != null) {
                for (String pattern : patterns) {
                    if (matchesGlob(file, root, pattern)) {
                        return true;
                    }
                }
                return false;
            }
        }
        return true;
    }

    private static boolean matchesGlob(String file, String root, String pattern) {
        String normalizedFile = file.replace('\\', '/');
        String normalizedRoot = normalizeRoot(root);
        String prefix = "/".equals(normalizedRoot) ? normalizedRoot : normalizedRoot + "/";
        String relative = normalizedFile.startsWith(prefix)
            ? normalizedFile.substring(prefix.length()) : normalizedFile;
        String basePattern, recursivePattern;
        while (pattern.length() > 3 && pattern.startsWith("**/")) {
            pattern = pattern.substring(3);
        }
        basePattern = pattern;
        recursivePattern = basePattern.startsWith("**/") ? basePattern : "**/" + basePattern;
        PathMatcher baseMatcher = FileSystems.getDefault().getPathMatcher("glob:" + basePattern);
        PathMatcher recursiveMatcher = FileSystems.getDefault().getPathMatcher("glob:" + recursivePattern);
        Path relativePath = Paths.get(relative);
        return baseMatcher.matches(relativePath) || recursiveMatcher.matches(relativePath);
    }

    private static boolean isIgnored(String path, String root) {
        String normalizedPath = path.replace('\\', '/');
        String normalizedRoot = normalizeRoot(root);
        if(normalizedPath.equals(normalizedRoot)) {
            return false;
        }
        String prefix = "/".equals(normalizedRoot) ? normalizedRoot : normalizedRoot + "/";
        String relative = normalizedPath.startsWith(prefix)
            ? normalizedPath.substring(prefix.length()) : normalizedPath;
        String normalized = "/" + relative + "/";
        for (String segment : IGNORED_DIRS) {
            if (normalized.contains("/" + segment + "/")) {
                return true;
            }
        }
        return false;
    }

    private static String normalizeRoot(String root) {
        String normalized = root.replace('\\', '/');
        while (normalized.length() > 1 && normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private static Map<String, List<String>> typePatterns() {
        Map<String, List<String>> values = new HashMap<>();
        values.put("java", Arrays.asList("*.java", "*.jsp"));
        values.put("js", Arrays.asList("*.js", "*.jsx"));
        values.put("ts", Arrays.asList("*.ts", "*.tsx"));
        values.put("py", Collections.singletonList("*.py"));
        values.put("rust", Collections.singletonList("*.rs"));
        values.put("go", Collections.singletonList("*.go"));
        values.put("json", Collections.singletonList("*.json"));
        values.put("yaml", Arrays.asList("*.yaml", "*.yml"));
        values.put("md", Arrays.asList("*.md", "*.markdown"));
        values.put("sh", Arrays.asList("*.sh", "*.bash"));
        return values;
    }
}
