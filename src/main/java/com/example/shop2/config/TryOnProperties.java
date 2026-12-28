package com.example.shop2.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 一键试穿配置（application.yml 的 app.tryon）
 */
@Component
@ConfigurationProperties(prefix = "app.tryon")
public class TryOnProperties {

    /** mock | aliyun_aidge */
    private String provider = "mock";
    /** 本地图片存储目录（相对启动目录） */
    private String uploadDir = "uploads/tryon";
    /** 拼给第三方 API 的公网基地址（本机调试为 http://localhost:8080；上线需换公网域名/OSS） */
    private String publicBaseUrl = "http://localhost:8080";
    /** 每用户每日试穿次数上限 */
    private int dailyLimit = 20;
    /** 源图 / 结果图保留天数 */
    private int expireDays = 7;
    private Aliyun aliyun = new Aliyun();

    public static class Aliyun {
        private String accessKeyId = "";
        private String accessKeySecret = "";
        private String endpoint = "aidge.cn-beijing.aliyuncs.com";
        private String regionId = "cn-beijing";

        public String getAccessKeyId() { return accessKeyId; }
        public void setAccessKeyId(String accessKeyId) { this.accessKeyId = accessKeyId; }
        public String getAccessKeySecret() { return accessKeySecret; }
        public void setAccessKeySecret(String accessKeySecret) { this.accessKeySecret = accessKeySecret; }
        public String getEndpoint() { return endpoint; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
        public String getRegionId() { return regionId; }
        public void setRegionId(String regionId) { this.regionId = regionId; }
    }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getUploadDir() { return uploadDir; }
    public void setUploadDir(String uploadDir) { this.uploadDir = uploadDir; }
    public String getPublicBaseUrl() { return publicBaseUrl; }
    public void setPublicBaseUrl(String publicBaseUrl) { this.publicBaseUrl = publicBaseUrl; }
    public int getDailyLimit() { return dailyLimit; }
    public void setDailyLimit(int dailyLimit) { this.dailyLimit = dailyLimit; }
    public int getExpireDays() { return expireDays; }
    public void setExpireDays(int expireDays) { this.expireDays = expireDays; }
    public Aliyun getAliyun() { return aliyun; }
    public void setAliyun(Aliyun aliyun) { this.aliyun = aliyun; }
}
