package com.agentsflex.core.model.threed;

/**
 * 创建 3D 资产时采用的输入类型。
 */
public enum ThreeDGenerationMode {
    /**
     * 根据文本提示词生成模型。
     */
    TEXT_TO_3D,
    /**
     * 根据单张参考图片生成模型。
     */
    IMAGE_TO_3D,
    /**
     * 根据多张不同视角的参考图片生成模型。
     */
    MULTIVIEW_TO_3D
}
