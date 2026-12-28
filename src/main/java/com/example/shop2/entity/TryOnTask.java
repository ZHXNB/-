package com.example.shop2.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 一键试穿任务
 */
@TableName("try_on_tasks")
public class TryOnTask {

    @TableId(type = IdType.AUTO)
    private Long id;
    @JsonIgnore
    private Long userId;
    private Long productId;
    private String personImageUrl;
    private String clothImageUrl;
    private String clothType;
    /** PENDING / RUNNING / SUCCESS / FAILED */
    private String status;
    private String resultImageUrl;
    private String provider;
    private BigDecimal cost;
    private String errorMsg;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime expiresAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public String getPersonImageUrl() { return personImageUrl; }
    public void setPersonImageUrl(String personImageUrl) { this.personImageUrl = personImageUrl; }
    public String getClothImageUrl() { return clothImageUrl; }
    public void setClothImageUrl(String clothImageUrl) { this.clothImageUrl = clothImageUrl; }
    public String getClothType() { return clothType; }
    public void setClothType(String clothType) { this.clothType = clothType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getResultImageUrl() { return resultImageUrl; }
    public void setResultImageUrl(String resultImageUrl) { this.resultImageUrl = resultImageUrl; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public BigDecimal getCost() { return cost; }
    public void setCost(BigDecimal cost) { this.cost = cost; }
    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
}
