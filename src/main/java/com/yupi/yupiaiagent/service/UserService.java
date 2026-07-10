package com.yupi.yupiaiagent.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yupi.yupiaiagent.entity.User;
import com.yupi.yupiaiagent.mapper.UserMapper;
import com.yupi.yupiaiagent.util.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public String register(String username, String password) {
        // 检查用户名是否已存在
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        if (userMapper.selectCount(wrapper) > 0) {
            return null; // 用户名已存在
        }
        User user = User.builder()
                .username(username)
                .password(encoder.encode(password))
                .build();
        userMapper.insert(user);
        return JwtUtil.generateToken(user.getId(), username);
    }

    public String login(String username, String password) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);
        if (user == null || !encoder.matches(password, user.getPassword())) {
            return null; // 用户名或密码错误
        }
        return JwtUtil.generateToken(user.getId(), username);
    }
}