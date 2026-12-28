package com.example.shop2.dto;

/**
 * 商品评分聚合结果（ProductReviewMapper.statsByProductIds 的映射对象）
 */
public class ReviewStat {

    private Long productId;
    private Double avgRating;
    private Integer reviewCount;

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public Double getAvgRating() { return avgRating; }
    public void setAvgRating(Double avgRating) { this.avgRating = avgRating; }
    public Integer getReviewCount() { return reviewCount; }
    public void setReviewCount(Integer reviewCount) { this.reviewCount = reviewCount; }
}
