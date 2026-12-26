package com.agentsflex.core.model.threed;

import static org.junit.Assert.*;

import com.agentsflex.core.model.image.Image;
import org.junit.Test;

/** ThreeDModelTest，覆盖对应 3D 功能的自动化验证场景。 */
public class ThreeDModelTest {
  /** 验证请求未指定模式时，按参考图片数量自动推断三种生成模式。 */
  @Test
  public void infersTextSingleAndMultiViewModes() {
    FakeModel model = new FakeModel();
    GenerateThreeDRequest request = new GenerateThreeDRequest();
    assertEquals(
        ThreeDGenerationMode.TEXT_TO_3D,
        model.generate(request).getStatus() == ThreeDTaskStatus.SUBMITTED ? model.mode : null);
    request.setReferenceImage(Image.ofUrl("https://example.test/a.png"));
    model.generate(request);
    assertEquals(ThreeDGenerationMode.IMAGE_TO_3D, model.mode);
    request.addReferenceImage(Image.ofUrl("https://example.test/b.png"));
    model.generate(request);
    assertEquals(ThreeDGenerationMode.MULTIVIEW_TO_3D, model.mode);
  }

  /** 验证显式指定的生成模式与参考图片数量不匹配时返回校验错误。 */
  @Test
  public void validatesExplicitModeInputs() {
    FakeModel model = new FakeModel();
    GenerateThreeDRequest request = new GenerateThreeDRequest();
    request.setGenerationMode(ThreeDGenerationMode.IMAGE_TO_3D);
    ThreeDResponse response = model.generate(request);
    assertTrue(response.isError());
    assertTrue(response.getErrorMessage().contains("exactly one"));
  }

  /** 验证同步等待会轮询至成功，并在超过截止时间后返回超时状态。 */
  @Test
  public void pollsUntilTerminalAndTimesOutLocally() {
    FakeModel model = new FakeModel();
    GenerateThreeDRequest request = new GenerateThreeDRequest();
    ThreeDResponse response = model.generateAndWait(request, 1000, 1);
    assertEquals(ThreeDTaskStatus.SUCCEEDED, response.getStatus());
    assertEquals(2, model.polls);
    model.complete = false;
    response = model.generateAndWait(request, 10, 1);
    assertEquals(ThreeDTaskStatus.TIMED_OUT, response.getStatus());
    assertEquals("task-1", response.getTaskId());
  }

  /** 用于记录生成模式并模拟异步轮询结果的测试替身。 */
  private static class FakeModel extends BaseThreeDModel<BaseThreeDConfig> {
    /** 最近一次提交任务时由基类推断出的生成模式。 */
    private ThreeDGenerationMode mode;

    /** 已执行的任务状态查询次数。 */
    private int polls;

    /** 控制模拟任务是否在第二次轮询时完成。 */
    private boolean complete = true;

    /** 创建使用测试模型标识的假服务适配器。 */
    FakeModel() {
      super(new BaseThreeDConfig());
      config.setModel("test-model");
    }

    /** 记录生成模式并返回固定的待处理任务编号。 */
    @Override
    protected ThreeDResponse doGenerate(
        GenerateThreeDRequest request, ThreeDGenerationMode mode, String model) {
      this.mode = mode;
      ThreeDResponse response = new ThreeDResponse();
      response.setTaskId("task-1");
      response.setStatus(ThreeDTaskStatus.SUBMITTED);
      return response;
    }

    /** 按测试开关返回运行中或成功状态。 */
    @Override
    public ThreeDResponse getResult(String taskId) {
      polls++;
      ThreeDResponse response = new ThreeDResponse();
      response.setTaskId(taskId);
      response.setStatus(
          complete && polls % 2 == 0 ? ThreeDTaskStatus.SUCCEEDED : ThreeDTaskStatus.RUNNING);
      return response;
    }
  }
}
