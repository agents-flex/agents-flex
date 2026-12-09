# MiniMax H3 text-to-image

Add the `com.agentsflex:agents-flex-image-minimax` dependency at the same version as Agents-Flex. Use a MiniMax API key for the selected region.

```java
import com.agentsflex.core.model.image.GenerateImageRequest;
import com.agentsflex.core.model.image.ImageResponse;
import com.agentsflex.image.minimax.MiniMaxImageModel;
import com.agentsflex.image.minimax.MiniMaxImageModelConfig;

MiniMaxImageModelConfig config = new MiniMaxImageModelConfig();
config.setApiKey(System.getenv("MINIMAX_API_KEY"));

GenerateImageRequest request = new GenerateImageRequest();
request.setPrompt("A small cabin reflected in a lake at dawn");
request.setN(2);
request.addOption("aspect_ratio", "16:9");
request.addOption("area", "2K");

ImageResponse result = new MiniMaxImageModel(config).generate(request);
```

The defaults are the global endpoint and `MiniMax-H3-Image`. Select the China endpoint with `config.setEndpoint(MiniMaxImageModelConfig.CHINA_ENDPOINT)` or the faster model with `request.setModel(MiniMaxImageModelConfig.H3_IMAGE_HIGHSPEED)`. The China endpoint also accepts `request.setWatermark(true)`.

Check `result.isError()` for a failed request. A batch can partially succeed. `result.getImages()` contains the successful images, while `result.getMetadata("data")` retains every item in request order, including individual errors. Use `request.setResponseFormat("b64_json")` for inline image data. Download URL results before the links expire.

Generation is billed per successful image. The adapter waits up to ten minutes for a response and submits each request once. A disconnect can occur after the server has accepted the request.

See the [global API reference](https://platform.minimax.io/docs/api-reference/image-generation-h3-generations) and the [China API reference](https://platform.minimax.cn/docs/api-reference/image-generation-h3-generations).
