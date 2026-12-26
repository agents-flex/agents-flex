package com.agentsflex.threed.tripo;

import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.core.util.IOUtil;
import com.alibaba.fastjson2.JSON;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.*;

/**
 * 通过回环地址执行真实 HTTP 编解码，覆盖上传、生成、轮询和二进制下载，不连接计费端点。
 */
public class TripoThreeDModelHttpTest {
    /**
     * 测试用的单像素 PNG，方便按字节检查表单中文件是否完整。
     */
    private static final byte[] PNG = Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");

    /**
     * 仅绑定本机的临时服务，各用例独立分配可用端口。
     */
    private HttpServer server;

    /**
     * 回环端点，由操作系统分配的端口决定。
     */
    private String endpoint;

    /**
     * 按到达顺序记录方法和请求路径，用于验证任务只创建一次。
     */
    private final List<String> requests = new CopyOnWriteArrayList<>();

    /**
     * 每个请求携带的鉴权信息，供测试线程确认下载模型时不发送 API Key。
     */
    private final List<String> authorizations = new CopyOnWriteArrayList<>();

    /**
     * 上传表单的内容类型，包含实际编码使用的 multipart 边界。
     */
    private volatile String uploadType;

    /**
     * 使用 ISO-8859-1 一一映射表单字节，保留图片原始内容以便核验。
     */
    private volatile String uploadBody;

    /**
     * 实际收到的生成请求 JSON 文本。
     */
    private volatile String generationBody;

    /**
     * 在本地启动模拟接口，所有请求通过框架默认 HTTP 客户端执行。
     */
    @Before
    public void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        endpoint = "http://127.0.0.1:" + server.getAddress().getPort();
        server.createContext("/", this::respond);
        server.start();
    }

    /**
     * 每个用例结束后释放监听端口，避免测试进程残留后台线程。
     */
    @After
    public void stopServer() {
        if (server != null) server.stop(0);
    }

    /**
     * 验证框架上传的是带文件名的二进制图片，任务只引用令牌，签名链接下载不携带服务凭据。
     */
    @Test
    public void uploadsPollsAndDownloadsWithoutResubmitting() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setReferenceImage(Image.ofBytes(PNG, "image/png"));
        ThreeDResponse response = model().generateAndWait(request);
        assertEquals(ThreeDTaskStatus.SUCCEEDED, response.getStatus());
        assertEquals("job-1", response.getTaskId());
        assertEquals(Integer.valueOf(100), response.getProgress());
        assertTrue(uploadType.startsWith("multipart/form-data; boundary="));
        assertTrue(uploadBody.contains("name=\"file\"; filename=\"tripo-"));
        assertTrue(uploadBody.contains(".png\""));
        assertTrue(uploadBody.contains(new String(PNG, StandardCharsets.ISO_8859_1)));
        assertEquals("upload-1", JSON.parseObject(generationBody).get("input"));
        assertFalse(generationBody.contains("base64"));

        ThreeDAsset asset = response.getAssets().get(0);
        assertEquals("model/gltf-binary", asset.getMimeType());
        assertEquals(endpoint + "/preview.png", asset.getThumbnailUrl());
        assertArrayEquals(glb(), asset.readBytes());
        assertEquals(Arrays.asList("POST /v3/files", "POST /v3/generation/image-to-model",
            "GET /v3/tasks/job-1", "GET /v3/tasks/job-1", "GET /model.glb?sign=test"), requests);
        assertEquals(Arrays.asList("Bearer test", "Bearer test", "Bearer test", "Bearer test", null),
            authorizations);
    }

    /**
     * 即使 HTTP 状态为 401，仍应保留平台提供的结构化错误，且停止后续轮询。
     */
    @Test
    public void reportsHttpErrorsWithoutRetryingPaidRequests() {
        GenerateThreeDRequest request = new GenerateThreeDRequest();
        request.setPrompt("a blue mug");
        ThreeDResponse response = model().generateAndWait(request);
        assertTrue(response.isError());
        assertEquals("1001", response.getErrorCode());
        assertEquals("invalid key", response.getErrorMessage());
        assertEquals(1, requests.size());
    }

    /**
     * 创建指向本地模拟端点的模型，缩短轮询间隔以加快自动化验证。
     */
    private TripoThreeDModel model() {
        TripoThreeDModelConfig config = new TripoThreeDModelConfig();
        config.setEndpoint(endpoint + "/");
        config.setApiKey("test");
        config.setPollIntervalMillis(1);
        config.setTimeoutMillis(5000);
        return new TripoThreeDModel(config);
    }

    /**
     * 根据 URL 模拟官方上传、提交和查询回执，两次查询均不回显任务号。
     */
    private void respond(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().toString();
            requests.add(exchange.getRequestMethod() + " " + path);
            authorizations.add(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = IOUtil.readBytes(exchange.getRequestBody());
            String reply;
            int status = 200;
            switch (path) {
                case "/v3/files":
                    uploadType = exchange.getRequestHeaders().getFirst("Content-Type");
                    uploadBody = new String(body, StandardCharsets.ISO_8859_1);
                    reply = "{\"code\":0,\"data\":{\"file_token\":\"upload-1\"}}";
                    break;
                case "/v3/generation/image-to-model":
                    generationBody = new String(body, StandardCharsets.UTF_8);
                    reply = "{\"code\":0,\"data\":{\"task_id\":\"job-1\"}}";
                    break;
                case "/v3/tasks/job-1":
                    reply = requests.size() == 3
                        ? "{\"code\":0,\"data\":{\"status\":\"running\",\"progress\":50}}"
                        : "{\"code\":0,\"data\":{\"status\":\"success\",\"progress\":100,\"output\":{"
                            + "\"model_url\":\"" + endpoint + "/model.glb?sign=test\","
                            + "\"rendered_image_url\":\"" + endpoint + "/preview.png\"}}}";
                    break;
                case "/model.glb?sign=test":
                    byte[] bytes = glb();
                    exchange.sendResponseHeaders(200, bytes.length);
                    exchange.getResponseBody().write(bytes);
                    return;
                case "/v3/generation/text-to-model":
                    status = 401;
                    reply = "{\"code\":1001,\"status\":\"error\",\"message\":\"invalid key\"}";
                    break;
                default:
                    status = 404;
                    reply = "{}";
            }
            byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        } finally {
            exchange.close();
        }
    }

    /**
     * 构造含最小 JSON 数据块的 GLB 2.0 文件，验证下载保留二进制头和原始字节。
     */
    private byte[] glb() {
        byte[] json = "{\"asset\":{\"version\":\"2.0\"}} ".getBytes(StandardCharsets.UTF_8);
        int length = 20 + json.length;
        return ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0x46546c67).putInt(2).putInt(length)
            .putInt(json.length).putInt(0x4e4f534a).put(json).array();
    }
}
