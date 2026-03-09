package com.agri.service.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.agri.common.context.UserContext;
import com.agri.common.exception.BusinessException;
import com.agri.service.dto.QuestionPublishDTO;
import com.agri.service.entity.Question;
import com.agri.service.entity.User;
import com.agri.service.mapper.QuestionMapper;
import com.agri.service.mapper.UserMapper;
import com.agri.service.vo.QuestionVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.threads.ThreadPoolExecutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionServiceImpl extends ServiceImpl<QuestionMapper, Question> {

    private final UserMapper userMapper;
    private final QuestionMapper questionMapper;

    // 线程池，用于执行异步流式任务
    // 修改后：手动创建一个固定大小的线程池 (比如 10-20 个核心线程)
    private final ExecutorService executor = new ThreadPoolExecutor(
            10, 20, 60L, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(100), // 等待队列，满了就拒绝
            Executors.defaultThreadFactory(),
            new ThreadPoolExecutor.AbortPolicy()
    );
    private final PointServiceImpl pointServiceImpl;

    @Value("${ai.dify.api-key}")
    private String apiKey;

    @Value("${ai.dify.api-url}")
    private String baseUrl;

    @Value("${ai.dify.workflow-id}")
    private String workflowId;

    /**
     * 1. 快速发布 (只存库，不调AI)
     */
    @Transactional(rollbackFor = Exception.class)
    public Long publishFast(QuestionPublishDTO dto) {
        Long userId = UserContext.getUserId();

        // 积分校验与扣减
        User user = userMapper.selectById(userId);

        if (user == null) {
            throw new BusinessException("用户不存在或已被删除，请重新登录");
        }

        if (user.getPoints() < dto.getRewardPoints()) {
            throw new BusinessException("积分不足");
        }
        //user.setPoints(user.getPoints() - dto.getRewardPoints());
        pointServiceImpl.addPoints(userId, -dto.getRewardPoints(), "PUBLISH_QUESTION", "发布悬赏扣除");
        //userMapper.updateById(user);

        // 保存问题
        Question question = new Question();
        BeanUtil.copyProperties(dto, question);
        question.setUserId(userId);
        question.setImages(dto.getImageUrls());
        question.setStatus(0); // 待解决
        question.setAiStatus(0); // AI 生成中...
        question.setViewCount(0);

        // 临时存一下 Dify 需要的文件信息，为了下一步流式调用
        // 注意：这里我们利用 images 字段或者新建字段存 fileId 都可以
        // 为了简单，我们假设前端传过来的 difyFileId 需要暂存，
        // 建议在 Question 实体和表中加一个 hidden 字段 `dify_meta` (json) 存这个，或者直接传给 SSE 接口

        this.save(question);
        return question.getId();
    }

    /**
     * 2. 流式生成 + 边推边存 (核心逻辑)
     * @param questionId 问题ID
     * @param difyFileId 文件ID (从前端传过来，或者从库里查)
     * @param difyFileName 文件名
     */
    public SseEmitter streamAiAnswer(Long questionId, String difyFileId, String difyFileName) {
        SseEmitter emitter = new SseEmitter(0L);
        Long userId = UserContext.getUserId();

// 0. 查问题
        Question q = this.getById(questionId);
        if (q == null) {
            completeWithMsg(emitter, "问题不存在");
            return emitter;
        }

// 1. 已成功：直接返回历史答案，不扣分
        if (q.getAiStatus() != null && q.getAiStatus() == 1 && q.getAiAnswer() != null) {
            try {
                emitter.send(q.getAiAnswer());
                emitter.send("data: [DONE]\n\n");
                emitter.complete();
            } catch (IOException e) {
                emitter.completeWithError(e);
            }
            return emitter;
        }

// 2. 正在生成：提示忙碌，不扣分
        if (q.getAiStatus() != null && q.getAiStatus() == 3) {
            completeWithMsg(emitter, "AI 正在生成中，请稍后再试");
            return emitter;
        }

// 3. 加锁：把 ai_status 从 0/2 改成 3（生成中）
        boolean locked = this.update(new LambdaUpdateWrapper<Question>()
                .eq(Question::getId, questionId)
                .in(Question::getAiStatus, Arrays.asList(0, 2, null))
                .set(Question::getAiStatus, 3));

        if (!locked) {
            // 有并发，此时再读一遍判断
            Question again = this.getById(questionId);
            if (again != null && again.getAiStatus() == 1 && again.getAiAnswer() != null) {
                try {
                    emitter.send(again.getAiAnswer());
                    emitter.send("data: [DONE]\n\n");
                    emitter.complete();
                } catch (IOException e) {
                    emitter.completeWithError(e);
                }
            } else {
                completeWithMsg(emitter, "AI 正在生成中，请勿重复提交");
            }
            return emitter;
        }

// 4. 异步执行真正的调用（只有抢到锁的这一条才会运行）
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                // ✅ 仅此处扣分（保证只扣一次）
                checkAndDeductPoints(userId);

                Question cur = this.getById(questionId);
                if (cur == null) {
                    refund(userId, 5, "AI_REFUND", "问题不存在自动退款");
                    completeWithMsg(emitter, "问题不存在");
                    return;
                }

                String workflowUrl = baseUrl + "/workflows/" + workflowId + "/run";
                String user = "user_" + userId;
                String prompt = cur.getTitle() + "\n" + cur.getContent();

                Map<String, Object> inputs = new HashMap<>();
                inputs.put("text", prompt);
                if (StrUtil.isNotBlank(difyFileId)) {
                    JSONObject fileObj = new JSONObject();
                    fileObj.put("transfer_method", "local_file");
                    fileObj.put("upload_file_id", difyFileId);
                    fileObj.put("type", isImage(difyFileName) ? "image" : "document");
                    fileObj.put("name", difyFileName);
                    cn.hutool.json.JSONArray list = new cn.hutool.json.JSONArray();
                    list.add(fileObj);
                    inputs.put("file", list);
                }

                Map<String, Object> requestBody = new HashMap<>();
                requestBody.put("inputs", inputs);
                requestBody.put("response_mode", "streaming");
                requestBody.put("user", user);

                URL url = new URL(workflowUrl);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Authorization", "Bearer " + apiKey);
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setDoOutput(true);

                try (OutputStream os = connection.getOutputStream()) {
                    os.write(JSONUtil.toJsonStr(requestBody).getBytes(StandardCharsets.UTF_8));
                }

                StringBuilder full = new StringBuilder();

                try (InputStream is = connection.getInputStream();
                     BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (!line.startsWith("data: ")) continue;
                        String jsonStr = line.substring(6);
                        try {
                            JSONObject json = JSONUtil.parseObj(jsonStr);
                            String event = json.getStr("event");
                            if ("text_chunk".equals(event)) {
                                String text = json.getByPath("data.text", String.class);
                                if (text != null) {
                                    emitter.send("data: " + text + "\n\n");
                                    full.append(text);
                                }
                            } else if ("workflow_finished".equals(event)) {
                                break;
                            }
                        } catch (Exception ignore) {}
                    }
                }

                String finalAns = full.toString();
                if (StrUtil.isNotBlank(finalAns)) {
                    Question upd = new Question();
                    upd.setId(questionId);
                    upd.setAiAnswer(finalAns);
                    upd.setAiStatus(1);
                    this.updateById(upd);
                } else {
                    Question upd = new Question();
                    upd.setId(questionId);
                    upd.setAiStatus(2);
                    this.updateById(upd);
                }

                // 发送 DONE 让前端主动关闭
                emitter.send("data: [DONE]\n\n");
                emitter.complete();

            } catch (BusinessException be) {
                // 业务异常（积分不足/未登录等）不退款
                try {
                    emitter.send("data: " + be.getMessage() + "\n\n");
                    emitter.send("data: [DONE]\n\n");
                } catch (IOException ignore) {}
                // 把状态从 3 置回 0，让用户稍后可重试
                this.update(new LambdaUpdateWrapper<Question>()
                        .eq(Question::getId, questionId)
                        .set(Question::getAiStatus, 0));
                emitter.complete();
            } catch (Exception e) {
                log.error("AI 流式生成失败", e);
                // 外部系统异常：退款 + 标记失败
                refund(userId, 5, "AI_REFUND", "AI 调用失败自动退款");
                this.update(new LambdaUpdateWrapper<Question>()
                        .eq(Question::getId, questionId)
                        .set(Question::getAiStatus, 2));
                try {
                    emitter.send("data: AI 服务暂时不可用，请稍后重试\n\n");
                    emitter.send("data: [DONE]\n\n");
                } catch (IOException ignore) {}
                emitter.complete();
            } finally {
                if (connection != null) connection.disconnect();
            }
        });

        return emitter;
    }

    private void completeWithMsg(SseEmitter emitter, String msg) {
        try {
            emitter.send("data: " + msg + "\n\n");
            emitter.send("data: [DONE]\n\n");
        } catch (IOException ignore) {}
        emitter.complete();
    }

    private void refund(Long userId, int amount, String type, String desc) {
        try {
            pointServiceImpl.addPoints(userId, amount, type, desc);
        } catch (Exception e) {
            log.error("AI 退款失败 userId={}, amount={}", userId, amount, e);
        }
    }

    public Page<QuestionVO> getPage(int page, int size, Long categoryId) {
        // 1. 查库
        Page<Question> pageInfo = new Page<>(page, size);
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(categoryId != null, Question::getCategoryId, categoryId);
        wrapper.orderByDesc(Question::getCreatedAt);

        this.page(pageInfo, wrapper);

        // 2. 转 VO
        return convertToVO(pageInfo);
    }
    // 辅助方法：Question -> QuestionVO
    public Page<QuestionVO> convertToVO(Page<Question> page) {
        Page<QuestionVO> voPage = new Page<>();
        BeanUtil.copyProperties(page, voPage, "records");

        List<Question> records = page.getRecords();
        if (records.isEmpty()) {
            return voPage;
        }

        // 批量查用户
        Set<Long> userIds = records.stream().map(Question::getUserId).collect(Collectors.toSet());
        List<User> users = userMapper.selectBatchIds(userIds);
        Map<Long, User> userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));

        // 组装
        List<QuestionVO> voList = records.stream().map(q -> {
            QuestionVO vo = new QuestionVO();
            BeanUtil.copyProperties(q, vo);

            User u = userMap.get(q.getUserId());
            if (u != null) {
                vo.setAuthorName(u.getNickname());
                vo.setAuthorAvatar(u.getAvatar());
            } else {
                vo.setAuthorName("未知用户");
            }
            return vo;
        }).collect(Collectors.toList());

        voPage.setRecords(voList);
        return voPage;
    }


    // 简单的后缀判断
    private boolean isImage(String fileName) {
        if (fileName == null) return false;
        String s = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        return "jpg".equals(s) || "jpeg".equals(s) || "png".equals(s) || "gif".equals(s) || "webp".equals(s);
    }

    public Question selectById(Long id){
        return questionMapper.selectById(id);
    }

    // 注入 UserActionMapper, ArticleMapper, QuestionMapper


    // 新增一个 checkPoints 方法
    private void checkAndDeductPoints(Long userId) {
        if (userId == null) {
            throw new BusinessException("请先登录后再使用 AI 诊断");
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在或已被删除，请重新登录");
        }
        System.out.println("【AI 检查积分】userId=" + userId + ", currentPoints=" + user.getPoints());
        if (user.getPoints() < 5) {
            throw new BusinessException("积分不足5分，无法咨询 AI");
        }
        pointServiceImpl.addPoints(userId, -5, "AI_CHAT", "AI 诊断消耗");
    }

}