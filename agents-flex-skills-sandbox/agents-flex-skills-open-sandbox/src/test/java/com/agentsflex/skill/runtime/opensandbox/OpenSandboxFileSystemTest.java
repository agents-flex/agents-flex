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
package com.agentsflex.skill.runtime.opensandbox;

import com.agentsflex.skill.runtime.SkillRuntimeException;
import com.alibaba.opensandbox.sandbox.domain.exceptions.SandboxApiException;
import com.alibaba.opensandbox.sandbox.domain.exceptions.SandboxError;
import org.junit.Test;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

public class OpenSandboxFileSystemTest {

    private static final String PATH = "/workspace/report.txt";

    @Test
    public void statReturnsNullForExplicitFileNotFound() {
        SandboxApiException missing = new SandboxApiException(
            "File not found", null, 404, new SandboxError(SandboxError.FILE_NOT_FOUND, null));

        assertNull(failingFileSystem(missing).stat(PATH));
    }

    @Test
    public void statDoesNotTreatUnrelated404AsMissingFile() {
        SandboxApiException failure = new SandboxApiException(
            "Endpoint not found", null, 404, new SandboxError(SandboxError.UNEXPECTED_RESPONSE, null));

        assertStatFailure(failure);
    }

    @Test
    public void statPreservesServiceFailure() {
        SandboxApiException failure = new SandboxApiException(
            "Service unavailable", null, 503, new SandboxError(SandboxError.INTERNAL_UNKNOWN_ERROR, null));

        assertStatFailure(failure);
    }

    @Test
    public void statPreservesSandboxStartupFailure() {
        assertStatFailure(new IllegalStateException("Sandbox unavailable"));
    }

    private static void assertStatFailure(RuntimeException failure) {
        OpenSandboxFileSystem files = failingFileSystem(failure);
        SkillRuntimeException error = assertThrows(SkillRuntimeException.class, () -> files.stat(PATH));

        assertSame(failure, error.getCause());
    }

    private static OpenSandboxFileSystem failingFileSystem(RuntimeException failure) {
        return new OpenSandboxFileSystem(() -> {
            throw failure;
        });
    }
}
