package com.example.shop2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.shop2.common.BizException;
import com.example.shop2.dto.ShopDTO;
import com.example.shop2.entity.CartItem;
import com.example.shop2.entity.Product;
import com.example.shop2.entity.ProductSku;
import com.example.shop2.mapper.CartItemMapper;
import com.example.shop2.mapper.ProductMapper;
import com.example.shop2.mapper.ProductSkuMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartService {

    private final CartItemMapper cartMapper;
    private final ProductSkuMapper skuMapper;
    private final ProductMapper productMapper;

    public CartService(CartItemMapper cartMapper, ProductSkuMapper skuMapper, ProductMapper productMapper) {
        this.cartMapper = cartMapper;
        this.skuMapper = skuMapper;
        this.productMapper = productMapper;
    }

    public record CartItemVO(Long id, Long skuId, Long productId, String productName, String mainImage,
                             String color, String size, BigDecimal price, Integer stock,
                             Integer quantity, boolean selected) {
    }

    public record CartView(List<CartItemVO> items, int totalCount, int selectedCount, BigDecimal totalAmount) {
    }

    public CartView view(Long userId) {
        List<CartItem> items = cartMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .orderByDesc(CartItem::getId));
        List<CartItemVO> list = new ArrayList<>();
        int totalCount = 0;
        int selectedCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (CartItem it : items) {
            ProductSku sku = skuMapper.selectById(it.getSkuId());
            if (sku == null) {
                // SKU 已被删除：跳过，不在视图里留下无效行
                continue;
            }
            Product prod = productMapper.selectById(sku.getProductId());
            String name = prod == null ? "商品已下架" : prod.getName();
            String img = prod == null ? null : prod.getMainImage();
            boolean sel = it.getSelected() != null && it.getSelected() == 1;
            list.add(new CartItemVO(it.getId(), sku.getId(), sku.getProductId(), name, img,
                    sku.getColor(), sku.getSize(), sku.getPrice(), sku.getStock(),
                    it.getQuantity(), sel));
            totalCount += it.getQuantity();
            if (sel) {
                selectedCount += it.getQuantity();
                totalAmount = totalAmount.add(sku.getPrice().multiply(BigDecimal.valueOf(it.getQuantity())));
            }
        }
        return new CartView(list, totalCount, selectedCount, totalAmount);
    }

    /**
     * 加购：以 (user_id, sku_id) 幂等，重复加购累加数量且不得超过库存
     */
    @Transactional
    public CartView add(Long userId, Long skuId, int quantity) {
        if (quantity < 1) {
            throw new BizException(400, "数量至少为 1");
        }
        ProductSku sku = skuMapper.selectById(skuId);
        if (sku == null) {
            throw new BizException(404, "规格不存在或已下架");
        }
        Product prod = productMapper.selectById(sku.getProductId());
        if (prod == null || Integer.valueOf(0).equals(prod.getStatus())) {
            throw new BizException(400, "商品已下架");
        }

        CartItem existing = cartMapper.selectOne(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getSkuId, skuId));
        int newQty = (existing == null ? 0 : existing.getQuantity()) + quantity;
        if (newQty > sku.getStock()) {
            throw new BizException(409, "库存不足，当前最多可购买 " + sku.getStock() + " 件");
        }

        if (existing == null) {
            CartItem ci = new CartItem();
            ci.setUserId(userId);
            ci.setSkuId(skuId);
            ci.setQuantity(quantity);
            ci.setSelected(1);
            cartMapper.insert(ci);
        } else {
            existing.setQuantity(newQty);
            existing.setSelected(1);
            cartMapper.updateById(existing);
        }
        return view(userId);
    }

    public CartView update(Long userId, Long itemId, Integer quantity, Integer selected) {
        CartItem it = cartMapper.selectById(itemId);
        if (it == null || !it.getUserId().equals(userId)) {
            throw new BizException(404, "购物车项不存在");
        }
        if (quantity != null) {
            if (quantity <= 0) {
                cartMapper.deleteById(itemId);
                return view(userId);
            }
            ProductSku sku = skuMapper.selectById(it.getSkuId());
            if (sku == null) {
                throw new BizException(404, "规格不存在");
            }
            if (quantity > sku.getStock()) {
                throw new BizException(409, "库存不足，当前最多可购买 " + sku.getStock() + " 件");
            }
            it.setQuantity(quantity);
        }
        if (selected != null) {
            it.setSelected(selected == 1 ? 1 : 0);
        }
        cartMapper.updateById(it);
        return view(userId);
    }

    public CartView selectAll(Long userId, int selected) {
        cartMapper.update(null, new LambdaUpdateWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .set(CartItem::getSelected, selected == 1 ? 1 : 0));
        return view(userId);
    }

    public CartView remove(Long userId, Long itemId) {
        CartItem it = cartMapper.selectById(itemId);
        if (it == null || !it.getUserId().equals(userId)) {
            throw new BizException(404, "购物车项不存在");
        }
        cartMapper.deleteById(itemId);
        return view(userId);
    }

    public CartView clear(Long userId) {
        cartMapper.delete(new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId));
        return view(userId);
    }

    /**
     * 登录后合并本地购物车：逐项加购，库存不足等单项失败静默跳过
     */
    @Transactional
    public CartView merge(Long userId, List<ShopDTO.CartAddReq> reqs) {
        if (reqs != null) {
            for (ShopDTO.CartAddReq r : reqs) {
                if (r == null || r.skuId() == null) {
                    continue;
                }
                try {
                    add(userId, r.skuId(), r.quantity() == null ? 1 : r.quantity());
                } catch (BizException ignore) {
                    // 单项失败不影响其它项的合并
                }
            }
        }
        return view(userId);
    }
}
