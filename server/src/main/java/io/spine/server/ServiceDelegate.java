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

package io.spine.server;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableSortedSet;
import com.google.common.collect.Ordering;
import com.google.protobuf.Message;
import io.grpc.BindableService;
import io.grpc.stub.StreamObserver;
import io.spine.base.Error;
import io.spine.base.Errors;
import io.spine.base.EventMessage;
import io.spine.base.Identifier;
import io.spine.core.BoundedContextName;
import io.spine.core.ErrorCase;
import io.spine.core.Origin;
import io.spine.core.TenantId;
import io.spine.logging.WithLogging;
import io.spine.server.app.ApplicationLog;
import io.spine.server.app.RefusedRequest;
import io.spine.server.app.TenantGate;
import io.spine.server.app.UnsupportedRequestRejected;
import io.spine.server.stand.InvalidRequestException;
import io.spine.server.stand.ReadSideFilters;
import io.spine.server.stand.UnsupportedRequestException;
import io.spine.server.transport.Statuses;
import io.spine.type.TypeName;
import io.spine.type.TypeUrl;
import io.spine.type.UnknownTypeException;
import io.spine.validation.Validate;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableSortedSet.toImmutableSortedSet;
import static io.spine.core.ErrorCase.INTERNAL_ERROR;
import static io.spine.core.ErrorCase.INVALID_REQUEST;
import static io.spine.core.ErrorCase.TENANT_ERROR;
import static io.spine.core.ErrorCase.UNSUPPORTED_REQUEST;
import static io.spine.logging.Level.WARNING;
import static io.spine.protobuf.Messages.isNotDefault;
import static io.spine.string.Diags.toEnumerationBackticked;
import static io.spine.system.server.WriteSideFunction.delegatingTo;
import static io.spine.type.MessageExtsKt.isInternal;
import static io.spine.type.ProtoTexts.shortDebugString;
import static java.lang.String.format;

/**
 * An abstract base for classes implementing server-side services.
 *
 * <p>This class implements a {@linkplain #serve(Object, StreamObserver, Object) common way}
 * in which services work. Initially, each request is checked not to be for an unpublished part
 * of the domain language. Then, a service attempts to find a bounded context of the application
 * that would handle the request. If one bounded context serves all the types of the messages
 * enclosed into the request, the tenant of the request is checked, and the request
 * is {@linkplain #serve(BoundedContext, Object, StreamObserver, Object) dispatched} to
 * the bounded context. Otherwise, the service
 * {@linkplain #serveNoContext(Object, StreamObserver, Object) handles} the request on its own.
 *
 * <p>The tenant of a request to a bounded context is checked in two ways:
 *
 * <ul>
 *     <li>a request to a multi-tenant context must have a tenant, and a request to
 *         a single-tenant context must have none, unless the context checks this
 *         on its own;
 *     <li>the tenant of a request to a multi-tenant context must be registered in
 *         the {@linkplain Application#tenantIndex() tenant index} of the application.
 * </ul>
 *
 * <p>The client receives only the {@linkplain ErrorCase kind} of a problem with the request:
 *
 * <ul>
 *     <li>{@link ErrorCase#UNSUPPORTED_REQUEST UNSUPPORTED_REQUEST} for a request of a type
 *         internal to the server, unknown to it, or not served by any bounded context;
 *     <li>{@link ErrorCase#INVALID_REQUEST INVALID_REQUEST} for a request whose type cannot
 *         be read;
 *     <li>{@link ErrorCase#TENANT_ERROR TENANT_ERROR} for a request whose tenant does not fit
 *         the bounded context, or is not registered in the application;
 *     <li>the error case chosen by a bounded context that {@linkplain #reject rejects}
 *         the request;
 *     <li>{@link ErrorCase#INTERNAL_ERROR INTERNAL_ERROR} for an unexpected failure.
 * </ul>
 *
 * <p>A problem with a request that a bounded context serves is recorded as an event of
 * the System context of that bounded context. A request refused before it reaches
 * a bounded context, such as a request of an unregistered tenant, or a request that no
 * bounded context serves, is written to the {@linkplain Application#log() log} of
 * the application.
 *
 * @param <T>
 *         the type of the request handled by the service
 * @param <R>
 *         the type of the response the service sends to the client
 * @implNote A service implementation is arranged using delegation because service classes
 *         have to extend abstract base classes generated by gRPC. Since we don't have multiple
 *         inheritance in Java, we use the delegation.
 */
