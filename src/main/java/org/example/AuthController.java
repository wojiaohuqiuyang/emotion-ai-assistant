package org.example;

import org.example.dto.LoginRequest;
import org.example.dto.LoginResponse;
import org.example.dto.RefreshTokenRequest;
import org.example.dto.Result;
import org.example.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;  // 新增注入

    @Value("${jwt.refresh-expiration}")
    private Long refreshExpiration;  // 新增

    // 注册（保持不变）
    @PostMapping("/register")
    public Result<?> register(@Valid @RequestBody LoginRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            return Result.error(400, "用户名已存在");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        userRepository.save(user);
        return Result.success("注册成功", null);
    }

    // 登录（修改）
    @PostMapping("/login")
    public Result<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );

            // 1. 生成 Access Token 和 Refresh Token
            String accessToken = jwtUtil.generateToken(request.getUsername());
            String refreshToken = jwtUtil.generateRefreshToken(request.getUsername());

            // 2. 获取用户实体
            User user = userRepository.findByUsername(request.getUsername())
                    .orElseThrow(() -> new RuntimeException("用户不存在"));

            // 3. 保存 Refresh Token 到数据库
            RefreshToken refreshTokenEntity = new RefreshToken();
            refreshTokenEntity.setToken(refreshToken);
            refreshTokenEntity.setUser(user);
            refreshTokenEntity.setExpiryDate(new Date(System.currentTimeMillis() + refreshExpiration));
            refreshTokenEntity.setRevoked(false);
            refreshTokenRepository.save(refreshTokenEntity);

            // 4. 返回双 Token
            return Result.success(new LoginResponse(accessToken, refreshToken));
        } catch (AuthenticationException e) {
            return Result.error(401, "用户名或密码错误");
        }
    }

    // 新增：刷新 Access Token
    @PostMapping("/refresh")
    public Result<?> refresh(@RequestBody RefreshTokenRequest request) {
        String oldRefreshToken = request.getRefreshToken();

        // 1. 验证 Refresh Token 签名
        if (!jwtUtil.validateToken(oldRefreshToken)) {
            return Result.error(401, "无效的 Refresh Token");
        }

        // 2. 从数据库查询
        RefreshToken tokenEntity = refreshTokenRepository.findByToken(oldRefreshToken).orElse(null);
        if (tokenEntity == null || tokenEntity.isRevoked()) {
            return Result.error(401, "Refresh Token 已吊销或不存在");
        }
        if (tokenEntity.getExpiryDate().before(new Date())) {
            return Result.error(401, "Refresh Token 已过期");
        }

        // 3. 提取用户名
        String username = jwtUtil.extractUsername(oldRefreshToken);

        // 4. 生成新的 Access Token
        String newAccessToken = jwtUtil.generateToken(username);

        // 5. 生成新的 Refresh Token（轮换策略）
        String newRefreshToken = jwtUtil.generateRefreshToken(username);
        tokenEntity.setToken(newRefreshToken);
        tokenEntity.setExpiryDate(new Date(System.currentTimeMillis() + refreshExpiration));
        refreshTokenRepository.save(tokenEntity);

        // 6. 返回新 Token
        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", newAccessToken);
        tokens.put("refreshToken", newRefreshToken);

        // 使用带消息的 success 方法（如果你的 Result 支持）
        return Result.success("刷新成功", tokens);
    }

    // 新增：登出（吊销 Refresh Token）
    @PostMapping("/logout")
    public Result<?> logout(@RequestBody RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();
        if (refreshToken != null) {
            refreshTokenRepository.findByToken(refreshToken).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
        }
        return Result.success("登出成功", null);
    }
}