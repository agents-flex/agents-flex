package com.agentsflex.video.loopling;

import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.video.GenerateVideoRequest;
import com.agentsflex.core.model.video.VideoResponse;
import com.agentsflex.core.model.video.VideoTaskStatus;
import org.junit.Assume;
import org.junit.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** 在线集成测试。仅在显式设置 LOOPLING_API_KEY 时执行，调用会产生费用。 */
public class LooplingVideoModelIntegrationTest {

    @Test
    public void shouldGenerateVideoFromLocalImage() throws IOException {
        String apiKey = System.getenv("LOOPLING_API_KEY");
        Assume.assumeTrue("LOOPLING_API_KEY is required for the live test",
            apiKey != null && !apiKey.trim().isEmpty());
        // 测试中断后，设置打印出的幂等键再次运行，会取回同一个任务而不是重新生成。
        String idempotencyKey = System.getenv().getOrDefault("LOOPLING_IDEMPOTENCY_KEY", UUID.randomUUID().toString());
        System.out.println("LOOPLING_IDEMPOTENCY_KEY=" + idempotencyKey);

        LooplingVideoModelConfig config = new LooplingVideoModelConfig();
        config.setApiKey(apiKey);
        config.setModel(LooplingVideoModels.HAPPYWAN);

        GenerateVideoRequest request = new GenerateVideoRequest();
        request.setPrompt("Warm light moves slowly across the picture");
        request.setFirstFrame(Image.ofBytes(gradient(), "image/png"));
        request.setResolution("480p");
        request.setDuration(2);
        request.addOption(LooplingVideoModel.IDEMPOTENCY_KEY, idempotencyKey);

        VideoResponse result = new LooplingVideoModel(config).generateAndWait(request);

        System.out.println("loopling task id: " + result.getTaskId());
        System.out.println("loopling charge (USD): " + result.getMetadata("usd_payg_charged"));
        assertEquals("Video task failed: " + result, VideoTaskStatus.SUCCEEDED, result.getStatus());

        File output = new File("target/loopling-generated.mp4");
        result.getVideo().writeToFile(output);
        assertTrue("Generated video was not downloaded", output.isFile() && output.length() > 0);
        System.out.println("loopling video file: " + output.getAbsolutePath());
    }

    private static byte[] gradient() throws IOException {
        BufferedImage image = new BufferedImage(854, 480, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setPaint(new GradientPaint(0, 0, new Color(0x204060), 854, 480, new Color(0xE0A060)));
        graphics.fillRect(0, 0, 854, 480);
        graphics.dispose();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
