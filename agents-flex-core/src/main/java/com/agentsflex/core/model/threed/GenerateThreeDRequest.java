package com.agentsflex.core.model.threed;

import com.agentsflex.core.model.image.Image;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Request for text-to-3D, image-to-3D, or multi-view 3D generation. */
public class GenerateThreeDRequest implements Serializable {
    private static final long serialVersionUID = 1L;
    private String model;
    private String prompt;
    private String negativePrompt;
    private ThreeDGenerationMode generationMode;
    private Image referenceImage;
    private List<Image> referenceImages;
    private List<String> targetFormats;
    private Boolean texture;
    private Boolean pbr;
    private Integer seed;
    private Integer polygonCount;
    private Map<String, Object> options;

    public void addReferenceImage(Image image) {
        if (referenceImages == null) referenceImages = new ArrayList<>();
        referenceImages.add(image);
    }
    public void addTargetFormat(String format) {
        if (targetFormats == null) targetFormats = new ArrayList<>();
        targetFormats.add(format);
    }
    public void addOption(String key, Object value) {
        if (options == null) options = new HashMap<>();
        options.put(key, value);
    }
    public Object getOption(String key) { return options == null ? null : options.get(key); }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getPrompt() { return prompt; }
    public void setPrompt(String prompt) { this.prompt = prompt; }
    public String getNegativePrompt() { return negativePrompt; }
    public void setNegativePrompt(String negativePrompt) { this.negativePrompt = negativePrompt; }
    public ThreeDGenerationMode getGenerationMode() { return generationMode; }
    public void setGenerationMode(ThreeDGenerationMode generationMode) { this.generationMode = generationMode; }
    public Image getReferenceImage() { return referenceImage; }
    public void setReferenceImage(Image referenceImage) { this.referenceImage = referenceImage; }
    public List<Image> getReferenceImages() { return referenceImages == null ? Collections.<Image>emptyList() : Collections.unmodifiableList(referenceImages); }
    public void setReferenceImages(List<Image> referenceImages) { this.referenceImages = referenceImages == null ? null : new ArrayList<>(referenceImages); }
    public List<String> getTargetFormats() { return targetFormats == null ? Collections.<String>emptyList() : Collections.unmodifiableList(targetFormats); }
    public void setTargetFormats(List<String> targetFormats) { this.targetFormats = targetFormats == null ? null : new ArrayList<>(targetFormats); }
    public Boolean getTexture() { return texture; }
    public void setTexture(Boolean texture) { this.texture = texture; }
    public Boolean getPbr() { return pbr; }
    public void setPbr(Boolean pbr) { this.pbr = pbr; }
    public Integer getSeed() { return seed; }
    public void setSeed(Integer seed) { this.seed = seed; }
    public Integer getPolygonCount() { return polygonCount; }
    public void setPolygonCount(Integer polygonCount) { this.polygonCount = polygonCount; }
    public Map<String, Object> getOptions() { return options == null ? Collections.<String, Object>emptyMap() : Collections.unmodifiableMap(options); }
    public void setOptions(Map<String, Object> options) { this.options = options == null ? null : new HashMap<>(options); }
}
