# SHOP2 · 服装在线商城

> Spring Boot 3 + MyBatis-Plus + MySQL 8 + Vue 3 + Element Plus 的前后端分离服装商城。
> 覆盖 **用户 / 商品 / 购物车** 三大板块，含 JWT 鉴权、SKU 规格、地址簿、管理后台与接口自测脚本。

## 功能

### 用户板块
- 注册 / 登录（用户名 + 密码，密码 BCrypt 加密存储）
- JWT 签发与校验，退出登录；拦截器统一鉴权 + 角色隔离（`USER` / `ADMIN`）
- 个人资料：查看与修改昵称、头像
- 收货地址簿：增删改查、设为默认（首条自动默认）、只能操作自己的地址

### 商品板块
- 二级分类树（一级 / 二级），管理员可增删改；删除前校验子分类与商品引用
- 商品列表：分页、分类筛选（一级分类自动包含子分类）、关键词搜索、价格区间、排序（最新 / 销量 / 价格升降）
- 商品详情：轮播图、SKU（颜色 × 尺码）选择、实时库存与价格
- 管理端：商品新增 / 编辑 / 上下架 / 推荐 / 删除（逻辑删除，连带清理 SKU、购物车引用与评价）

### 商品评价
- 商品详情页「商品评价」区：平均分 + 星级分布条 + 评价列表（分页）+ 写评价弹窗；商品卡与详情页显示真实星级
- 一人一商品一条评价（1–5 星 + 最多 1000 字），可修改、可删除自己的评价；未登录只读并引导登录
- 管理端「评价管理」：按内容 / 商品名 / 用户昵称搜索、按评分筛选、删除任意评价、全站平均分概览
- 初始不写入任何预置评价，页面显示「还没有评价」空状态，由真实用户评价生成

### 购物车板块
- `(user_id, sku_id)` 唯一，重复加购**幂等累加**，超过库存拒绝（409）
- 修改数量、勾选 / 全选、删除单项、清空、实时汇总（已选件数与金额）
- 未登录可加购到 `localStorage`，登录后自动合并到服务端
- 库存扣减使用原子 SQL（`stock >= qty` 条件更新 + version 自增）防超卖

### 一键试穿（AiTryOn 接入位 · 当前 mock）
- 商品详情页「一键试穿」按钮 → 弹窗上传人像 → 授权勾选 → 生成试穿效果（对比原图/结果图）→ 可保存、可重新试穿
- 后端 `/api/tryon` 上传 + 生成 + 任务记录；**当前 `provider=mock`**（生成 SVG 示意图，不调用真实模型、不产生费用）
- 真实阿里云 Aidge `AiTryOn` 的接入位已留好（`TryOnProvider` 接口 + 配置 + 品类映射），流程见下文「一键试穿：设计与接入」

### AI 导购问答（mock / OpenAI 兼容）
- 全站右下角「AI 导购」悬浮窗 + 商品详情页「问 AI」入口（自动带当前商品上下文）
- 流式回答（SSE：`delta` → `done` / `error`）；回答下方展示**推荐商品卡片**与「有用 / 没用」反馈
- 会话历史：保存会话与消息，可回看、删除；`?ai=1` 链接可直接展开面板（如 `/?ai=1`、`/product/4?ai=1`）
- 检索增强：多轮上下文 + 商品 SQL 检索（关键词/价格区间）+ FAQ 关键词匹配，再拼 prompt 调用模型
- 管理端：AI 知识库（FAQ / 导购说明 / 尺码）增删改查 + 用量统计
- **当前 `provider=openai_compat` + `qwen-plus`**（已接通阿里云百炼·通义千问，真实流式回答）；不填 Key 时把 `provider` 改回 `mock` 即可离线演示

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 17、Spring Boot 3.5.6、MyBatis-Plus 3.5.19、Spring Security Crypto（BCrypt）、JJWT 0.12.6、Spring Validation |
| 数据库 | MySQL 8.0（utf8mb4），库名 `shop2_mall` |
| 前端 | Vue 3、Vite 6、Vue Router 4、Pinia 2、Axios、Element Plus 2 |

## 视觉风格（参考模板 `C:/Users/zhx/Desktop/moban8219` · 雅仕时尚服饰）

