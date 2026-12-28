"""一键试穿（mock provider）API 冒烟自测

覆盖：
- 未登录 401
- 上传人像 + productId → 生成 SUCCESS 任务（provider=mock，resultImageUrl 为 /uploads/tryon/*.svg）
- 结果图 / 上传图 静态访问 HTTP 200
- 任务查询、我的记录
- 越权访问（他人任务 404）
- 商品品类 → AiTryOn ClothType 映射（T恤 tops / 半身裙 bottoms / 外套 outwear / 鞋 shoes）
- 异常：错误文件类型 / 缺参数 / 商品不存在
- 删除任务（连带清理文件）+ 测试用户清理

用法：python3 scripts/tryon_smoke_test.py
"""
import io
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request

BASE = "http://localhost:8080"
API = BASE + "/api"
UPLOAD_DIR = r"E:\aaaa\shop2\uploads\tryon"
IMG_PATH = r"E:\aaaa\shop2\frontend\public\images\hero.png"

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
                return resp.status, json.loads(raw.decode("utf-8")), dict(resp.headers)
            except Exception:
                return resp.status, raw, dict(resp.headers)
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", "ignore")
        try:
            js = json.loads(raw)
        except Exception:
            js = {"raw": raw}
        return e.code, js, dict(e.headers)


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


def build_multipart(fields, files):
    boundary = "----Shop2TryOn" + str(int(time.time() * 1000))
    buf = io.BytesIO()
    for k, v in fields.items():
        buf.write(f"--{boundary}\r\nContent-Disposition: form-data; name=\"{k}\"\r\n\r\n{v}\r\n".encode("utf-8"))
    for k, (filename, content, ctype) in files.items():
        buf.write(
            f"--{boundary}\r\nContent-Disposition: form-data; name=\"{k}\"; filename=\"{filename}\"\r\n"
            f"Content-Type: {ctype}\r\n\r\n".encode("utf-8")
        )
        buf.write(content)
        buf.write(b"\r\n")
    buf.write(f"--{boundary}--\r\n".encode("utf-8"))
    return buf.getvalue(), {"Content-Type": f"multipart/form-data; boundary={boundary}"}


def clean_uploads():
    if not os.path.isdir(UPLOAD_DIR):
        return 0
    n = 0
    for f in os.listdir(UPLOAD_DIR):
        try:
            os.remove(os.path.join(UPLOAD_DIR, f))
            n += 1
        except Exception:
            pass
    return n


