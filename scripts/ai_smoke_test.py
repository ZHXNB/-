"""AI 问答模块接口自测（mock / 真实大模型均可运行）

覆盖：
- 未登录 /chat 401
- SSE 流式：delta 拼接非空 + done(conversationId/messageId/products)
- 商品检索：『300以内有什么裤子推荐』→ 经典牛仔直筒裤（¥219，<=300）
- 商品上下文：带 productId 提问 → 回答包含该商品名与颜色/尺码
- FAQ 命中：『怎么退货』→ 退换货政策
- 无关问题兜底：『量子力学怎么学』→ 没找到
- 多轮：同一 conversationId 追加提问 → 历史 4 条消息
- 会话列表 / 越权访问 404 / 删除会话
- 输入校验：空消息、超长消息 → SSE error 事件
- 反馈：1 / -1 / 更新 / 非 assistant 消息 404 / rating 非法 400
- 管理端知识库：普通用户 403、admin 列表 ≥7 条、新增/修改/删除、stats
- 清理测试用户及其会话/消息/反馈

用法：python3 scripts/ai_smoke_test.py
"""
import json
import subprocess
import sys
import time
import urllib.error
import urllib.request

API = "http://localhost:8080/api"
passed = 0
failed = 0
failures = []


def req(method, path, body=None, token=None):
    url = API + path
    data = json.dumps(body).encode("utf-8") if body is not None else None
    r = urllib.request.Request(url, data=data, method=method)
    if body is not None:
        r.add_header("Content-Type", "application/json")
    if token:
        r.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(r, timeout=30) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", "ignore")
        try:
            js = json.loads(raw)
        except Exception:
            js = {"raw": raw}
        return e.code, js


def sse_chat(token, payload):
    """调用 SSE 问答，返回 (http_status, events=[(event, data_dict)])"""
    r = urllib.request.Request(API + "/ai/chat", data=json.dumps(payload).encode("utf-8"), method="POST")
    r.add_header("Content-Type", "application/json")
    if token:
        r.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(r, timeout=90) as resp:
            status = resp.status
            raw = resp.read().decode("utf-8", "ignore")
    except urllib.error.HTTPError as e:
        status = e.code
        raw = e.read().decode("utf-8", "ignore")
    events = []
    for block in raw.split("\n\n"):
        ev = "message"
        data_lines = []
        for line in block.split("\n"):
            line = line.rstrip("\r")
            if line.startswith("event:"):
                ev = line[6:].strip()
            elif line.startswith("data:"):
                data_lines.append(line[5:].strip())
        if data_lines:
            payload_text = "\n".join(data_lines)
            try:
                obj = json.loads(payload_text)
            except Exception:
                obj = {"raw": payload_text}
            events.append((ev, obj))
    return status, events


def picked(events):
    text = "".join(p.get("text", "") for ev, p in events if ev == "delta")
    done = next((p for ev, p in events if ev == "done"), None)
    err = next((p for ev, p in events if ev == "error"), None)
    return text, done, err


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


