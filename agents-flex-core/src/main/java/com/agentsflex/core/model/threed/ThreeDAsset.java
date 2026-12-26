package com.agentsflex.core.model.threed;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.util.IOUtil;
import com.agentsflex.core.util.StringUtil;

import java.io.File;
import java.io.Serializable;

/** A downloadable 3D model file returned by a provider. */
public class ThreeDAsset implements Serializable {
    private static final long serialVersionUID = 1L;
    private String url;
    private String format;
    private String mimeType;
    private String thumbnailUrl;
    private byte[] bytes;

    public static ThreeDAsset ofUrl(String url, String format) {
        ThreeDAsset asset = new ThreeDAsset();
        asset.url = url;
        asset.format = format;
        return asset;
    }

    public byte[] readBytes() {
        if (bytes != null && bytes.length > 0) return bytes;
        return StringUtil.hasText(url) ? AgentsFlexHttpClient.getDefault().getBytes(url) : null;
    }

    public void writeToFile(File file) {
        if (file == null) throw new IllegalArgumentException("file must not be null");
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("Can not mkdirs for path: " + parent.getAbsolutePath());
        }
        byte[] data = readBytes();
        if (data == null || data.length == 0) throw new IllegalStateException("3D asset has no data");
        IOUtil.writeBytes(data, file);
    }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public String getThumbnailUrl() { return thumbnailUrl; }
    public void setThumbnailUrl(String thumbnailUrl) { this.thumbnailUrl = thumbnailUrl; }
    public byte[] getBytes() { return bytes; }
    public void setBytes(byte[] bytes) { this.bytes = bytes; }

    @Override
    public String toString() {
        return "ThreeDAsset{" + "url='" + url + '\'' + ", format='" + format + '\'' +
            ", mimeType='" + mimeType + '\'' + ", thumbnailUrl='" + thumbnailUrl + '\'' + '}';
    }
}
