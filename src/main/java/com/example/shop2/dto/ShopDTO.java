package com.example.shop2.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public class ShopDTO {

    public record ProfileReq(
            @Size(max = 50, message = "昵称最多 50 字") String nickname,
            @Size(max = 255, message = "头像地址过长") String avatar
    ) {
    }

    public record AddressReq(
            @NotBlank(message = "收货人不能为空") String receiver,
            @NotBlank(message = "手机号不能为空")
            @Size(max = 20) String phone,
            @NotBlank(message = "省份不能为空") String province,
            @NotBlank(message = "城市不能为空") String city,
            String district,
            @NotBlank(message = "详细地址不能为空") String detail,
            Integer isDefault
    ) {
    }

    public record CategoryReq(
            @NotBlank(message = "分类名不能为空") @Size(max = 50) String name,
            Long parentId,
            Integer sort
    ) {
    }

    public record ProductReq(
            @NotBlank(message = "商品名不能为空") @Size(max = 120) String name,
            String subtitle,
            String description,
            @NotNull(message = "分类不能为空") Long categoryId,
            @NotNull(message = "价格不能为空") @DecimalMin(value = "0.01", message = "价格必须大于 0") BigDecimal price,
            BigDecimal originalPrice,
            String mainImage,
            String images,
            Integer status,
            Integer featured
    ) {
    }

    public record CartAddReq(
            @NotNull(message = "skuId 不能为空") Long skuId,
            @Min(value = 1, message = "数量至少为 1") Integer quantity
    ) {
    }

    public record CartUpdateReq(
            @Min(value = 0, message = "数量不能为负") Integer quantity,
            Integer selected
    ) {
    }

    public record CartMergeReq(List<CartAddReq> items) {
    }
}
