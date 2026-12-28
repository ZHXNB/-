package com.example.shop2.controller;

import com.example.shop2.common.Result;
import com.example.shop2.dto.ShopDTO;
import com.example.shop2.entity.UserAddress;
import com.example.shop2.service.AddressService;
import com.example.shop2.util.UserContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public Result<List<UserAddress>> list() {
        return Result.ok(addressService.list(UserContext.userId()));
    }

    @PostMapping
    public Result<UserAddress> add(@Valid @RequestBody ShopDTO.AddressReq req) {
        return Result.ok(addressService.add(UserContext.userId(), req));
    }

    @PutMapping("/{id}")
    public Result<UserAddress> update(@PathVariable Long id, @Valid @RequestBody ShopDTO.AddressReq req) {
        return Result.ok(addressService.update(UserContext.userId(), id, req));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        addressService.delete(UserContext.userId(), id);
        return Result.ok();
    }

    @PutMapping("/{id}/default")
    public Result<Void> setDefault(@PathVariable Long id) {
        addressService.setDefault(UserContext.userId(), id);
        return Result.ok();
    }
}
