package com.example.shop2.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shop2.common.BizException;
import com.example.shop2.config.AiProperties;
import com.example.shop2.dto.AiDTO;
import com.example.shop2.entity.AiConversation;
import com.example.shop2.entity.AiFeedback;
import com.example.shop2.entity.AiKnowledge;
import com.example.shop2.entity.AiMessage;
import com.example.shop2.entity.Product;
import com.example.shop2.entity.ProductSku;
import com.example.shop2.mapper.AiConversationMapper;
import com.example.shop2.mapper.AiFeedbackMapper;
import com.example.shop2.mapper.AiKnowledgeMapper;
import com.example.shop2.mapper.AiMessageMapper;
import com.example.shop2.mapper.ProductMapper;
import com.example.shop2.mapper.ProductSkuMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * AI 问答：商品检索 + FAQ 匹配 + 上下文拼装 → 流式回答 → 落库 / 反馈 / 知识库
 */
@Service
public class AiService {

    private static final List<String> INTENT_WORDS = List.of(
            "裙", "裤", "外套", "夹克", "T恤", "t恤", "衬衫", "针织", "开衫", "牛仔", "卫衣",
            "鞋", "板鞋", "靴", "帽", "包", "围巾", "大衣", "风衣", "西装", "运动", "通勤",
            "复古", "工装", "防风", "连帽", "纯棉", "羊毛", "帆布", "高腰", "宽松", "条纹", "毛呢"
    );
    private static final Pattern MAX_PRICE = Pattern.compile("(\\d+)\\s*(?:元|块)?\\s*(?:以内|以下|之内)");
    private static final Pattern MIN_PRICE = Pattern.compile("(\\d+)\\s*(?:元|块)?\\s*以上");

    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;
    private final AiKnowledgeMapper knowledgeMapper;
    private final AiFeedbackMapper feedbackMapper;
    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;
    private final AiProperties props;
    private final AiProvider provider;
    private final ObjectMapper mapper;