def main():
    uname = f"t_ai_{int(time.time())}"
    conv_ids = []
    uid = None

    # ---------- 1. 未登录 ----------
    status, _ = sse_chat(None, {"message": "你好"})
    check("未登录调用 /ai/chat -> 401", status == 401, f"status={status}")

    # ---------- 2. 注册 + 登录 ----------
    s, js = req("POST", "/auth/register", {"username": uname, "password": "test123456", "nickname": "AI测试"})
    check("注册测试用户", code_of(js) == 200, f"{s} {js}")
    s, js = req("POST", "/auth/login", {"username": uname, "password": "test123456"})
    token = (js.get("data") or {}).get("token")
    uid = ((js.get("data") or {}).get("user") or {}).get("id")
    check("测试用户登录", bool(token) and uid is not None, f"{s} {js}")

    # ---------- 3. 商品推荐（SSE 全流程） ----------
    status, events = sse_chat(token, {"message": "300以内有什么裤子推荐"})
    text, done, err = picked(events)
    check("SSE 返回 200 且无错误", status == 200 and err is None, f"{status} {err} {str(events)[:200]}")
    check("收到 delta 流式文本", len([1 for ev, _ in events if ev == "delta"]) >= 3 and len(text) > 10, f"deltas={len(events)} text={text[:80]}")
    check("done 含 conversationId/messageId/products", bool(done) and done.get("conversationId") and done.get("messageId") and isinstance(done.get("products"), list), f"{done}")
    cid = (done or {}).get("conversationId")
    if cid:
        conv_ids.append(cid)
    prods = (done or {}).get("products") or []
    names = [p.get("name") for p in prods]
    check("推荐结果包含 经典牛仔直筒裤", "经典牛仔直筒裤" in names, f"{names}")
    check("推荐商品价格均 <= 300", len(prods) > 0 and all(float(p.get("price", 9999)) <= 300 for p in prods), f"{[(p.get('name'), p.get('price')) for p in prods]}")
    check("回答文本引用商品名", "经典牛仔直筒裤" in text, f"{text[:120]}")
    mock_msg_id = (done or {}).get("messageId")

    # ---------- 4. 商品上下文 ----------
    status, events = sse_chat(token, {"message": "这件有什么颜色和尺码", "productId": 4})
    text4, done4, err4 = picked(events)
    check("带 productId 问答成功", status == 200 and err4 is None and bool(done4), f"{status} {err4}")
    check("回答包含当前商品名与颜色尺码", "经典牛仔直筒裤" in text4 and "颜色" in text4 and "尺码" in text4, f"{text4[:150]}")
    if done4 and done4.get("conversationId"):
        conv_ids.append(done4["conversationId"])

    # ---------- 5. FAQ 命中 ----------
    status, events = sse_chat(token, {"message": "怎么退货"})
    text5, done5, err5 = picked(events)
    check("FAQ：怎么退货 -> 退换货政策", status == 200 and err5 is None and ("退换货政策" in text5 or "7 天无理由" in text5), f"{text5[:150]}")
    if done5 and done5.get("conversationId"):
        conv_ids.append(done5["conversationId"])

    # ---------- 6. 无关问题兜底 ----------
    status, events = sse_chat(token, {"message": "量子力学怎么学"})
    text6, done6, err6 = picked(events)
    _off_topic = any(k in text6 for k in ("服装", "穿搭", "购物", "时尚", "助手", "无法", "没有找到"))
    _no_fake = not (done6 or {}).get("products")
    check("无关问题 -> 礼貌拒答并引导回购物（不推商品）", status == 200 and err6 is None and _off_topic and _no_fake, f"{text6[:150]} products={(done6 or {}).get('products')}")
    if done6 and done6.get("conversationId"):
        conv_ids.append(done6["conversationId"])

    # ---------- 7. 多轮对话 ----------
    status, events = sse_chat(token, {"message": "怎么选尺码", "conversationId": cid})
    text7, done7, err7 = picked(events)
    check("同一会话追加提问成功", status == 200 and err7 is None and done7 and done7.get("conversationId") == cid, f"{done7} {err7}")
    s, js = req("GET", f"/ai/conversations/{cid}/messages", token=token)
    msgs = js.get("data") or []
    check("会话历史 4 条消息", code_of(js) == 200 and len(msgs) == 4 and msgs[0].get("role") == "user" and msgs[1].get("role") == "assistant", f"len={len(msgs)} {[m.get('role') for m in msgs]}")
    check("历史消息含上次问答内容", len(msgs) >= 4 and "牛仔" in (msgs[1].get("content") or ""), f"{msgs[1].get('content', '')[:60] if len(msgs) > 1 else ''}")

    # ---------- 8. 会话列表 / 越权 / 删除 ----------
    s, js = req("GET", "/ai/conversations", token=token)
    ids = [c.get("id") for c in (js.get("data") or [])]
    check("会话列表包含该会话", code_of(js) == 200 and cid in ids, f"{ids}")

    s, js = req("POST", "/auth/login", {"username": "zhangsan", "password": "123456"})
    other = (js.get("data") or {}).get("token")
    s, js = req("GET", f"/ai/conversations/{cid}/messages", token=other)
    check("他人访问会话历史 -> 404", code_of(js) == 404, f"{js}")
    s, js = req("DELETE", f"/ai/conversations/{cid}", token=other)
    check("他人删除会话 -> 404", code_of(js) == 404, f"{js}")

    # ---------- 9. 输入校验（SSE error 事件） ----------
    status, events = sse_chat(token, {"message": ""})
    _, _, err9 = picked(events)
    check("空消息 -> error 事件", status == 200 and err9 is not None and "不能为空" in (err9.get("message") or ""), f"{err9}")

    status, events = sse_chat(token, {"message": "长" * 501})
    _, _, err10 = picked(events)
    check("超长消息(501字) -> error 事件", status == 200 and err10 is not None and "太长" in (err10.get("message") or ""), f"{err10}")

    # ---------- 10. 反馈 ----------
    s, js = req("POST", "/ai/feedback", {"messageId": mock_msg_id, "rating": 1}, token=token)
    check("提交好评反馈", code_of(js) == 200 and (js.get("data") or {}).get("rating") == 1, f"{js}")
    s, js = req("POST", "/ai/feedback", {"messageId": mock_msg_id, "rating": -1, "reason": "不够准"}, token=token)
    check("改评（upsert）为差评", code_of(js) == 200 and (js.get("data") or {}).get("rating") == -1, f"{js}")
    s, js = req("POST", "/ai/feedback", {"messageId": mock_msg_id, "rating": 0}, token=token)
    check("rating 非法 -> 400", code_of(js) == 400, f"{js}")
    user_msg_id = msgs[0].get("id") if msgs else None
    s, js = req("POST", "/ai/feedback", {"messageId": user_msg_id, "rating": 1}, token=token)
    check("对 user 消息反馈 -> 404", code_of(js) == 404, f"{js}")

    s, js = req("POST", "/auth/login", {"username": "admin", "password": "123456"})
    admin = (js.get("data") or {}).get("token")

    # ---------- 11. 管理端知识库 ----------
    s, js = req("GET", "/admin/ai/knowledge", token=token)
    check("普通用户访问知识库 -> 403", s == 403 and code_of(js) == 403, f"{s} {js}")

    s, js = req("GET", "/admin/ai/knowledge", token=admin)
    klist = js.get("data") or []
    check("管理员获取知识库（≥7 条内置）", code_of(js) == 200 and len(klist) >= 7, f"len={len(klist)}")

    s, js = req("POST", "/admin/ai/knowledge", {
        "type": "faq", "title": "冒烟测试条款", "content": "这是测试用条款内容。",
        "keywords": "冒烟测试,测试条款", "enabled": 1, "sort": 99
    }, token=admin)
    kid = (js.get("data") or {}).get("id")
    check("新增知识", code_of(js) == 200 and bool(kid), f"{js}")

    s, js = req("PUT", f"/admin/ai/knowledge/{kid}", {
        "type": "faq", "title": "冒烟测试条款(改)", "content": "修改后的内容。",
        "keywords": "冒烟测试", "enabled": 0, "sort": 98
    }, token=admin)
    check("修改知识", code_of(js) == 200 and (js.get("data") or {}).get("title") == "冒烟测试条款(改)" and (js.get("data") or {}).get("enabled") == 0, f"{js}")

    s, js = req("DELETE", f"/admin/ai/knowledge/{kid}", token=admin)
    check("删除知识", code_of(js) == 200, f"{js}")

    s, js = req("GET", "/admin/ai/stats", token=admin)
    stats = js.get("data") or {}
    check("管理端统计可读", code_of(js) == 200 and "conversations" in stats and "messages" in stats and "todayQuestions" in stats and "feedbackUp" in stats, f"{stats}")

    # ---------- 12. 删除会话 ----------
    s, js = req("DELETE", f"/ai/conversations/{cid}", token=token)
    check("删除自己的会话", code_of(js) == 200, f"{js}")
    s, js = req("GET", f"/ai/conversations/{cid}/messages", token=token)
    check("删除后再查 -> 404", code_of(js) == 404, f"{js}")

    # ---------- 13. 清理测试用户及数据 ----------
    try:
        sql = (
            f"DELETE FROM shop2_mall.ai_feedback WHERE user_id = {int(uid)};"
            f"DELETE FROM shop2_mall.ai_messages WHERE conversation_id IN (SELECT id FROM shop2_mall.ai_conversations WHERE user_id = {int(uid)});"
            f"DELETE FROM shop2_mall.ai_conversations WHERE user_id = {int(uid)};"
            f"DELETE FROM shop2_mall.users WHERE username LIKE 't_ai_%';"
        )
        subprocess.run(["mysql", "-uroot", "-p123456", "-e", sql], capture_output=True, timeout=15)
        print("  [ok] 测试用户及其会话/消息/反馈已清理")
    except Exception as e:
        print(f"  [warn] 清理失败（可手动清理 t_ai_% 用户）: {e}")

    print()
    print(f"==== 结果: {passed} 通过, {failed} 失败 ====")
    if failures:
        print("失败项:")
        for f in failures:
            print("  -", f)
        sys.exit(1)


if __name__ == "__main__":
    main()
