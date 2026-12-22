# Requests wait until the subscription is active

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.1090`. The signatures of
the client API stay the same, so your code compiles as before. Upgrade the servers together with
their clients, and check the tests that use a stub of `SubscriptionService`.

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
until the timeout, and then handles the subscription as failed. Clients of earlier versions work
with a new server as before.

Serve `SubscriptionService` with a `Server` or a `GrpcContainer`. If you add it to a gRPC
`ServerBuilder` directly, the service does not confirm the activation.

## 2. Update the stubs of `SubscriptionService`

The confirmation is the headers of the response to the `Activate` call. gRPC sends them with
the first update. If a stub in your tests sends no update before the command is posted, make it
send the headers with a `ServerInterceptor` that calls `ServerCall.sendHeaders()`. If the stub sends
updates later, the interceptor must also ignore the second call of `sendHeaders()`, which gRPC makes
with the first update.

## 3. Check the custom executors of the channels

A request that makes a subscription now blocks the calling thread until the subscription is active.
If you pass a channel with a single-threaded executor to `Client.usingChannel()`, do not make such
requests in that thread, for example, in a consumer of events. The confirmation of the server waits
for the same thread, so the activation fails after the timeout. The default executor of gRPC has
no such problem.

## 4. Cancel the subscription outside of its consumers

This is not a change, but a rule that the documentation now states. The consumers may be called
before `post()` returns, so they should not use the returned subscription. One subscription serves
all the consumers of the request, so a consumer that cancels it stops the others too. Cancel
the subscription in the code that waits for the whole outcome:

```java
subscription = client.asGuest()
        .command(assignTask)
        .observe(TaskAssigned.class, this::show)
        .observe(ReviewerNotified.class, this::show)
        .post();
// ... when both events have come:
client.subscriptions().cancel(subscription);
```

If the subscription could not be activated, or the server refused the subscription or the command,
`post()` returns `null`, and there is nothing to cancel.