前端已按该模板风格换皮，功能与后端接口不变：

| 要素 | 取值 |
|---|---|
| 主色 / 强调 | `#EF6440`（橙红），hover 深色 `#d8502f` |
| 黑白灰 | 文字主色 `#0F0F0F`、次级 `#1F1F1F`、正文灰 `#808080`、浅灰底 `#F5F5F5`、辅助黄 `#FECD00` |
| 字体 | 正文 Inter，标题 Maven Pro（已从模板复制 woff2 到 `frontend/public/fonts/`，离线可用） |
| 商品卡 | 4 列网格；图片 hover 放大 + 底部黑色「查看商品」条 + 左上折扣角标；划线原价 |
| 页面骨架 | 顶部黑色信息条 + 白色主导航（sticky）；内页浅灰 `.page-banner` 标题条 + 面包屑；浅灰 footer 含订阅条 |
| 商品列表 | 左侧栏（分类树 / 价格区间）+ 右侧搜索排序工具条 + 网格 + 分页 |
| 商品详情 | 左图集 + 右侧信息（橙红大号价格、颜色/尺码黑块选中、数量步进、黑/橙双按钮、服务承诺条）+ 下方面板详情 |

换皮涉及文件：`src/styles.css`（全局 token + Element Plus 橙红主题覆盖）、`src/App.vue`、`src/components/ProductCard.vue`（新增）、`src/views/{Home,ProductList,ProductDetail,Cart,Login,Profile,Admin}.vue`、`public/fonts/*`、`public/images/*`。

## 目录结构

```
shop2/
├── pom.xml
├── README.md
├── scripts/
│   └── api_smoke_test.py          # 43 项接口自测，测试数据自清理
├── src/main/java/com/example/shop2/
│   ├── Shop2Application.java
│   ├── common/                    # Result / PageResult / BizException / 全局异常处理
│   ├── config/                    # 拦截器 / Web 配置 / MyBatis-Plus 分页插件
│   ├── controller/                # Auth / User / Address / Product / Category / Cart / Admin*
│   ├── dto/                       # AuthDTO / ShopDTO（含参数校验注解）
│   ├── entity/                    # User / UserAddress / Category / Product / ProductSku / CartItem
│   ├── mapper/                    # BaseMapper；ProductSkuMapper 含原子扣减 SQL
│   ├── service/                   # 业务逻辑
│   └── util/                      # JwtUtil / UserContext
├── src/main/resources/
│   ├── application.yml
│   └── db/schema.sql              # 建库 + 建表 + 初始数据（2 用户 / 10 分类 / 9 商品 / 33 SKU）
└── frontend/                      # Vue 3 前端
    ├── package.json / vite.config.js / index.html
    └── src/
        ├── api/index.js           # axios 封装与接口清单
        ├── stores/index.js        # user / cart store（含本地购物车）
        ├── router/index.js        # 路由与登录/管理员守卫
        └── views/                 # Home / ProductList / ProductDetail / Cart / Login / Profile / Admin
```

## 快速开始

### 1. 导入数据库（会重建 `shop2_mall` 库中的表，不影响其它库）

```bash
mysql --default-character-set=utf8mb4 -uroot -p123456 < src/main/resources/db/schema.sql
```

> Windows 下必须加 `--default-character-set=utf8mb4`，否则中文会按 GBK 导入导致 `Data too long`。

### 2. 启动后端（端口 8080）

```bash
mvn clean package -DskipTests
E:/jdk17/bin/java.exe -jar target/shop2-0.0.1-SNAPSHOT.jar
# 或 IDEA 中运行 com.example.shop2.Shop2Application
```

> 本机 PATH 里的 `java` 是 Java 8，运行 17 编译的 jar 必须显式用 `E:/jdk17/bin/java.exe`。
>
> 数据库账号口令默认 `root / 123456`，可用环境变量 `DB_USERNAME` / `DB_PASSWORD` 覆盖；AI 问答需要真实大模型时，把百炼 API Key 放进环境变量 `APP_AI_API_KEY` 或本地私有配置 `config/application-local.yml`（参考 `config/application-local.yml.example`，该文件已 gitignore）。不填 Key 时模型调用会报错，可把 `app.ai.provider` 改回 `mock` 离线演示。