@SuppressWarnings("ClassWithTooManyMethods") // Heavy-duty abstract base for service impl.
abstract class ServiceDelegate<T, R> implements WithLogging {

    private final BindableService service;
    private final TypeDictionary types;
    private final Application application;
    private final TenantGate gate;

    /**
     * Creates a new instance with the reference to the parent service, the types it serves,
     * and the application whose bounded contexts serve them.
     */
    ServiceDelegate(BindableService service, TypeDictionary types, Application application) {
        this.service = checkNotNull(service);
        this.types = checkNotNull(types);
        this.application = checkNotNull(application);
        this.gate = new TenantGate(application, serviceName());
    }

    /**
     * Handles the posted request.
     *
     * <p>A {@code null} request, which a Java caller of the service may pass, is refused as
     * an invalid one, since its type cannot be read.
     */
    final void serve(@Nullable T request, StreamObserver<R> observer, @Nullable Object params) {
        ImmutableList<TypeUrl> types;
        TypeUrl internal = null;
        try {
            types = enclosedMessageTypes(request);
            for (var type : types) {
                if (isInternal(type.getMessageClass())) {
                    internal = type;
                    break;
                }
            }
        } catch (UnknownTypeException e) {
            refuse(request, UNSUPPORTED_REQUEST, observer,
                   format("%s The ID of the request: `%s`.",
                          e.getMessage(), Identifier.toString(idOf(request))));
            return;
        } catch (RuntimeException e) {
            refuse(request, INVALID_REQUEST, observer,
                   format("The type of the request cannot be read: %s", e.getMessage()));
            return;
        }
        if (internal != null) {
            refuseUnsupported(request, observer, format("The type `%s` is internal.", internal));
            return;
        }
        var context = soleContextOf(types);
        if (context.isPresent()) {
            serveIn(context.get(), request, observer, params);
        } else {
            serveWithoutContext(request, observer, params);
        }
    }

    /**
     * Obtains the types of the messages enclosed into the request.
     *
     * <p>For a command, for example, it would be the type of the command message.
     * The returned types would be used for finding a bounded context to which the enclosed
     * messages belong.
     */
    protected abstract ImmutableList<TypeUrl> enclosedMessageTypes(T request);

    /**
     * Obtains the tenant of the request.
     *
     * <p>The events that record the problems with the request are posted for this tenant.
     */
    protected abstract TenantId tenantOf(T request);

    /**
     * Wraps the request into the message that describes it in
     * the {@linkplain Application#log() log} of the application.
     */
    protected abstract RefusedRequest refusedRequest(T request);

    /**
     * Obtains the ID of the request.
     *
     * <p>Names the request in the log of the application when the request cannot be written
     * there whole, because its type is unknown to the server.
     */
    protected abstract Message idOf(T request);

    /**
     * Creates the event that records a request that has no tenant, while the bounded context
     * that serves it is multi-tenant.
     *
     * @return the event, or {@code null} if the bounded context checks the tenant of such
     *         requests on its own, so that the request is passed to it
     */
    protected abstract @Nullable EventMessage tenantNotSpecified(T request);

    /**
     * Creates the event that records a request that has a tenant, while the bounded context
     * that serves it is single-tenant.
     *
     * @param request
     *         the request
     * @param tenant
     *         the tenant of the request
     * @return the event, or {@code null} if the bounded context checks the tenant of such
     *         requests on its own, so that the request is passed to it
     */
    protected abstract @Nullable EventMessage tenantNotExpected(T request, TenantId tenant);

    /**
     * Creates the event that records an unexpected failure to serve the request.
     *
     * @param request
     *         the request that failed
     * @param error
     *         the error that stopped the request
     */
    protected abstract EventMessage failureEvent(T request, Error error);

    /**
     * Obtains the origin of the events that record the problems with the request.
     *
     * <p>By default, the System context is the origin. An origin that cannot be obtained, or
     * fails validation, is replaced with the default one, so that the event is not refused.
     */
    protected Origin originOf(T request) {
        return Origin.getDefaultInstance();
    }

    /**
     * Handles the request by passing it to the corresponding feature of
     * the specified bounded context.
     *
     * <p>Implementations {@linkplain #reject reject} a request that the bounded context
     * does not accept. An exception thrown by this method is recorded as
     * an {@linkplain #failureEvent unexpected failure}.
     *
     * @param context
     *         the bounded context which would serve the request
     * @param request
     *         the request to serve
     * @param observer
     *         the observer for obtaining results
     * @param params
     *         optional implementation-dependent parameters, or {@code null} if the service
     *         implementation does not need additional parameters
     */
    protected abstract void serve(BoundedContext context,
                                  T request,
                                  StreamObserver<R> observer,
                                  @Nullable Object params);

