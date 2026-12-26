package com.agentsflex.core.model.threed;

import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.util.IOUtil;
import com.agentsflex.core.util.StringUtil;

import java.io.File;
import java.io.Serializable;

/**
 * 服务商生成并返回的 3D 模型文件及其下载信息。
 */
public class ThreeDAsset implements Serializable {
    /**
     * Java 序列化版本号，用于兼容资产对象的序列化形式。
     */
    private static final long serialVersionUID = 1L;

    /**
     * 模型文件的可下载地址；部分服务商会返回有时效的地址。
     */
    private String url;

    /**
     * 模型文件格式标识，例如 {@code glb}、{@code obj} 或 {@code zip}。
     */
    private String format;

    /**
     * 模型文件的 MIME 类型，可能由服务商响应或适配器推断。
     */
    private String mimeType;

    /**
     * 模型预览图的可访问地址。
     */
    private String thumbnailUrl;

    /**
     * 已缓存在内存中的模型文件内容，可能为空。
     */
    private byte[] bytes;

    /**
     * 创建一个仅包含远程地址和格式信息的 3D 资产对象。
     */
    public static ThreeDAsset ofUrl(String url, String format) {
        ThreeDAsset asset = new ThreeDAsset();
        asset.url = url;
        asset.format = format;
        return asset;
    }

    /**
     * 读取模型文件内容；优先返回已有字节，否则通过默认 HTTP 客户端下载。
     */
    public byte[] readBytes() {
        if (bytes != null && bytes.length > 0) return bytes;
        return StringUtil.hasText(url) ? AgentsFlexHttpClient.getDefault().getBytes(url) : null;
    }

    /**
     * 将模型数据写入目标文件，必要时创建父目录。
     */
    public void writeToFile(File file) {
        if (file == null) throw new IllegalArgumentException("file must not be null");
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("Can not mkdirs for path: " + parent.getAbsolutePath());
        }
        // 下载或读取失败时不写入空文件，以免将失败误判为有效模型资产。
        byte[] data = readBytes();
        if (data == null || data.length == 0) throw new IllegalStateException("3D asset has no data");
        IOUtil.writeBytes(data, file);
    }

    /**
     * 返回模型文件下载地址。
     */
    public String getUrl() {
        return url;
    }

    /**
     * 设置模型文件下载地址。
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * 返回模型文件格式标识。
     */
    public String getFormat() {
        return format;
    }

    /**
     * 设置模型文件格式标识。
     */
    public void setFormat(String format) {
        this.format = format;
    }

    /**
     * 返回模型文件 MIME 类型。
     */
    public String getMimeType() {
        return mimeType;
    }

    /**
     * 设置模型文件 MIME 类型。
     */
    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    /**
     * 返回模型预览图地址。
     */
    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    /**
     * 设置模型预览图地址。
     */
    public void setThumbnailUrl(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl;
    }

    /**
     * 返回当前缓存的模型文件字节；不会触发网络下载。
     */
    public byte[] getBytes() {
        return bytes;
    }

    /**
     * 设置模型文件字节缓存。
     */
    public void setBytes(byte[] bytes) {
        this.bytes = bytes;
    }

    /**
     * 返回不包含模型二进制内容的简要资产描述。
     */
    @Override
    public String toString() {
        return "ThreeDAsset{"
            + "url='"
            + url
            + '\''
            + ", format='"
            + format
            + '\''
            + ", mimeType='"
            + mimeType
            + '\''
            + ", thumbnailUrl='"
            + thumbnailUrl
            + '\''
            + '}';
    }
}
