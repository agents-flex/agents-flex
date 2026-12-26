package com.agentsflex.threed.tripo;

/**
 * Tripo 官方 v3 生成接口使用的模型版本号。百炼的模型名称不能直接用于这些接口。
 */
public final class TripoThreeDModels {
    /**
     * H3.5 高精度模型，默认使用此版本，支持输入图片超分辨率处理。
     */
    public static final String H3_5 = "v3.5-20261108";

    /**
     * H3.1 高精度模型，支持四边面网格和智能低多边形模式。
     */
    public static final String H3_1 = "v3.1-20260211";

    /**
     * H3.0 模型，用于需要沿用旧版几何生成结果的场景。
     */
    public static final String H3_0 = "v3.0-20250812";

    /**
     * P1 低多边形模型，适用于面数预算较小的实时渲染场景。
     */
    public static final String P1 = "P1-20260311";

    /**
     * P2 低多边形模型，支持三角面和四边面网格。
     */
    public static final String P2 = "P2-20260801";

    /**
     * 该类仅保存版本常量，不需要实例化。
     */
    private TripoThreeDModels() {
    }
}