    /**
     * Handles the case when no single bounded context serves all the types of the messages
     * enclosed into the request.
     *
     * <p>This is the case when no bounded context serves a type, or the types are served by
     * different bounded contexts.
     *
     * <p>Implementations may {@linkplain #refuseNotServed refuse} the request, and should
     * {@linkplain #admittedToAll check} the tenant of a request that they serve.
     * {@link InvalidRequestException} and {@link UnsupportedRequestException} thrown by this
     * method are answered with their error case, any other exception with
     * {@link ErrorCase#INTERNAL_ERROR}.
     */
    protected abstract void serveNoContext(T request,
                                           StreamObserver<R> observer,
                                           @Nullable Object params);

    /**
     * Sends the error of the given kind to the client.
     *
     * <p>By default, fails the call with {@linkplain Statuses#failure(ErrorCase) a status}
     * that carries the error case.
     *
     * <p>The request is {@code null} if a Java caller of the service passed {@code null}.
     */
    protected void respondWithError(@Nullable T request,
                                    ErrorCase errorCase,
                                    StreamObserver<R> observer) {
        observer.onError(Statuses.failure(errorCase));
    }

    /**
     * Rejects the request that the given bounded context does not accept.
     *
     * <p>Records the given event in the System context of the bounded context, and answers
     * with the given error case.
     */
    protected final void reject(BoundedContext context,
                                T request,
                                EventMessage event,
                                ErrorCase errorCase,
                                StreamObserver<R> observer) {
        logger().atWarning().log(() -> format(
                "`%s` rejected a request with `%s`: `%s` %s.",
                serviceName(), errorCase, TypeName.of(event).simpleName(),
                shortDebugString(event)));
        record(context, request, event);
        respondWithError(request, errorCase, observer);
    }

    /**
     * Refuses the request that no bounded context serves.
     *
     * <p>Answers with {@link ErrorCase#UNSUPPORTED_REQUEST UNSUPPORTED_REQUEST}, and writes
     * the request to the log of the application.
     */
    protected final void refuseNotServed(T request, StreamObserver<R> observer) {
        var types = enclosedMessageTypes(request);
        if (types.size() == 1) {
            refuseNotServed(request, types.get(0), observer);
            return;
        }
        var enumeration = types.stream()
                               .collect(toEnumerationBackticked());
        refuseUnsupported(request, observer,
                          format("No bounded context serves the types %s.", enumeration));
    }

    /**
     * Refuses the request with the message of the given type, which no bounded context serves.
     *
     * <p>Answers with {@link ErrorCase#UNSUPPORTED_REQUEST UNSUPPORTED_REQUEST}, and writes
     * the request to the log of the application.
     */
    protected final void refuseNotServed(T request, TypeUrl type, StreamObserver<R> observer) {
        refuseUnsupported(request, observer,
                          format("No bounded context serves the type `%s`.", type));
    }

    private void serveIn(BoundedContext context,
                         T request,
                         StreamObserver<R> observer,
                         @Nullable Object params) {
        if (!admitted(context, request, observer)) {
            return;
        }
        try {
            serve(context, request, observer, params);
        } catch (RuntimeException e) {
            fail(context, request, e, observer);
        }
    }

    /**
     * Answers the request that the given bounded context failed to serve with
     * {@link ErrorCase#INTERNAL_ERROR INTERNAL_ERROR}.
     *
     * <p>Records the {@linkplain #failureEvent unexpected failure} in the System context of
     * the bounded context.
     */
    protected final void fail(BoundedContext context,
                              T request,
                              RuntimeException error,
                              StreamObserver<R> observer) {
        logger().atError().withCause(error).log(() -> format(
                "`%s` failed to serve a request in the bounded context `%s`.",
                serviceName(), context.name().getValue()));
        var event = failureEvent(request, Errors.fromThrowable(error));
        record(context, request, event);
        respondWithError(request, INTERNAL_ERROR, observer);
    }