### 3. 启动前端（端口 5173）

```bash
cd frontend
npm install
npm run dev
```

访问：**http://localhost:5173**（`/api` 由 Vite 代理到 `http://localhost:8080`）

### 默认账号

| 账号 | 密码 | 角色 |
|---|---|---|
| `admin` | `123456` | 管理员（可进后台） |
| `zhangsan` | `123456` | 普通用户 |

## 接口清单

统一返回体：`{ "code": 200, "message": "ok", "data": ... }`；分页：`{ list, total, page, size }`

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| GET | `/api/health` | 健康检查 | 公开 |
| POST | `/api/auth/register` | 注册 | 公开 |
| POST | `/api/auth/login` | 登录，返回 `{token, user}` | 公开 |
| GET | `/api/user/profile` | 当前用户资料 | 登录 |
| PUT | `/api/user/profile` | 修改昵称/头像 | 登录 |
| GET | `/api/addresses` | 地址列表 | 登录 |
| POST | `/api/addresses` | 新增地址 | 登录 |
| PUT | `/api/addresses/{id}` | 修改地址 | 登录 |
| DELETE | `/api/addresses/{id}` | 删除地址 | 登录 |
| PUT | `/api/addresses/{id}/default` | 设为默认 | 登录 |
| GET | `/api/categories` | 分类树 | 公开 |
| GET | `/api/products` | 商品分页（`page,size,categoryId,keyword,minPrice,maxPrice,sort`） | 公开 |
| GET | `/api/products/featured` | 推荐商品 | 公开 |
| GET | `/api/products/{id}` | 商品详情（`product + skus`，含 `ratingAvg / reviewCount`） | 公开 |
| GET | `/api/products/{id}/reviews` | 商品评价分页 + 评分汇总 `summary{avg,count,distribution}` | 公开 |
| GET | `/api/reviews/mine?productId=` | 我的评价（没有则 `data=null`） | 登录 |
| POST | `/api/reviews` | 发布 / 修改我的评价 `{productId, rating, content}`（重复提交视为修改） | 登录 |
| DELETE | `/api/reviews/{id}` | 删除评价（本人或管理员；非本人按 404） | 登录 |
| GET | `/api/cart` | 购物车视图（items + 汇总） | 登录 |
| POST | `/api/cart/items` | 加购 `{skuId, quantity}` | 登录 |
| PUT | `/api/cart/items/{id}` | 改数量/勾选 `{quantity, selected}` | 登录 |
| PUT | `/api/cart/select-all?selected=1` | 全选 / 取消全选 | 登录 |
| DELETE | `/api/cart/items/{id}` | 删除单项 | 登录 |
| DELETE | `/api/cart/clear` | 清空 | 登录 |
| POST | `/api/cart/merge` | 合并本地购物车 `{items:[{skuId,quantity}]}` | 登录 |
| GET | `/api/admin/products` | 管理端商品分页 | 管理员 |
| POST | `/api/admin/products` | 新增商品 | 管理员 |
| PUT | `/api/admin/products/{id}` | 编辑商品 | 管理员 |
| DELETE | `/api/admin/products/{id}` | 删除商品（连带清理 SKU / 购物车引用 / 评价） | 管理员 |
| POST | `/api/admin/categories` | 新增分类 | 管理员 |
| PUT | `/api/admin/categories/{id}` | 修改分类 | 管理员 |
| DELETE | `/api/admin/categories/{id}` | 删除分类（有子分类/商品时拒绝） | 管理员 |
| GET | `/api/admin/reviews` | 评价管理分页（`keyword` 内容/商品名/昵称、`rating` 筛选） | 管理员 |
| GET | `/api/admin/reviews/stats` | 全站评价总数与平均分 | 管理员 |
| DELETE | `/api/admin/reviews/{id}` | 删除任意评价 | 管理员 |
| POST | `/api/tryon` | 一键试穿（multipart：`personImage` + `productId`） | 登录 |
| GET | `/api/tryon/{id}` | 查询试穿任务（仅本人/管理员） | 登录 |
| GET | `/api/tryon/mine?productId=&size=` | 我的试穿记录 | 登录 |
| DELETE | `/api/tryon/{id}` | 删除任务（连带清理原图与结果图） | 登录 |
| POST | `/api/ai/chat` | AI 问答，SSE 流式（`event: delta / done / error`） | 登录 |
| GET | `/api/ai/conversations` | 我的会话列表 | 登录 |
| GET | `/api/ai/conversations/{id}/messages` | 会话消息（仅本人） | 登录 |
| DELETE | `/api/ai/conversations/{id}` | 删除会话（连带消息） | 登录 |
| POST | `/api/ai/feedback` | 回答反馈 `{messageId, rating:1/-1, reason?}` | 登录 |
| GET / POST | `/api/admin/ai/knowledge` | AI 知识库列表 / 新增 | 管理员 |
| PUT / DELETE | `/api/admin/ai/knowledge/{id}` | 修改 / 删除知识 | 管理员 |
| GET | `/api/admin/ai/stats` | 会话/消息/今日提问/反馈统计 | 管理员 |

