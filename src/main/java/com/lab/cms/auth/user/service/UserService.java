package com.lab.cms.auth.user.service;

import com.lab.cms.auth.user.dto.ResetPasswordDTO;
import com.lab.cms.auth.user.dto.UserCreateDTO;
import com.lab.cms.auth.user.dto.UserQueryDTO;
import com.lab.cms.auth.user.dto.UserUpdateDTO;
import com.lab.cms.auth.user.vo.UserVO;
import com.lab.cms.common.PageResult;

/**
 * 用户管理业务接口。
 */
public interface UserService {

    /** 分页查询 */
    PageResult<UserVO> page(UserQueryDTO query);

    /** 查询详情 */
    UserVO detail(Long id);

    /** 新增用户，返回主键 */
    Long create(UserCreateDTO dto);

    /** 编辑用户（姓名、邮箱、手机） */
    void update(Long id, UserUpdateDTO dto);

    /** 启用 / 禁用 */
    void changeStatus(Long id, Integer status);

    /** 重置密码 */
    void resetPassword(Long id, ResetPasswordDTO dto);

    /** 逻辑删除用户：@TableLogic 下 deleteById 实际是 UPDATE deleted = 1，数据行保留 */
    void delete(Long id);
}