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
package com.agentsflex.core.audio.stt;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 流式语音识别模型的公共基类，负责监听器管理与安全的事件派发。
 */
public abstract class AbstractStreamingSpeechToTextModel implements StreamingSpeechToTextModel {

    private static final Logger log = LoggerFactory.getLogger(AbstractStreamingSpeechToTextModel.class);

    protected final List<StreamingSpeechToTextListener> listeners = new CopyOnWriteArrayList<>();
    protected volatile SpeechToTextOptions options;

    private final AtomicReference<SessionState> state = new AtomicReference<>(SessionState.NEW);

    @Override
    public void addListener(StreamingSpeechToTextListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public List<StreamingSpeechToTextListener> getListeners() {
        return listeners;
    }

    protected boolean isStarted() {
        return state.get() == SessionState.STARTED;
    }

    protected boolean isCompleted() {
        return state.get() == SessionState.COMPLETED;
    }

    protected void fireOnStart() {
        if (!state.compareAndSet(SessionState.NEW, SessionState.STARTED)) {
            return;
        }
        for (StreamingSpeechToTextListener listener : listeners) {
            try {
                listener.onStart();
            } catch (Exception e) {
                log.error(e.toString(), e);
            }
        }
    }

    protected void fireOnPartialResult(SpeechToTextResponse response) {
        if (state.get() != SessionState.STARTED || response == null) {
            return;
        }
        response.setResultType(SpeechToTextResultType.PARTIAL);
        for (StreamingSpeechToTextListener listener : listeners) {
            try {
                listener.onPartialResult(response);
            } catch (Exception e) {
                log.error(e.toString(), e);
            }
        }
    }

    protected void fireOnResult(SpeechToTextResponse response) {
        if (state.get() != SessionState.STARTED || response == null) {
            return;
        }
        response.setResultType(SpeechToTextResultType.FINAL);
        for (StreamingSpeechToTextListener listener : listeners) {
            try {
                listener.onResult(response);
            } catch (Exception e) {
                log.error(e.toString(), e);
            }
        }
    }

    protected void fireOnError(Throwable throwable) {
        if (!transitionToFailed()) {
            return;
        }
        for (StreamingSpeechToTextListener listener : listeners) {
            try {
                listener.onError(throwable);
            } catch (Exception e) {
                log.error(e.toString(), e);
            }
        }
    }

    protected void fireOnComplete() {
        SessionState current = state.get();
        if ((current != SessionState.STARTED && current != SessionState.NEW)
            || !state.compareAndSet(current, SessionState.COMPLETED)) {
            return;
        }
        for (StreamingSpeechToTextListener listener : listeners) {
            try {
                listener.onComplete();
            } catch (Exception e) {
                log.error(e.toString(), e);
            }
        }
    }

    private boolean transitionToFailed() {
        while (true) {
            SessionState current = state.get();
            if (current == SessionState.COMPLETED || current == SessionState.FAILED) {
                return false;
            }
            if (state.compareAndSet(current, SessionState.FAILED)) {
                return true;
            }
        }
    }

    private enum SessionState {
        NEW,
        STARTED,
        COMPLETED,
        FAILED
    }
}
