package com.courseshare.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.courseshare.auth.dto.LoginRequest;
import com.courseshare.auth.dto.RegisterRequest;
import com.courseshare.auth.model.CurrentUser;
import com.courseshare.auth.vo.CurrentUserVO;
import com.courseshare.common.exception.BusinessException;
import com.courseshare.common.exception.ErrorCode;
import com.courseshare.user.entity.SysRole;
import com.courseshare.user.entity.SysUser;
import com.courseshare.user.mapper.SysRoleMapper;
import com.courseshare.user.mapper.SysUserMapper;
import com.courseshare.user.mapper.UserAuthorizationMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 认证业务服务
 * 负责注册、登录、登出、开通创作者权限、获取当前用户信息等核心认证逻辑
 */
@Service
public class AuthService {

    // 用户Mapper，操作sys_user表
    private final SysUserMapper userMapper;
    // 角色Mapper，操作sys_role表
    private final SysRoleMapper roleMapper;
    // 用户-角色关联Mapper，维护用户和角色的多对多关系
    private final UserAuthorizationMapper authorizationMapper;
    // 当前用户上下文服务，负责从session解析、校验用户信息
    private final CurrentUserService currentUserService;
    // 密码加密工具，用于密码哈希加密与校验（BCrypt）
    private final PasswordEncoder passwordEncoder;

    /**
     * 构造函数，依赖注入
     * @param userMapper 用户Mapper
     * @param roleMapper 角色Mapper
     * @param authorizationMapper 用户角色关联Mapper
     * @param currentUserService 用户上下文服务
     * @param passwordEncoder 密码加密器
     */
    public AuthService(
            SysUserMapper userMapper,
            SysRoleMapper roleMapper,
            UserAuthorizationMapper authorizationMapper,
            CurrentUserService currentUserService,
            PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.authorizationMapper = authorizationMapper;
        this.currentUserService = currentUserService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 用户注册
     * 事务注解：全部成功才提交，任意异常回滚
     * @param request 注册请求参数
     */
    @Transactional
    public void register(RegisterRequest request) {
        // 查询用户名是否已存在
        Long count = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.username().trim()));
        if (count > 0) {
            throw new BusinessException(ErrorCode.DATA_CONFLICT, "用户名已存在");
        }
        // 邮箱非空时校验邮箱唯一性，统一转小写避免大小写重复
        if (request.email() != null && !request.email().isBlank()) {
            Long emailCount = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getEmail, request.email().trim().toLowerCase()));
            if (emailCount > 0) {
                throw new BusinessException(ErrorCode.DATA_CONFLICT, "邮箱已被使用");
            }
        }

        // 组装用户实体
        SysUser user = new SysUser();
        user.setUsername(request.username().trim());
        // 密码加密存储，明文不入库
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname().trim());
        // 邮箱为空则存null，否则去空格转小写
        user.setEmail(request.email() == null || request.email().isBlank()
                ? null
                : request.email().trim().toLowerCase());
        user.setStatus(1);    // 账号状态：正常启用
        user.setDeleted(0);   // 逻辑删除标记：未删除
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException exception) {
            // 兜底唯一索引冲突，防止并发场景下上面count查询出现竞态
            throw new BusinessException(ErrorCode.DATA_CONFLICT, "用户名或邮箱已存在");
        }

        // 根据enableAuthor决定分配角色：普通用户USER / USER+AUTHOR创作者
        List<String> roleCodes = Boolean.TRUE.equals(request.enableAuthor())
                ? List.of("USER", "AUTHOR")
                : List.of("USER");
        // 查询启用状态的角色记录
        List<SysRole> roles = roleMapper.selectActiveByCodes(roleCodes);
        // 判断角色是否齐全，缺失说明数据库角色初始化异常
        if (roles.size() != roleCodes.size()) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "系统默认角色未初始化");
        }
        // 批量插入用户-角色关联关系
        roles.forEach(role -> authorizationMapper.insertUserRole(user.getId(), role.getId()));
    }

    /**
     * 开通创作者权限
     * @param servletRequest http请求，用于获取当前登录用户
     * @return 更新后的用户VO
     */
    @Transactional
    public CurrentUserVO enableAuthor(HttpServletRequest servletRequest) {
        // 强制校验登录，拿到当前用户
        CurrentUser current = currentUserService.require(servletRequest);
        // 如果已经拥有AUTHOR角色或者创作权限，直接返回，不重复添加
        if (current.hasRole("AUTHOR") || current.hasPermission("resource:create:own")) {
            return toVO(current);
        }
        // 查询AUTHOR角色，查不到抛异常
        SysRole authorRole = roleMapper.selectActiveByCodes(List.of("AUTHOR")).stream()
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.INTERNAL_ERROR,
                        "创作功能暂不可用，请稍后再试"
                ));
        // 插入用户角色关联（存在则不插入，防重复）
        authorizationMapper.insertUserRoleIfAbsent(current.id(), authorRole.getId());
        // 清除request缓存的旧currentUser，强制重新加载最新用户权限上下文
        servletRequest.removeAttribute("currentUser");
        // 重新加载用户信息并封装返回VO
        return toVO(currentUserService.require(servletRequest));
    }

    /**
     * 用户登录逻辑
     * @param request 登录参数（用户名密码）
     * @param servletRequest http请求对象，用来创建session
     * @return 当前用户VO（携带session凭证）
     */
    public CurrentUserVO login(LoginRequest request, HttpServletRequest servletRequest) {
        // 根据用户名查询单个用户
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.username().trim())
                .last("LIMIT 1"));
        // 用户不存在或者密码校验失败，统一提示用户名密码错误（安全，不区分）
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        // 校验账号状态，停用账号禁止登录
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "账号已停用");
        }

        // 如果已有旧session，先销毁，防止多会话残留
        HttpSession existing = servletRequest.getSession(false);
        if (existing != null) {
            existing.invalidate();
        }
        // 创建新session
        HttpSession session = servletRequest.getSession(true);
        // 在session中存入用户id，作为登录凭证
        session.setAttribute(CurrentUserService.SESSION_USER_ID, user.getId());
        // 更新最后登录时间
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        // 加载完整用户上下文并返回VO
        CurrentUser current = currentUserService.require(servletRequest);
        return toVO(current);
    }

    /**
     * 退出登录：销毁session
     * @param request http请求
     */
    public void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    /**
     * 获取当前登录用户信息
     * @param request http请求
     * @return 用户VO
     */
    public CurrentUserVO current(HttpServletRequest request) {
        return toVO(currentUserService.require(request));
    }

    /**
     * 内部转换方法：领域模型CurrentUser → 返回给前端的VO CurrentUserVO
     * @param current 内部用户上下文模型
     * @return 对外VO
     */
    private CurrentUserVO toVO(CurrentUser current) {
        return new CurrentUserVO(
                current.id(),
                current.username(),
                current.nickname(),
                current.email(),
                current.roles(),
                current.permissions()
        );
    }
}
