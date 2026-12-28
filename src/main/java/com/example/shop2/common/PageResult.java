package com.example.shop2.common;

import java.util.List;

/**
 * 统一分页返回：{ "list": [], "total": 0, "page": 1, "size": 10 }
 */
public record PageResult<T>(List<T> list, long total, long page, long size) {
}
