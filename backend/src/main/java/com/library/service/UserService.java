package com.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.library.common.Result;
import com.library.entity.User;

import java.util.Map;

public interface UserService extends IService<User> {

    Result<Map<String, Object>> login(String username, String password);

    Result<User> register(User user);

    Result<User> getCurrentUser(Long userId);

    Result<Page<User>> getUserPage(Integer pageNum, Integer pageSize, String username, String role);

    Result<User> updateUserStatus(Long id, Integer status);

    Result<Boolean> resetPassword(Long id, String newPassword);

    User getByUsername(String username);
}
