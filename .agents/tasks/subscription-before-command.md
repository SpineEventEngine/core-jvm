---
slug: subscription-before-command
branch: claude/subscription-before-command-87d5de
owner: claude
status: in-progress
started: 2026-12-22
---

## Goal

A client that posts a command and observes its outcome does not lose the outcome because
the command overtakes the activation of the subscription. The client can cancel the subscription
without futures, whether the outcome comes before or after `post()` returns.

## Context

- `Subscriptions.subscribeTo()` did not wait for the server to activate the subscription. Over TCP
  the command could be handled first, and `EventTap` skips the inactive subscriptions.
- The subscription was remembered only after its activation, so `cancelAll()` could miss it.
- Consumers may still run before `post()` returns, so they cannot use the returned subscription.

Alternatives that were turned down: a separate `subscribe()` step, posting the command in
a parallel thread, and a completion condition (`until()`).

## Design

The server sends a `SubscriptionUpdate` with no entity states and events when the subscription is
active (`SubscriptionService.activate()`). `spine-ts` confirms the activation the same way.
The client waits for this message (`ActivationWaiter`)
for 10 seconds, or as `Client.Builder.activationTimeout()` sets.
If the activation fails, the streaming error handler gets the error, and the command is not sent.

A consumer may accept the subscription: `(event, context, subscription)` or
`(state, subscription)`. `ObservedTarget` creates such consumers when the subscription is known.
In Kotlin, `Subscription.cancel()` takes the client from the context, which the blocks of
`command()` and `subscribe()` provide. `Subscriptions` does not send another
cancellation request for a subscription while one is pending.

## Plan

- [x] Reproduce the lost event with a test over TCP.
- [x] Confirm the activation on the server.
- [x] Wait for the confirmation on the client.
- [x] Update the docs, the migration guide, and the version.
- [x] Pass the subscription to the consumers, and make repeated cancellations harmless.
- [ ] Update the `hello` example in its own session, after the snapshot is published.
