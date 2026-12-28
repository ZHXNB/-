package com.example.shop2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shop2.common.BizException;
import com.example.shop2.dto.ShopDTO;
import com.example.shop2.entity.Category;
import com.example.shop2.entity.Product;
import com.example.shop2.mapper.CategoryMapper;
import com.example.shop2.mapper.ProductMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;

    public CategoryService(CategoryMapper categoryMapper, ProductMapper productMapper) {
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
    }

    public record CategoryNode(Long id, String name, Long parentId, Integer sort, List<CategoryNode> children) {
    }

    /**
     * 两级分类树：一级分类（parentId=0）下挂二级分类
     */
    public List<CategoryNode> tree() {
        List<Category> all = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSort).orderByAsc(Category::getId));
        List<Category> roots = all.stream().filter(c -> c.getParentId() == null || c.getParentId() == 0).toList();
        List<CategoryNode> result = new ArrayList<>();
        for (Category root : roots) {
            List<CategoryNode> children = all.stream()
                    .filter(c -> root.getId().equals(c.getParentId()))
                    .map(c -> new CategoryNode(c.getId(), c.getName(), c.getParentId(), c.getSort(), List.of()))
                    .toList();
            result.add(new CategoryNode(root.getId(), root.getName(), root.getParentId(), root.getSort(), children));
        }
        return result;
    }

    public List<Category> flat() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSort).orderByAsc(Category::getId));
    }

    public Category add(ShopDTO.CategoryReq req) {
        Category c = new Category();
        c.setName(req.name());
        c.setParentId(req.parentId() == null ? 0L : req.parentId());
        c.setSort(req.sort() == null ? 0 : req.sort());
        categoryMapper.insert(c);
        return c;
    }

    public Category update(Long id, ShopDTO.CategoryReq req) {
        Category c = categoryMapper.selectById(id);
        if (c == null) {
            throw new BizException(404, "分类不存在");
        }
        c.setName(req.name());
        if (req.parentId() != null) {
            c.setParentId(req.parentId());
        }
        if (req.sort() != null) {
            c.setSort(req.sort());
        }
        categoryMapper.updateById(c);
        return c;
    }

    /**
     * 删除分类前检查：仍有子分类或被商品引用时禁止删除，避免孤儿数据
     */
    public void delete(Long id) {
        Category c = categoryMapper.selectById(id);
        if (c == null) {
            throw new BizException(404, "分类不存在");
        }
        Long childCnt = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getParentId, id));
        if (childCnt != null && childCnt > 0) {
            throw new BizException(409, "该分类下仍有子分类，无法删除");
        }
        Long prodCnt = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getCategoryId, id));
        if (prodCnt != null && prodCnt > 0) {
            throw new BizException(409, "该分类下仍有商品（含已下架），无法删除");
        }
        categoryMapper.deleteById(id);
    }
}