## 商品评价：设计与规则

- **表** `product_reviews`：`(user_id, product_id)` 唯一，`rating` 1–5，`content` ≤1000 字，物理删除；商品被删时连带清理评价
- **公开读**：`GET /api/products/{id}/reviews` 返回 `summary`（`avg / count / distribution`）+ 分页列表；商品列表/详情用一次 `GROUP BY` 聚合回填 `ratingAvg / reviewCount`（避免 N+1）
- **登录写**：`POST /api/reviews` 新增或修改（并发唯一键冲突自动退回更新）；`DELETE /api/reviews/{id}` 仅本人或管理员，非本人按 404 处理
- **管理端**：`/api/admin/reviews` 支持关键词（评价内容 / 商品名 / 用户昵称）与评分筛选；`/stats` 给全站总数与平均分
- **前端**：`ProductCard` 显示 `★ 4.5（2 条评价）`；`ProductDetail` 的评价区含评分概览、分布条、分页列表、写评价弹窗（`el-rate`）与「我的评价」编辑/删除；`Admin` 新增「评价管理」卡片

## 一键试穿：设计与接入

### 现在怎么跑（mock）

| 项 | 说明 |
|---|---|
| 配置 | `application.yml → app.tryon`：`provider: mock`、`upload-dir: uploads/tryon`、`daily-limit: 20`、`expire-days: 7`、`public-base-url`、`aliyun.*` 凭据占位 |
| 存储 | 人像图与结果图落本地 `uploads/tryon/`，经 `WebConfig` 静态映射到 `/uploads/tryon/**`（Vite 已加 `/uploads` 代理） |
| 表 | `try_on_tasks`：`user_id / product_id / person_image_url / cloth_image_url / cloth_type / status(PENDING·RUNNING·SUCCESS·FAILED) / result_image_url / provider / cost / error_msg / expires_at` |
| 限额 | 每用户每日 20 次（`daily-limit`，防真实 API 被刷成本） |
| 品类映射 | 商品分类/名称 → AiTryOn `ClothType`：半身裙/裤装→`bottoms`、连衣裙/裙→`dresses`、鞋靴→`shoes`、外套/夹克→`outwear`、帽→`hats`、包→`bags`、其余→`tops`（外套先于帽判断，避免「连帽外套」误判） |
| 前端入口 | 详情页「✦ 一键试穿」按钮；链接带 `?tryon=1` 可直接弹出弹窗（如 `/product/4?tryon=1`） |
| Mock 结果 | 生成 SVG 示意图（标明 Mock 模式 + 商品名 + ClothType），`cost=0`，可走完「上传→生成→展示→保存→删除」全流程 |

### 接入真实阿里云 Aidge AiTryOn 时要改什么

1. **新增 provider**：实现 `TryOnProvider`（`com.example.shop2.service`），加 `@ConditionalOnProperty(name="app.tryon.provider", havingValue="aliyun_aidge")`；
2. **入参**：`ModelImageUrl`=人像公网 URL、`ClothImageUrl`=商品主图（建议白底/平铺图）、`ClothType`=已映射好的品类、`Resolution=1K`、`Mode=lite|plus`、`TryonType=singletryon`；
3. **公网 URL**：AiTryOn 要求图片公网可达 → 人像/商品图先传 OSS（建议短期签名 URL），`public-base-url` 换成公网域名；
4. **异步**：若用异步接口（2K/多件），提交拿 `TaskId` 后轮询 → 更新 `try_on_tasks.status`（PENDING→RUNNING→SUCCESS/FAILED）；
5. **计费记录**：把实际费用（1K ¥0.4/张）写入 `cost`；建议保留每日限额与登录限制；
6. **切换配置**：`app.tryon.provider: aliyun_aidge` + 填入 `aliyun.access-key-id / access-key-secret`（用环境变量注入，勿提交仓库）。

