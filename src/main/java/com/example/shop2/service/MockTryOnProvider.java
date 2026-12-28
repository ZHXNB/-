package com.example.shop2.service;

import com.example.shop2.config.TryOnProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Mock 试穿实现：不调用任何第三方 API，只生成一张 SVG 示意图，
 * 用于把「上传 → 生成 → 展示 → 清理」整条链路先跑通。
 * 真实接入见 {@link TryOnProvider} 注释中的阿里云 Aidge AiTryOn 步骤。
 */
@Component
@ConditionalOnProperty(name = "app.tryon.provider", havingValue = "mock", matchIfMissing = true)
public class MockTryOnProvider implements TryOnProvider {

    private final TryOnProperties props;

    public MockTryOnProvider(TryOnProperties props) {
        this.props = props;
    }

    @Override
    public String name() {
        return "mock";
    }

    @Override
    public Result generate(Input input) {
        try {
            Path dir = Paths.get(props.getUploadDir()).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String fileName = "result_" + UUID.randomUUID().toString().replace("-", "") + ".svg";
            Files.writeString(dir.resolve(fileName), buildSvg(input), StandardCharsets.UTF_8);
            return new Result(true, "/uploads/tryon/" + fileName, BigDecimal.ZERO, null);
        } catch (Exception e) {
            return new Result(false, null, null, "生成试穿示意图失败: " + e.getMessage());
        }
    }

    private String buildSvg(Input in) {
        String product = esc(in.productName() == null ? "商品" : in.productName());
        String clothType = esc(in.clothType() == null ? "tops" : in.clothType());
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="768" height="1024" viewBox="0 0 768 1024">
                  <rect width="100%%" height="100%%" fill="#F5F5F5"/>
                  <rect x="24" y="24" width="720" height="976" fill="#FFFFFF" stroke="#E5E5E5" stroke-width="2"/>
                  <rect x="24" y="24" width="720" height="8" fill="#EF6440"/>
                  <text x="384" y="430" font-family="'Microsoft YaHei','PingFang SC',sans-serif" font-size="34" font-weight="700" fill="#0F0F0F" text-anchor="middle">AI 试穿效果（Mock 模式）</text>
                  <text x="384" y="486" font-family="'Microsoft YaHei','PingFang SC',sans-serif" font-size="20" fill="#808080" text-anchor="middle">商品：%s</text>
                  <text x="384" y="524" font-family="'Microsoft YaHei','PingFang SC',sans-serif" font-size="20" fill="#808080" text-anchor="middle">品类 ClothType：%s</text>
                  <line x1="244" y1="560" x2="524" y2="560" stroke="#E5E5E5" stroke-width="2"/>
                  <text x="384" y="604" font-family="'Microsoft YaHei','PingFang SC',sans-serif" font-size="17" fill="#808080" text-anchor="middle">当前为 Mock 适配器，未调用真实模型</text>
                  <text x="384" y="636" font-family="'Microsoft YaHei','PingFang SC',sans-serif" font-size="17" fill="#808080" text-anchor="middle">接入阿里云 Aidge AiTryOn（¥0.4/张 1K）后返回真实试穿图</text>
                  <text x="384" y="960" font-family="'Microsoft YaHei','PingFang SC',sans-serif" font-size="14" fill="#B5B5B5" text-anchor="middle">AI 生成效果，仅供参考 · 图片 7 天后自动清理</text>
                </svg>
                """.formatted(product, clothType);
    }

    private String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
