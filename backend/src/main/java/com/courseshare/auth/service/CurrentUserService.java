package com.courseshare.auth.service;

import com.courseshare.auth.model.CurrentUser;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.user.entity.SysRole;
import com.courseshare.user.entity.SysUser;
import com.courseshare.user.mapper.SysUserMapper;
import com.courseshare.user.mapper.UserAuthorizationMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * 当前登录用户上下文服务
 * 负责从Session中读取用户ID，加载用户、角色、权限信息；提供两种模式：可选加载 / 强制登录
 */
@Service
public class CurrentUserService {

    /**
     * Session中存放用户ID的key
     */
    public static final String SESSION_USER_ID = "AUTH_USER_ID";

    // 用户Mapper，查询用户基础信息
    private final SysUserMapper userMapper;
    // 用户授权Mapper，查询用户角色、权限编码
    private final UserAuthorizationMapper authorizationMapper;

    /**
     * 构造器注入，只有一个构造，无需@Autowired
     * @param userMapper 用户Mapper
     * @param authorizationMapper 用户授权Mapper
     */
    public CurrentUserService(SysUserMapper userMapper, UserAuthorizationMapper authorizationMapper) {
        this.userMapper = userMapper;
        this.authorizationMapper = authorizationMapper;
    }

    /**
     * 可选加载用户上下文：有合法登录信息就返回CurrentUser，没有返回null，不抛异常
     * 匿名接口使用，允许游客访问
     * @param request Http请求对象
     * @return CurrentUser 有登录则返回；无登录/登录失效返回null
     */
    public CurrentUser loadOptional(HttpServletRequest request) {
        // 先从request属性缓存取，避免同一个请求内重复查库
        Object cached = request.getAttribute("currentUser");
        if (cached instanceof CurrentUser currentUser) {
            return currentUser;
        }

        // getSession(false)：没有session时不新建，直接返回null
        HttpSession session = request.getSession(false);
        // session不存在，或者session里没有存放合法的用户ID → 匿名
        if (session == null || !(session.getAttribute(SESSION_USER_ID) instanceof Long userId)) {
            return null;
        }

        // 根据session里的userId查询用户
        SysUser user = userMapper.selectById(userId);
        // 用户不存在、账号停用、已逻辑删除 → 销毁session，返回null
        if (user == null || Integer.valueOf(0).equals(user.getStatus()) || Integer.valueOf(1).equals(user.getDeleted())) {
            session.invalidate();
            return null;
        }

        // 查询该用户所有启用角色，提取角色编码，转为不可修改集合
        Set<String> roles = authorizationMapper.selectActiveRolesByUserId(userId).stream()
                .map(SysRole::getCode)
                .collect(Collectors.toUnmodifiableSet());
        // 查询该用户所有权限编码，转为不可修改集合
        Set<String> permissions = Set.copyOf(authorizationMapper.selectPermissionCodesByUserId(userId));

        // 组装内部上下文模型CurrentUser
        CurrentUser currentUser = new CurrentUser(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getEmail(),
                roles,
                permissions
        );
        // 放入request域缓存，本次请求后续再获取直接复用，不再查库
        request.setAttribute("currentUser", currentUser);
        return currentUser;
    }

    /**
     * 强制要求登录：调用loadOptional，取不到用户直接抛出未登录异常
     * 需要登录的接口使用（@RequireAuth、/api/me/**）
     * @param request Http请求对象
     * @return 合法登录用户上下文
     */
    public CurrentUser require(HttpServletRequest request) {
        CurrentUser user = loadOptional(request);
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }
}
