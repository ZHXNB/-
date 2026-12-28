package com.example.shop2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.shop2.common.BizException;
import com.example.shop2.common.PageResult;
import com.example.shop2.dto.ReviewStat;
import com.example.shop2.entity.Product;
import com.example.shop2.entity.ProductReview;
import com.example.shop2.entity.User;
import com.example.shop2.mapper.ProductMapper;
import com.example.shop2.mapper.ProductReviewMapper;
import com.example.shop2.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 商品评价：
 * - 公开：某商品的评价分页 + 评分汇总（平均分 / 总数 / 各星级分布）
 * - 登录用户：我的评价查询、新增或修改（一人一商品一条）、删除自己的评价
 * - 管理端：分页检索、删除任意评价、全站概览
 */
@Service
public class ReviewService {

    private final ProductReviewMapper reviewMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;

    public ReviewService(ProductReviewMapper reviewMapper, ProductMapper productMapper, UserMapper userMapper) {
        this.reviewMapper = reviewMapper;
        this.productMapper = productMapper;
        this.userMapper = userMapper;
    }

    // ---------------- 公开：商品评价列表 ----------------

    public Map<String, Object> listByProduct(Long productId, int page, int size) {
        Product product = productMapper.selectById(productId);
        if (product == null || Integer.valueOf(0).equals(product.getStatus())) {
            throw new BizException(404, "商品不存在或已下架");
        }
        int p = Math.max(page, 1);
        int s = Math.min(Math.max(size, 1), 50);

        Page<ProductReview> pg = reviewMapper.selectPage(new Page<>(p, s),
                new LambdaQueryWrapper<ProductReview>()
                        .eq(ProductReview::getProductId, productId)
                        .orderByDesc(ProductReview::getCreatedAt)
                        .orderByDesc(ProductReview::getId));

        Map<Long, User> users = loadUsers(pg.getRecords().stream().map(ProductReview::getUserId).toList());
        List<Map<String, Object>> list = new ArrayList<>();
        for (ProductReview r : pg.getRecords()) {
            list.add(toView(r, users.get(r.getUserId())));
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("summary", summary(productId));
        m.put("list", list);
        m.put("total", pg.getTotal());
        m.put("page", p);
        m.put("size", s);
        return m;
    }

    private Map<String, Object> summary(Long productId) {
        List<Map<String, Object>> rows = reviewMapper.ratingDist(productId);
        int total = 0;
        long sum = 0;
        int[] dist = new int[6];
        for (Map<String, Object> row : rows) {
            int star = num(row, "star", "STAR");
            int cnt = num(row, "cnt", "CNT");
            if (star >= 1 && star <= 5) {
                dist[star] = cnt;
                total += cnt;
                sum += (long) star * cnt;
            }
        }
        double avg = total == 0 ? 0.0 : Math.round((double) sum / total * 10) / 10.0;
        List<Map<String, Object>> distribution = new ArrayList<>();
        for (int star = 5; star >= 1; star--) {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("star", star);
            d.put("count", dist[star]);
            d.put("percent", total == 0 ? 0 : Math.round(dist[star] * 100.0 / total));
            distribution.add(d);
        }
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("avg", avg);
        s.put("count", total);
        s.put("distribution", distribution);
        return s;
    }

    // ---------------- 登录用户 ----------------

    public Map<String, Object> mine(Long userId, Long productId) {
        if (productId == null) {
            throw new BizException(400, "缺少商品参数");
        }
        ProductReview r = reviewMapper.selectOne(new LambdaQueryWrapper<ProductReview>()
                .eq(ProductReview::getUserId, userId)
                .eq(ProductReview::getProductId, productId));
        if (r == null) {
            return null;
        }
        return toView(r, userMapper.selectById(userId));
    }

    /**
     * 新增或修改我的评价：同一用户对同一商品只保留一条（重复提交视为修改，可改评分与内容）
     */
    @Transactional
    public Map<String, Object> save(Long userId, Long productId, Integer rating, String content) {
        Product product = productMapper.selectById(productId);
        if (product == null || Integer.valueOf(0).equals(product.getStatus())) {
            throw new BizException(404, "商品不存在或已下架");
        }
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            throw new BizException(400, "评价内容不能为空");
        }
        if (text.length() > 1000) {
            throw new BizException(400, "评价内容最多 1000 字");
        }
        LocalDateTime now = LocalDateTime.now();
        ProductReview existing = reviewMapper.selectOne(new LambdaQueryWrapper<ProductReview>()
                .eq(ProductReview::getUserId, userId)
                .eq(ProductReview::getProductId, productId));
        if (existing != null) {
            existing.setRating(rating);
            existing.setContent(text);
            existing.setUpdatedAt(now);
            reviewMapper.updateById(existing);
            return toView(existing, userMapper.selectById(userId));
        }
        ProductReview r = new ProductReview();
        r.setProductId(productId);
        r.setUserId(userId);
        r.setRating(rating);
        r.setContent(text);
        r.setCreatedAt(now);
        r.setUpdatedAt(now);
        try {
            reviewMapper.insert(r);
        } catch (DuplicateKeyException e) {
            // 并发下唯一键冲突：退回更新
            ProductReview again = reviewMapper.selectOne(new LambdaQueryWrapper<ProductReview>()
                    .eq(ProductReview::getUserId, userId)
                    .eq(ProductReview::getProductId, productId));
            if (again == null) {
                throw e;
            }
            again.setRating(rating);
            again.setContent(text);
            again.setUpdatedAt(now);
            reviewMapper.updateById(again);
            r = again;
        }
        return toView(r, userMapper.selectById(userId));
    }