> 合规：人像为敏感个人信息，须勾选授权（前端已有）、用完即删（`DELETE /api/tryon/{id}` 会删图；`expires_at` 为到期清理时间，建议加定时任务）；结果图标注「AI 生成效果，仅供参考」。

## AI 导购问答：设计与接入

### 现在怎么跑（当前：qwen-plus）

| 项 | 说明 |
|---|---|
| 配置 | `application.yml → app.ai`：`provider: openai_compat`、`model: qwen-plus`、`base-url: https://dashscope.aliyuncs.com/compatible-mode/v1`、`api-key: ${APP_AI_API_KEY:}`（真实值见本地私有配置）、`history-turns: 6`、`daily-limit: 20`、`max-input-chars: 500`、`top-products: 6` |
| 表 | `ai_conversations`（会话）、`ai_messages`（消息，记 `latency_ms`/`model`）、`ai_knowledge`（知识库，内置 7 条 FAQ）、`ai_feedback`（`message_id+user_id` 唯一，支持改评） |
| 请求链路 | 前端 `streamAiChat()`（fetch + ReadableStream 解析 SSE）→ `POST /api/ai/chat` → `AiService`：限额校验 → 建/取会话 → 存 user 消息 → 检索商品（`INTENT_WORDS` 品类词 + 价格区间正则 `300以内/以上`）→ 匹配 FAQ（keywords 命中 +2、title 命中 +3，取前 2）→ 拼 system prompt（规则 + 当前商品 + 候选商品 + FAQ）→ `AiProvider.stream` → 逐段推 `delta` 事件 → 存 assistant 消息 → `done`（带 `conversationId / messageId / products` 商品卡） |
| Mock 回答（`provider=mock` 时） | `AiService.buildMockReply` 用检索结果模板化拼回答（价格/库存来自 DB，不编造），`MockAiProvider` 按 3 字/12ms 分片推送模拟流式 |
| 真实回答（当前） | `qwen-plus` 依据 system prompt 里的「当前商品 + 候选商品 JSON + FAQ」作答，只引用注入数据；`AiService` 把 `qwen-plus` 的逐段 `delta.content` 原样转成 SSE `delta`，`done` 附推荐商品卡片与 `provider/model`；实测约 3–6 秒出完整回答 |
| 商品上下文 | 从详情页「问 AI」打开时带 `productId`；回答会介绍该商品颜色/尺码/库存并参与候选排序 |
| 兜底 | 无匹配商品 → 引导换品类或预算；模型/网络异常 → SSE `error` 事件，前端气泡内展示错误 |
| 限额 | 每用户每日 20 次（按 `ai_messages` 中该用户 `role=user` 当日条数计算），超限返回 SSE `error` |

### 真实大模型接入（已接通通义千问）

- 当前配置：`provider: openai_compat`、`base-url: https://dashscope.aliyuncs.com/compatible-mode/v1`、`model: qwen-plus`、`api-key: ${APP_AI_API_KEY:}`（真实值放环境变量或 `config/application-local.yml`，阿里云百炼 · 通义千问，OpenAI 兼容协议）
- 换模型/换厂商：改 `app.ai.model` 与 `base-url` 即可（DeepSeek：`https://api.deepseek.com/v1`；豆包：方舟兼容模式端点；千问其他型号如 `qwen-turbo` 更便宜、`qwen-max` 更强）
- **安全**：仓库内 `application.yml` 不含任何明文 Key；复制 `config/application-local.yml.example` 为 `config/application-local.yml` 填入自己的百炼 Key（该文件已在 `.gitignore`），或设置环境变量 `APP_AI_API_KEY`。如 Key 曾泄露，请到百炼控制台重置
- 回归验证：`scripts/ai_smoke_test.py` 在真实模型下 **33 项全部通过**（含 SSE 流式、价格区间检索、FAQ、拒答不推商品、多轮上下文、越权 404、限额、反馈、知识库 CRUD）
- 提示词已限定「价格库存只依据注入数据」，上线前仍需用真实模型抽查防幻觉；如模型超时/限额，SSE 会返回 `error` 事件，前端气泡内展示

