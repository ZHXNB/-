package com.example.shop2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shop2.common.BizException;
import com.example.shop2.config.TryOnProperties;
import com.example.shop2.entity.Category;
import com.example.shop2.entity.Product;
import com.example.shop2.entity.TryOnTask;
import com.example.shop2.mapper.CategoryMapper;
import com.example.shop2.mapper.ProductMapper;
import com.example.shop2.mapper.TryOnTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 一键试穿：上传人像 → 与商品主图匹配 → 调用 TryOnProvider 生成结果 → 记录任务
 */
@Service
public class TryOnService {

    private static final long MAX_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");

    private final TryOnTaskMapper taskMapper;
    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final TryOnProperties props;
    private final TryOnProvider provider;

    public TryOnService(TryOnTaskMapper taskMapper, ProductMapper productMapper, CategoryMapper categoryMapper,
                        TryOnProperties props, TryOnProvider provider) {
        this.taskMapper = taskMapper;
        this.productMapper = productMapper;
        this.categoryMapper = categoryMapper;
        this.props = props;
        this.provider = provider;
    }

    public TryOnTask create(Long userId, Long productId, MultipartFile file) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(404, "商品不存在");
        }
        if (Integer.valueOf(0).equals(product.getStatus())) {
            throw new BizException(400, "商品已下架，无法试穿");
        }
        validateFile(file);

        // 每日次数上限（控制真实 API 成本）
        long todayCount = taskMapper.selectCount(new LambdaQueryWrapper<TryOnTask>()
                .eq(TryOnTask::getUserId, userId)
                .ge(TryOnTask::getCreatedAt, LocalDate.now().atStartOfDay()));
        if (todayCount >= props.getDailyLimit()) {
            throw new BizException(429, "今日试穿次数已用完（每日上限 " + props.getDailyLimit() + " 次）");
        }

        if (product.getMainImage() == null || product.getMainImage().isBlank()) {
            throw new BizException(400, "该商品缺少主图，无法试穿");
        }

        // 保存人像图到本地（相对 URL + 静态映射；上线建议换 OSS 并生成短期签名 URL）
        String ext = extOf(file);
        String fileName = "person_" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = uploadDir();
        try {
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(fileName).toFile());
        } catch (IOException e) {
            throw new BizException(500, "保存上传图片失败: " + e.getMessage());
        }
        String personUrl = "/uploads/tryon/" + fileName;

        Category category = categoryMapper.selectById(product.getCategoryId());

        TryOnTask task = new TryOnTask();
        task.setUserId(userId);
        task.setProductId(productId);
        task.setPersonImageUrl(personUrl);
        task.setClothImageUrl(product.getMainImage());
        task.setClothType(mapClothType(product, category));
        task.setStatus("PENDING");
        task.setProvider(provider.name());
        task.setExpiresAt(LocalDateTime.now().plusDays(props.getExpireDays()));
        taskMapper.insert(task);

        return runProvider(task, product);
    }

    public TryOnTask get(Long userId, boolean admin, Long id) {
        TryOnTask task = taskMapper.selectById(id);
        if (task == null || (!admin && !task.getUserId().equals(userId))) {
            throw new BizException(404, "试穿任务不存在");
        }
        return task;
    }

    public List<TryOnTask> mine(Long userId, Long productId, int size) {
        int s = Math.min(Math.max(size, 1), 30);
        LambdaQueryWrapper<TryOnTask> w = new LambdaQueryWrapper<TryOnTask>()
                .eq(TryOnTask::getUserId, userId)
                .orderByDesc(TryOnTask::getId);
        if (productId != null) {
            w.eq(TryOnTask::getProductId, productId);
        }
        w.last("LIMIT " + s);
        return taskMapper.selectList(w);
    }

    public void delete(Long userId, boolean admin, Long id) {
        TryOnTask task = get(userId, admin, id);
        deleteUploadFile(task.getPersonImageUrl());
        deleteUploadFile(task.getResultImageUrl());
        taskMapper.deleteById(id);
    }

    private TryOnTask runProvider(TryOnTask task, Product product) {
        TryOnProvider.Result r;
        try {
            r = provider.generate(new TryOnProvider.Input(
                    task.getId(), product.getName(), task.getClothType(),
                    props.getPublicBaseUrl() + task.getPersonImageUrl(), task.getClothImageUrl()));
        } catch (Exception e) {
            r = new TryOnProvider.Result(false, null, null, e.getMessage());
        }
        if (r.success()) {
            task.setStatus("SUCCESS");
            task.setResultImageUrl(r.resultImageUrl());
            task.setCost(r.cost());
            task.setErrorMsg(null);
        } else {
            task.setStatus("FAILED");
            String msg = r.errorMsg() == null ? "试穿生成失败" : r.errorMsg();
            task.setErrorMsg(msg.length() > 480 ? msg.substring(0, 480) : msg);
        }
        task.setUpdatedAt(LocalDateTime.now());
        taskMapper.updateById(task);
        return taskMapper.selectById(task.getId());
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请上传人像照片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(400, "图片不能超过 10MB");
        }
        String ext = extOf(file);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(400, "仅支持 jpg / jpeg / png / webp 格式的图片");
        }
    }

    private String extOf(MultipartFile file) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int idx = name.lastIndexOf('.');
        if (idx >= 0 && idx < name.length() - 1) {
            return name.substring(idx + 1).toLowerCase(Locale.ROOT);
        }
        String ct = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (ct.contains("png")) return "png";
        if (ct.contains("webp")) return "webp";
        if (ct.contains("jpeg") || ct.contains("jpg")) return "jpg";
        return "bin";
    }

    private Path uploadDir() {
        return Paths.get(props.getUploadDir()).toAbsolutePath().normalize();
    }

    private void deleteUploadFile(String url) {
        if (url == null || !url.startsWith("/uploads/tryon/")) {
            return;
        }
        try {
            Path dir = uploadDir();
            Path f = dir.resolve(url.substring("/uploads/tryon/".length())).normalize();
            if (f.startsWith(dir)) {
                Files.deleteIfExists(f);
            }
        } catch (Exception ignore) {
            // 文件清理失败不影响主流程
        }
    }

    /**
     * 商品分类/名称 → 阿里云 AiTryOn ClothType
     * 可选值：tops / outwear / bottoms / dresses / tops_and_bottoms / shoes / hats / bags ...
     */
    static String mapClothType(Product product, Category category) {
        String text = (category == null ? "" : category.getName()) + " " + product.getName();
        if (text.contains("半身裙")) return "bottoms";
        if (text.contains("连衣裙") || text.contains("裙")) return "dresses";
        if (text.contains("鞋") || text.contains("靴")) return "shoes";
        if (text.contains("裤") || text.contains("下装")) return "bottoms";
        // 外套类先于帽子判断，避免「连帽外套」被「帽」误判
        if (text.contains("外套") || text.contains("夹克") || text.contains("大衣") || text.contains("风衣")) return "outwear";
        if (text.contains("帽")) return "hats";
        if (text.contains("包")) return "bags";
        return "tops";
    }
}
