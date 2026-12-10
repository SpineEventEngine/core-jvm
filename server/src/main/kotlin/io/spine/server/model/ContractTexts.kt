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

/*
 * The texts of the errors in receptors that override methods of superclasses.
 *
 * Like the texts in `SignatureTexts.kt`, the functions take plain strings, so that the runtime
 * and the checks at compile time report the same problems with the same texts.
 */
@file:JvmName("ContractTexts")

package io.spine.server.model

/**
 * Tells that a receptor overrides a method of a superclass which is not marked
 * with [ContractFor][io.spine.core.ContractFor].
 *
 * @param method The receptor, as [java.lang.reflect.Method.toString] prints it.
 * @param contract The overridden method, as [java.lang.reflect.Method.toString] prints it.
 */
public fun contractNotMarked(method: String, contract: String): String =
    "Handler method `$method` overrides `$contract` which is not marked with `@ContractFor`."

/**
 * Tells that a receptor overrides a contract method, but is not marked with the annotation
 * which the contract requires.
 *
 * @param method The receptor, as [java.lang.reflect.Method.toString] prints it.
 * @param contract The contract method, as [java.lang.reflect.Method.toString] prints it.
 * @param annotation The simple name of the annotation the contract requires, such as `React`.
 */
public fun contractHandlerMismatch(method: String, contract: String, annotation: String): String =
    "Handler method `$method` overrides the contract `$contract`" +
            " but is not marked with `@$annotation`."
