package com.lab.cms.auth.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.cms.auth.entity.SysUser;
import com.lab.cms.auth.mapper.SysUserMapper;
import com.lab.cms.auth.user.dto.ResetPasswordDTO;
import com.lab.cms.auth.user.dto.UserCreateDTO;
import com.lab.cms.auth.user.dto.UserQueryDTO;
import com.lab.cms.auth.user.dto.UserUpdateDTO;
import com.lab.cms.auth.user.service.UserService;
import com.lab.cms.auth.user.vo.UserVO;
import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;
import com.lab.cms.common.PageResult;
import com.lab.cms.common.util.PasswordUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户管理业务实现。
 */
@Service
public class UserServiceImpl implements UserService {

    private final SysUserMapper userMapper;

    public UserServiceImpl(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public PageResult<UserVO> page(UserQueryDTO query) {
        // 分页参数兜底：前端不传或传空时给默认值，避免 new Page(null, null) 触发 500
        long current = query.getPage() == null ? 1L : query.getPage();
        long size = query.getSize() == null ? 10L : query.getSize();
        // 关键字用 and(...or...) 包起来，避免和 status 条件组合时优先级出错
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            // 用户名或姓名任意一个包含关键字即可；括号保证 OR 只作用于这两个 like
            wrapper.and(w -> w.like(SysUser::getUsername, kw).or().like(SysUser::getRealName, kw));
        }
        // 状态是可选条件（0 禁用 / 1 启用）：不传就不加，避免把“全部”误过滤成某一种状态
        if (query.getStatus() != null) {
            wrapper.eq(SysUser::getStatus, query.getStatus());
        }
        // 按 id 倒序而不是时间：id 唯一，分页不会重复或漏行
        wrapper.orderByDesc(SysUser::getId);

        // 真正执行查询：条件由 wrapper 提供，分页插件自动追加 LIMIT 和 COUNT
        Page<SysUser> page = userMapper.selectPage(new Page<>(current, size), wrapper);
        // 实体转 VO：password、salt 不返回给前端
        List<UserVO> records = page.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        // 总条数、当前页、每页条数一起返回，前端分页组件直接使用
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public UserVO detail(Long id) {
        return toVO(getExisting(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(UserCreateDTO dto) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (exists != null && exists > 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "用户名已存在：" + dto.getUsername());
        }

        // 先查重再插入：唯一索引是最后一道防线，这里提前给出可读的提示
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        // 每个用户独立随机盐：相同密码也会得到不同密文，防止彩虹表
        String salt = PasswordUtils.randomSalt();
        user.setSalt(salt);
        user.setPassword(PasswordUtils.hash(dto.getPassword(), salt));
        user.setRealName(dto.getRealName());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        userMapper.insert(user);
        return user.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    /** 只改资料字段（姓名/邮箱/手机号）；密码、状态走单独接口，避免误改 */
    public void update(Long id, UserUpdateDTO dto) {
        SysUser user = getExisting(id);
        user.setRealName(dto.getRealName());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        userMapper.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    /** 启用/禁用：只改 status，不删行，保留文章作者、日志操作人的关联 */
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "状态只能是 0 或 1");
        }
        SysUser user = getExisting(id);
        user.setStatus(status);
        userMapper.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id, ResetPasswordDTO dto) {
        SysUser user = getExisting(id);
        // 重置密码同时换盐：旧密文立即失效，管理员也看不到原密码
        String salt = PasswordUtils.randomSalt();
        user.setSalt(salt);
        user.setPassword(PasswordUtils.hash(dto.getNewPassword(), salt));
        userMapper.updateById(user);
    }

    /**
     * 逻辑删除：@TableLogic 会把 deleteById 改写成 UPDATE sys_user SET deleted = 1。
     * <p>数据行保留，文章作者、审核记录、操作日志的关联不断；查询自动追加 deleted = 0。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        SysUser user = getExisting(id);
        // admin 是兜底账号，禁止删除，避免把自己锁在系统外
        if ("admin".equals(user.getUsername())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "系统管理员账号不可删除");
        }
        // 用 id 作为删除标记，避免同一用户名多次删除时撞 (username, deleted) 唯一索引
        userMapper.logicDeleteById(id);
    }

    /** 统一的存在性校验：查不到直接 404，避免各方法重复判空 */
    private SysUser getExisting(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在：" + id);
        }
        return user;
    }

    /** 转 VO 时只带可展示字段，password/salt 永远不返回给前端 */
    private UserVO toVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setStatus(user.getStatus());
        vo.setLastLoginTime(user.getLastLoginTime());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }
}