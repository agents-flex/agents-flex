package com.agentsflex.core.model.threed;

import com.agentsflex.core.model.image.Image;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 文本、单图或多视图 3D 生成任务的统一请求参数。
 */
public class GenerateThreeDRequest implements Serializable {
    /**
     * Java 序列化版本号，用于兼容请求对象的序列化形式。
     */
    private static final long serialVersionUID = 1L;

    /**
     * 可选的模型标识；为空时使用服务商配置中的默认模型。
     */
    private String model;

    /**
     * 描述待生成物体及外观的正向文本提示词。
     */
    private String prompt;

    /**
     * 描述生成结果中应避免内容的负向文本提示词。
     */
    private String negativePrompt;

    /**
     * 生成输入模式；为空时由参考图片数量自动推断。
     */
    private ThreeDGenerationMode generationMode;

    /**
     * 单张参考图片，适用于图生 3D，也可作为多视图图片中的第一张。
     */
    private Image referenceImage;

    /**
     * 多视图参考图片列表，图片顺序由具体服务商适配器解释。
     */
    private List<Image> referenceImages;

    /**
     * 期望的模型文件格式列表；各服务商支持的格式和数量可能不同。
     */
    private List<String> targetFormats;

    /**
     * 是否为生成结果生成纹理，空值表示采用服务商默认策略。
     */
    private Boolean texture;

    /**
     * 是否生成 PBR 材质，空值表示采用服务商默认策略。
     */
    private Boolean pbr;

    /**
     * 可选随机种子，用于支持固定随机过程的服务商。
     */
    private Integer seed;

    /**
     * 可选面数或多边形数量上限，具体语义由服务商决定。
     */
    private Integer polygonCount;

    /**
     * 服务商专属扩展参数，键名和值由对应适配器定义。
     */
    private Map<String, Object> options;

    /**
     * 追加一张多视图参考图片。
     */
    public void addReferenceImage(Image image) {
        if (referenceImages == null) referenceImages = new ArrayList<>();
        referenceImages.add(image);
    }

    /**
     * 追加一个期望的输出文件格式。
     */
    public void addTargetFormat(String format) {
        if (targetFormats == null) targetFormats = new ArrayList<>();
        targetFormats.add(format);
    }

    /**
     * 写入或覆盖一个服务商专属扩展参数。
     */
    public void addOption(String key, Object value) {
        if (options == null) options = new HashMap<>();
        options.put(key, value);
    }

    /**
     * 按键读取服务商专属扩展参数；参数集合不存在时返回 {@code null}。
     */
    public Object getOption(String key) {
        return options == null ? null : options.get(key);
    }

    /**
     * 返回指定模型标识；为空时由适配器采用默认模型。
     */
    public String getModel() {
        return model;
    }

    /**
     * 设置本次请求使用的模型标识。
     */
    public void setModel(String model) {
        this.model = model;
    }

    /**
     * 返回描述目标物体的正向提示词。
     */
    public String getPrompt() {
        return prompt;
    }

    /**
     * 设置描述目标物体的正向提示词。
     */
    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    /**
     * 返回描述应避免内容的负向提示词。
     */
    public String getNegativePrompt() {
        return negativePrompt;
    }

    /**
     * 设置描述应避免内容的负向提示词。
     */
    public void setNegativePrompt(String negativePrompt) {
        this.negativePrompt = negativePrompt;
    }

    /**
     * 返回显式指定的生成模式；未设置时返回 {@code null}。
     */
    public ThreeDGenerationMode getGenerationMode() {
        return generationMode;
    }

    /**
     * 设置文本、单图或多视图生成模式。
     */
    public void setGenerationMode(ThreeDGenerationMode generationMode) {
        this.generationMode = generationMode;
    }

    /**
     * 返回单张参考图片。
     */
    public Image getReferenceImage() {
        return referenceImage;
    }

    /**
     * 设置单张参考图片。
     */
    public void setReferenceImage(Image referenceImage) {
        this.referenceImage = referenceImage;
    }

    /**
     * 返回不可修改的多视图图片列表；尚未设置时返回空列表。
     */
    public List<Image> getReferenceImages() {
        return referenceImages == null
            ? Collections.<Image>emptyList()
            : Collections.unmodifiableList(referenceImages);
    }

    /**
     * 复制并设置多视图图片列表，传入 {@code null} 表示清空列表。
     */
    public void setReferenceImages(List<Image> referenceImages) {
        this.referenceImages = referenceImages == null ? null : new ArrayList<>(referenceImages);
    }

    /**
     * 返回不可修改的目标格式列表；尚未设置时返回空列表。
     */
    public List<String> getTargetFormats() {
        return targetFormats == null
            ? Collections.<String>emptyList()
            : Collections.unmodifiableList(targetFormats);
    }

    /**
     * 复制并设置目标格式列表，传入 {@code null} 表示清空列表。
     */
    public void setTargetFormats(List<String> targetFormats) {
        this.targetFormats = targetFormats == null ? null : new ArrayList<>(targetFormats);
    }

    /**
     * 返回是否启用纹理生成；{@code null} 表示由服务商决定。
     */
    public Boolean getTexture() {
        return texture;
    }

    /**
     * 设置是否启用纹理生成。
     */
    public void setTexture(Boolean texture) {
        this.texture = texture;
    }

    /**
     * 返回是否启用 PBR 材质；{@code null} 表示由服务商决定。
     */
    public Boolean getPbr() {
        return pbr;
    }

    /**
     * 设置是否启用 PBR 材质。
     */
    public void setPbr(Boolean pbr) {
        this.pbr = pbr;
    }

    /**
     * 返回随机种子；不支持或未指定时为 {@code null}。
     */
    public Integer getSeed() {
        return seed;
    }

    /**
     * 设置随机种子。
     */
    public void setSeed(Integer seed) {
        this.seed = seed;
    }

    /**
     * 返回期望的面数或多边形数量上限。
     */
    public Integer getPolygonCount() {
        return polygonCount;
    }

    /**
     * 设置期望的面数或多边形数量上限。
     */
    public void setPolygonCount(Integer polygonCount) {
        this.polygonCount = polygonCount;
    }

    /**
     * 返回不可修改的服务商扩展参数映射；尚未设置时返回空映射。
     */
    public Map<String, Object> getOptions() {
        return options == null
            ? Collections.<String, Object>emptyMap()
            : Collections.unmodifiableMap(options);
    }

    /**
     * 复制并设置服务商扩展参数，传入 {@code null} 表示清空参数。
     */
    public void setOptions(Map<String, Object> options) {
        this.options = options == null ? null : new HashMap<>(options);
    }
}
