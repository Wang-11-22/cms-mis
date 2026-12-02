package com.lab.cms.common.constant;

/**
 * 密码强度策略：8-32 位，且必须同时包含字母、数字与符号。
 * <p>三个 DTO 的 {@code @Pattern} 共用同一常量，避免各处规则不一致。</p>
 */
public final class PasswordPolicy {

    /** 至少 1 个字母、1 个数字、1 个非字母数字字符，长度 8-32 */
    public static final String REGEXP = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,32}$";

    public static final String MESSAGE = "密码需 8-32 位，且同时包含字母、数字和符号";

    private PasswordPolicy() {
    }
}