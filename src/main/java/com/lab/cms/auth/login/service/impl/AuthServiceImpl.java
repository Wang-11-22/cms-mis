package com.lab.cms.auth.login.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lab.cms.auth.entity.SysRole;
import com.lab.cms.auth.entity.SysUser;
import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.auth.login.dto.LoginDTO;
import com.lab.cms.auth.login.dto.RegisterDTO;
import com.lab.cms.auth.login.security.LoginAttemptGuard;
import com.lab.cms.auth.login.service.AuthService;
import com.lab.cms.auth.mapper.SysRoleMapper;
import com.lab.cms.auth.mapper.SysUserMapper;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.common.util.PasswordUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 认证服务实现。
 * <p>安全要点：</p>
 * <ul>
 *   <li>密码只以 SHA-256(salt + 明文) 存储，比对走常量时间比较；</li>
 *   <li>账号不存在与密码错误返回同一提示，避免用户名枚举；</li>
 *   <li>禁用账号即使密码正确也拒绝登录；</li>
 *   <li>注册角色固定为 EDITOR，请求体无法指定角色。</li>
 * </ul>
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    /** 注册用户默认角色编码 */
    private static final String DEFAULT_ROLE_CODE = "EDITOR";

    /** 账号或密码错误的统一提示，不区分具体原因 */
    private static final String BAD_CREDENTIALS = "用户名或密码错误";

    /** 与 LoginAttemptGuard 保持一致的锁定时长（分钟），仅用于提示文案 */
    private static final int LOCK_MINUTES = 5;

    private static final int STATUS_ENABLED = 1;

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final LoginAttemptGuard attemptGuard;

    public AuthServiceImpl(SysUserMapper userMapper, SysRoleMapper roleMapper, LoginAttemptGuard attemptGuard) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.attemptGuard = attemptGuard;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long register(RegisterDTO dto) {
        String username = dto.getUsername().trim();

        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名 " + username + " 已被占用");
        }

        SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, DEFAULT_ROLE_CODE)
                .last("LIMIT 1"));
        if (role == null) {
            // 初始化数据缺失属于部署问题，不是用户输入问题
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "系统未初始化角色数据，请联系管理员");
        }

        String salt = PasswordUtils.randomSalt();
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setSalt(salt);
        user.setPassword(PasswordUtils.hash(dto.getPassword(), salt));
        user.setRealName(dto.getRealName().trim());
        user.setEmail(trimToNull(dto.getEmail()));
        user.setPhone(trimToNull(dto.getPhone()));
        user.setStatus(STATUS_ENABLED);
        userMapper.insert(user);

        // 分配角色：sys_user_role 无实体类，按团队约定不新增 Mapper，改用 SQL 直接写入
        userMapper.insertUserRole(user.getId(), role.getId());

        log.info("新用户注册: username={}, userId={}, role={}", username, user.getId(), DEFAULT_ROLE_CODE);
        return user.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginUser authenticate(LoginDTO dto, String clientIp) {
        String username = dto.getUsername().trim();

        // 锁定检查放在最前：被锁定期间不做任何数据库查询，也不泄露账号是否存在
        long lockRemaining = attemptGuard.lockedRemainingMillis(username, clientIp);
        if (lockRemaining > 0) {
            long minutes = (lockRemaining + 59_999) / 60_000;
            log.warn("登录失败(账号锁定中): username={}, ip={}, 剩余{}分钟", username, clientIp, minutes);
            throw new BusinessException(ErrorCode.FORBIDDEN,
                    "登录失败次数过多，请 " + minutes + " 分钟后重试");
        }

        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .last("LIMIT 1"));
        // 用户不存在时也执行一次哈希，令响应时间与“密码错误”接近
        String salt = user == null ? "0000000000000000" : user.getSalt();
        boolean matched = PasswordUtils.verify(dto.getPassword(), salt, user == null ? "" : user.getPassword());
        if (user == null || !matched) {
            int remain = attemptGuard.recordFailure(username, clientIp);
            if (remain == 0) {
                throw new BusinessException(ErrorCode.FORBIDDEN,
                        "登录失败次数过多，账号已锁定 " + LOCK_MINUTES + " 分钟");
            }
            log.warn("登录失败(凭据错误): username={}, ip={}, 剩余尝试={}", username, clientIp, remain);
            throw new BusinessException(ErrorCode.UNAUTHORIZED,
                    BAD_CREDENTIALS + "，还可尝试 " + remain + " 次");
        }
        if (user.getStatus() == null || user.getStatus() != STATUS_ENABLED) {
            log.warn("登录失败(账号禁用): username={}", username);
            throw new BusinessException(ErrorCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }

        // 密码正确才清空失败计数；禁用账号不计入失败，避免管理员被反复锁
        attemptGuard.recordSuccess(username, clientIp);

        List<SysRole> roles = roleMapper.selectByUserId(user.getId());
        SysRole primaryRole = roles.isEmpty() ? null : roles.get(0);

        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setRealName(user.getRealName());
        loginUser.setRoleCode(primaryRole == null ? null : primaryRole.getRoleCode());
        loginUser.setRoleName(primaryRole == null ? null : primaryRole.getRoleName());
        loginUser.setPermissionCodes(loadPermissionCodes(user.getId()));

        // 记录最后登录时间；失败不影响本次登录
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, user.getId())
                .set(SysUser::getLastLoginTime, LocalDateTime.now()));

        log.info("登录成功: username={}, role={}, 权限数={}",
                username, loginUser.getRoleCode(), loginUser.getPermissionCodes().size());
        return loginUser;
    }

    @Override
    public Set<String> loadPermissionCodes(Long userId) {
        List<String> codes = userMapper.selectPermCodesByUserId(userId);
        return codes == null ? new HashSet<>() : new HashSet<>(codes);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
