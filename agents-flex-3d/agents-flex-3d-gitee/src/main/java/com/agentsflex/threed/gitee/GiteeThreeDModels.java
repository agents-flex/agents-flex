package com.agentsflex.threed.gitee;

/**
 * 模力方舟图片生成 3D 接口的模型标识，拼写和大小写与模型目录保持一致。
 */
public final class GiteeThreeDModels {
    /**
     * 腾讯混元单图重建模型，支持通过 texture 选择是否生成纹理。
     */
    public static final String HUNYUAN_3D_2 = "Hunyuan3D-2";

    /**
     * 支持通过 file_format 指定输出格式的 Hi3DGen 模型。
     */
    public static final String HI_3D_GEN = "Hi3DGen";

    /**
     * 基于高斯泼溅的单图重建模型，支持设置输入模式、采样步数和高斯数量。
     */
    public static final String IDOL = "Idol";

    /**
     * 仅提供模型标识常量，无需创建实例。
     */
    private GiteeThreeDModels() {
    }
}
