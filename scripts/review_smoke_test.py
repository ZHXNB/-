"""商品评价模块 API 冒烟自测

覆盖：
- 公开读取：评价列表、评分汇总（平均分/总数/各星级分布）
- 未登录写入 401；参数校验（评分 0/6、空内容、超长内容、商品不存在）
- 登录用户：新增评价 → 列表/汇总/商品详情评分回填
- 重复提交为修改（一人一商品一条，条数不增，评分与内容更新）
- 第二个用户评价 → 平均分正确（(4+3)/2=3.5）
- 我的评价查询；未登录 401
- 越权删除他人评价 404，原评价仍在
- 分页 size 生效
- 删除自己的评价 → 汇总恢复
- 管理端：非管理员 403、按关键词/评分检索、概览统计、删除任意评价
- 测试用户与评价全部清理

用法：python3 scripts/review_smoke_test.py
"""
import json
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

BASE = "http://localhost:8080"
API = BASE + "/api"
PRODUCT_ID = 4

passed = 0
failed = 0
failures = []


def req(method, path, body=None, token=None, headers=None):
    url = path if path.startswith("http") else API + path
    r = urllib.request.Request(url, data=body, method=method)
    if headers:
        for k, v in headers.items():
            r.add_header(k, v)
    elif body is not None:
        r.add_header("Content-Type", "application/json")
    if token:
        r.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(r, timeout=30) as resp:
            raw = resp.read()
            try:
                return resp.status, json.loads(raw.decode("utf-8"))
            except Exception:
                return resp.status, raw
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", "ignore")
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
        failures.append(f"{name} :: {str(detail)[:300]}")
        print(f"  [FAIL] {name} :: {str(detail)[:300]}")


def code_of(js):
    return js.get("code") if isinstance(js, dict) else None


def data_of(js):
    return js.get("data") if isinstance(js, dict) else None


def register_and_login(uname, nickname):
    req("POST", "/auth/register",
        json.dumps({"username": uname, "password": "test123456", "nickname": nickname}).encode())
    s, js = req("POST", "/auth/login",
                json.dumps({"username": uname, "password": "test123456"}).encode())
    d = data_of(js) or {}
    return d.get("token"), d.get("user", {}).get("id")


