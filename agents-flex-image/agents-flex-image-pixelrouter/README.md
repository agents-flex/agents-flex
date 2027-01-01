# Pixel Router image model

Add `com.agentsflex:agents-flex-image-pixelrouter` with the same version as core.
A live key submits one paid text-to-image job with a $0.10 cap. Set a specific
model ID with `config.setModel(...)` or leave the default `auto`.

```java
PixelRouterImageModelConfig config = new PixelRouterImageModelConfig();
config.setApiKey(System.getenv("PIXELROUTER_API_KEY"));
GenerateImageRequest request = new GenerateImageRequest();
request.setPrompt("An alpine lake");
request.addOption("aspect_ratio", "16:9");
ImageResponse result = new PixelRouterImageModel(config).generate(request);
```

Save the returned URL promptly. Check the job after an interruption before sending another request.
