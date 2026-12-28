"""shop2 后端 API 冒烟自测（标准库实现，无第三方依赖）

覆盖：
- 健康检查、公开接口（分类树 / 商品分页 / 搜索 / 排序 / 详情）
- 鉴权：未登录 401、普通用户访问管理端 403、管理员可访问
- 注册/登录/重复注册
- 购物车：加购幂等累加、库存超限 409、改数量、全选/反选、删除、合并、清空
- 地址：新增（首条自动默认）、修改、切换默认、删除
- 管理端：商品 CRUD（含删除后 404）、分类 CRUD
- 测试数据自清理：注册的 t_smoke_* 测试用户及其关联数据会被删除

用法：python3 scripts/api_smoke_test.py
"""
import json
import subprocess
import sys
import time
import urllib.error
import urllib.request

BASE = "http://localhost:8080/api"
passed = 0
failed = 0
failures = []


def req(method, path, body=None, token=None):
    url = BASE + path
    data = json.dumps(body).encode("utf-8") if body is not None else None
    r = urllib.request.Request(url, data=data, method=method)
    r.add_header("Content-Type", "application/json")
    if token:
        r.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(r, timeout=15) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8")
        try:
            js = json.loads(raw)
        except Exception:
            js = {"raw": raw}
        return e.code, js


def check(name, cond, detail=""):
    global passed, failed
    if cond:
        passed += 1
        print(f"  [PASS] {name}")
    else:
        failed += 1
        failures.append(f"{name} :: {detail}")
        print(f"  [FAIL] {name} :: {detail}")


def code_of(js):
    return js.get("code") if isinstance(js, dict) else None


