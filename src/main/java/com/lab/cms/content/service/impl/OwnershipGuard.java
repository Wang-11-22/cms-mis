package com.lab.cms.content.service.impl;

import com.lab.cms.common.BusinessException;
import com.lab.cms.common.ErrorCode;

import java.util.Collection;

/**
 * 横向越权（同角色不同用户之间）的归属校验。
 * <p>与 AOP 权限切面的分工：</p>
 * <ul>
 *   <li>切面校验「有没有 article:edit 这个权限点」——纵向越权；</li>
 *   <li>本类校验「这条文章是不是你的」——横向越权。</li>
 * </ul>
 * <p>两者缺一不可：编辑角色都有 article:edit，若不校验归属，
 * 任何一个编辑都能改别人写的文章。</p>
 *
 * <p>为什么抽成独立类：越权判定是整个安全模型中最需要被测试覆盖的部分，
 * 而 {@code ArticleServiceImpl} 依赖多个 Mapper，测试成本高。
 * 把判定抽成不依赖 IO 的纯逻辑后可以穷举各种组合。</p>
 */
final class OwnershipGuard {

    /** 拥有跨作者操作权限的角色 */
    static final String ADMIN_ROLE = "ADMIN";

    private OwnershipGuard() {
    }

    /**
     * 校验操作人是否有权修改目标资源。
     *
     * @param resourceOwnerId 资源所有者 ID
     * @param operatorId      操作人 ID
     * @param operatorRoles   操作人的角色编码集合
     * @throws BusinessException 未登录抛 401；既非本人又非管理员抛 403
     */
    static void ensureCanModify(Long resourceOwnerId, Long operatorId, Collection<String> operatorRoles) {
        if (operatorId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (operatorId.equals(resourceOwnerId)) {
            return;
        }
        if (isAdmin(operatorRoles)) {
            return;
        }
        throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己创建的内容");
    }

    /**
     * 判断角色集合中是否含管理员。
     * <p>用 null 安全的方式遍历：角色查询失败返回空集合时按非管理员处理，
     * 宁可多拦一次也不能放过。</p>
     */
    static boolean isAdmin(Collection<String> roles) {
        if (roles == null || roles.isEmpty()) {
            return false;
        }
        for (String role : roles) {
            if (ADMIN_ROLE.equals(role)) {
                return true;
            }
        }
        return false;
    }
}
