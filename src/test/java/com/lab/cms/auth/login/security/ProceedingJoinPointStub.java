package com.lab.cms.auth.login.security;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.reflect.MethodSignature;

import java.lang.reflect.Method;

/**
 * 测试用的 ProceedingJoinPoint 桩：只实现切面实际用到的部分
 * （getSignature().getMethod()、getTarget()、proceed()）。
 * <p>其余方法不参与业务逻辑，调用即抛 UnsupportedOperationException，
 * 以免测试掩盖了对未实现行为的依赖。</p>
 */
class ProceedingJoinPointStub implements ProceedingJoinPoint {

    private final Method method;
    private final Object target;

    /** 是否真正执行了目标方法 */
    boolean proceeded;

    ProceedingJoinPointStub(Method method, Object target) {
        this.method = method;
        this.target = target;
    }

    @Override
    public Object proceed() throws Throwable {
        proceeded = true;
        return method.invoke(target);
    }

    @Override
    public Object getTarget() {
        return target;
    }

    @Override
    public Signature getSignature() {
        return new StubMethodSignature(method, target.getClass());
    }

    // ---------- 以下方法业务逻辑未使用 ----------

    @Override
    public Object proceed(Object[] args) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Object getThis() {
        return target;
    }

    @Override
    public Object[] getArgs() {
        return new Object[0];
    }

    @Override
    public void set$AroundClosure(org.aspectj.runtime.internal.AroundClosure arc) {
        throw new UnsupportedOperationException();
    }

    @Override
    public String toShortString() {
        return method.getName();
    }

    @Override
    public String toLongString() {
        return method.toString();
    }

    @Override
    public String getKind() {
        return METHOD_EXECUTION;
    }

    @Override
    public JoinPoint.StaticPart getStaticPart() {
        return null;
    }

    @Override
    public org.aspectj.lang.reflect.SourceLocation getSourceLocation() {
        return null;
    }

    /**
     * 只提供 getMethod() 与名称。
     */
    private static final class StubMethodSignature implements MethodSignature {

        private final Method method;
        private final Class<?> declaringType;

        StubMethodSignature(Method method, Class<?> declaringType) {
            this.method = method;
            this.declaringType = declaringType;
        }

        @Override
        public Method getMethod() {
            return method;
        }

        @Override
        public Class<?> getReturnType() {
            return method.getReturnType();
        }

        @Override
        public Class<?>[] getParameterTypes() {
            return method.getParameterTypes();
        }

        @Override
        public String[] getParameterNames() {
            return new String[0];
        }

        @Override
        public Class<?>[] getExceptionTypes() {
            return method.getExceptionTypes();
        }

        @Override
        public String getName() {
            return method.getName();
        }

        @Override
        public int getModifiers() {
            return method.getModifiers();
        }

        @Override
        public Class<?> getDeclaringType() {
            return declaringType;
        }

        @Override
        public String getDeclaringTypeName() {
            return declaringType.getName();
        }

        @Override
        public String toShortString() {
            return method.getName() + "()";
        }

        @Override
        public String toLongString() {
            return method.toString();
        }
    }
}
