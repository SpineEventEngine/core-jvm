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
 * Composes the texts of receptor errors from the reflected methods.
 */
@file:JvmName("ReceptorDiagnostics")

package io.spine.server.model

import io.spine.base.CommandMessage
import io.spine.base.EntityState
import io.spine.base.RejectionMessage
import io.spine.core.Where
import io.spine.type.sourceName
import java.lang.reflect.Method

/**
 * Tells that the given receptors of a class receive the same messages.
 *
 * The text tells commands, entity states, and rejections from other events. For a rejection,
 * it also tells whether the receptors take the rejected command. For an event, it tells whether
 * the receptors filter it. The receptors are listed by their short references in alphabetical
 * order, so that the list does not depend on the order in which reflection gives the methods.
 *
 * @param cls The class which declares the receptors.
 * @param receptors The receptors with the same dispatch key.
 * @param annotation The annotation of the receptors.
 * @throws IllegalArgumentException If there are fewer than two receptors.
 */
internal fun duplicateReceptors(
    cls: Class<*>,
    receptors: Collection<Receptor<*, *, *>>,
    annotation: Class<out Annotation>
): String {
    require(receptors.size > 1) { "There must be at least two duplicate receptors." }
    val methods = receptors.map { it.rawMethod() }
        .sortedBy { it.shortReference() }
    val references = methods.map { it.shortReference() }
    val className = cls.sourceName()
    val annotationName = annotation.simpleName
    val message = methods.first().messageType()
    val state = methods.firstOrNull { it.messageType().isA<EntityState<*>>() }
    val command = receptors.first().key().originClass()
    val where = ArgumentFilter.filterAnnotationOf(methods.first())
    return when {
        message.isA<CommandMessage>() -> duplicateCommandReceptors(
            cls = className,
            annotation = annotationName,
            command = message.simpleName,
            methods = references
        )
        state != null -> duplicateStateSubscribers(
            cls = className, state = state.messageType().simpleName, methods = references
        )
        command != null -> duplicateRejectionCommandReceptors(
            cls = className,
            annotation = annotationName,
            rejection = message.simpleName,
            command = command.simpleName,
            methods = references
        )
        where != null -> duplicateFilterValues(
            cls = className,
            annotation = annotationName,
            event = message.simpleName,
            field = where.field,
            methods = methods.associate { it.shortReference() to it.filterValue() }
        )
        message.isA<RejectionMessage>() -> duplicateRejectionReceptors(
            cls = className,
            annotation = annotationName,
            rejection = message.simpleName,
            methods = references
        )
        else -> duplicateEventReceptors(
            cls = className,
            annotation = annotationName,
            event = message.simpleName,
            methods = references
        )
    }
}

/**
 * Tells that the given command receptor filters its command with the given `@Where`.
 *
 * @param method The command receptor.
 * @param where The filter of the receptor.
 * @param annotation The annotation of the receptor.
 */
internal fun filteredCommandReceptor(
    method: Method,
    where: Where,
    annotation: Class<out Annotation>
): String = filteredCommandReceptor(
    cls = method.declaringClass.sourceName(),
    annotation = annotation.simpleName,
    command = method.messageType().simpleName,
    method = method.shortReference(),
    field = where.field,
    value = where.equals
)

/**
 * Tells that the given subscriber to an entity state filters the state
 * with the given `@Where`.
 *
 * @param method The subscriber.
 * @param where The filter of the subscriber.
 */
internal fun filteredStateSubscriber(method: Method, where: Where): String =
    filteredStateSubscriber(
        cls = method.declaringClass.sourceName(),
        state = method.messageType().simpleName,
        method = method.shortReference(),
        field = where.field,
        value = where.equals
    )

private inline fun <reified T> Class<*>.isA(): Boolean = T::class.java.isAssignableFrom(this)

private fun Method.messageType(): Class<*> = parameterTypes[0]

/**
 * Obtains the value of the `@Where` filter of this method, as it is written.
 *
 * The receptors with the same filtered dispatch key all have the filter.
 */
private fun Method.filterValue(): String =
    checkNotNull(ArgumentFilter.filterAnnotationOf(this)) {
        "The method `${shortReference()}` has no `@Where` filter."
    }.equals
