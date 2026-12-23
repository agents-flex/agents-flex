package com.agentsflex.video.gitee;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.video.VideoResponse;
import com.agentsflex.core.model.video.VideoTaskStatus;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.Test;

import static org.junit.Assert.*;

public class GiteeVideoModelQueryTest {
    @Test
    public void shouldKeepTaskWhenStatusQueryIsRateLimited() {
        AgentsFlexHttpClient http = new AgentsFlexHttpClient(new OkHttpClient.Builder()
            .addInterceptor(chain -> new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(429).message("Too Many Requests").body(ResponseBody.create(
                    "{\"error\":{\"code\":429,\"message\":\"Too many requests\"}}", null)).build())
            .build());

        VideoResponse response = new GiteeVideoModel(new GiteeVideoModelConfig(), http).getResult("task-1");

        assertEquals(VideoTaskStatus.UNKNOWN, response.getStatus());
        assertEquals("task-1", response.getTaskId());
        assertTrue(response.isError());
        assertEquals("HTTP 429", response.getErrorCode());
    }
}