    private void serveWithoutContext(T request,
                                     StreamObserver<R> observer,
                                     @Nullable Object params) {
        try {
            serveNoContext(request, observer, params);
        } catch (InvalidRequestException e) {
            refuse(request, INVALID_REQUEST, observer, e.getMessage());
        } catch (UnsupportedRequestException e) {
            refuseUnsupported(request, observer, e.getMessage());
        } catch (RuntimeException e) {
            logger().atError().withCause(e).log(() -> format(
                    "`%s` failed to serve a request in all bounded contexts.", serviceName()));
            respondWithError(request, INTERNAL_ERROR, observer);
        }
    }

    /**
     * Checks the tenant of the request to the given bounded context.
     *
     * <p>Answers a request that does not pass with the error case of the problem.
     *
     * @return {@code true} if the request may be served
     */
    protected final boolean admitted(BoundedContext context,
                                     T request,
                                     StreamObserver<R> observer) {
        var tenant = tenantOf(request);
        var specified = isNotDefault(tenant);
        if (context.isMultiTenant() != specified) {
            var misfit = misfitOf(request);
            if (misfit == null) {
                return true;
            }
            reject(context, request, misfit, TENANT_ERROR, observer);
            return false;
        }
        return !specified || registered(tenant, context.name(), request, observer);
    }

    /**
     * Obtains the bounded contexts of the application whose tenancy fits the request.
     *
     * <p>A request with a tenant fits the multi-tenant contexts, and a request without one
     * fits the single-tenant contexts.
     */
    protected final ImmutableSortedSet<BoundedContext> fittingContexts(T request) {
        var specified = isNotDefault(tenantOf(request));
        return application.contexts()
                          .stream()
                          .filter(context -> context.isMultiTenant() == specified)
                          .collect(toImmutableSortedSet(Ordering.natural()));
    }

    /**
     * Refuses the request whose tenancy fits no bounded context of the application.
     *
     * <p>The first context of the application, in the natural order, records the request
     * as one that does not fit it, and the request is answered with
     * {@link ErrorCase#TENANT_ERROR TENANT_ERROR}. An application always has a context.
     *
     * <p>A caller that knows which contexts serve the request checks the tenant in them
     * first, with {@link #admitted(BoundedContext, Object, StreamObserver) admitted()}.
     * A context that does not fit then records the refusal itself, and this method is not
     * called.
     *
     * @throws IllegalStateException
     *         if this delegate passes such requests to the contexts instead of recording them
     * @see #fittingContexts(Object)
     */
    protected final void refuseMisfit(T request, StreamObserver<R> observer) {
        var misfit = misfitOf(request);
        if (misfit == null) {
            throw new IllegalStateException(format(
                    "`%s` does not record the requests that do not fit a bounded context.",
                    serviceName()));
        }
        var first = ImmutableSortedSet.copyOf(application.contexts())
                                      .first();
        reject(first, request, misfit, TENANT_ERROR, observer);
    }

    /**
     * Creates the event that records the request whose tenancy does not fit
     * a bounded context.
     *
     * @return the event, or {@code null} if the bounded context checks the tenant of such
     *         requests on its own
     */
    private @Nullable EventMessage misfitOf(T request) {
        var tenant = tenantOf(request);
        return isNotDefault(tenant)
               ? tenantNotExpected(request, tenant)
               : tenantNotSpecified(request);
    }

    /**
     * Checks the tenant of a request that no single bounded context serves.
     *
     * <p>A request with a tenant is admitted only if the tenant is registered in
     * the application. If the application has no multi-tenant bounded contexts, the tenant
     * is not checked.
     *
     * <p>Answers a request that does not pass with the error case of the problem.
     *
     * @return {@code true} if the request may be served
     */
    protected final boolean admittedToAll(T request, StreamObserver<R> observer) {
        var tenant = tenantOf(request);
        if (!isNotDefault(tenant)) {
            return true;
        }
        var multiTenant = application.contexts()
                                     .stream()
                                     .anyMatch(BoundedContext::isMultiTenant);
        return !multiTenant || registered(tenant, null, request, observer);
    }

    /**
     * Checks that the given tenant of the request is registered in the application.
     *
     * <p>Answers a request that does not pass with the error case of the problem.
     *
     * @param context
     *         the name of the bounded context that serves the request, or {@code null}
     *         if every context of the application serves it
     * @return {@code true} if the tenant is registered
     */
    private boolean registered(TenantId tenant,
                               @Nullable BoundedContextName context,
                               T request,
                               StreamObserver<R> observer) {
        var errorCase = gate.check(tenant, context, () -> refusedRequest(request));
        if (errorCase == null) {
            return true;
        }
        respondWithError(request, errorCase, observer);
        return false;
    }