def main():
    global passed, failed
    uname = f"t_tryon_{int(time.time())}"
    img_bytes = open(IMG_PATH, "rb").read()
    before_files = set(os.listdir(UPLOAD_DIR)) if os.path.isdir(UPLOAD_DIR) else set()

    # ---------- 1. 未登录 ----------
    body, hdrs = build_multipart({"productId": "4"}, {"personImage": ("p.png", img_bytes, "image/png")})
    s, js, _ = req("POST", "/tryon", body, headers=hdrs)
    check("未登录调用 /tryon -> 401", s == 401 and code_of(js) == 401, f"{s} {js}")

    # ---------- 2. 注册 + 登录 ----------
    s, js, _ = req("POST", "/auth/register", json.dumps({"username": uname, "password": "test123456", "nickname": "试穿测试"}).encode())
    check("注册测试用户", code_of(js) == 200, f"{s} {js}")
    s, js, _ = req("POST", "/auth/login", json.dumps({"username": uname, "password": "test123456"}).encode())
    token = (js.get("data") or {}).get("token")
    check("测试用户登录", bool(token), f"{s} {js}")

    # ---------- 3. 正常试穿 ----------
    s, js, _ = req("POST", "/tryon", body, token=token, headers=hdrs)
    task = js.get("data") or {}
    tid = task.get("id")
    check("上传试穿 -> SUCCESS", code_of(js) == 200 and task.get("status") == "SUCCESS", f"{s} {js}")
    check("provider=mock, cost=0", task.get("provider") == "mock" and task.get("cost") is not None and float(task.get("cost")) == 0.0, f"{task}")
    check("商品 4（牛仔裤）ClothType=bottoms", task.get("clothType") == "bottoms", f"{task.get('clothType')}")
    check("resultImageUrl 为本地 /uploads/tryon/*.svg",
          str(task.get("resultImageUrl", "")).startswith("/uploads/tryon/") and str(task.get("resultImageUrl", "")).endswith(".svg"),
          f"{task.get('resultImageUrl')}")

    # ---------- 4. 静态图访问 ----------
    s, raw, hdrs = req("GET", BASE + task.get("resultImageUrl", ""))
    check("结果图可访问 200", s == 200 and isinstance(raw, bytes) and len(raw) > 100 and "svg" in hdrs.get("Content-Type", ""), f"{s} {len(raw) if isinstance(raw, bytes) else raw}")
    s, raw, _ = req("GET", BASE + task.get("personImageUrl", ""))
    check("上传原图可访问 200", s == 200 and isinstance(raw, bytes) and len(raw) == len(img_bytes), f"{s}")

    # ---------- 5. 查询 / 记录 / 越权 ----------
    s, js, _ = req("GET", f"/tryon/{tid}", token=token)
    check("查询自己的试穿任务", code_of(js) == 200 and (js.get("data") or {}).get("id") == tid, f"{js}")

    s, js, _ = req("GET", f"/tryon/mine?productId=4", token=token)
    ids = [t.get("id") for t in (js.get("data") or [])]
    check("我的试穿记录包含该任务", code_of(js) == 200 and tid in ids, f"{ids}")

    s, js, _ = req("POST", "/auth/login", json.dumps({"username": "zhangsan", "password": "123456"}).encode())
    other_token = (js.get("data") or {}).get("token")
    s, js, _ = req("GET", f"/tryon/{tid}", token=other_token)
    check("他人访问试穿任务 -> 404", code_of(js) == 404, f"{js}")
    s, js, _ = req("DELETE", f"/tryon/{tid}", token=other_token)
    check("他人删除试穿任务 -> 404", code_of(js) == 404, f"{js}")

    # ---------- 6. 品类映射 ----------
    expect = {1: "tops", 3: "bottoms", 5: "outwear", 6: "shoes", 7: "tops"}
    extra_ids = []
    for pid, ctype in expect.items():
        body2, hdrs2 = build_multipart({"productId": str(pid)}, {"personImage": ("p.png", img_bytes, "image/png")})
        s, js, _ = req("POST", "/tryon", body2, token=token, headers=hdrs2)
        t2 = js.get("data") or {}
        if t2.get("id"):
            extra_ids.append(t2["id"])
        check(f"商品 {pid} ClothType={ctype}", code_of(js) == 200 and t2.get("clothType") == ctype and t2.get("status") == "SUCCESS",
              f"{t2.get('clothType')} {t2.get('status')}")

    # ---------- 7. 异常输入 ----------
    body3, hdrs3 = build_multipart({"productId": "4"}, {"personImage": ("a.txt", b"hello", "text/plain")})
    s, js, _ = req("POST", "/tryon", body3, token=token, headers=hdrs3)
    check("非图片文件 -> 400", code_of(js) == 400, f"{js}")

    body4, hdrs4 = build_multipart({"productId": "999999"}, {"personImage": ("p.png", img_bytes, "image/png")})
    s, js, _ = req("POST", "/tryon", body4, token=token, headers=hdrs4)
    check("不存在商品 -> 404", code_of(js) == 404, f"{js}")

    s, raw, _ = req("GET", BASE + "/uploads/tryon/not-exist.svg")
    check("不存在的上传文件 -> 404", s == 404, f"{s}")

    # ---------- 8. 删除任务（连带清理文件） ----------
    s, js, _ = req("DELETE", f"/tryon/{tid}", token=token)
    check("删除自己的试穿任务", code_of(js) == 200, f"{js}")
    s, js, _ = req("GET", f"/tryon/{tid}", token=token)
    check("删除后再查 -> 404", code_of(js) == 404, f"{js}")
    s, raw, _ = req("GET", BASE + task.get("resultImageUrl", ""))
    check("删除后结果图已清理(404)", s == 404, f"{s}")
    s, raw, _ = req("GET", BASE + task.get("personImageUrl", ""))
    check("删除后原图已清理(404)", s == 404, f"{s}")

    for eid in extra_ids:
        req("DELETE", f"/tryon/{eid}", token=token)

    # ---------- 9. 清理测试用户与残留文件 ----------
    try:
        subprocess.run(
            ["mysql", "-uroot", "-p123456", "-e", f"DELETE FROM shop2_mall.users WHERE username LIKE 't_tryon_%';"],
            capture_output=True, timeout=15
        )
        print("  [ok] 测试用户已清理")
    except Exception as e:
        print(f"  [warn] 清理测试用户失败: {e}")

    after_files = set(os.listdir(UPLOAD_DIR)) if os.path.isdir(UPLOAD_DIR) else set()
    leftover = after_files - before_files
    check("上传目录无测试残留文件", len(leftover) == 0, f"{leftover}")

    print()
    print(f"==== 结果: {passed} 通过, {failed} 失败 ====")
    if failures:
        print("失败项:")
        for f in failures:
            print("  -", f)
        sys.exit(1)


if __name__ == "__main__":
    main()
