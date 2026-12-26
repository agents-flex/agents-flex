package com.agentsflex.core.model.threed;

/**
 * 3D 模型适配器基类，统一输入校验、模式推断和同步等待行为。
 */
public abstract class BaseThreeDModel<T extends BaseThreeDConfig> implements ThreeDModel {
    /**
     * 当前适配器使用的服务商配置，构造后不可替换。
     */
    protected final T config;

    /**
     * 创建适配器并校验服务商配置不为空。
     */
    protected BaseThreeDModel(T config) {
        if (config == null) throw new IllegalArgumentException("config must not be null");
        this.config = config;
    }

    /**
     * 返回当前模型适配器的服务商配置。
     */
    public T getConfig() {
        return config;
    }

    /**
     * 根据输入图片数量推断生成模式，并校验模式与输入图片是否匹配。
     */
    @Override
    public final ThreeDResponse generate(GenerateThreeDRequest request) {
        if (request == null) return ThreeDResponse.error("request must not be null");
        String model = hasText(request.getModel()) ? request.getModel() : config.getModel();
        if (!hasText(model)) return ThreeDResponse.error("3D model must not be empty");
        // 单图字段与多图集合可以同时填写，因此在推断模式前统一统计输入图片总数。
        int imageCount =
            request.getReferenceImages().size() + (request.getReferenceImage() == null ? 0 : 1);
        ThreeDGenerationMode mode = request.getGenerationMode();
        // 未指定模式时，根据图片数量自动选择文本、单图或多视图生成模式。
        if (mode == null)
            mode =
                imageCount > 1
                    ? ThreeDGenerationMode.MULTIVIEW_TO_3D
                    : imageCount == 1
                    ? ThreeDGenerationMode.IMAGE_TO_3D
                    : ThreeDGenerationMode.TEXT_TO_3D;
        if (mode == ThreeDGenerationMode.TEXT_TO_3D && imageCount != 0)
            return ThreeDResponse.error("TEXT_TO_3D does not accept reference images");
        if (mode == ThreeDGenerationMode.IMAGE_TO_3D && imageCount != 1)
            return ThreeDResponse.error("IMAGE_TO_3D requires exactly one reference image");
        if (mode == ThreeDGenerationMode.MULTIVIEW_TO_3D && imageCount < 2)
            return ThreeDResponse.error("MULTIVIEW_TO_3D requires at least two reference images");
        return doGenerate(request, mode, model);
    }

    /**
     * 执行服务商专属的 3D 生成请求，由具体适配器负责协议转换和响应解析。
     */
    protected abstract ThreeDResponse doGenerate(
        GenerateThreeDRequest request, ThreeDGenerationMode mode, String model);

    /**
     * 按配置中的超时和轮询间隔提交任务，并等待任务进入终态。
     */
    public ThreeDResponse generateAndWait(GenerateThreeDRequest request) {
        return generateAndWait(request, config.getTimeoutMillis(), config.getPollIntervalMillis());
    }

    /**
     * 判断字符串是否包含非空白字符，用于配置和输入校验。
     */
    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
