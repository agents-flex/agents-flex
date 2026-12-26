package com.agentsflex.core.model.threed;

/** Shared validation and wait configuration for provider adapters. */
public abstract class BaseThreeDModel<T extends BaseThreeDConfig> implements ThreeDModel {
    protected final T config;

    protected BaseThreeDModel(T config) {
        if (config == null) throw new IllegalArgumentException("config must not be null");
        this.config = config;
    }

    public T getConfig() { return config; }

    @Override
    public final ThreeDResponse generate(GenerateThreeDRequest request) {
        if (request == null) return ThreeDResponse.error("request must not be null");
        String model = hasText(request.getModel()) ? request.getModel() : config.getModel();
        if (!hasText(model)) return ThreeDResponse.error("3D model must not be empty");
        int imageCount = request.getReferenceImages().size() + (request.getReferenceImage() == null ? 0 : 1);
        ThreeDGenerationMode mode = request.getGenerationMode();
        if (mode == null) mode = imageCount > 1 ? ThreeDGenerationMode.MULTIVIEW_TO_3D : imageCount == 1 ? ThreeDGenerationMode.IMAGE_TO_3D : ThreeDGenerationMode.TEXT_TO_3D;
        if (mode == ThreeDGenerationMode.TEXT_TO_3D && imageCount != 0) return ThreeDResponse.error("TEXT_TO_3D does not accept reference images");
        if (mode == ThreeDGenerationMode.IMAGE_TO_3D && imageCount != 1) return ThreeDResponse.error("IMAGE_TO_3D requires exactly one reference image");
        if (mode == ThreeDGenerationMode.MULTIVIEW_TO_3D && imageCount < 2) return ThreeDResponse.error("MULTIVIEW_TO_3D requires at least two reference images");
        return doGenerate(request, mode, model);
    }

    protected abstract ThreeDResponse doGenerate(GenerateThreeDRequest request, ThreeDGenerationMode mode, String model);

    public ThreeDResponse generateAndWait(GenerateThreeDRequest request) {
        return generateAndWait(request, config.getTimeoutMillis(), config.getPollIntervalMillis());
    }

    private boolean hasText(String value) { return value != null && !value.trim().isEmpty(); }
}