def main():
    global passed, failed
    ts = int(time.time())
    ua = f"t_rv_a_{ts}"
    ub = f"t_rv_b_{ts}"
    created_ids = []

    # ---------- 0. 初始状态 ----------
    s, js = req("GET", f"/products/{PRODUCT_ID}")
    check("商品详情可读且含评分字段", code_of(js) == 200 and "ratingAvg" in (data_of(js) or {}).get("product", {}), f"{js}")
    s, js = req("GET", f"/products/{PRODUCT_ID}/reviews")
    base = data_of(js) or {}
    base_total = base.get("total", -1)
    base_sum = (base.get("summary") or {}).get("count", -1)
    check("公开评价列表可读（结构完整）",
          code_of(js) == 200 and base.get("total") == base_sum and isinstance(base.get("list"), list)
          and isinstance((base.get("summary") or {}).get("distribution"), list),
          f"{str(js)[:200]}")

    # ---------- 1. 未登录 ----------
    s, js = req("POST", "/reviews", json.dumps({"productId": PRODUCT_ID, "rating": 5, "content": "x"}).encode())
    check("未登录发布评价 -> 401", s == 401 and code_of(js) == 401, f"{s} {js}")
    s, js = req("GET", f"/reviews/mine?productId={PRODUCT_ID}")
    check("未登录查我的评价 -> 401", s == 401 and code_of(js) == 401, f"{s} {js}")

    # ---------- 2. 注册两个测试用户 ----------
    ta, _ = register_and_login(ua, "评价用户A")
    tb, _ = register_and_login(ub, "评价用户B")
    check("测试用户注册登录", bool(ta) and bool(tb), f"{bool(ta)} {bool(tb)}")

    def post_review(tok, rating, content, pid=PRODUCT_ID):
        return req("POST", "/reviews",
                   json.dumps({"productId": pid, "rating": rating, "content": content}, ensure_ascii=False).encode(),
                   token=tok)

    # ---------- 3. 参数校验 ----------
    s, js = post_review(ta, 0, "评分太低")
    check("评分 0 -> 400", code_of(js) == 400, f"{js}")
    s, js = post_review(ta, 6, "评分太高")
    check("评分 6 -> 400", code_of(js) == 400, f"{js}")
    s, js = post_review(ta, 5, "   ")
    check("空内容 -> 400", code_of(js) == 400, f"{js}")
    s, js = post_review(ta, 5, "长" * 1001)
    check("超长内容(1001字) -> 400", code_of(js) == 400, f"{js}")
    s, js = post_review(ta, 5, "商品不存在", pid=999999)
    check("不存在的商品 -> 404", code_of(js) == 404, f"{js}")
    s, js = req("GET", "/products/999999/reviews")
    check("查询不存在商品的评价 -> 404", code_of(js) == 404, f"{js}")

    # ---------- 4. A 发布 5 星评价 ----------
    s, js = post_review(ta, 5, "版型很正，面料舒服，通勤穿刚好。")
    ra = data_of(js) or {}
    if ra.get("id"):
        created_ids.append(ra["id"])
    check("发布评价成功", code_of(js) == 200 and ra.get("id") and ra.get("rating") == 5, f"{js}")
    check("评价返回昵称与内容", ra.get("nickname") == "评价用户A" and "面料舒服" in (ra.get("content") or ""), f"{ra}")

    s, js = req("GET", f"/products/{PRODUCT_ID}/reviews?page=1&size=20")
    d = data_of(js) or {}
    summ = d.get("summary") or {}
    check("评价数 +1 且汇总一致", d.get("total") == base_total + 1 and summ.get("count") == base_total + 1, f"{d.get('total')} {summ}")
    check("列表包含新评价", any(r.get("id") == ra.get("id") for r in (d.get("list") or [])), f"{[r.get('id') for r in (d.get('list') or [])]}")
    dist5 = next((x for x in summ.get("distribution", []) if x.get("star") == 5), {})
    check("五星分布计数 +1", dist5.get("count", 0) >= 1 and dist5.get("percent", 0) > 0, f"{dist5}")
    expect_avg = round((base.get("summary", {}).get("avg", 0) * base_total + 5) / (base_total + 1), 1) if base_total else 5.0
    check("平均分计算正确", abs(float(summ.get("avg", -1)) - expect_avg) < 0.06, f"avg={summ.get('avg')} expect={expect_avg}")

    s, js = req("GET", f"/products/{PRODUCT_ID}")
    prod = (data_of(js) or {}).get("product") or {}
    check("商品详情回填评分", prod.get("reviewCount") == base_total + 1 and abs(float(prod.get("ratingAvg", -1)) - float(summ.get("avg"))) < 0.01,
          f"{prod.get('ratingAvg')} {prod.get('reviewCount')}")
    s, js = req("GET", "/products?page=1&size=50")
    plist = (data_of(js) or {}).get("list") or []
    p4 = next((p for p in plist if p.get("id") == PRODUCT_ID), {})
    check("商品列表回填评分", p4.get("reviewCount") == base_total + 1 and p4.get("ratingAvg") is not None, f"{p4.get('ratingAvg')} {p4.get('reviewCount')}")

    # ---------- 5. A 重复提交 -> 修改（不新增条数） ----------
    s, js = post_review(ta, 4, "穿了几天来追评：版型好，但偏厚一点。")
    ra2 = data_of(js) or {}
    check("重复提交视为修改", code_of(js) == 200 and ra2.get("id") == ra.get("id") and ra2.get("rating") == 4
          and "追评" in (ra2.get("content") or ""), f"{js}")
    s, js = req("GET", f"/products/{PRODUCT_ID}/reviews?page=1&size=20")
    d = data_of(js) or {}
    check("修改后评价数不增加", d.get("total") == base_total + 1, f"{d.get('total')}")

    # ---------- 6. B 发布 3 星 ----------
    s, js = post_review(tb, 3, "尺码偏大，建议拍小一码。")
    rb = data_of(js) or {}
    if rb.get("id"):
        created_ids.append(rb["id"])
    check("B 发布评价成功", code_of(js) == 200 and rb.get("rating") == 3 and rb.get("nickname") == "评价用户B", f"{js}")
    s, js = req("GET", f"/products/{PRODUCT_ID}/reviews?page=1&size=20")
    d = data_of(js) or {}
    summ2 = d.get("summary") or {}
    expect_avg2 = round((base.get("summary", {}).get("avg", 0) * base_total + 4 + 3) / (base_total + 2), 1) if base_total else 3.5
    check("多人评价后平均分正确", d.get("total") == base_total + 2 and abs(float(summ2.get("avg", -1)) - expect_avg2) < 0.06,
          f"total={d.get('total')} avg={summ2.get('avg')} expect={expect_avg2}")

    # ---------- 7. 我的评价 ----------
    s, js = req("GET", f"/reviews/mine?productId={PRODUCT_ID}", token=ta)
    mine_a = data_of(js)
    check("A 查询我的评价", code_of(js) == 200 and mine_a and mine_a.get("rating") == 4 and "追评" in (mine_a.get("content") or ""), f"{js}")
    s, js = req("GET", f"/reviews/mine?productId={PRODUCT_ID}", token=tb)
    mine_b = data_of(js)
    check("B 查询我的评价", code_of(js) == 200 and mine_b and mine_b.get("rating") == 3, f"{js}")

    # ---------- 8. 越权删除 ----------
    s, js = req("DELETE", f"/reviews/{ra.get('id')}", token=tb)
    check("B 删除 A 的评价 -> 404", code_of(js) == 404, f"{js}")
    s, js = req("GET", f"/products/{PRODUCT_ID}/reviews?page=1&size=20")
    check("越权删除后 A 的评价仍在", any(r.get("id") == ra.get("id") for r in ((data_of(js) or {}).get("list") or [])), f"{js}")

    # ---------- 9. 分页 ----------
    s, js = req("GET", f"/products/{PRODUCT_ID}/reviews?page=1&size=1")
    d = data_of(js) or {}
    check("评价分页 size=1 生效", code_of(js) == 200 and len(d.get("list") or []) == 1 and d.get("total") == base_total + 2, f"{js}")

    # ---------- 10. A 删除自己的评价 ----------
    s, js = req("DELETE", f"/reviews/{ra.get('id')}", token=ta)
    check("A 删除自己的评价", code_of(js) == 200, f"{js}")
    created_ids = [i for i in created_ids if i != ra.get("id")]
    s, js = req("GET", f"/reviews/mine?productId={PRODUCT_ID}", token=ta)
    check("删除后我的评价为空", code_of(js) == 200 and data_of(js) is None, f"{js}")
    s, js = req("GET", f"/products/{PRODUCT_ID}/reviews?page=1&size=20")
    d = data_of(js) or {}
    check("删除后评价数恢复", d.get("total") == base_total + 1, f"{d.get('total')}")

    # ---------- 11. 管理端 ----------
    s, js = req("GET", "/admin/reviews", token=ta)
    check("普通用户访问管理端评价 -> 403", s == 403 and code_of(js) == 403, f"{s} {js}")
    s, js = req("POST", "/auth/login", json.dumps({"username": "admin", "password": "123456"}).encode())
    admin_token = (data_of(js) or {}).get("token")
    check("管理员登录", bool(admin_token), f"{js}")

    s, js = req("GET", f"/admin/reviews?keyword={urllib.parse.quote('拍小一码')}", token=admin_token)
    d = data_of(js) or {}
    check("管理端按内容关键词检索", code_of(js) == 200 and any(r.get("id") == rb.get("id") for r in (d.get("list") or [])), f"{js}")
    check("管理端列表带商品名与用户昵称",
          any(r.get("productName") == "经典牛仔直筒裤" and r.get("nickname") == "评价用户B" for r in (d.get("list") or [])),
          f"{[(r.get('productName'), r.get('nickname')) for r in (d.get('list') or [])]}")
    s, js = req("GET", "/admin/reviews?rating=3", token=admin_token)
    rows3 = (data_of(js) or {}).get("list") or []
    check("管理端按评分筛选", code_of(js) == 200 and all(r.get("rating") == 3 for r in rows3), f"{[r.get('rating') for r in rows3]}")
    s, js = req("GET", "/admin/reviews?rating=9", token=admin_token)
    check("非法评分筛选 -> 400", code_of(js) == 400, f"{js}")
    s, js = req("GET", "/admin/reviews/stats", token=admin_token)
    st = data_of(js) or {}
    check("管理端评价概览统计", code_of(js) == 200 and st.get("total", -1) == base_total + 1 and "avg" in st, f"{st}")

    s, js = req("DELETE", f"/admin/reviews/{rb.get('id')}", token=admin_token)
    check("管理员删除任意评价", code_of(js) == 200, f"{js}")
    created_ids = [i for i in created_ids if i != rb.get("id")]
    s, js = req("GET", f"/products/{PRODUCT_ID}/reviews?page=1&size=20")
    d = data_of(js) or {}
    check("管理员删除后评价数恢复基线", d.get("total") == base_total, f"{d.get('total')}")

    # ---------- 12. 清理 ----------
    for rid in created_ids:
        req("DELETE", f"/reviews/{rid}", token=admin_token)
    try:
        subprocess.run(
            ["mysql", "-uroot", "-p123456", "-e",
             "DELETE r FROM shop2_mall.product_reviews r JOIN shop2_mall.users u ON u.id=r.user_id "
             "WHERE u.username LIKE 't_rv_%';"
             "DELETE FROM shop2_mall.users WHERE username LIKE 't_rv_%';"],
            capture_output=True, timeout=15
        )
        print("  [ok] 测试用户与评价已清理")
    except Exception as e:
        print(f"  [warn] 清理失败: {e}")

    s, js = req("GET", f"/products/{PRODUCT_ID}/reviews")
    check("清理后评价数回到基线", (data_of(js) or {}).get("total") == base_total, f"{(data_of(js) or {}).get('total')} vs {base_total}")

    print()
    print(f"==== 结果: {passed} 通过, {failed} 失败 ====")
    if failures:
        print("失败项:")
        for f in failures:
            print("  -", f)
        sys.exit(1)


if __name__ == "__main__":
    main()
