---
slug: types-channels-type-name
branch: claude/types-channels-type-name-f96972
owner: claude
status: in-progress
started: 2026-12-15
---

## Goal

The packages `type`, `transport`, and `integration` of `server` identify Protobuf types with
`TypeName`, not with the deprecated `TypeUrl`. The fields `ExternalEventType.type_url` and
`ChannelId.target_type` hold type names. This is slice 2 of `core-client-type-name.md`.

## Plan

### 1. API changes

Each method is replaced. No deprecated twin stays.

| Before | After |
|--------|-------|
| `EventEnvelope.typeUrl(): TypeUrl` | removed; `messageTypeName()` already does the job |
| `EventClass.from(TypeUrl)` | `EventClass.from(TypeName)` |
| `MessageChannel.targetType(): TypeUrl` | `MessageChannel.targetType(): TypeName` |
| `MessageChannel.channelIdFor(TypeUrl)` | `MessageChannel.channelIdFor(TypeName)` |
| `ExternalEventType.asMessageClass()` (package-private mixin) | `ExternalEventType.asTypeName()` |

### 2. Fields

| Field | Change |
|-------|--------|
| `ExternalEventType.type_url` | renamed to `type_name`, holds a type name |
| `ChannelId.target_type` | keeps its name, holds a type name |

The field numbers stay. Both fields are read with `typeNameIn()`.

### 3. Old and new values inside one server

- A `ChannelId` is never stored. `ChannelHub` and the in-memory transport keep it only as a key
  in memory, and every ID comes from `channelIdFor()`. So old and new IDs do not meet inside
  one server. They can meet only on a shared transport, whose servers are upgraded together.
- An `ExternalEventType` is sent, and `ObserveWantedEvents` used the whole message as a key.
  A context that requested `p/acme.Event`, and then `acme.Event`, looked as if it replaced
  one type with another. The observer would then unregister the publisher of the event that
  is still wanted. So the observer keeps the requests by `TypeName`.

### 4. Callers

- `EventTap` and `SubscriptionRecord` pass the event type to the subscription registry of `stand`,
  which still takes a `TypeUrl`. They use `toTypeUrl()` until slice 3.
- `ThirdPartyPublisher` no longer needs `toTypeUrl()`.
- The log and error messages of `UpdateHandler` print the type name.
- `docs/migration/event-subscriptions-in-every-context.md` shows `event.typeUrl()` in its
  examples. They change to `messageTypeName()`.

### 5. Tests, written first

- `MessageChannelSpec`: the literal value in a channel ID; `targetType()` reads the prefixes `p`
  and `type.spine.io`, and a plain name.
- `ObserveWantedEventsSpec`: a request in each of the three forms is served; a context that
  repeats its request in another form still gets the events; a context that gives up
  a type does not take it from another context that wrote it in another form.
- `IntegrationBroker`: the wanted types are sent as plain names.
- `StateUpdatesOfEveryContextSpec.updateChannels` holds type names. This list is used to check
  that nothing is published, so an update from another context is now also checked to be
  published on one of these channels. A wrong form in the list fails that check.

### 6. Version, build, PR

- `2.0.0-SNAPSHOT.1020`: breaking; the base branch has `.1010`.
- `./gradlew clean build dokkaGenerate` with Corretto 17 and an empty local Maven repository,
  then `pre-pr`.
- The PR is stacked on PR #1812. No auto-merge.

## Sibling repositories

`gcloud-jvm`, `jdbc-storage`, `delivery`, `core-jvm-compiler`, `validation`, and `testlib` do not
use the changed methods and fields on `origin/master`.

`spine-ts` has its own copies of the two `.proto` files. It builds channel IDs from type URLs, and
compares them as whole strings.
