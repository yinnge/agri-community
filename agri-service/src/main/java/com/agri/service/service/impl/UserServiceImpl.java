package com.agri.service.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.agri.common.context.UserContext;
import com.agri.common.exception.BusinessException;
import com.agri.common.utils.JwtUtils;
import com.agri.service.dto.UserLoginDTO;
import com.agri.service.dto.UserRegisterDTO;
import com.agri.service.entity.Article;
import com.agri.service.entity.Question;
import com.agri.service.entity.User;
import com.agri.service.entity.UserAction;
import com.agri.service.mapper.ArticleMapper;
import com.agri.service.mapper.QuestionMapper;
import com.agri.service.mapper.UserActionMapper;
import com.agri.service.mapper.UserMapper;
import com.agri.service.vo.ArticleVO;
import com.agri.service.vo.QuestionVO;
import com.agri.service.vo.UserVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> {

    private final JwtUtils jwtUtils;
    private final UserActionMapper userActionMapper; // 补上了
    private final ArticleMapper articleMapper;       // 补上了
    private final QuestionMapper questionMapper;     // 补上了
    private final ArticleServiceImpl articleService;
    private final QuestionServiceImpl questionService;

    /**
     * 用户注册
     */
    public void register(UserRegisterDTO dto) {
        // 1. 校验用户名是否存在
        Long count = this.count(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername()));
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }

        // 2. 封装用户
        User user = new User();
        BeanUtil.copyProperties(dto, user);
        // 密码加密
        user.setPassword(BCrypt.hashpw(dto.getPassword()));
        user.setRole("USER");
        user.setPoints(50); // 初始积分
        user.setLevel(1);
        user.setAvatar("https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png"); // 默认头像

        // 3. 保存
        this.save(user);
    }

    /**
     * 用户登录
     */
    public UserVO login(UserLoginDTO dto) {

        // 1. 打印日志看看传进来的是啥
        System.out.println("正在登录: 用户名=[" + dto.getUsername() + "]");

        // 2. 查用户
        User user = this.getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername()));

        if (user == null) {
            System.out.println("登录失败: 用户不存在"); // 日志
            throw new BusinessException("账号或密码错误");
        }

        // 3. 校验密码
        boolean checkResult = BCrypt.checkpw(dto.getPassword(), user.getPassword());
        if (!checkResult) {
            System.out.println("登录失败: 密码不匹配"); // 日志
            System.out.println("输入密码: " + dto.getPassword());
            System.out.println("DB库密码: " + user.getPassword());
            throw new BusinessException("账号或密码错误");
        }

        // 1. 查用户
         user = this.getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername()));

        if (user == null) {
            throw new BusinessException("账号或密码错误");
        }

        // UserServiceImpl.java -> login 方法
        if ("BANNED".equals(user.getRole())) {
            throw new BusinessException("账号已被封禁，请联系管理员");
        }

        // 2. 校验密码
        if (!BCrypt.checkpw(dto.getPassword(), user.getPassword())) {
            throw new BusinessException("账号或密码错误");
        }

        // 3. 生成 Token
        String token = jwtUtils.generateToken(user.getId(), user.getUsername());

        // 4. 返回 VO
        UserVO vo = new UserVO();
        BeanUtil.copyProperties(user, vo);
        vo.setToken(token);
        return vo;
    }



    /**
     * 获取我收藏的文章
     */
    public Page<ArticleVO> getMyCollectedArticles(int page, int size) {
        Long userId = UserContext.getUserId();

        Page<UserAction> pageParam = new Page<>(page, size);

        // 1. 查中间表 (分页)
        LambdaQueryWrapper<UserAction> wrapper = new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getUserId, userId)
                .eq(UserAction::getActionType, "COLLECT")
                .eq(UserAction::getTargetType, "ARTICLE")
                .orderByDesc(UserAction::getCreatedAt);

        Page<UserAction> actionPage = userActionMapper.selectPage(pageParam, wrapper);
        // 如果没收藏，直接返回空页
        if (actionPage.getRecords().isEmpty()) {
            return new Page<>(page, size);
        }

        // 2. 提取 IDs
        List<Long> articleIds = actionPage.getRecords().stream()
                .map(UserAction::getTargetId)
                .collect(Collectors.toList());

        // 3. 查文章表 (查出来的 list 是无序的)
        List<Article> articles = articleMapper.selectBatchIds(articleIds);

        // === 修复核心开始 ===

        // 4. 将文章转为 Map，方便按 ID 取用
        Map<Long, Article> articleMap = articles.stream()
                .collect(Collectors.toMap(Article::getId, Function.identity()));

        // 5. 按照 articleIds 的顺序重新组装 List，并过滤掉已删除的文章
        List<Article> sortedArticles = new ArrayList<>();
        for (Long id : articleIds) {
            Article article = articleMap.get(id);
            if (article != null) {
                sortedArticles.add(article);
            }
        }
        // === 修复核心结束 ===

        // 4. 这里的坑：selectBatchIds 返回顺序可能乱了，且 MP 的 Page 对象需要重新组装
        // 6. 组装 Page 对象
        Page<Article> articlePage = new Page<>(page, size);
        articlePage.setRecords(sortedArticles);
        // 注意：如果过滤掉了已删除的文章，Total 理论上应该减去缺失的数量，
        // 但为了分页逻辑简单，暂时保持 actionPage.getTotal()，
        // 或者你可以选择 update actionPage logic to clean up dirty data.
        articlePage.setTotal(actionPage.getTotal());

        // 5. 转 VO (如果 ArticleService 里 convertToVO 是 public 的就能直接调)
        // 建议把 convertToVO 抽取到一个公共工具类，或者在 Service 间调用
        return articleService.convertToVO(articlePage);

    }
    /**
     * 我发布的文章
     */
    public Page<ArticleVO> getMyPublishedArticles(int page, int size) {
        Long userId = UserContext.getUserId();
        Page<Article> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Article::getUserId, userId)
                .orderByDesc(Article::getCreatedAt);

        Page<Article> articlePage = articleMapper.selectPage(pageParam, wrapper);
        return articleService.convertToVO(articlePage); // 需把 ArticleService.convertToVO 改为 public
    }
    /**
     * 我发布的提问
     */
    public Page<QuestionVO> getMyPublishedQuestions(int page, int size) {
        Long userId = UserContext.getUserId();
        Page<Question> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getUserId, userId)
                .orderByDesc(Question::getCreatedAt);

        Page<Question> qPage = questionMapper.selectPage(pageParam, wrapper);
        return questionService.convertToVO(qPage); // 需把 QuestionService.convertToVO 改为 public
    }
    /**
     * 我收藏的问题
     */
    public Page<QuestionVO> getMyCollectedQuestions(int page, int size) {
        Long userId = UserContext.getUserId();
        Page<UserAction> pageParam = new Page<>(page, size);

        // 1. 查中间表
        LambdaQueryWrapper<UserAction> wrapper = new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getUserId, userId)
                .eq(UserAction::getActionType, "COLLECT")
                .eq(UserAction::getTargetType, "QUESTION")
                .orderByDesc(UserAction::getCreatedAt);
        Page<UserAction> actionPage = userActionMapper.selectPage(pageParam, wrapper);

        if (actionPage.getRecords().isEmpty()) return new Page<>(page, size);

        // 2. 查详情
        List<Long> ids = actionPage.getRecords().stream().map(UserAction::getTargetId).collect(Collectors.toList());
        List<Question> questions = questionMapper.selectBatchIds(ids);

        // === 修复核心开始 ===

        // 4. 将文章转为 Map，方便按 ID 取用
        Map<Long, Question> questionMap = questions.stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));

        // 5. 按照 articleIds 的顺序重新组装 List，并过滤掉已删除的文章
        List<Question> sortedQuestions = new ArrayList<>();
        for (Long id : ids) {
            Question question = questionMap.get(id);
            if (question != null) {
                sortedQuestions.add(question);
            }
        }
        // === 修复核心结束 ===

        // 3. 转 VO
        Page<Question> qPage = new Page<>(page, size);
        qPage.setRecords(questions);
        qPage.setTotal(actionPage.getTotal());

        return questionService.convertToVO(qPage);
    }

}