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

package io.spine.server.security

import io.spine.code.java.PackageName
import io.spine.server.Server
import io.spine.server.model.sourceName
import io.spine.server.security.CallerProvider.previousCallerClass
import io.spine.system.server.SystemContext
import java.lang.StackWalker.Option.RETAIN_CLASS_REFERENCE
import java.lang.StackWalker.StackFrame
import java.util.stream.Stream

/**
 * Controls which class is allowed to call a method.
 */
public object Security {

    private const val TESTING_SERVER_PACKAGE = "io.spine.testing.server"

    /**
     * Throws [SecurityException] if the calling class does not belong to
     * the Spine Event Engine framework or its testing utilities.
     */
    @JvmStatic
    public fun allowOnlyFrameworkServer() {
        val callingClass = previousCallerClass()
        if (!belongsToServer(callingClass)) {
            throw notAllowedCaller(callingClass)
        }
    }

    /**
     * Tells if the calling class belongs to the server packages for which a call is permitted.
     *
     * The allowed packages are:
     *  1. [io.spine.server]
     *  2. [io.spine.system.server]
     *  3. [io.spine.testing.server][Security.TESTING_SERVER_PACKAGE]
     *
     * @param callingClass The class to check.
     * @return `true` if the class is allowed to make a call, `false` otherwise.
     */
    private fun belongsToServer(callingClass: Class<*>): Boolean {
        val serverPackage = PackageName.of(Server::class.java)
        val systemServerPackage = PackageName.of(
            SystemContext::class.java
        )
        val callingClassName = callingClass.name
        val result =
            callingClassName.startsWith(serverPackage.value())
                    || callingClassName.startsWith(systemServerPackage.value())
                    || callingClassName.startsWith(TESTING_SERVER_PACKAGE)
        return result
    }

    private fun notAllowedCaller(callingClass: Class<*>): SecurityException =
        throw SecurityException(
            "The class `${callingClass.sourceName()}` is not allowed to make this call."
        )
}

/**
 * Provides information about the class calling a method.
 */
private object CallerProvider {

    private val stackWalker: StackWalker = StackWalker.getInstance(RETAIN_CLASS_REFERENCE)

    /**
     * Obtains the class preceding in the call chain the class that calls
     * the method from which this method is being called.
     */
    fun previousCallerClass(): Class<*> {
        return stackWalker.walk { frames ->
            frames.findCallerClass(3)
        }
    }

    private fun Stream<StackFrame>.findCallerClass(skipCount: Long) =
        skip(skipCount)
            .filter { frame -> frame.declaringClass != CallerProvider::class.java }
            .filter { frame -> frame.toStackTraceElement().moduleName != "java.base" }
            .findFirst()
            .map { frame -> frame.declaringClass }
            .get() // We're safe because the stacktrace will be deeper than 3.
}
