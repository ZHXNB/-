package com.example.shop2.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.shop2.entity.ProductSku;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ProductSkuMapper extends BaseMapper<ProductSku> {

    /**
     * 原子扣减库存（防超卖）：只有 stock >= qty 时才更新成功，返回受影响行数
     */
    @Update("UPDATE product_skus SET stock = stock - #{qty}, version = version + 1 " +
            "WHERE id = #{id} AND stock >= #{qty} AND deleted = 0")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    /**
     * 归还库存（取消/失败回补）
     */
    @Update("UPDATE product_skus SET stock = stock + #{qty}, version = version + 1 " +
            "WHERE id = #{id} AND deleted = 0")
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);
}
