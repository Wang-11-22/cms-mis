package com.lab.cms.auth.login.controller;

import com.lab.cms.auth.login.LoginContext;
import com.lab.cms.auth.login.LoginUser;
import com.lab.cms.auth.login.LoginUserVO;
import com.lab.cms.auth.login.SessionHint;
import com.lab.cms.auth.login.SessionPolicy;
import com.lab.cms.auth.login.security.RateLimit;
import com.lab.cms.auth.login.dto.LoginDTO;
import com.lab.cms.auth.login.dto.PermissionProfileVO;
import com.lab.cms.auth.login.dto.RegisterDTO;
import com.lab.cms.auth.login.service.AuthService;
import com.lab.cms.auth.login.service.PermissionProfileService;
import com.lab.cms.auth.mapper.SysUserMapper;
import com.lab.cms.auth.entity.SysUser;
import com.lab.cms.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;

/**
 * 认证接口：登录、注册、退出、当前用户。
 * <p>Controller 只做参数校验、会话建立/销毁与结果包装，凭据校验全部在 {@link AuthService}。</p>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final PermissionProfileService permissionProfileService;
    private final SysUserMapper userMapper;

    public AuthController(AuthService authService,
                          PermissionProfileService permissionProfileService,
                          SysUserMapper userMapper) {
        this.authService = authService;
        this.permissionProfileService = permissionProfileService;
        this.userMapper = userMapper;
    }

    /**
     * 登录。成功后重建会话（防会话固定攻击），设置空闲超时并写入用户快照。
     *
     * <p>限流按 IP：登录时必然还没有登录态，按用户计数无从谈起。
     * 每分钟 10 次覆盖正常人手误重试，同时挡住脚本爆破。
     * 与失败锁定是两层防护——锁定针对「同一账号被多次试错」，
     * 限流针对「同一来源的频率」，攻击者换账号时只有限流能拦住。</p>
     */
    @PostMapping("/login")
    @RateLimit(count = 10, seconds = 60, key = RateLimit.Key.IP, message = "登录尝试过于频繁，请稍后再试")
    public Result<LoginUserVO> login(@Valid @RequestBody LoginDTO dto, HttpServletRequest request) {
        LoginUser loginUser = authService.authenticate(dto, resolveClientIp(request));

        // 登录前先作废旧会话：攻击者预先植入的 sessionId 在登录后失效
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = request.getSession(true);
        // 会话空闲超时：超过该时长无任何请求，容器自动失效会话，后续请求拿不到登录态
        session.setMaxInactiveInterval(SessionPolicy.LOGIN_TIMEOUT_SECONDS);
        LoginContext.put(session, loginUser);

        log.info("登录成功并建立会话: username={}, 空闲超时={}分钟",
                loginUser.getUsername(), SessionPolicy.LOGIN_TIMEOUT_SECONDS / 60);
        return Result.ok(LoginUserVO.from(loginUser, null));
    }

    /**
     * 注册。成功后不自动登录，前端需再调用一次登录接口。
     *
     * <p>限流按 IP 且比登录更严：注册会被用来批量灌入垃圾账号，
     * 正常用户几分钟内不会注册两次，每分钟 3 次足够。</p>
     */
    @PostMapping("/register")
    @RateLimit(count = 3, seconds = 60, key = RateLimit.Key.IP, message = "注册过于频繁，请稍后再试")
    public Result<Long> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.ok(authService.register(dto));
    }

    /**
     * 退出登录。会话整体销毁，幂等：未登录时调用也返回成功。
     */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            LoginUser current = LoginContext.get(request);
            if (current != null) {
                log.info("退出登录: username={}", current.getUsername());
            }
            session.invalidate();
        }
        return Result.ok();
    }

    /**
     * 获取当前登录用户。前端路由守卫进入页面时调用，未登录返回 401。
     * <p>同时写入会话剩余秒数响应头，供前端判断是否需要提示续期。</p>
     */
    @GetMapping("/me")
    public Result<LoginUserVO> me(HttpServletRequest request, HttpServletResponse response) {
        LoginUser loginUser = LoginContext.require(request);
        SysUser user = userMapper.selectById(loginUser.getUserId());
        String lastLogin = user == null || user.getLastLoginTime() == null
                ? null
                : user.getLastLoginTime().toString();
        // 路由守卫每次进页面都会调本接口，是刷新超时提示的最佳时机
        SessionHint.writeRemainingIfLoggedIn(request, response);
        return Result.ok(LoginUserVO.from(loginUser, lastLogin));
    }

    /**
     * 当前用户的权限档案：权限编码 + 按模块分组的权限点。
     * <p>供前端路由守卫与菜单渲染使用；只控制「显示」，后端切面仍会二次校验。</p>
     */
    @GetMapping("/permissions")
    public Result<PermissionProfileVO> permissions(HttpServletRequest request) {
        LoginUser loginUser = LoginContext.require(request);
        return Result.ok(permissionProfileService.loadProfile(loginUser.getUserId()));
    }

    /**
     * 解析客户端真实 IP。
     * <p>只有在前面确有反向代理时才应信任 X-Forwarded-For；否则客户端可随意伪造，
     * 令失败锁定形同虚设。本项目为课程环境直连 Tomcat，故取 remoteAddr。</p>
     */
    private static String resolveClientIp(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        return ip == null ? "unknown" : ip;
    }
}
