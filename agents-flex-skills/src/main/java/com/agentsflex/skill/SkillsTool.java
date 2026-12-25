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
package com.agentsflex.skill;


import com.agentsflex.core.model.chat.tool.Parameter;
import com.agentsflex.core.model.chat.tool.Tool;
import com.agentsflex.core.model.chat.tool.ToolScanner;
import com.agentsflex.skill.artifact.SkillArtifact;
import com.agentsflex.skill.artifact.SkillArtifactStore;
import com.agentsflex.skill.file.FilePublisher;
import com.agentsflex.skill.local.LocalSkillRuntime;
import com.agentsflex.skill.runtime.SkillPreparationRequest;
import com.agentsflex.skill.runtime.SkillRuntime;
import com.agentsflex.skill.runtime.SkillRuntimeConfig;
import com.agentsflex.skill.tools.SkillRuntimeFilePublishTools;
import com.agentsflex.skill.tools.SkillRuntimeFileTools;
import com.agentsflex.skill.tools.SkillRuntimeSearchTools;
import com.agentsflex.skill.tools.SkillRuntimeShellTools;
import com.agentsflex.skill.util.Skills;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 将文件系统中的 Skills 注册为模型工具，并统一绑定到一个 {@link SkillRuntime}。
 *
 * <p>该类同时解决两个问题：</p>
 * <ol>
 *     <li>构建 {@code skill} 工具，让模型先看到可用 Skill 的元数据，并按名称加载
 *     {@code SKILL.md} 正文；</li>
 *     <li>通过 {@link Builder#buildTools()} 注册由同一个 Runtime 驱动的 bash、文件和
 *     搜索工具，保证 Skill 指令中的后续操作不会意外回到宿主机执行。</li>
 * </ol>
 *
 * <p>默认使用 {@link LocalSkillRuntime}。生产环境如果需要隔离脚本，应显式配置
 * OpenSandbox、AIO Sandbox 或其他远程 Runtime。</p>
 *
 * @author Christian Tzolov
 * @author Micahel Yang
 */
public class SkillsTool {

    private static final String TOOL_DESCRIPTION_TEMPLATE = "Execute a skill within the main conversation\n" +
        "\n" +
        "<skills_instructions>\n" +
        "When users ask you to perform tasks, check if any of the available skills below can help complete the task more effectively. Skills provide specialized capabilities and domain knowledge.\n" +
        "\n" +
        "How to use skills:\n" +
        "- Invoke skills using this tool with the skill name only (no arguments)\n" +
        "- When you invoke a skill, you will see <command-message>The \"{name}\" skill is loading</command-message>\n" +
        "- The skill's prompt will expand and provide detailed instructions on how to complete the task\n" +
        "\n" +
        "NOTE: The response starts with the base directory inside the configured skill runtime. Use only the runtime-backed bash, read, write, edit, ls, glob, and grep tools for runtime resources.\n" +
        "When publish_file is available, use it by default as the final delivery step whenever the task produces a final file for the user, even if the user did not explicitly ask for a URL or link. Also use it when the user asks to send, give, attach, open, download, or share a runtime file. Return the published URL, never an internal runtime path. Do not publish temporary or intermediate files unless explicitly requested, and do not publish when the user explicitly asks you not to.\n" +
        "Skill description follows after the base directory line.\n" +
        "\n" +
        "Important:\n" +
        "- Only use skills listed in <available_skills> below\n" +
        "- Do not invoke a skill that is already running\n" +
        "</skills_instructions>\n" +
        "\n" +
        "<available_skills>\n" +
        "%s\n" +
        "</available_skills>";


    /**
     * 创建 Skills 工具构建器。
     *
     * @return 新的构建器
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Skills 工具构建器。
     *
     * <p>可以添加多个 Skills 根目录。构建工具时只读取 Skill 元数据；模型首次调用某个 Skill 时，
     * 才会通过 {@link SkillRuntime#prepare(SkillPreparationRequest)} 准备该 Skill、初始化并重写路径。</p>
     */
    public static class Builder {

        private List<Skill> skills = new ArrayList<>();

        private String toolDescriptionTemplate = TOOL_DESCRIPTION_TEMPLATE;

        private SkillRuntime runtime = new LocalSkillRuntime();

        private final Map<String, SkillRuntimeConfig> skillRuntimeConfigs = new LinkedHashMap<>();

        private FilePublisher filePublisher;

        protected Builder() {

        }

        /**
         * 替换 {@code skill} 工具的描述模板。
         *
         * <p>模板必须包含一个 {@code %s} 占位符，用于插入可用 Skill 的 XML 摘要。</p>
         *
         * @param template 工具描述模板
         * @return 当前构建器
         */
        public Builder toolDescriptionTemplate(String template) {
            this.toolDescriptionTemplate = template;
            return this;
        }

        /**
         * 配置 Skill 资源和所有配套工具的执行环境。
         *
         * @param runtime Runtime 实现，不能为 {@code null}
         * @return 当前构建器
         */
        public Builder runtime(SkillRuntime runtime) {
            if (runtime == null) {
                throw new IllegalArgumentException("runtime must not be null");
            }
            this.runtime = runtime;
            return this;
        }

        /**
         * 为指定 Skill 配置 Runtime 环境变量和上传后的初始化命令。
         *
         * <p>配置独立于标准 {@code SKILL.md}。Skill 必须在构建前通过目录或 Artifact
         * 添加；名称错误会在 {@link #build()} 时失败。</p>
         *
         * @param skillName {@code SKILL.md} 中声明的 Skill 名称
         * @param config    Runtime 配置
         * @return 当前构建器
         */
        public Builder skillRuntimeConfig(String skillName, SkillRuntimeConfig config) {
            if (skillName == null || skillName.trim().isEmpty()) {
                throw new IllegalArgumentException("skillName must not be blank");
            }
            if (config == null) {
                throw new IllegalArgumentException("config must not be null");
            }
            this.skillRuntimeConfigs.put(skillName.trim(), config);
            return this;
        }

        /**
         * 配置 Runtime 产物的文件发布器。
         *
         * <p>配置后，{@link #buildTools()} 会额外注册 {@code publish_file} 工具。
         * 未配置时不注册该工具，因为 Runtime 文件路径本身不能自动转换为用户可访问 URL。</p>
         *
         * @param filePublisher 保存或上传文件并生成 URL 的应用实现
         * @return 当前构建器
         */
        public Builder filePublisher(FilePublisher filePublisher) {
            if (filePublisher == null) {
                throw new IllegalArgumentException("filePublisher must not be null");
            }
            this.filePublisher = filePublisher;
            return this;
        }


        /**
         * 添加一个本机 Skills 根目录。
         *
         * <p>目录会被递归扫描。对于远程 Runtime，模型首次调用对应 Skill 时才会把文件上传到
         * 远端；目录字符串本身不会直接暴露给模型。</p>
         *
         * @param skillsRootDirectory 包含一个或多个 {@code SKILL.md} 的根目录
         * @return 当前构建器
         */
        public Builder addSkillsDirectory(String skillsRootDirectory) {
            this.addSkillsDirectories(Collections.singletonList(skillsRootDirectory));
            return this;
        }

        /**
         * 从一个本机 Skills 根目录中只添加指定名称的 Skill。
         *
         * <p>Skill 名称来自 {@code SKILL.md} front matter 中的 {@code name} 字段，
         * 匹配区分大小写。筛选在 {@link SkillRuntime#prepare(SkillPreparationRequest)} 之前完成，因此未选中的
         * Skill 不会被上传到远程 Runtime，也不会出现在模型可见的工具描述中。</p>
         *
         * @param skillsRootDirectory 包含一个或多个 {@code SKILL.md} 的根目录
         * @param skillNames          要加载的 Skill 名称，不能为空
         * @return 当前构建器
         * @throws IllegalArgumentException 名称为空、指定的 Skill 不存在或名称存在歧义
         */
        public Builder addSkillsDirectory(String skillsRootDirectory, String... skillNames) {
            if (skillNames == null) {
                throw new IllegalArgumentException("skillNames must not be null");
            }
            return addSkillsDirectory(skillsRootDirectory, Arrays.asList(skillNames));
        }

        /**
         * 从一个本机 Skills 根目录中只添加指定名称的 Skill。
         *
         * @param skillsRootDirectory 包含一个或多个 {@code SKILL.md} 的根目录
         * @param skillNames          要加载的 Skill 名称集合，不能为空
         * @return 当前构建器
         * @throws IllegalArgumentException 名称为空、指定的 Skill 不存在或名称存在歧义
         */
        public Builder addSkillsDirectory(String skillsRootDirectory, Collection<String> skillNames) {
            Set<String> requestedNames = normalizeSkillNames(skillNames);
            List<Skill> loadedSkills = Skills.loadDirectory(skillsRootDirectory);
            List<Skill> selectedSkills = new ArrayList<>(requestedNames.size());
            Set<String> matchedNames = new LinkedHashSet<>();

            for (Skill skill : loadedSkills) {
                String skillName = skill.name();
                if (!requestedNames.contains(skillName)) {
                    continue;
                }
                if (!matchedNames.add(skillName)) {
                    throw new IllegalArgumentException("Multiple skills named '" + skillName
                        + "' found under directory: " + skillsRootDirectory);
                }
                selectedSkills.add(skill);
            }

            Set<String> missingNames = new LinkedHashSet<>(requestedNames);
            missingNames.removeAll(matchedNames);
            if (!missingNames.isEmpty()) {
                throw new IllegalArgumentException("Skills not found under directory '"
                    + skillsRootDirectory + "': " + missingNames);
            }

            this.skills.addAll(selectedSkills);
            return this;
        }

        /**
         * 从一个本机 Skills 根目录中按自定义条件筛选并添加 Skill。
         *
         * <p>与按名称选择相比，本方法按 {@link Skill} 元数据做通用筛选，典型用法是按
         * {@code description} 关键词过滤，例如只把与当前场景相关的 Skill 暴露给模型，
         * 控制工具描述的长度和模型选择的准确性。筛选在
         * {@link SkillRuntime#prepare(SkillPreparationRequest)} 之前完成，未选中的 Skill
         * 不会被上传到远程 Runtime，也不会出现在模型可见的工具描述中。</p>
         *
         * @param skillsRootDirectory 包含一个或多个 {@code SKILL.md} 的根目录
         * @param skillFilter         Skill 筛选条件，不能为空
         * @return 当前构建器
         * @throws IllegalArgumentException 筛选条件为空、没有 Skill 满足条件或满足条件的 Skill 名称存在歧义
         */
        public Builder addSkillsDirectory(String skillsRootDirectory, Predicate<Skill> skillFilter) {
            if (skillFilter == null) {
                throw new IllegalArgumentException("skillFilter must not be null");
            }
            List<Skill> loadedSkills = Skills.loadDirectory(skillsRootDirectory);
            List<Skill> selectedSkills = new ArrayList<>();
            Set<String> matchedNames = new LinkedHashSet<>();

            for (Skill skill : loadedSkills) {
                if (!skillFilter.test(skill)) {
                    continue;
                }
                if (!matchedNames.add(skill.name())) {
                    throw new IllegalArgumentException("Multiple skills named '" + skill.name()
                        + "' found under directory: " + skillsRootDirectory);
                }
                selectedSkills.add(skill);
            }

            if (selectedSkills.isEmpty()) {
                throw new IllegalArgumentException("No skills matched the filter under directory '"
                    + skillsRootDirectory + "'");
            }

            this.skills.addAll(selectedSkills);
            return this;
        }

        /**
         * 批量添加多个本机 Skills 根目录。
         *
         * @param skillsRootDirectories Skills 根目录列表
         * @return 当前构建器
         */
        public Builder addSkillsDirectories(List<String> skillsRootDirectories) {
            this.skills.addAll(Skills.loadDirectories(skillsRootDirectories));
            return this;
        }

        /**
         * 从 Artifact Store 加载一个已安装 Skill 的确定版本。
         *
         * <p>Store 会先把 Artifact 物化为当前节点可读的稳定目录，再沿用目录加载和
         * Runtime prepare 流程。Artifact 名称必须与 {@code SKILL.md} 中的名称一致。</p>
         *
         * @param artifactStore Artifact 的存储与本地物化实现
         * @param artifact      已安装 Skill 的确定版本
         * @return 当前构建器
         */
        public Builder addSkillArtifact(SkillArtifactStore artifactStore, SkillArtifact artifact) {
            if (artifactStore == null) {
                throw new IllegalArgumentException("artifactStore must not be null");
            }
            if (artifact == null) {
                throw new IllegalArgumentException("artifact must not be null");
            }
            String skillName = artifact.getName();
            if (skillName == null || skillName.trim().isEmpty()) {
                throw new IllegalArgumentException("artifact name must not be blank");
            }

            Path localDirectory = artifactStore.materialize(artifact);
            if (localDirectory == null) {
                throw new IllegalStateException("SkillArtifactStore.materialize must not return null");
            }
            return addSkillsDirectory(localDirectory.toString(), Collections.singleton(skillName.trim()));
        }

        /**
         * 从同一个 Artifact Store 批量加载已安装 Skills。
         *
         * @param artifactStore Artifact 的存储与本地物化实现
         * @param artifacts     已安装 Skill 版本列表
         * @return 当前构建器
         */
        public Builder addSkillArtifacts(SkillArtifactStore artifactStore,
                                         Collection<SkillArtifact> artifacts) {
            if (artifacts == null) {
                throw new IllegalArgumentException("artifacts must not be null");
            }
            for (SkillArtifact artifact : artifacts) {
                addSkillArtifact(artifactStore, artifact);
            }
            return this;
        }

        private Set<String> normalizeSkillNames(Collection<String> skillNames) {
            if (skillNames == null || skillNames.isEmpty()) {
                throw new IllegalArgumentException("skillNames must not be empty");
            }

            Set<String> normalizedNames = new LinkedHashSet<>();
            for (String skillName : skillNames) {
                if (skillName == null || skillName.trim().isEmpty()) {
                    throw new IllegalArgumentException("skillNames must not contain blank names");
                }
                normalizedNames.add(skillName.trim());
            }
            return normalizedNames;
        }

        /**
         * 只构建用于发现和加载 Skill 指令的 {@code skill} 工具。
         *
         * <p>该方法只使用本地 Skill 元数据构建工具描述，不会准备 Runtime。模型首次调用某个
         * Skill 时才会准备该 Skill；同一个工具实例内，成功准备的 Skill 会被缓存。单独使用
         * 本方法时，调用方必须自行注册与同一 Runtime 绑定的执行和文件工具。</p>
         *
         * @return Skill 加载工具
         */
        public Tool build() {
            final SkillRuntime configuredRuntime = this.runtime;
            final List<Skill> configuredSkills = Collections.unmodifiableList(new ArrayList<>(this.skills));
            // Validate Runtime Config references without activating the Runtime.
            new SkillPreparationRequest(configuredSkills, skillRuntimeConfigs);
            final PreparedSkillResolver preparedSkills = new PreparedSkillResolver(
                configuredRuntime, skillRuntimeConfigs);
            String skillsXml = configuredSkills.stream().map(Skill::toXml).collect(Collectors.joining("\n"));
            return Tool.builder()
                .name("skill")
                .description(String.format(this.toolDescriptionTemplate, skillsXml))
                .addParameter(
                    Parameter.builder()
                        .name("command")
                        .type("string")
                        .description("The skill name (no arguments). E.g., \"pdf\" or \"xlsx\"").build()
                )
                .function(stringStringMap -> {
                    String command = (String) stringStringMap.get("command");
                    Skill skill = null;
                    for (Skill s : configuredSkills) {
                        if (s.name().equals(command)) {
                            skill = s;
                            break;
                        }
                    }

                    if (skill != null) {
                        Skill runtimeSkill = preparedSkills.resolve(skill);
                        return String.format("Runtime: %s\nBase directory for this skill: %s\n\n%s",
                            configuredRuntime.getName(), runtimeSkill.getBasePath(), runtimeSkill.getContent());
                    }

                    return "Skill not found: " + command;
                }).build();
        }

        private static class PreparedSkillResolver {

            private final SkillRuntime runtime;
            private final Map<String, SkillRuntimeConfig> runtimeConfigs;
            private final Map<Skill, Skill> preparedSkills = new LinkedHashMap<>();

            private PreparedSkillResolver(SkillRuntime runtime,
                                          Map<String, SkillRuntimeConfig> runtimeConfigs) {
                this.runtime = runtime;
                this.runtimeConfigs = new LinkedHashMap<>(runtimeConfigs);
            }

            private synchronized Skill resolve(Skill skill) {
                Skill prepared = preparedSkills.get(skill);
                if (prepared != null) {
                    return prepared;
                }

                SkillRuntimeConfig config = runtimeConfigs.get(skill.name());
                Map<String, SkillRuntimeConfig> selectedConfig = config == null
                    ? Collections.<String, SkillRuntimeConfig>emptyMap()
                    : Collections.singletonMap(skill.name(), config);
                List<Skill> result = runtime.prepare(new SkillPreparationRequest(
                    Collections.singletonList(skill), selectedConfig));
                if (result == null || result.size() != 1) {
                    throw new IllegalStateException(
                        "SkillRuntime.prepare must return one runtime skill per configured skill");
                }
                prepared = result.get(0);
                if (prepared == null) {
                    throw new IllegalStateException("SkillRuntime.prepare must not return null skills");
                }
                preparedSkills.put(skill, prepared);
                return prepared;
            }
        }

        /**
         * 构建完整的 Runtime 工具集合。
         *
         * <p>返回的工具包括 {@code skill}、{@code bash}、{@code read}、{@code write}、
         * {@code edit}、{@code ls}、{@code glob} 和 {@code grep}。配置 FilePublisher 后还会包含
         * {@code publish_file}。这些工具共享同一个 Runtime。
         * 使用远程 Runtime 时，应注册本方法的完整返回值，不要再混入指向宿主机的
         * Commons 文件或 Shell 工具，否则会破坏执行隔离。</p>
         *
         * @return 可以直接注册到 Prompt 的完整工具列表
         */
        public List<Tool> buildTools() {
            List<Tool> tools = new ArrayList<>();
            tools.add(build());
            tools.addAll(ToolScanner.scan(new SkillRuntimeShellTools(runtime)));
            tools.addAll(ToolScanner.scan(new SkillRuntimeFileTools(runtime)));
            tools.addAll(ToolScanner.scan(new SkillRuntimeSearchTools(runtime)));
            if (filePublisher != null) {
                tools.addAll(ToolScanner.scan(new SkillRuntimeFilePublishTools(runtime, filePublisher)));
            }
            return tools;
        }
    }
}