    /**
     * Refuses the request with the given error case without recording anything in
     * the bounded contexts.
     *
     * <p>Writes the reason of the refusal to the log of the application as text. This is
     * for a request that cannot be written there whole: its type cannot be read, or is
     * unknown to the server, or the request fails validation before it reaches a bounded
     * context.
     */
    protected final void refuse(@Nullable T request,
                                ErrorCase errorCase,
                                StreamObserver<R> observer,
                                @Nullable String reason) {
        log().log(WARNING, () -> explanation(errorCase, reason));
        respondWithError(request, errorCase, observer);
    }

    /**
     * Refuses the request of a type that the server knows, but neither a bounded context
     * nor the application serves.
     *
     * <p>Answers with {@link ErrorCase#UNSUPPORTED_REQUEST UNSUPPORTED_REQUEST}, and writes
     * the event that describes the request, with the reason of the refusal, to the log of
     * the application.
     */
    protected final void refuseUnsupported(T request,
                                           StreamObserver<R> observer,
                                           String reason) {
        log().logEvent(WARNING,
                       () -> unsupported(request, explanation(UNSUPPORTED_REQUEST, reason)));
        respondWithError(request, UNSUPPORTED_REQUEST, observer);
    }

    /**
     * Explains why the service refused a request with the given error case.
     */
    private String explanation(ErrorCase errorCase, @Nullable String reason) {
        var refusal = format("`%s` refused the request with `%s`.", serviceName(), errorCase);
        return reason == null ? refusal : refusal + ' ' + reason;
    }

    /**
     * Creates the event that describes the request that no bounded context serves.
     *
     * @param request
     *         the refused request
     * @param reason
     *         why the request was refused
     */
    private UnsupportedRequestRejected unsupported(T request, String reason) {
        return UnsupportedRequestRejected.newBuilder()
                .setRequest(refusedRequest(request))
                .setReason(reason)
                .build();
    }

    /**
     * Obtains the log of the application.
     */
    private ApplicationLog log() {
        return application.log();
    }

    /**
     * Posts the given event to the System context of the given bounded context,
     * for the tenant of the request.
     *
     * <p>A failure to post is logged, and does not change the answer to the client.
     */
    private void record(BoundedContext context, T request, EventMessage event) {
        try {
            var writeSide = context.systemClient().writeSide();
            delegatingTo(writeSide).get(tenantOf(request))
                                   .postEvent(event, validOriginOf(request));
        } catch (RuntimeException e) {
            logger().atError().withCause(e).log(() -> format(
                    "Unable to record `%s` in the bounded context `%s`.",
                    TypeName.of(event).simpleName(), context.name().getValue()));
        }
    }

    /**
     * Obtains the {@linkplain #originOf origin} of the request, or the default one if
     * the origin cannot be obtained or fails validation.
     */
    private Origin validOriginOf(T request) {
        try {
            var origin = originOf(request);
            return Validate.violationsOf(origin).isEmpty()
                   ? origin
                   : Origin.getDefaultInstance();
        } catch (RuntimeException e) {
            return Origin.getDefaultInstance();
        }
    }

    /**
     * Finds a bounded context to which the given type belongs.
     */
    protected final Optional<BoundedContext> find(TypeUrl type) {
        return types.find(type);
    }

    /**
     * Finds the bounded context that serves all the given types.
     *
     * @return the context, or {@code Optional.empty()} if there are no types, a type is not
     *         served, or the types are served by different contexts
     */
    private Optional<BoundedContext> soleContextOf(ImmutableList<TypeUrl> types) {
        BoundedContext result = null;
        for (var type : types) {
            var context = find(type);
            if (context.isEmpty() || (result != null && !result.equals(context.get()))) {
                return Optional.empty();
            }
            result = context.get();
        }
        return Optional.ofNullable(result);
    }

    /**
     * Obtains the simple class name of the associated service for diagnostic messages.
     */
    private String serviceName() {
        var result = service.getClass().getSimpleName();
        return result;
    }

    /**
     * Obtains the read-side filters of the application for the messages that the given
     * bounded context supplies.
     *
     * <p>The filters apply after the filters of the context.
     */
    final ReadSideFilters readSideFiltersFor(BoundedContext context) {
        return application.readSideFilters()
                          .producedBy(context.name());
    }

    /**
     * Obtains the bounded contexts of the application.
     */
    final ImmutableSet<BoundedContext> contexts() {
        return ImmutableSet.copyOf(application.contexts());
    }
}