    public AiService(AiConversationMapper conversationMapper, AiMessageMapper messageMapper,
                     AiKnowledgeMapper knowledgeMapper, AiFeedbackMapper feedbackMapper,
                     ProductMapper productMapper, ProductSkuMapper skuMapper,
                     AiProperties props, AiProvider provider, ObjectMapper mapper) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.knowledgeMapper = knowledgeMapper;
        this.feedbackMapper = feedbackMapper;
        this.productMapper = productMapper;
        this.skuMapper = skuMapper;
        this.props = props;
        this.provider = provider;
        this.mapper = mapper;
    }

    // ==================== 聊天（SSE） ====================

    public void chat(Long userId, AiDTO.ChatReq req, SseEmitter emitter) {
        try {
            String message = req == null || req.message() == null ? "" : req.message().trim();
            if (message.isEmpty()) {
                sendError(emitter, "问题不能为空");
                return;
            }
            if (message.length() > props.getMaxInputChars()) {
                sendError(emitter, "问题太长了，请控制在 " + props.getMaxInputChars() + " 字以内");
                return;
            }

            long today = messageMapper.countUserMessagesSince(userId, LocalDate.now().atStartOfDay());
            if (today >= props.getDailyLimit()) {
                sendError(emitter, "今日提问次数已用完（每日上限 " + props.getDailyLimit() + " 次），明天再来吧");
                return;
            }

            AiConversation conv;
            if (req.conversationId() != null) {
                conv = conversationMapper.selectById(req.conversationId());
                if (conv == null || !conv.getUserId().equals(userId)) {
                    sendError(emitter, "会话不存在");
                    return;
                }
            } else {
                conv = new AiConversation();
                conv.setUserId(userId);
                conv.setTitle(message.length() > 24 ? message.substring(0, 24) : message);
                conv.setProductId(req.productId());
                conversationMapper.insert(conv);
            }

            AiMessage userMsg = new AiMessage();
            userMsg.setConversationId(conv.getId());
            userMsg.setRole("user");
            userMsg.setContent(message);
            messageMapper.insert(userMsg);

            Long ctxProductId = req.productId() != null ? req.productId() : conv.getProductId();
            Product ctxProduct = ctxProductId == null ? null : productMapper.selectById(ctxProductId);
            if (ctxProduct != null && Integer.valueOf(0).equals(ctxProduct.getStatus())) {
                ctxProduct = null;
            }

            List<Product> candidates = searchProducts(message, ctxProduct, props.getTopProducts());
            List<AiKnowledge> faqs = matchKnowledge(message);

            List<AiMessage> history = messageMapper.selectList(new LambdaQueryWrapper<AiMessage>()
                    .eq(AiMessage::getConversationId, conv.getId())
                    .orderByDesc(AiMessage::getId)
                    .last("LIMIT " + (props.getHistoryTurns() * 2)));
            Collections.reverse(history);

            List<AiProvider.Message> msgs = new ArrayList<>();
            msgs.add(new AiProvider.Message("system", buildSystemPrompt(ctxProduct, candidates, faqs)));
            for (AiMessage h : history) {
                msgs.add(new AiProvider.Message(h.getRole(), h.getContent()));
            }

            String mockReply = buildMockReply(message, ctxProduct, candidates, faqs);

            long start = System.currentTimeMillis();
            StringBuilder answer = new StringBuilder();
            Consumer<String> onDelta = delta -> {
                answer.append(delta);
                try {
                    emitter.send(SseEmitter.event().name("delta").data(Map.of("text", delta)));
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            };
            provider.stream(new AiProvider.StreamRequest(msgs, mockReply), onDelta);

            AiMessage aiMsg = new AiMessage();
            aiMsg.setConversationId(conv.getId());
            aiMsg.setRole("assistant");
            aiMsg.setContent(answer.toString());
            aiMsg.setModel(props.getModel());
            aiMsg.setLatencyMs((int) (System.currentTimeMillis() - start));
            messageMapper.insert(aiMsg);

            conv.setUpdatedAt(LocalDateTime.now());
            conversationMapper.updateById(conv);

            Map<String, Object> done = new LinkedHashMap<>();
            done.put("conversationId", conv.getId());
            done.put("conversationTitle", conv.getTitle());
            done.put("messageId", aiMsg.getId());
            done.put("model", props.getModel());
            done.put("provider", provider.name());
            done.put("products", candidates.stream().limit(3).map(this::toCard).toList());
            emitter.send(SseEmitter.event().name("done").data(done));
            emitter.complete();
        } catch (Exception e) {
            sendError(emitter, e.getMessage() == null ? "AI 服务暂时不可用，请稍后再试" : e.getMessage());
        }
    }

    private void sendError(SseEmitter emitter, String msg) {
        try {
            emitter.send(SseEmitter.event().name("error").data(Map.of("message", msg)));
            emitter.complete();
        } catch (Exception ignore) {
            // 连接可能已断开
        }
    }

    // ==================== 会话 / 反馈 ====================

    public List<AiConversation> listConversations(Long userId) {
        return conversationMapper.selectList(new LambdaQueryWrapper<AiConversation>()
                .eq(AiConversation::getUserId, userId)
                .orderByDesc(AiConversation::getUpdatedAt)
                .orderByDesc(AiConversation::getId)
                .last("LIMIT 50"));
    }

    public List<AiMessage> listMessages(Long userId, Long convId) {
        requireOwnedConversation(userId, convId);
        return messageMapper.selectList(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getConversationId, convId)
                .orderByAsc(AiMessage::getId));
    }

    @Transactional
    public void deleteConversation(Long userId, Long convId) {
        requireOwnedConversation(userId, convId);
        messageMapper.delete(new LambdaQueryWrapper<AiMessage>().eq(AiMessage::getConversationId, convId));
        conversationMapper.deleteById(convId);
    }

    private AiConversation requireOwnedConversation(Long userId, Long convId) {
        AiConversation c = conversationMapper.selectById(convId);
        if (c == null || !c.getUserId().equals(userId)) {
            throw new BizException(404, "会话不存在");
        }
        return c;
    }

    public AiFeedback feedback(Long userId, AiDTO.FeedbackReq req) {
        if (req.rating() == null || (req.rating() != 1 && req.rating() != -1)) {
            throw new BizException(400, "rating 只能是 1（有用）或 -1（没用）");
        }
        AiMessage msg = messageMapper.selectById(req.messageId());
        if (msg == null || !"assistant".equals(msg.getRole())) {
            throw new BizException(404, "消息不存在");
        }
        AiConversation conv = conversationMapper.selectById(msg.getConversationId());
        if (conv == null || !conv.getUserId().equals(userId)) {
            throw new BizException(404, "消息不存在");
        }
        AiFeedback old = feedbackMapper.selectOne(new LambdaQueryWrapper<AiFeedback>()
                .eq(AiFeedback::getMessageId, msg.getId())
                .eq(AiFeedback::getUserId, userId));
        if (old != null) {
            old.setRating(req.rating());
            old.setReason(req.reason());
            feedbackMapper.updateById(old);
            return feedbackMapper.selectById(old.getId());
        }
        AiFeedback f = new AiFeedback();
        f.setMessageId(msg.getId());
        f.setUserId(userId);
        f.setRating(req.rating());
        f.setReason(req.reason());
        feedbackMapper.insert(f);
        return f;
    }

    // ==================== 知识库（管理端） ====================

    public List<AiKnowledge> listKnowledge() {
        return knowledgeMapper.selectList(new LambdaQueryWrapper<AiKnowledge>()
                .orderByAsc(AiKnowledge::getSort).orderByAsc(AiKnowledge::getId));
    }

    public AiKnowledge createKnowledge(Long adminId, AiDTO.KnowledgeReq req) {
        AiKnowledge k = new AiKnowledge();
        applyKnowledge(k, req);
        k.setUpdatedBy(adminId);
        knowledgeMapper.insert(k);
        return k;
    }

    public AiKnowledge updateKnowledge(Long adminId, Long id, AiDTO.KnowledgeReq req) {
        AiKnowledge k = knowledgeMapper.selectById(id);
        if (k == null) {
            throw new BizException(404, "知识条目不存在");
        }
        applyKnowledge(k, req);
        k.setUpdatedBy(adminId);
        k.setUpdatedAt(LocalDateTime.now());
        knowledgeMapper.updateById(k);
        return knowledgeMapper.selectById(id);
    }

    public void deleteKnowledge(Long id) {
        if (knowledgeMapper.selectById(id) == null) {
            throw new BizException(404, "知识条目不存在");
        }
        knowledgeMapper.deleteById(id);
    }

    private void applyKnowledge(AiKnowledge k, AiDTO.KnowledgeReq req) {
        k.setType(req.type());
        k.setTitle(req.title());
        k.setContent(req.content());
        k.setKeywords(req.keywords());
        k.setEnabled(req.enabled() == null ? 1 : (req.enabled() == 0 ? 0 : 1));
        k.setSort(req.sort() == null ? 0 : req.sort());
    }

    public Map<String, Object> stats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("conversations", conversationMapper.selectCount(null));
        m.put("messages", messageMapper.selectCount(null));
        m.put("todayQuestions", messageMapper.selectCount(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getRole, "user")
                .ge(AiMessage::getCreatedAt, LocalDate.now().atStartOfDay())));
        m.put("knowledge", knowledgeMapper.selectCount(null));
        m.put("feedbackUp", feedbackMapper.selectCount(new LambdaQueryWrapper<AiFeedback>().eq(AiFeedback::getRating, 1)));
        m.put("feedbackDown", feedbackMapper.selectCount(new LambdaQueryWrapper<AiFeedback>().eq(AiFeedback::getRating, -1)));
        m.put("provider", props.getProvider());
        m.put("model", props.getModel());
        return m;
    }

    // ==================== 内部：检索 / prompt / mock 回答 ====================

    private List<Product> searchProducts(String message, Product ctxProduct, int limit) {
        LinkedHashMap<Long, Product> found = new LinkedHashMap<>();
        if (ctxProduct != null) {
            found.put(ctxProduct.getId(), ctxProduct);
        }

        List<String> words = new ArrayList<>();
        for (String w : INTENT_WORDS) {
            if (message.contains(w)) {
                words.add(w);
            }
        }
        BigDecimal maxP = null;
        BigDecimal minP = null;
        Matcher mm = MAX_PRICE.matcher(message);
        if (mm.find()) {
            maxP = new BigDecimal(mm.group(1));
        }
        Matcher mn = MIN_PRICE.matcher(message);
        if (mn.find()) {
            minP = new BigDecimal(mn.group(1));
        }

        for (String w : words) {
            LambdaQueryWrapper<Product> q = new LambdaQueryWrapper<Product>()
                    .eq(Product::getStatus, 1)
                    .and(o -> o.like(Product::getName, w).or().like(Product::getSubtitle, w))
                    .orderByDesc(Product::getSales)
                    .last("LIMIT " + limit);
            for (Product p : productMapper.selectList(q)) {
                if (fitPrice(p, minP, maxP)) {
                    found.putIfAbsent(p.getId(), p);
                }
            }
        }

        boolean shoppingIntent = !words.isEmpty() || maxP != null || minP != null
                || message.contains("推荐") || message.contains("买") || message.contains("挑")
                || message.contains("想要") || message.contains("有没有") || message.contains("搭配");
        if (found.isEmpty() && shoppingIntent) {
            LambdaQueryWrapper<Product> q = new LambdaQueryWrapper<Product>().eq(Product::getStatus, 1);
            if (maxP != null) {
                q.le(Product::getPrice, maxP);
            }
            if (minP != null) {
                q.ge(Product::getPrice, minP);
            }
            q.orderByDesc(Product::getSales).last("LIMIT " + Math.min(limit, 3));
            for (Product p : productMapper.selectList(q)) {
                found.putIfAbsent(p.getId(), p);
            }
        }

        return found.values().stream()
                .sorted(Comparator.comparing((Product p) -> p.getSales() == null ? 0 : p.getSales()).reversed())
                .limit(limit)
                .toList();
    }

    private boolean fitPrice(Product p, BigDecimal minP, BigDecimal maxP) {
        BigDecimal price = p.getPrice();
        if (price == null) {
            return false;
        }
        if (minP != null && price.compareTo(minP) < 0) {
            return false;
        }
        if (maxP != null && price.compareTo(maxP) > 0) {
            return false;
        }
        return true;
    }

    private List<AiKnowledge> matchKnowledge(String message) {
        List<AiKnowledge> all = knowledgeMapper.selectList(new LambdaQueryWrapper<AiKnowledge>()
                .eq(AiKnowledge::getEnabled, 1)
                .orderByAsc(AiKnowledge::getSort).orderByAsc(AiKnowledge::getId));
        record Hit(AiKnowledge k, int score) {
        }
        List<Hit> hits = new ArrayList<>();
        for (AiKnowledge k : all) {
            int score = 0;
            if (k.getKeywords() != null) {
                for (String kw : k.getKeywords().split("[,，]")) {
                    String w = kw.trim();
                    if (!w.isEmpty() && message.contains(w)) {
                        score += 2;
                    }
                }
            }
            if (k.getTitle() != null && message.contains(k.getTitle())) {
                score += 3;
            }
            if (score > 0) {
                hits.add(new Hit(k, score));
            }
        }
        hits.sort((a, b) -> b.score() - a.score());
        return hits.stream().limit(2).map(Hit::k).toList();
    }

    private String buildSystemPrompt(Product ctxProduct, List<Product> candidates, List<AiKnowledge> faqs) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是「SHOP2 时尚服饰」商城的 AI 导购助手。只回答与购物相关的问题（商品、尺码、搭配、价格、库存、配送、退换货等）。\n");
        sb.append("规则：\n");
        sb.append("1. 价格、库存、颜色尺码只能依据下方【商品资料】回答，禁止编造；资料里没有的商品就说没有找到，并建议用户换个品类或预算。\n");
        sb.append("2. 若用户在找商品，从【候选商品】里推荐 1-3 款，用「商品名（¥价格）」的格式点名。\n");
        sb.append("3. 与购物无关的问题，礼貌拒绝并把话题拉回服装选购。\n");
        sb.append("4. 回答简洁（一般不超过 200 字），用中文，不要输出 Markdown 表格。\n");
        if (ctxProduct != null) {
            sb.append("\n【当前浏览的商品】\n").append(toBriefJson(ctxProduct));
        }
        if (!candidates.isEmpty()) {
            sb.append("\n【候选商品】（来自商城实时数据库）\n").append(toBriefListJson(candidates));
        }
        if (!faqs.isEmpty()) {
            sb.append("\n【店铺规则 / 知识】（以此为准）\n");
            for (AiKnowledge k : faqs) {
                sb.append("- ").append(k.getTitle()).append("：").append(k.getContent()).append("\n");
            }
        }
        return sb.toString();
    }

    private String buildMockReply(String message, Product ctxProduct, List<Product> candidates, List<AiKnowledge> faqs) {
        StringBuilder sb = new StringBuilder();
        if (ctxProduct != null) {
            Map<String, Object> brief = toBrief(ctxProduct);
            sb.append("关于「").append(ctxProduct.getName()).append("」：当前售价 ¥").append(fmt(ctxProduct.getPrice()));
            if (ctxProduct.getOriginalPrice() != null && ctxProduct.getPrice() != null
                    && ctxProduct.getOriginalPrice().compareTo(ctxProduct.getPrice()) > 0) {
                sb.append("（原价 ¥").append(fmt(ctxProduct.getOriginalPrice())).append("）");
            }
            sb.append("，").append(nz(ctxProduct.getSubtitle())).append("。");
            Object colors = brief.get("colors");
            Object sizes = brief.get("sizes");
            Object stock = brief.get("stock");
            if (colors != null && sizes != null) {
                sb.append("可选颜色：").append(joinList((List<?>) colors))
                        .append("；尺码：").append(joinList((List<?>) sizes))
                        .append("；在售库存合计 ").append(stock).append(" 件。");
            }
            sb.append("如果告诉我身高、体重和穿着场合，我可以帮你推荐尺码和搭配。\n\n");
        }
        for (AiKnowledge k : faqs) {
            sb.append("【").append(k.getTitle()).append("】").append(k.getContent()).append("\n\n");
        }
        List<Product> others = candidates.stream()
                .filter(p -> ctxProduct == null || !p.getId().equals(ctxProduct.getId()))
                .limit(3)
                .toList();
        if (!others.isEmpty()) {
            sb.append("为你找到 ").append(others.size()).append(" 款相关商品：\n");
            int i = 1;
            for (Product p : others) {
                sb.append(i++).append(". ").append(p.getName()).append("（¥").append(fmt(p.getPrice())).append("）— ")
                        .append(nz(p.getSubtitle())).append("\n");
            }
            sb.append("\n");
        }
        if (sb.length() == 0) {
            return "暂时没有找到和「" + message + "」完全匹配的商品或规则。你可以换个说法，比如告诉我品类（外套、裤装、裙装）、预算（如「300 以内」）或穿着场合，我再帮你挑一挑。";
        }
        sb.append("价格与库存来自商城实时数据，AI 生成内容仅供参考。");
        return sb.toString();
    }

    private Map<String, Object> toBrief(Product p) {
        List<ProductSku> skus = skuMapper.selectList(new LambdaQueryWrapper<ProductSku>()
                .eq(ProductSku::getProductId, p.getId()));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("name", p.getName());
        m.put("subtitle", p.getSubtitle());
        m.put("price", p.getPrice());
        m.put("originalPrice", p.getOriginalPrice());
        m.put("sales", p.getSales());
        if (!skus.isEmpty()) {
            m.put("colors", skus.stream().map(ProductSku::getColor).distinct().toList());
            m.put("sizes", skus.stream().map(ProductSku::getSize).distinct().toList());
            m.put("stock", skus.stream().mapToInt(s -> s.getStock() == null ? 0 : s.getStock()).sum());
        }
        return m;
    }

    private String toBriefJson(Product p) {
        try {
            return mapper.writeValueAsString(toBrief(p));
        } catch (Exception e) {
            return String.valueOf(p.getName());
        }
    }

    private String toBriefListJson(List<Product> list) {
        try {
            return mapper.writeValueAsString(list.stream().map(this::toBrief).toList());
        } catch (Exception e) {
            return "[]";
        }
    }

    private Map<String, Object> toCard(Product p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("name", p.getName());
        m.put("subtitle", p.getSubtitle());
        m.put("price", p.getPrice());
        m.put("originalPrice", p.getOriginalPrice());
        m.put("mainImage", p.getMainImage());
        m.put("sales", p.getSales());
        return m;
    }

    private String fmt(BigDecimal v) {
        return v == null ? "0.00" : v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String nz(String s) {
        return s == null || s.isBlank() ? "" : s;
    }

    private String joinList(List<?> list) {
        return list.stream().map(String::valueOf).collect(Collectors.joining("、"));
    }
}