> 成本参考（2026-12，以官网为准）：单次问答约 1.5k 输入 + 300 输出 ≈ ¥0.002–0.01；Qwen3.7 Flash ¥0.2/¥0.8、Doubao-Seed-2.1-lite ¥0.8/¥2.7、DeepSeek-V4.1-Flash ¥1–2/¥4–8（每百万 tokens，闲/峰）。

## 自测

后端启动后运行：

```bash
python3 scripts/api_smoke_test.py      # 主流程 43 项
python3 scripts/tryon_smoke_test.py    # 一键试穿 26 项
python3 scripts/ai_smoke_test.py       # AI 问答 33 项
python3 scripts/review_smoke_test.py   # 商品评价 41 项
```

当前结果：**api_smoke 43 项通过 / 0 失败**；**tryon_smoke 26 项通过 / 0 失败**；**ai_smoke 33 项通过 / 0 失败**；**review_smoke 41 项通过 / 0 失败**。

- tryon 覆盖：未登录 401、上传生成 SUCCESS、结果图/原图静态访问、我的记录、越权 404、5 个商品品类映射、非图片 400、不存在商品 404、删除任务连带删文件、测试用户与上传目录无残留。
- ai 覆盖：未登录 401、SSE delta 拼接 + done（products）、价格区间检索（300 以内 → 经典牛仔直筒裤）、productId 上下文、FAQ 命中、无关问题兜底、多轮 4 条历史、会话列表、越权 404、空消息/超长消息 error 事件、反馈 upsert 与非法值、知识库 CRUD 与 403、stats、删除会话、测试用户清理。
- review 覆盖：公开评价列表/汇总结构、未登录写入 401、评分 0/6 与空/超长内容 400、不存在商品 404、发布评价 → 汇总与商品列表/详情评分回填、重复提交视为修改（条数不增）、第二用户评价平均分正确、我的评价、越权删除 404、分页、删除后恢复基线、管理端 403 / 关键词检索 / 评分筛选 / 概览 / 删除任意评价、测试用户与评价全部清理。

前端构建：`cd frontend && npm run build`（通过）。

## 设计与踩坑备忘（已解决的问题，别再踩）

1. **MyBatis-Plus 3.5.19 与 Spring Boot 3.5.6 的三个版本冲突**（缺一个都跑不起来）：
   - 传递依赖 `mybatis-spring 2.1.2` 与 Spring 6 不兼容 → 显式 `exclusion` 并升到 `3.0.5`；
   - BOM 把 `org.mybatis:mybatis` 锁在 `3.5.14`，与 mybatis-plus-core 3.5.19 不兼容（`MybatisMapperAnnotationBuilder` 校验失败）→ 显式指定 `mybatis 3.5.19`；
   - `PaginationInnerInterceptor` 从 3.5.9 起拆到独立模块 → 必须额外引入 `mybatis-plus-jsqlparser 3.5.19`。
2. **MySQL 导入中文**：必须 `--default-character-set=utf8mb4`。
3. **404 处理**：全局异常处理器要捕获 `NoResourceFoundException`，否则接口不存在会被兜底成 500。
4. **利润字段/价格**：全部用 `DECIMAL(10,2)`，Java 侧用 `BigDecimal`，禁止 float/double。
5. **库存防超卖**：`UPDATE product_skus SET stock = stock - #{qty}, version = version + 1 WHERE id = #{id} AND stock >= #{qty}`。
6. **IDEA 依赖全是红字**：项目根目录已生成 `shop2.iml`（`JAVA_MODULE` + 全部 90 个依赖 jar），`.idea/misc.xml` 输出目录指向 `target/classes`。若 IDEA 未识别，`文件 → 关闭项目` 后重新打开即可。
7. **未实现（预留）**：下单 / 支付流程与订单表（`orders` / `order_items` 已在 schema 中预留）；SKU 后台维护页（当前可用 SQL 维护）。
#   -  
 