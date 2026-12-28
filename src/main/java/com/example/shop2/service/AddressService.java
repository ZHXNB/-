package com.example.shop2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.shop2.common.BizException;
import com.example.shop2.dto.ShopDTO;
import com.example.shop2.entity.UserAddress;
import com.example.shop2.mapper.UserAddressMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {

    private final UserAddressMapper mapper;

    public AddressService(UserAddressMapper mapper) {
        this.mapper = mapper;
    }

    public List<UserAddress> list(Long userId) {
        return mapper.selectList(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId)
                .orderByDesc(UserAddress::getIsDefault)
                .orderByDesc(UserAddress::getId));
    }

    @Transactional
    public UserAddress add(Long userId, ShopDTO.AddressReq req) {
        UserAddress a = new UserAddress();
        a.setUserId(userId);
        applyReq(a, req);
        // 第一条地址自动设为默认
        long count = mapper.selectCount(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId));
        if (count == 0) {
            a.setIsDefault(1);
        } else if (a.getIsDefault() == 1) {
            clearDefault(userId);
        }
        mapper.insert(a);
        return a;
    }

    @Transactional
    public UserAddress update(Long userId, Long id, ShopDTO.AddressReq req) {
        UserAddress a = requireOwned(userId, id);
        applyReq(a, req);
        if (a.getIsDefault() == 1) {
            clearDefault(userId);
        }
        mapper.updateById(a);
        return mapper.selectById(id);
    }

    public void delete(Long userId, Long id) {
        requireOwned(userId, id);
        mapper.deleteById(id);
    }

    @Transactional
    public void setDefault(Long userId, Long id) {
        requireOwned(userId, id);
        clearDefault(userId);
        mapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                .eq(UserAddress::getId, id)
                .set(UserAddress::getIsDefault, 1));
    }

    private void clearDefault(Long userId) {
        mapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId)
                .set(UserAddress::getIsDefault, 0));
    }

    private UserAddress requireOwned(Long userId, Long id) {
        UserAddress a = mapper.selectById(id);
        if (a == null || !a.getUserId().equals(userId)) {
            throw new BizException(404, "地址不存在");
        }
        return a;
    }

    private void applyReq(UserAddress a, ShopDTO.AddressReq req) {
        a.setReceiver(req.receiver());
        a.setPhone(req.phone());
        a.setProvince(req.province());
        a.setCity(req.city());
        a.setDistrict(req.district());
        a.setDetail(req.detail());
        a.setIsDefault(req.isDefault() != null && req.isDefault() == 1 ? 1 : 0);
    }
}
