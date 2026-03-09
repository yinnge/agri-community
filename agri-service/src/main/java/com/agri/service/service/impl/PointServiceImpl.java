package com.agri.service.service.impl;


import com.agri.common.context.UserContext;
import com.agri.common.exception.BusinessException;
import com.agri.service.entity.PointRecord;
import com.agri.service.entity.User;
import com.agri.service.entity.UserSignIn;
import com.agri.service.mapper.PointRecordMapper;
import com.agri.service.mapper.UserMapper;
import com.agri.service.mapper.UserSignInMapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class PointServiceImpl extends ServiceImpl<PointRecordMapper, PointRecord> {

    private final UserMapper userMapper;
    private final PointRecordMapper pointRecordMapper;
    private final UserSignInMapper userSignInMapper;

    /**
     * 每日签到
     */
    @Transactional(rollbackFor = Exception.class)
    public int signIn() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException("获取用户信息失败，请重新登录");
        }
        LocalDate today = LocalDate.now();

        // 不需要先查 selectCount，直接利用数据库的唯一约束
        UserSignIn signIn = new UserSignIn();
        signIn.setUserId(userId);
        signIn.setSignDate(today);

        try {
            userSignInMapper.insert(signIn); // 如果已存在，数据库会报错 DuplicateKeyException
        } catch (DuplicateKeyException e) {
            throw new BusinessException("今日已签到，明天再来吧");
        }


        // 3. 加积分 (+5分)
        addPoints(userId, 5, "SIGN_IN", "每日签到");

        return 5; // 返回增加的积分数
    }

    /**
     * 通用加积分方法 (含升级逻辑)
     */
    @Transactional(rollbackFor = Exception.class) // 必须加事务
    public void addPoints(Long userId, int amount, String type, String desc) {

        // 1. 使用 SQL 原子更新积分：update user set points = points + ? where id = ?
        LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(User::getId, userId)
                .setSql("points = points + " + amount);
        boolean success = userMapper.update(null, updateWrapper) > 0;

        if (!success) return; // 用户可能不存在


        // 记录流水
        PointRecord record = new PointRecord();
        record.setUserId(userId);
        record.setType(type);
        record.setAmount(amount);
        record.setDescription(desc);
        pointRecordMapper.insert(record);

        // 3. 处理升级逻辑 (关键：因为刚才只是 SQL 更新，内存里的 User 对象不知道最新积分是多少)
        // 必须重新查一次最新的 User
        User user = userMapper.selectById(userId);

        // 计算新等级
        int currentPoints = user.getPoints();
        int newLevel = (currentPoints / 100) + 1;
        if (newLevel > 6) newLevel = 6;

        // 只有等级变了才更新，减少数据库压力
        if (newLevel > user.getLevel()) {
            user.setLevel(newLevel);
            userMapper.updateById(user);
        }

    }

}
