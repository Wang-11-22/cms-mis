package com.lab.cms.common.util;

/**
 * 密码工具演示：同一明文两次加密得到不同盐与不同哈希，用于验证加盐有效。
 * <p>仅用于本地演示与报告截图，不参与业务。</p>
 */
public class PasswordUtilsDemo {

    public static void main(String[] args) {
        String raw = "123456";

        String salt1 = PasswordUtils.randomSalt();
        String hash1 = PasswordUtils.hash(raw, salt1);

        String salt2 = PasswordUtils.randomSalt();
        String hash2 = PasswordUtils.hash(raw, salt2);

        System.out.println("明文          : " + raw);
        System.out.println("第 1 次 salt  : " + salt1);
        System.out.println("第 1 次 hash  : " + hash1);
        System.out.println("第 2 次 salt  : " + salt2);
        System.out.println("第 2 次 hash  : " + hash2);
        System.out.println("两次 salt 相同: " + salt1.equals(salt2));
        System.out.println("两次 hash 相同: " + hash1.equals(hash2));
        System.out.println("校验正确密码  : " + PasswordUtils.verify(raw, salt1, hash1));
        System.out.println("校验错误密码  : " + PasswordUtils.verify("1234567", salt1, hash1));
    }
}