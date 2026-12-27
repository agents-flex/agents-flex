# Meshy 3D API

`agents-flex-3d-meshy` 适配 Meshy API v2 的文生和单图生任务。Meshy 任务异步执行，创建接口返回任务 ID，统一通过 `/openapi/v2/tasks/{taskId}` 查询。生成完成时，响应可能包含多个模型格式的下载地址。下载地址应及时保存，避免依赖服务端长期保留。

## Maven 依赖

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-3d-meshy</artifactId>
    <version>${agents-flex.version}</version>
</dependency>
```

## 配置

```java
import com.agentsflex.core.model.image.Image;
import com.agentsflex.core.model.threed.GenerateThreeDRequest;
import com.agentsflex.core.model.threed.ThreeDAsset;
import com.agentsflex.core.model.threed.ThreeDResponse;
import com.agentsflex.core.model.threed.ThreeDTaskStatus;
import com.agentsflex.threed.meshy.MeshyThreeDModel;
import com.agentsflex.threed.meshy.MeshyThreeDModelConfig;
import com.agentsflex.threed.meshy.MeshyThreeDModels;

MeshyThreeDModelConfig config = new MeshyThreeDModelConfig();
config.setApiKey(System.getenv("MESHY_API_KEY"));
config.setModel(MeshyThreeDModels.LATEST);
MeshyThreeDModel model = new MeshyThreeDModel(config);
```

可通过 `config.setTextureModel(...)` 设置贴图模型。默认启用贴图，可在请求上调用 `setTexture(false)` 关闭。模型版本会变化，使用者也可以通过请求的 `setModel(...)` 覆盖默认值。

## 文生 3D

```java
GenerateThreeDRequest request = new GenerateThreeDRequest();
request.setPrompt("a small wooden sailboat");
request.addTargetFormat("GLB");
request.addTargetFormat("OBJ");
ThreeDResponse result = model.generateAndWait(request);
if (result != null && result.getStatus() == ThreeDTaskStatus.SUCCEEDED) {
    // 返回文件的顺序不固定，按格式选择需要的模型。
    for (ThreeDAsset asset : result.getAssets()) {
        if ("glb".equalsIgnoreCase(asset.getFormat())) {
            asset.writeToFile(new java.io.File("output/boat.glb"));
            break;
        }
    }
}
```

## 图生 3D

以下是独立的单图示例。替换图片地址后，调用 `generate` 提交，再用原编号查询。默认查询间隔为 5 秒，默认等待上限为 10 分钟，这两个配置只用于 `generateAndWait`。

```java
GenerateThreeDRequest request = new GenerateThreeDRequest();
request.setReferenceImage(Image.ofUrl("https://example.com/object.png"));
request.addTargetFormat("GLB");
ThreeDResponse submitted = model.generate(request);
if (submitted != null && !submitted.isError() && submitted.getTaskId() != null) {
    // 在实际服务中保存编号，稍后由调度器执行这次查询。
    ThreeDResponse latest = model.getResult(submitted.getTaskId());
    System.out.println(latest.getStatus());
}
```

请求图片需要 Meshy 服务可以访问的公网 URL。当前适配器不支持多视图任务。`targetFormats` 以 Meshy 接口接受的格式值透传，请优先使用 GLB、OBJ、FBX、STL 或 USDZ，并在 Meshy 账号的模型能力中核实支持范围。

## 凭据和测试

以下命令会在配置密钥后创建可能计费的任务。真实调用测试读取 `MESHY_API_KEY`，只在该变量存在时运行。无凭据时集成测试会跳过，单元测试仍可执行。

```bash
MESHY_API_KEY=... mvn -pl agents-flex-core,agents-flex-3d/agents-flex-3d-meshy -am test
```
