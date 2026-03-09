package com.agri.service.config;

import cn.hutool.crypto.digest.BCrypt;
import com.agri.service.entity.User;
import com.agri.service.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Slf4j
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;

    @Override
    public void run(String... args) {
        // 1. 检查是否存在 admin 用户
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, "admin"));

        if (count == 0) {
            log.info("检测到管理员不存在，正在初始化...");

            User admin = new User();
            admin.setUsername("admin");
            // 使用 Hutool 的 BCrypt 加密
            admin.setPassword(BCrypt.hashpw("admin"));
            admin.setNickname("超级管理员");
            admin.setRole("ADMIN");
            admin.setPoints(99999);
            admin.setLevel(6);
            admin.setAvatar("https://wpimg.wallstcn.com/f778738c-e4f8-4870-b634-56703b4acafe.gif");
            admin.setCreatedAt(LocalDateTime.now());

            userMapper.insert(admin);
            log.info("管理员账号初始化完成：admin / admin");
        }
    }
}
