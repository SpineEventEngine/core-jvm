# Requests wait until the subscription is active

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.1090`. Upgrade the servers
together with their clients, and check the tests that use a stub of `SubscriptionService`. Most code
that uses the client API compiles as before.
[Section 4](#4-cancel-the-subscription-in-a-consumer-that-accepts-it)
lists the exceptions.

## What changed, in one paragraph

A client subscribes in two steps: it creates a subscription, and then activates it. The client did
not wait for the second step. So the server could handle a command before the subscription to its
outcome was active, and the events of the command could be lost. Now the server confirms
the activation, and the client waits for it. `CommandRequest.post()` sends the command only after
the subscription is active.

## At a glance

| Area | Before | After |
|------|--------|-------|
| `command(…).observe(…).post()` | may send the command before the subscription is active | sends the command when the subscription is active |
| `post()` of `subscribeToEvent()`, `subscribeTo()`, and `subscribe()` | may return before the subscription is active | returns when the subscription is active |
| The activation fails | the streaming error handler gets the error, and the command is sent | the streaming error handler gets the error, the command is not sent, and `CommandRequest.post()` returns `null` |
| The server does not confirm the activation in time | not noticed | the same as a failed activation |
| The subscription is cancelled, or the server ends the stream, during the activation | not noticed | the same as a failed activation |

The default wait is 10 seconds. To change it for all the subscriptions of a client, for example, if
the connection is slow, set the timeout when building the client. In Kotlin:

```kotlin
val client = Client.connectTo(host, port)
    .activationTimeout(30, TimeUnit.SECONDS)
    .build()
```

In Java:

```java
var client = Client.connectTo(host, port)
        .activationTimeout(30, TimeUnit.SECONDS)
        .build();
```

## 1. Upgrade the servers together with the clients

A server of an earlier version does not confirm the activation. A client of the new version waits
until the timeout, and then handles the subscription as failed. A client of an earlier version
fails with a new server: it does not expect the confirmation, and ends the stream with an error.

The confirmation is a `SubscriptionUpdate` that has the `OK` response, and carries neither entity
states nor events. If such a message has another response, the client handles it as a failed
activation.

## 2. Update the stubs of `SubscriptionService`

A stub that serves the `Activate` call must now confirm the activation. Otherwise, the client waits
until the timeout, and does not post the command. Send the confirmation before the updates:

```kotlin
override fun activate(
    request: Subscription,
    responseObserver: StreamObserver<SubscriptionUpdate>
) {
    val confirmation = SubscriptionUpdate.newBuilder()
        .setSubscription(request)
        .setResponse(Responses.ok())
        .build()
    responseObserver.onNext(confirmation)
    // Send the updates.
}
```

If your code calls `SubscriptionService.activate()` directly, or reads the stream of updates without
`Client`, make it skip the messages for which `getUpdateCase()` is `UPDATE_NOT_SET`.

## 3. Check the custom executors of the channels

A request that makes a subscription now blocks the calling thread until the subscription is active.
If you pass a channel with a single-threaded executor to `Client.usingChannel()`, do not make such
requests in that thread, for example, in a consumer of events. The confirmation of the server waits
for the same thread, so the activation fails after the timeout. The default executor of gRPC has
no such problem.

## 4. Cancel the subscription in a consumer that accepts it

The examples in this section are for `2.0.0-SNAPSHOT.1090`. Since `2.0.0-SNAPSHOT.1100`, a consumer
of events gets no context, so a consumer that accepts the subscription takes
`(event, subscription)`. See
[Client applications get events without their contexts](event-updates-without-context.md).

The consumers may be called before `post()` returns, so they should not use the returned
subscription. A consumer that cancels the subscription can now accept it as the last parameter:

```java
client.asGuest()
      .command(assignTask)
      .observe(TaskAssigned.class, (event, context, subscription) -> {
          show(event);
          client.subscriptions().cancel(subscription);
      })
      .post();
```

A consumer of entity states accepts `(state, subscription)`. The consumers with fewer parameters
work as before.

In Kotlin, the blocks of `command()` and `subscribe()` let a consumer call `cancel()` of
the subscription:

```kotlin
client.asGuest().command(assignTask) {
    observe<TaskAssigned> { event, _, subscription ->
        show(event)
        subscription.cancel()
    }
}
```

Outside of such a block, call `context(client) { subscription.cancel() }`.

Some code needs a change:

- **Kotlin code that calls `command()` or `subscribe()` with a block.** The blocks use context
  parameters, so this code needs Kotlin 2.4, or the `-Xcontext-parameters` compiler option in
  the earlier versions that support it. Recompile this code.
- **Kotlin code that keeps such a block in a variable or a parameter.** Change its type from
  `CommandRequest.() -> Unit` to `context(Client) CommandRequest.() -> Unit`. The same goes for
  `TopicRequest`.
- **Java code that passes an overloaded method to `observe()`.** For example, `observe(tasks::add)`
  is ambiguous for entity states, because `List.add()` may have one or two parameters. Use a lambda
  instead: `observe(task -> tasks.add(task))`.

One subscription serves all the consumers of the request, so a consumer that cancels it stops
the others too. If you expect several messages, cancel the subscription when the last of them has
come.

If the outcome does not come, or is no longer needed, cancel the subscription that `post()` returns.
`CommandRequest.post()` returns `null` if the subscription could not be activated, or the server
refused the subscription or the command. Then there is nothing to cancel.

You can cancel a subscription several times. `Subscriptions.cancel()` now returns `false`
if the cancellation is already requested, and does not send another request.
