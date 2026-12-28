package com.example.shop2.service;

import java.math.BigDecimal;

/**
 * 试穿服务商抽象。
 *
 * 当前只有 {@link MockTryOnProvider}（不产生真实调用）。
 * 接入阿里云 Aidge AiTryOn 时，新增一个 {@code AliyunAidgeTryOnProvider} 实现本接口：
 *   1. 用真实 OSS/公网 URL 构造 ModelImageUrl（本人像）与 ClothImageUrl（商品图），ClothType 用入参；
 *   2. 调 AiTryOn（1K 同步，或异步提交拿 TaskId 后轮询）；
 *   3. 把生成结果图转存到自己的存储（或短期公网 URL）后返回 Result；
 *   4. 在 application.yml 把 app.tryon.provider 改为 aliyun_aidge 并用 @ConditionalOnProperty 切换即可。
 */
public interface TryOnProvider {

    String name();

    Result generate(Input input);

    /**
     * @param taskId          任务 ID
     * @param productName     商品名（仅用于日志 / 示意）
     * @param clothType       AiTryOn 品类：tops / outwear / bottoms / dresses / shoes / hats / bags
     * @param personImageUrl  人像图公网 URL（ClothImageUrl / ModelImageUrl 均要求公网可达）
     * @param clothImageUrl   商品服饰图公网 URL
     */
    record Input(Long taskId, String productName, String clothType, String personImageUrl, String clothImageUrl) {
    }

    /**
     * @param success         是否成功
     * @param resultImageUrl  结果图访问地址（本地相对路径 /uploads/tryon/xxx 或公网 URL）
     * @param cost            本次费用（元），mock 为 0；AiTryOn 1K 为 0.40
     * @param errorMsg        失败原因
     */
    record Result(boolean success, String resultImageUrl, BigDecimal cost, String errorMsg) {
    }
}
