package com.yanzihao.hrms.mapper;

import com.yanzihao.hrms.domain.SysUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysUserMapper {

    @Select("""
            SELECT id, username, password, real_name, enabled, created_at
            FROM sys_user
            WHERE username = #{username}
            """)
    SysUser findByUsername(String username);

    @Select("""
            SELECT id, username, password, real_name, enabled, created_at
            FROM sys_user
            WHERE id = #{id}
            """)
    SysUser findById(Long id);

    @Select("""
            SELECT DISTINCT p.code
            FROM sys_permission p
            JOIN sys_role_permission rp ON rp.permission_id = p.id
            JOIN sys_user_role ur ON ur.role_id = rp.role_id
            WHERE ur.user_id = #{userId}
            ORDER BY p.code
            """)
    List<String> findPermissionCodes(Long userId);

    @Select("""
            SELECT DISTINCT r.code
            FROM sys_role r
            JOIN sys_user_role ur ON ur.role_id = r.id
            WHERE ur.user_id = #{userId}
            ORDER BY r.code
            """)
    List<String> findRoleCodes(Long userId);

    @Select("SELECT COUNT(*) FROM sys_user")
    long count();

    @Insert("""
            INSERT INTO sys_user (username, password, real_name, enabled)
            VALUES (#{username}, #{password}, #{realName}, #{enabled})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SysUser user);

    @Insert("""
            INSERT INTO sys_user_role (user_id, role_id)
            SELECT #{userId}, id FROM sys_role WHERE code = #{roleCode}
            """)
    int assignRole(@Param("userId") Long userId, @Param("roleCode") String roleCode);
}
