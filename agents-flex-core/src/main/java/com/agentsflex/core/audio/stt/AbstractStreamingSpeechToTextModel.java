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

    /**
     * 本类日志记录器，用于输出识别请求或会话处理中的诊断信息。
     */
    private static final Logger log = LoggerFactory.getLogger(AbstractStreamingSpeechToTextModel.class);

    /**
     * 线程安全的识别事件监听器列表，供会话状态和识别结果派发使用。
     */
    protected final List<StreamingSpeechToTextListener> listeners = new CopyOnWriteArrayList<>();
    /**
     * 当前流式识别会话的参数，供适配器构造服务商请求。
     */
    protected volatile SpeechToTextOptions options;

    /**
     * 原子维护会话生命周期状态，避免并发回调重复切换状态。
     */
    private final AtomicReference<SessionState> state = new AtomicReference<>(SessionState.NEW);

    /**
     * 注册识别事件监听器；空值会被忽略，监听器可接收会话和结果回调。
     */
    @Override
    public void addListener(StreamingSpeechToTextListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    /**
     * 返回当前注册的识别事件监听器列表。
     */
    public List<StreamingSpeechToTextListener> getListeners() {
        return listeners;
    }

    /**
     * 判断会话是否已进入已启动状态。
     */
    protected boolean isStarted() {
        return state.get() == SessionState.STARTED;
    }

    /**
     * 判断会话是否已完成。
     */
    protected boolean isCompleted() {
        return state.get() == SessionState.COMPLETED;
    }

    /**
     * 派发会话启动事件，并通过状态比较保证只通知一次。
     */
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

    /**
     * 将响应标记为中间结果后派发给所有监听器。
     */
    protected void fireOnPartialResult(SpeechToTextResponse response) {
        // 只有已启动的会话可以派发结果，避免失败或完成后的回调污染终态。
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

    /**
     * 将响应标记为最终结果后派发给所有监听器。
     */
    protected void fireOnResult(SpeechToTextResponse response) {
        // 最终结果与中间结果共用状态门禁，忽略终态之后到达的迟到回调。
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

    /**
     * 将会话切换为失败状态并派发错误，终态之后的重复错误会被忽略。
     */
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

    /**
     * 将会话切换为完成状态并通知监听器，避免重复通知。
     */
    protected void fireOnComplete() {
        SessionState current = state.get();
        // 允许尚未启动的空会话直接完成，其他终态或并发竞争不会重复通知。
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

    /**
     * 以原子比较更新会话状态；仅在会话尚未进入完成或失败终态时切换成功。
     */
    private boolean transitionToFailed() {
        while (true) {
            SessionState current = state.get();
            // 完成和失败均为终态，避免重复错误覆盖已有的终结状态。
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
