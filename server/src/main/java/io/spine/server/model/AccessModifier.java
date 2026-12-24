/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

package io.spine.server.model;

import io.spine.core.ContractFor;
import kotlin.Metadata;
import kotlin.jvm.internal.Reflection;
import kotlin.reflect.KClass;
import kotlin.reflect.KVisibility;
import kotlin.reflect.jvm.ReflectJvmMapping;
import org.jetbrains.annotations.Contract;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.string.Diags.backtick;
import static io.spine.util.Exceptions.newIllegalArgumentException;
import static java.lang.reflect.Modifier.isPrivate;
import static java.lang.reflect.Modifier.isProtected;
import static java.lang.reflect.Modifier.isPublic;
import static kotlin.reflect.KVisibility.INTERNAL;

/**
 * The predicate for {@linkplain Modifier access modifiers} of {@linkplain Method methods}.
 */
@SuppressWarnings("WeakerAccess" /* Is made for documentation purposes and future references*/)
public final class AccessModifier implements Predicate<Method> {

    public static final String MODIFIER_PUBLIC = "public";
    public static final String MODIFIER_PRIVATE = "private";
    public static final String MODIFIER_PROTECTED = "protected";
    @SuppressWarnings("DuplicateStringLiteralInspection") // in the generated code.
    public static final String MODIFIER_INTERNAL = "internal";

    public static final AccessModifier PUBLIC =
            onJavaMethod(Modifier::isPublic, MODIFIER_PUBLIC);

    public static final AccessModifier PROTECTED =
            onJavaMethod(Modifier::isProtected, backtick(MODIFIER_PROTECTED));

    public static final AccessModifier PACKAGE_PRIVATE =
            onJavaMethod(AccessModifier::isPackagePrivate, "package-private");

    public static final AccessModifier PRIVATE =
            onJavaMethod(Modifier::isPrivate, backtick(MODIFIER_PRIVATE));

    public static final AccessModifier KOTLIN_INTERNAL =
            new AccessModifier(AccessModifier::isInternal, backtick(MODIFIER_INTERNAL));

    /**
     * A protected method that overrides a method from a superclass.
     *
     * <p>The method must be declared in a parent class.
     *
     * <p>The purpose of this modifier is to allow inheritance for
     * {@linkplain ContractFor contract methods} without discouraging users with warning logs.
     */
    public static final AccessModifier PROTECTED_CONTRACT =
            new AccessModifier(AccessModifier::protectedAndDerived, "`protected` with `@Override`");

    /**
     * The predicate that determines if the method has a matching modifier or not.
     */
    private final Predicate<Method> delegate;

    /**
     * The name of the access modifier.
     *
     * <p>Serves for pretty printing.
     */
    private final String name;

    private AccessModifier(Predicate<Method> delegate, String name) {
        this.delegate = delegate;
        this.name = name;
    }

    @Contract(value = "_, _ -> new", pure = true)
    private static AccessModifier onJavaMethod(IntPredicate flagPredicate, String name) {
        Predicate<Method> predicate = m -> flagPredicate.test(m.getModifiers());
        return new AccessModifier(predicate, name);
    }

    private static boolean protectedAndDerived(Method m) {
        return PROTECTED.test(m) && derivedFromContract(m);
    }

    @SuppressWarnings("MethodWithMultipleLoops")
    private static boolean derivedFromContract(Method method) {
        var cls = method.getDeclaringClass().getSuperclass();
        while (!cls.equals(Object.class)) {
            var methods = cls.getDeclaredMethods();
            for (var m : methods) {
                if (inheritedMethod(method, m)) {
                    validateContract(m, method);
                    return true;
                }
            }
            cls = cls.getSuperclass();
        }
        return false;
    }

    private static void validateContract(Method contract, Method implementation) {
        var annotation = contract.getAnnotation(ContractFor.class);
        if (annotation == null) {
            throw new ModelError(SignatureTexts.contractNotMarked(
                    Methods.reference(implementation), Methods.reference(contract)
            ));
        }
        var target = annotation.handler();
        if (!implementation.isAnnotationPresent(target)) {
            throw new ModelError(SignatureTexts.contractHandlerMismatch(
                    Methods.reference(implementation),
                    Methods.reference(contract),
                    target.getSimpleName()
            ));
        }
    }

    private static boolean isPackagePrivate(int methodModifier) {
        return !(isPublic(methodModifier)
                        || isProtected(methodModifier)
                        || isPrivate(methodModifier));
    }

    /**
     * Obtains the predicate that tells if a Kotlin method is declared {@code internal}
     * or the method is effectively internal because it is declared in an
     * {@code internal} or a {@code private} class.
     *
     * <p>Declaration in a {@code private} class is a special case. We assume that the method
     * is effectively {@code internal} because the class is being used from either an outer
     * Java or Kotlin class, or from the same Kotlin file. Otherwise, being private, it cannot
     * be added to a Bounded Context.
     *
     * <p>A method declared in a Java class is never {@code internal}. Such a class has no
     * {@code kotlin.Metadata} annotation. It is checked first, because Kotlin reflection
     * represents the methods of Java classes as Kotlin functions too.
     */
    private static boolean isInternal(Method m) {
        var declaringClass = m.getDeclaringClass();
        if (!declaringClass.isAnnotationPresent(Metadata.class)) {
            return false;
        }
        var kotlinMethod = ReflectJvmMapping.getKotlinFunction(m);
        if (kotlinMethod == null) {
            return false;
        }
        if (kotlinMethod.getVisibility() == INTERNAL) {
            return true;
        }
        KClass<?> kotlinClass = Reflection.getOrCreateKotlinClass(declaringClass);
        var publicMethod = (kotlinMethod.getVisibility() == KVisibility.PUBLIC);
        var classVisibility = kotlinClass.getVisibility();
        var internalClass = (classVisibility == INTERNAL || classVisibility == KVisibility.PRIVATE);
        return publicMethod && internalClass;
    }

    private static boolean inheritedMethod(Method thisMethod, Method parent) {
        if (!parent.getName().equals(thisMethod.getName())) {
            return false;
        }
        var parentParams = parent.getParameterTypes();
        var childParams = thisMethod.getParameterTypes();
        if (parentParams.length != childParams.length) {
            return false;
        }
        for (var i = 0; i < parentParams.length; i++) {
            var parentParam = parentParams[i];
            var childParam = childParams[i];
            if (!parentParam.isAssignableFrom(childParam)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Obtains the access modifier of the given method.
     *
     * @param method
     *         the method to analyze
     * @return the access modifier of the given method
     */
    static AccessModifier fromMethod(Method method) {
        checkNotNull(method);
        var matchedModifier = Stream
                .of(PRIVATE,
                    PACKAGE_PRIVATE,
                    PROTECTED_CONTRACT,
                    PROTECTED,
                    KOTLIN_INTERNAL,
                    PUBLIC)
                .filter(modifier -> modifier.test(method))
                .findFirst()
                .orElseThrow(() -> newIllegalArgumentException(
                        "Could not determine the access level of the method `%s`.",
                        Methods.reference(method)
                ));
        return matchedModifier;
    }

    /**
     * Checks whether the method is of the modifier determined by {@code this} instance.
     *
     * @param method
     *         the method to check
     * @return {@code true} if the method is declared with the expected modifier,
     *         {@code false} otherwise.
     */
    @Override
    public boolean test(Method method) {
        return delegate.test(method);
    }

    @Override
    public String toString() {
        return name;
    }
}
