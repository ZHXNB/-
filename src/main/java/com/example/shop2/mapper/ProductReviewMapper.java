package com.example.shop2.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shop2.dto.ReviewStat;
import com.example.shop2.entity.ProductReview;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface ProductReviewMapper extends BaseMapper<ProductReview> {

    /**
     * 批量取多个商品的评分均值与评价数（用于商品列表 / 详情回填，避免 N+1 查询）
     */
    @Select("<script>" +
            "SELECT product_id, AVG(rating) AS avg_rating, COUNT(*) AS review_count " +
            "FROM product_reviews WHERE product_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> " +
            "GROUP BY product_id" +
            "</script>")
    List<ReviewStat> statsByProductIds(@Param("ids") List<Long> ids);

    /**
     * 单个商品各星级评价数量：返回 [{star: 5, cnt: 3}, ...]
     */
    @Select("SELECT rating AS star, COUNT(*) AS cnt FROM product_reviews " +
            "WHERE product_id = #{productId} GROUP BY rating ORDER BY rating DESC")
    List<Map<String, Object>> ratingDist(@Param("productId") Long productId);

    /**
     * 全站评价总数与平均分（管理端概览）
     */
    @Select("SELECT COUNT(*) AS review_count, AVG(rating) AS avg_rating FROM product_reviews")
    ReviewStat overallStat();
}
