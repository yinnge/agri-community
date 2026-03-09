package com.agri.web.controller;

import com.agri.common.context.UserContext;
import com.agri.common.exception.BusinessException;
import com.agri.common.result.Result;
import com.agri.service.entity.User;
import com.agri.service.mapper.UserMapper;
import com.agri.service.service.impl.PointServiceImpl;
import com.agri.service.service.impl.UserServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "管理员后台")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserMapper userMapper;
    private final PointServiceImpl pointService;
    private final UserServiceImpl userService; // 注入 Service

    // 简单的权限校验 Helper
    private void checkAdmin() {
        Long userId = UserContext.getUserId();
        User user = userMapper.selectById(userId);
        if (user == null || !"ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "无权访问");
        }
    }

    @Operation(summary = "用户列表 (分页)")
    @GetMapping("/users")
    public Result<Page<User>> listUsers(@RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "10") int size) {
        checkAdmin(); // 必须是管理员
        Page<User> pageParam = new Page<>(page, size);
        return Result.success(userMapper.selectPage(pageParam, null));
    }

    // AdminController.java

    @Operation(summary = "修改用户积分")
    @PostMapping("/user/points")
// points: 管理员在前端输入的【最终目标值】（比如想让他变成 100 分，就填 100）
    public Result<String> updateUserPoints(@RequestParam Long userId, @RequestParam Integer points) {
        checkAdmin();

        // 1. 查出用户当前积分
        User user = userService.getById(userId); // 建议用 Service 查
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        // 2. 计算差值 = 目标值 - 当前值
        // 例如：当前 50，管理员填 80 -> 差值 +30
        // 例如：当前 50，管理员填 10 -> 差值 -40
        int currentPoints = user.getPoints() == null ? 0 : user.getPoints();
        int diff = points - currentPoints;

        // 3. 如果有变动，调用 PointService 走正规流程
        if (diff != 0) {
            // addPoints 会处理：更新余额 + 记录流水 + 升级逻辑
            pointService.addPoints(userId, diff, "ADMIN_ADJUST", "管理员人工调整");
        }

        return Result.success("修改成功，积分已变更为: " + points);
    }

    // 删除用户、封禁用户等...
    @Operation(summary = "删除用户 (物理删除)")
    @DeleteMapping("/user/{id}")
    public Result<String> deleteUser(@PathVariable Long id) {
        checkAdmin();
        userService.removeById(id);
        // 注意：实际项目中通常还要删该用户发的文章、回答等，
        // 但这里有外键约束可能会报错。
        // 如果报错，建议用下面的“封禁”代替“删除”。
        return Result.success("删除成功");
    }

    @Operation(summary = "封禁/解封用户")
    @PostMapping("/user/ban")
    public Result<String> banUser(@RequestParam Long id, @RequestParam Boolean isBan) {
        checkAdmin();
        User user = userService.getById(id);
        if (user == null) throw new BusinessException("用户不存在");

        if ("ADMIN".equals(user.getRole())) {
            throw new BusinessException("不能封禁管理员");
        }

        if (isBan) {
            user.setRole("BANNED"); // 封禁：把角色改掉
        } else {
            user.setRole("USER");   // 解封：恢复正常角色
        }
        userService.updateById(user);

        return Result.success(isBan ? "已封禁" : "已解封");
    }
}