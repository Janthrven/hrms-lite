package com.yanzihao.hrms.dto;

import java.util.List;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresIn,
        String username,
        String realName,
        List<String> roles,
        List<String> permissions
) {
}
