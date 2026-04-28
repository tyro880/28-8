package com.library.service.impl;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.library.common.ErrorCode;
import com.library.common.Result;
import com.library.entity.User;
import com.library.mapper.UserMapper;
import com.library.service.UserService;
import com.library.util.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserMapper userMapper;
    private final JwtUtils jwtUtils;

    @Override
    public Result<Map<String, Object>> login(String username, String password) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);

        if (user == null) {
            return Result.error(ErrorCode.USERNAME_NOT_EXISTS.getCode(), ErrorCode.USERNAME_NOT_EXISTS.getMessage());
        }

        if (!BCrypt.checkpw(password, user.getPassword())) {
            return Result.error(ErrorCode.PASSWORD_ERROR.getCode(), ErrorCode.PASSWORD_ERROR.getMessage());
        }

        if (User.STATUS_DISABLED.equals(user.getStatus())) {
            return Result.error(ErrorCode.USER_DISABLED.getCode(), ErrorCode.USER_DISABLED.getMessage());
        }

        String token = jwtUtils.generateToken(user.getId(), user.getUsername(), user.getRole());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("name", user.getName());
        result.put("role", user.getRole());
        result.put("email", user.getEmail());
        result.put("phone", user.getPhone());

        log.info("用户 {} 登录成功", username);
        return Result.success("登录成功", result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<User> register(User user) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, user.getUsername());
        User existUser = userMapper.selectOne(wrapper);

        if (existUser != null) {
            return Result.error(ErrorCode.USERNAME_EXISTS.getCode(), ErrorCode.USERNAME_EXISTS.getMessage());
        }

        user.setPassword(BCrypt.hashpw(user.getPassword()));
        user.setRole(User.ROLE_READER);
        user.setStatus(User.STATUS_NORMAL);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());

        userMapper.insert(user);
        log.info("用户 {} 注册成功", user.getUsername());

        user.setPassword(null);
        return Result.success("注册成功", user);
    }

    @Override
    public Result<User> getCurrentUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.error(ErrorCode.USERNAME_NOT_EXISTS.getCode(), ErrorCode.USERNAME_NOT_EXISTS.getMessage());
        }
        user.setPassword(null);
        return Result.success(user);
    }

    @Override
    public Result<Page<User>> getUserPage(Integer pageNum, Integer pageSize, String username, String role) {
        Page<User> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(username)) {
            wrapper.like(User::getUsername, username).or().like(User::getName, username);
        }
        if (StringUtils.hasText(role)) {
            wrapper.eq(User::getRole, role);
        }
        wrapper.orderByDesc(User::getCreateTime);

        Page<User> resultPage = userMapper.selectPage(page, wrapper);
        resultPage.getRecords().forEach(u -> u.setPassword(null));

        return Result.success(resultPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<User> updateUserStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            return Result.error(ErrorCode.USERNAME_NOT_EXISTS.getCode(), ErrorCode.USERNAME_NOT_EXISTS.getMessage());
        }

        user.setStatus(status);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);

        log.info("用户 {} 状态更新为 {}", user.getUsername(), status == 1 ? "正常" : "禁用");
        user.setPassword(null);
        return Result.success(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> resetPassword(Long id, String newPassword) {
        User user = userMapper.selectById(id);
        if (user == null) {
            return Result.error(ErrorCode.USERNAME_NOT_EXISTS.getCode(), ErrorCode.USERNAME_NOT_EXISTS.getMessage());
        }

        user.setPassword(BCrypt.hashpw(newPassword));
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);

        log.info("用户 {} 密码重置成功", user.getUsername());
        return Result.success(true);
    }

    @Override
    public User getByUsername(String username) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        return userMapper.selectOne(wrapper);
    }
}