    /**
     * 删除评价：仅本人或管理员；非本人按 404 处理（不泄露他人评价是否存在）
     */
    @Transactional
    public void delete(Long operatorId, boolean admin, Long reviewId) {
        ProductReview r = reviewMapper.selectById(reviewId);
        if (r == null) {
            throw new BizException(404, "评价不存在");
        }
        if (!admin && !r.getUserId().equals(operatorId)) {
            throw new BizException(404, "评价不存在");
        }
        reviewMapper.deleteById(reviewId);
    }

    // ---------------- 管理端 ----------------

    public PageResult<Map<String, Object>> adminPage(int page, int size, String keyword, Integer rating) {
        int p = Math.max(page, 1);
        int s = Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<ProductReview> w = new LambdaQueryWrapper<>();
        if (rating != null) {
            if (rating < 1 || rating > 5) {
                throw new BizException(400, "评分筛选仅支持 1-5 星");
            }
            w.eq(ProductReview::getRating, rating);
        }
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            List<Long> pids = productMapper.selectList(new LambdaQueryWrapper<Product>()
                            .like(Product::getName, k))
                    .stream().map(Product::getId).toList();
            List<Long> uids = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .and(o -> o.like(User::getNickname, k).or().like(User::getUsername, k)))
                    .stream().map(User::getId).toList();
            w.and(o -> {
                o.like(ProductReview::getContent, k);
                if (!pids.isEmpty()) {
                    o.or().in(ProductReview::getProductId, pids);
                }
                if (!uids.isEmpty()) {
                    o.or().in(ProductReview::getUserId, uids);
                }
            });
        }
        w.orderByDesc(ProductReview::getId);
        Page<ProductReview> pg = reviewMapper.selectPage(new Page<>(p, s), w);

        Map<Long, Product> products = new HashMap<>();
        List<Long> pids = pg.getRecords().stream().map(ProductReview::getProductId).distinct().toList();
        if (!pids.isEmpty()) {
            for (Product prod : productMapper.selectBatchIds(pids)) {
                products.put(prod.getId(), prod);
            }
        }
        Map<Long, User> users = loadUsers(pg.getRecords().stream().map(ProductReview::getUserId).toList());

        List<Map<String, Object>> list = new ArrayList<>();
        for (ProductReview r : pg.getRecords()) {
            Map<String, Object> m = toView(r, users.get(r.getUserId()));
            Product prod = products.get(r.getProductId());
            m.put("productName", prod == null ? "商品#" + r.getProductId() : prod.getName());
            list.add(m);
        }
        return new PageResult<>(list, pg.getTotal(), p, s);
    }

    public Map<String, Object> adminStats() {
        ReviewStat stat = reviewMapper.overallStat();
        Map<String, Object> m = new LinkedHashMap<>();
        long count = stat == null || stat.getReviewCount() == null ? 0 : stat.getReviewCount();
        double avg = stat == null || stat.getAvgRating() == null ? 0.0 : Math.round(stat.getAvgRating() * 10) / 10.0;
        m.put("total", count);
        m.put("avg", avg);
        return m;
    }

    @Transactional
    public void adminDelete(Long reviewId) {
        ProductReview r = reviewMapper.selectById(reviewId);
        if (r == null) {
            throw new BizException(404, "评价不存在");
        }
        reviewMapper.deleteById(reviewId);
    }

    // ---------------- 工具 ----------------

    private Map<Long, User> loadUsers(List<Long> userIds) {
        Map<Long, User> m = new HashMap<>();
        List<Long> ids = userIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return m;
        }
        for (User u : userMapper.selectBatchIds(ids)) {
            m.put(u.getId(), u);
        }
        return m;
    }

    private Map<String, Object> toView(ProductReview r, User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("productId", r.getProductId());
        m.put("userId", r.getUserId());
        String nickname = "用户" + r.getUserId();
        if (u != null) {
            if (u.getNickname() != null && !u.getNickname().isBlank()) {
                nickname = u.getNickname();
            } else if (u.getUsername() != null && !u.getUsername().isBlank()) {
                nickname = u.getUsername();
            }
        }
        m.put("nickname", nickname);
        m.put("avatar", u == null ? null : u.getAvatar());
        m.put("rating", r.getRating());
        m.put("content", r.getContent());
        m.put("createdAt", r.getCreatedAt());
        m.put("updatedAt", r.getUpdatedAt());
        return m;
    }

    private int num(Map<String, Object> row, String k1, String k2) {
        Object v = row.containsKey(k1) ? row.get(k1) : row.get(k2);
        return v instanceof Number n ? n.intValue() : 0;
    }
}
