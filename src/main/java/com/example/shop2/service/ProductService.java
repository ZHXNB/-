package com.example.shop2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.shop2.common.BizException;
import com.example.shop2.common.PageResult;
import com.example.shop2.dto.ReviewStat;
import com.example.shop2.dto.ShopDTO;
import com.example.shop2.entity.CartItem;
import com.example.shop2.entity.Category;
import com.example.shop2.entity.Product;
import com.example.shop2.entity.ProductReview;
import com.example.shop2.entity.ProductSku;
import com.example.shop2.mapper.CartItemMapper;
import com.example.shop2.mapper.CategoryMapper;
import com.example.shop2.mapper.ProductMapper;
import com.example.shop2.mapper.ProductReviewMapper;
import com.example.shop2.mapper.ProductSkuMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProductService {

    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;
    private final CategoryMapper categoryMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductReviewMapper reviewMapper;

    public ProductService(ProductMapper productMapper, ProductSkuMapper skuMapper,
                          CategoryMapper categoryMapper, CartItemMapper cartItemMapper,
                          ProductReviewMapper reviewMapper) {
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
        this.categoryMapper = categoryMapper;
        this.cartItemMapper = cartItemMapper;
        this.reviewMapper = reviewMapper;
    }

    public PageResult<Product> page(int page, int size, Long categoryId, String keyword,
                                    BigDecimal minPrice, BigDecimal maxPrice, String sort) {
        int p = Math.max(page, 1);
        int s = Math.min(Math.max(size, 1), 100);

        LambdaQueryWrapper<Product> w = new LambdaQueryWrapper<>();
        w.eq(Product::getStatus, 1);
        if (categoryId != null) {
            List<Long> ids = new ArrayList<>();
            ids.add(categoryId);
            List<Category> children = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                    .eq(Category::getParentId, categoryId));
            for (Category c : children) {
                ids.add(c.getId());
            }
            w.in(Product::getCategoryId, ids);
        }
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            w.and(o -> o.like(Product::getName, k).or().like(Product::getSubtitle, k));
        }
        if (minPrice != null) {
            w.ge(Product::getPrice, minPrice);
        }
        if (maxPrice != null) {
            w.le(Product::getPrice, maxPrice);
        }

        switch (sort == null ? "" : sort) {
            case "sales" -> w.orderByDesc(Product::getSales);
            case "price_asc" -> w.orderByAsc(Product::getPrice);
            case "price_desc" -> w.orderByDesc(Product::getPrice);
            default -> w.orderByDesc(Product::getId);
        }

        Page<Product> result = productMapper.selectPage(new Page<>(p, s), w);
        List<Product> records = result.getRecords();
        fillRatings(records);
        return new PageResult<>(records, result.getTotal(), p, s);
    }

    public List<Product> featured() {
        List<Product> list = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1)
                .eq(Product::getFeatured, 1)
                .orderByDesc(Product::getSales)
                .last("LIMIT 8"));
        fillRatings(list);
        return list;
    }

    public Map<String, Object> detail(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null || Integer.valueOf(0).equals(product.getStatus())) {
            throw new BizException(404, "商品不存在或已下架");
        }
        fillRatings(List.of(product));
        List<ProductSku> skus = skuMapper.selectList(new LambdaQueryWrapper<ProductSku>()
                .eq(ProductSku::getProductId, id)
                .orderByAsc(ProductSku::getPrice));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("product", product);
        m.put("skus", skus);
        return m;
    }

    // ---------------- 管理端 ----------------

    public PageResult<Product> adminPage(int page, int size, String keyword, Integer status) {
        int p = Math.max(page, 1);
        int s = Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<Product> w = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            w.like(Product::getName, keyword.trim());
        }
        if (status != null) {
            w.eq(Product::getStatus, status);
        }
        w.orderByDesc(Product::getId);
        Page<Product> result = productMapper.selectPage(new Page<>(p, s), w);
        List<Product> records = result.getRecords();
        fillRatings(records);
        return new PageResult<>(records, result.getTotal(), p, s);
    }

    public Product adminCreate(ShopDTO.ProductReq req) {
        requireCategory(req.categoryId());
        Product p = new Product();
        applyReq(p, req);
        p.setSales(0);
        productMapper.insert(p);
        return p;
    }

    public Product adminUpdate(Long id, ShopDTO.ProductReq req) {
        Product p = productMapper.selectById(id);
        if (p == null) {
            throw new BizException(404, "商品不存在");
        }
        requireCategory(req.categoryId());
        applyReq(p, req);
        p.setUpdatedAt(LocalDateTime.now());
        productMapper.updateById(p);
        return productMapper.selectById(id);
    }

    /**
     * 逻辑删除商品及其 SKU，并清理购物车里引用这些 SKU 的行（不留孤儿数据）
     */
    @Transactional
    public void adminDelete(Long id) {
        Product p = productMapper.selectById(id);
        if (p == null) {
            throw new BizException(404, "商品不存在");
        }
        List<ProductSku> skus = skuMapper.selectList(new LambdaQueryWrapper<ProductSku>()
                .eq(ProductSku::getProductId, id));
        if (!skus.isEmpty()) {
            List<Long> skuIds = skus.stream().map(ProductSku::getId).toList();
            cartItemMapper.delete(new LambdaQueryWrapper<CartItem>().in(CartItem::getSkuId, skuIds));
            skuMapper.delete(new LambdaQueryWrapper<ProductSku>().eq(ProductSku::getProductId, id));
        }
        // 连带清理该商品的评价，避免孤儿数据
        reviewMapper.delete(new LambdaQueryWrapper<ProductReview>().eq(ProductReview::getProductId, id));
        productMapper.deleteById(id);
    }

    /**
     * 批量回填商品评分均值与评价数（一次 SQL 聚合，避免 N+1）
     */
    private void fillRatings(List<Product> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        List<Long> ids = list.stream().map(Product::getId).toList();
        Map<Long, ReviewStat> stats = new HashMap<>();
        for (ReviewStat st : reviewMapper.statsByProductIds(ids)) {
            if (st.getProductId() != null) {
                stats.put(st.getProductId(), st);
            }
        }
        for (Product p : list) {
            ReviewStat st = stats.get(p.getId());
            if (st == null) {
                p.setRatingAvg(0.0);
                p.setReviewCount(0);
            } else {
                double avg = st.getAvgRating() == null ? 0.0 : Math.round(st.getAvgRating() * 10) / 10.0;
                p.setRatingAvg(avg);
                p.setReviewCount(st.getReviewCount() == null ? 0 : st.getReviewCount());
            }
        }
    }

    private void requireCategory(Long categoryId) {
        Category c = categoryMapper.selectById(categoryId);
        if (c == null) {
            throw new BizException(400, "分类不存在");
        }
    }

    private void applyReq(Product p, ShopDTO.ProductReq req) {
        p.setName(req.name());
        p.setSubtitle(req.subtitle());
        p.setDescription(req.description());
        p.setCategoryId(req.categoryId());
        p.setPrice(req.price());
        p.setOriginalPrice(req.originalPrice());
        p.setMainImage(req.mainImage());
        p.setImages(req.images());
        p.setStatus(req.status() == null ? 1 : req.status());
        p.setFeatured(req.featured() == null ? 0 : req.featured());
    }
}
