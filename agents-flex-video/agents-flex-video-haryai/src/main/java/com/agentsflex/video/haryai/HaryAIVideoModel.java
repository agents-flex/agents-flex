package com.agentsflex.video.haryai;

import com.agentsflex.core.model.video.GenerateVideoRequest;
import com.agentsflex.core.model.video.VideoResponse;
import com.agentsflex.core.util.StringUtil;
import com.agentsflex.video.volcengine.VolcengineVideoModel;

/**
 * HaryAI 视频模型，提交和查询复用火山引擎方舟的实现。
 */
public class HaryAIVideoModel extends VolcengineVideoModel {

    public HaryAIVideoModel(HaryAIVideoModelConfig config) {
        super(config);
    }

    @Override
    protected VideoResponse doGenerate(GenerateVideoRequest request) {
        VideoResponse response = super.doGenerate(request);
        // 没有任务 ID 就无法查询，不能当作已提交
        if (!response.isError() && StringUtil.noText(response.getTaskId())) {
            return VideoResponse.error("HaryAI returned no task id: " + response.getMetadataMap());
        }
        return response;
    }
}
