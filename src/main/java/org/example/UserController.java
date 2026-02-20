package org.example;

import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserRepository userRepository;  // 注入 Repository

    // 注册用户（POST）
    @PostMapping("/register")
    public User register(@Valid @RequestBody User user) {
        // 这里应该对密码加密，暂时先存明文（后续再完善）
        return userRepository.save(user);
    }

    // 根据ID查询用户（GET）
    @GetMapping("/{id}")
    public User getUser(@PathVariable Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("用户不存在，id: " + id));
    }

    // 用户登录（POST）
    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        if (user.getPassword().equals(password)) {
            return "登录成功，欢迎 " + username;
        } else {
            return "密码错误";
        }
    }
}