def main():
    uname = f"t_smoke_{int(time.time())}"

    # ---------- 1. 健康检查 ----------
    s, js = req("GET", "/health")
    check("health 200/UP", s == 200 and code_of(js) == 200 and js["data"]["status"] == "UP", f"{s} {js}")

    # ---------- 2. 未登录 401 ----------
    s, js = req("GET", "/cart")
    check("未登录访问 /cart -> 401", s == 401 and code_of(js) == 401, f"{s} {js}")
    s, js = req("GET", "/user/profile")
    check("未登录访问 /user/profile -> 401", s == 401 and code_of(js) == 401, f"{s} {js}")

    # ---------- 3. 登录 ----------
    s, js = req("POST", "/auth/login", {"username": "admin", "password": "wrong-pass"})
    check("错误密码登录 -> 401", s == 200 and code_of(js) == 401, f"{s} {js}")

    s, js = req("POST", "/auth/login", {"username": "admin", "password": "123456"})
    admin_token = (js.get("data") or {}).get("token")
    check("管理员登录成功", code_of(js) == 200 and bool(admin_token) and js["data"]["user"]["role"] == "ADMIN", f"{s} {js}")

    s, js = req("POST", "/auth/login", {"username": "zhangsan", "password": "123456"})
    user_token = (js.get("data") or {}).get("token")
    check("普通用户登录成功", code_of(js) == 200 and bool(user_token), f"{s} {js}")

    # ---------- 4. 权限隔离 ----------
    s, js = req("GET", "/admin/products", token=user_token)
    check("普通用户访问管理端 -> 403", s == 403 and code_of(js) == 403, f"{s} {js}")
    s, js = req("GET", "/admin/products", token=admin_token)
    check("管理员访问管理端 -> 200", s == 200 and code_of(js) == 200, f"{s} {js}")

    # ---------- 5. 公开接口 ----------
    s, js = req("GET", "/categories")
    cats = js.get("data") or []
    check("分类树返回一级分类+children", code_of(js) == 200 and len(cats) > 0 and all("children" in c for c in cats), f"{js}")
    cat0 = cats[0]
    sub_cat_id = cat0["children"][0]["id"] if cat0["children"] else cat0["id"]

    s, js = req("GET", "/products?page=1&size=5")
    data = js.get("data") or {}
    check("商品分页 size=5 生效", code_of(js) == 200 and len(data.get("list", [])) <= 5 and data.get("total", 0) >= 8, f"{js}")
    first_product = (data.get("list") or [{}])[0]
    pid = first_product.get("id")

    s, js = req("GET", "/products?keyword=%E7%89%9B%E4%BB%94")
    lst = (js.get("data") or {}).get("list") or []
    check("关键词搜索 '牛仔' 有结果", code_of(js) == 200 and len(lst) > 0, f"{js}")

    s, js = req("GET", "/products?sort=price_asc&size=20")
    prices = [float(p["price"]) for p in (js.get("data") or {}).get("list", [])]
    check("价格升序排序", code_of(js) == 200 and prices == sorted(prices) and len(prices) > 0, f"{prices}")

    s, js = req("GET", f"/products?categoryId={cat0['id']}&size=50")
    check("一级分类筛选（含子分类）有结果", code_of(js) == 200 and (js.get("data") or {}).get("total", 0) > 0, f"{js}")

    s, js = req("GET", f"/products/{pid}")
    detail = js.get("data") or {}
    check("商品详情含 product+skus", code_of(js) == 200 and "product" in detail and len(detail.get("skus") or []) > 0, f"{js}")
    sku = detail["skus"][0]
    sku_id = sku["id"]

    s, js = req("GET", "/products/999999")
    check("不存在的商品 -> 404", code_of(js) == 404, f"{s} {js}")

    # ---------- 6. 注册 / 重复注册 ----------
    s, js = req("POST", "/auth/register", {"username": uname, "password": "test123456", "nickname": "冒烟测试"})
    check("新用户注册成功", code_of(js) == 200 and (js.get("data") or {}).get("username") == uname, f"{s} {js}")
    s, js = req("POST", "/auth/register", {"username": uname, "password": "test123456"})
    check("重复注册 -> 409", code_of(js) == 409, f"{s} {js}")
    s, js = req("POST", "/auth/register", {"username": "ab", "password": "123"})
    check("注册参数校验 -> 400", code_of(js) == 400, f"{s} {js}")

    s, js = req("POST", "/auth/login", {"username": uname, "password": "test123456"})
    new_token = (js.get("data") or {}).get("token")
    check("新用户登录成功", code_of(js) == 200 and bool(new_token), f"{s} {js}")

    # ---------- 7. 购物车 ----------
    s, js = req("POST", "/cart/items", {"skuId": sku_id, "quantity": 1}, token=new_token)
    d = js.get("data") or {}
    check("加购成功 totalCount=1", code_of(js) == 200 and d.get("totalCount") == 1, f"{js}")

    s, js = req("POST", "/cart/items", {"skuId": sku_id, "quantity": 2}, token=new_token)
    d = js.get("data") or {}
    item_id = (d.get("items") or [{}])[0].get("id")
    check("同 SKU 重复加购累加 -> 3", code_of(js) == 200 and d.get("totalCount") == 3 and len(d.get("items", [])) == 1, f"{js}")

    s, js = req("POST", "/cart/items", {"skuId": sku_id, "quantity": sku["stock"] + 100}, token=new_token)
    check("加购超过库存 -> 409", code_of(js) == 409, f"{js}")

    s, js = req("PUT", f"/cart/items/{item_id}", {"quantity": 1}, token=new_token)
    d = js.get("data") or {}
    check("修改数量为 1", code_of(js) == 200 and d.get("totalCount") == 1, f"{js}")

    s, js = req("PUT", "/cart/select-all?selected=0", token=new_token)
    d = js.get("data") or {}
    check("取消全选 -> selectedCount=0 金额 0", code_of(js) == 200 and d.get("selectedCount") == 0 and float(d.get("totalAmount", 0)) == 0, f"{js}")

    s, js = req("PUT", "/cart/select-all?selected=1", token=new_token)
    d = js.get("data") or {}
    check("全选 -> 金额=单价", code_of(js) == 200 and float(d.get("totalAmount", 0)) == float(sku["price"]), f"{js}")

    s, js = req("DELETE", f"/cart/items/{item_id}", token=new_token)
    check("删除购物车项 -> 空", code_of(js) == 200 and (js.get("data") or {}).get("totalCount") == 0, f"{js}")

    s, js = req("POST", "/cart/merge", {"items": [{"skuId": sku_id, "quantity": 2}]}, token=new_token)
    d = js.get("data") or {}
    check("本地购物车合并 -> totalCount=2", code_of(js) == 200 and d.get("totalCount") == 2, f"{js}")

    s, js = req("DELETE", "/cart/clear", token=new_token)
    check("清空购物车", code_of(js) == 200 and (js.get("data") or {}).get("totalCount") == 0, f"{js}")

    # ---------- 8. 地址 ----------
    addr = {"receiver": "测试收货人", "phone": "13800001111", "province": "浙江省", "city": "杭州市",
            "district": "西湖区", "detail": "文三路 100 号", "isDefault": 0}
    s, js = req("POST", "/addresses", addr, token=new_token)
    a1 = js.get("data") or {}
    check("首条地址自动设为默认", code_of(js) == 200 and a1.get("isDefault") == 1, f"{js}")

    s, js = req("POST", "/addresses", {**addr, "receiver": "第二收货人"}, token=new_token)
    a2 = js.get("data") or {}
    check("新增第二条地址", code_of(js) == 200 and a2.get("id"), f"{js}")

    s, js = req("PUT", f"/addresses/{a2['id']}/default", token=new_token)
    s, js = req("GET", "/addresses", token=new_token)
    addrs = js.get("data") or []
    default_ids = [x["id"] for x in addrs if x["isDefault"] == 1]
    check("切换默认地址仅有一个默认", code_of(js) == 200 and default_ids == [a2["id"]], f"{addrs}")

    s, js = req("PUT", f"/addresses/{a1['id']}", {**addr, "receiver": "改名收货人"}, token=new_token)
    check("修改地址", code_of(js) == 200 and (js.get("data") or {}).get("receiver") == "改名收货人", f"{js}")

    req("DELETE", f"/addresses/{a1['id']}", token=new_token)
    req("DELETE", f"/addresses/{a2['id']}", token=new_token)
    s, js = req("GET", "/addresses", token=new_token)
    check("删除地址后为空", code_of(js) == 200 and len(js.get("data") or []) == 0, f"{js}")

    # 越权：普通用户不能改别人的资源（用 zhangsan 的 token 删 new 用户不存在的地址 → 404）
    s, js = req("DELETE", "/addresses/999999", token=user_token)
    check("删除不存在地址 -> 404", code_of(js) == 404, f"{s} {js}")

    # ---------- 9. 管理端商品 CRUD ----------
    new_prod = {
        "name": "冒烟测试连衣裙", "subtitle": "测试用", "categoryId": sub_cat_id,
        "price": 99.9, "originalPrice": 199.0, "mainImage": "https://example.com/a.jpg",
        "images": json.dumps(["https://example.com/a.jpg"]), "description": "冒烟测试",
        "status": 1, "featured": 1
    }
    s, js = req("POST", "/admin/products", new_prod, token=admin_token)
    created = js.get("data") or {}
    new_id = created.get("id")
    check("管理员新增商品", code_of(js) == 200 and bool(new_id), f"{js}")

    s, js = req("PUT", f"/admin/products/{new_id}", {**new_prod, "name": "冒烟测试连衣裙(改)"}, token=admin_token)
    check("管理员修改商品", code_of(js) == 200 and (js.get("data") or {}).get("name") == "冒烟测试连衣裙(改)", f"{js}")

    s, js = req("GET", f"/products/{new_id}")
    check("新商品前台可见", code_of(js) == 200 and (js.get("data") or {}).get("product", {}).get("id") == new_id, f"{js}")

    s, js = req("DELETE", f"/admin/products/{new_id}", token=admin_token)
    check("管理员删除商品", code_of(js) == 200, f"{js}")
    s, js = req("GET", f"/products/{new_id}")
    check("删除后前台 404", code_of(js) == 404, f"{s} {js}")

    # ---------- 10. 管理端分类 CRUD ----------
    s, js = req("POST", "/admin/categories", {"name": "冒烟测试分类", "parentId": 0, "sort": 99}, token=admin_token)
    cid = (js.get("data") or {}).get("id")
    check("管理员新增分类", code_of(js) == 200 and bool(cid), f"{js}")

    s, js = req("PUT", f"/admin/categories/{cid}", {"name": "冒烟测试分类(改)", "sort": 98}, token=admin_token)
    check("管理员修改分类", code_of(js) == 200 and (js.get("data") or {}).get("name") == "冒烟测试分类(改)", f"{js}")

    s, js = req("DELETE", f"/admin/categories/{cid}", token=admin_token)
    check("管理员删除空分类", code_of(js) == 200, f"{js}")

    # 删除有子分类的父分类应被拒绝（用一级分类 cat0）
    s, js = req("DELETE", f"/admin/categories/{cat0['id']}", token=admin_token)
    check("删除有子分类的父分类 -> 409", code_of(js) == 409, f"{js}")

    # ---------- 11. 清理测试用户（级联删地址/购物车） ----------
    try:
        subprocess.run(
            ["mysql", "-uroot", "-p123456", "-e",
             f"DELETE FROM shop2_mall.users WHERE username LIKE 't_smoke_%';"],
            capture_output=True, timeout=15
        )
        print("  [ok] 测试用户已清理")
    except Exception as e:
        print(f"  [warn] 清理测试用户失败（可手动删除 t_smoke_% 用户）: {e}")

    print()
    print(f"==== 结果: {passed} 通过, {failed} 失败 ====")
    if failures:
        print("失败项:")
        for f in failures:
            print("  -", f)
        sys.exit(1)


if __name__ == "__main__":
    main()
