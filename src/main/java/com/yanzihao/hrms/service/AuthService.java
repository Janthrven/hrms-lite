package com.yanzihao.hrms.service;

import com.yanzihao.hrms.common.BusinessException;
import com.yanzihao.hrms.domain.SysUser;
import com.yanzihao.hrms.dto.LoginRequest;
import com.yanzihao.hrms.dto.LoginResponse;
import com.yanzihao.hrms.mapper.SysUserMapper;
import com.yanzihao.hrms.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SysUserMapper userMapper;
    private final AuditService auditService;

    public AuthService(AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       SysUserMapper userMapper,
                       AuditService auditService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
        this.auditService = auditService;
    }

    public LoginResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (AuthenticationException ex) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        SysUser user = userMapper.findByUsername(request.username());
        if (user == null) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        String token = jwtService.generateToken(user.getUsername());
        auditService.logAs(user.getUsername(), "LOGIN", "user:" + user.getUsername(), "登录成功");

        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                user.getUsername(),
                user.getRealName(),
                userMapper.findRoleCodes(user.getId()),
                userMapper.findPermissionCodes(user.getId())
        );
    }
}
