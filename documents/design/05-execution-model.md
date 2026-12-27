# 5 · Execution Model — Threads & Dataflow

NeuPaths is **thread-per-role**, not thread-per-request. A stimulus is handed across a series
of in-memory queues, and a dedicated thread owns each stage. This is what makes the framework
*parallel by nature* (independent stages and independent cells run at once) yet *asleep when
idle* (every consumer blocks on a semaphore until work arrives — no polling, no spinning).

## 5.1 The handoff idiom

Every stage boundary uses the same construct: a `LinkedList` guarded by a **fair**
`ReentrantLock(true)`, paired with a counting **`Semaphore(0, true)`** that signals "data
available." A producer enqueues under the lock and calls `release()`; a consumer calls
`acquire()` (blocking when the queue is empty), then dequeues under the lock.

```java
// producer                              // consumer
mutex.lock();                            semaphore.acquire();   // sleeps here when idle
try   { queue.addLast(item); }           mutex.lock();
finally { mutex.unlock(); }              try   { item = queue.pollFirst(); }
semaphore.release();                     finally { mutex.unlock(); }
```

Because the consumer parks inside `acquire()`, an idle cell consumes no CPU. Fairness on both
the lock and the semaphore preserves **FIFO order within a single queue**.

## 5.2 The pipeline

```mermaid
flowchart TB
    subgraph net["per synapse · Bnd_*"]
        PT["PeerThread<br/>synapse.receive blocks"]
    end
    subgraph nuc["per cell · Nuc_Nucleus"]
        RQ[["recvQueue + recvSemaphore"]]
        RT["ReceiveThread<br/>dedup · route · dispatch"]
    end
    subgraph act["per cell · one per activator"]
        AQ[["activator queue + semaphore"]]
        AT["ActivatorThread<br/>evaluate when receptors full"]
    end
    subgraph nuc2["per cell · Nuc_Nucleus"]
        XQ[["xmitQueue + xmitSemaphore"]]
        TT["TransmitThread<br/>hand to binders"]
    end
    OUT([peer cells])

    PT -->|"nucleus.receiveMessage()"| RQ --> RT
    RT -->|"cell.receiveStimulus()"| AQ --> AT
    AT -->|"cell.transmitStimulus()"| XQ --> TT
    TT -->|"synapse.send()"| OUT
```

Walking the path:

1. A binder **`PeerThread`** blocks on `synapse.receive()`; on a message it calls
   `nucleus.receiveMessage(msg)`, which enqueues to `recvQueue` and releases `recvSemaphore`.
2. The single **`ReceiveThread`** drains `recvQueue`, runs duplicate detection against the
   `stimuliHistory` journal, routes/forwards, and for a matched `Msg_Stimulus` calls
   `cell.receiveStimulus()`.
3. `receiveStimulus()` **fans out**: for every activator whose `isInterested()` returns true,
   it calls `activatorThread.announceStimulus()`, enqueuing to *that activator's private queue*.
4. Each **`ActivatorThread`** drains its own queue and calls `evaluateStimulus()`.
5. When the activator's inputs are complete (§5.4) your `evaluate()` runs; outputs are drained
   from the transmitters via `cell.transmitStimulus()`, which enqueues to `xmitQueue`.
6. The single **`TransmitThread`** drains `xmitQueue` and hands each message to the binders,
   which `synapse.send()` to peers.

The single `ReceiveThread` (inbound) and single `TransmitThread` (outbound) act as
**serialization points** per cell — duplicate detection and routing need no hot-path locking
beyond the history mutex, and outbound ordering is well-defined.

## 5.3 Thread inventory

Threads present in one running cell:

| Thread | Scope | Count | Lifetime | Responsibility |
|--------|-------|:-----:|----------|----------------|
| `ActivatorThread` | Cell | **1 per activator** | long-lived | Drains the activator's queue and runs `evaluateStimulus()` → `evaluate()`. Priority `NORM_PRIORITY + 2`. |
| `StartupThread` | Cell | 1 per activator | transient | Sleeps `1.1 × subscriptionRefreshInterval` (or `1000 ms` when refresh is disabled), then starts the activator + its `ActivatorThread`, posts initial stimuli, and exits. Staggers startup so subscriptions propagate first. |
| `PulseThread` | Cell | 0 or 1 | long-lived | Emits a periodic `DateStimulus`; exists only when `setPulseInterval(> 0)`. |
| `ReceiveThread` | Nucleus | 1 | long-lived | Inbound serializer: dedup, route/forward, dispatch to activators. |
| `TransmitThread` | Nucleus | 1 | long-lived | Outbound serializer: drain `xmitQueue`, hand to binders. |
| `StimuliHistoryThread` | Nucleus | 1 | long-lived | Evicts expired ids from the duplicate-detection journal (the `duplicateDetectionInterval` window). |
| `SubscriptionTraceThread` | Nucleus | 0 or 1 | long-lived | Periodic subscription tracing (only if that interval is set). |
| `StatisticsThread` | Nucleus | 1 | long-lived | Wakes every 60 s and rolls the statistics counters up one level and forward one interval — the time base for every window in [§5.7](#57-statistics--the-observability-surface). |
| `ListenThread` | Binder | 1 per listener synapse | long-lived | Accepts joins; spawns a `PeerThread` per connection. |
| `PeerThread` | Binder | 1 per connected peer | long-lived | Blocks on `synapse.receive()`; calls `nucleus.receiveMessage()`. |
| `SubscriptionRefreshThread` | Binder | 1 per binder | long-lived | Periodically re-advertises this cell's subscriptions to peers — keeps the dynamic mesh wired and self-healing. |
| `HeartbeatThread` | Binder | **1 per connected peer** on a listener; 1 on a peer binder | long-lived | Sends `Msg_Heartbeat` every 1000 ms. Present on `Stream` and `Unicast` binders; multicast is connectionless and has none. On a listener the first beat is held back 750 ms so it cannot overtake the phase‑2 join ack. |
| `HeartbeatMonitorThread` | Binder | 1 per binder | long-lived | Scans every 1250 ms while the binder is `ONLINE` and calls `terminatePeer()` on any connected peer whose last beat is older than 1500 ms — the liveness detector behind peer death. |

> **Rough count.** A cell with **A** activators and **P** live peer connections runs about
> **A** activator threads + **4** nucleus threads (5 with subscription tracing enabled) +
> per-binder threads. A binder costs `refresh + heartbeat monitor` plus, on a listener, a
> `ListenThread` and then both a `PeerThread` *and* a `HeartbeatThread` for each peer — so
> **3 + 2P** on a listener binder and **4** on a peer binder. Every cell auto-adds an
> `Actv_CycleDetection`, so `A ≥ 1` always. Independent cells share no state and run fully
> concurrently.

The three heartbeat intervals are a set, and the margins between them are the point: beats
leave every **1000 ms**, a peer expires once its last beat is **1500 ms** old, and the monitor
looks every **1250 ms**. A single dropped beat is therefore survivable and two are not, with
detection landing between 1500 ms and 2750 ms after the last beat received. That is what
converts a peer that died *silently* — a pulled cable, a halted host, a process killed without
a socket close — into a `terminatePeer()`, and from there into the `DEGRADED` state and the
rejoin attempt that heals the mesh. Without it, a half-open connection would sit sending into
a black hole until TCP itself gave up, which on default Linux settings is on the order of
fifteen minutes.

## 5.4 The dataflow gate

The firing rule lives in `Activator.evaluateStimulus()`. Incoming stimuli are placed into an
**`Rx_Transaction`** — a bundle of receptors keyed by `transactionID`. Each stimulus fills its
matching receptor; `evaluate()` runs **only** when `transaction.isComplete()`, i.e. *every*
receptor holds a stimulus.

```mermaid
flowchart LR
    A["stimulus for<br/>activator"] --> B["place in matching<br/>receptor of its<br/>Rx_Transaction"]
    B --> C{"all receptors<br/>full?"}
    C -- no --> D["park — thread<br/>returns to acquire"]
    C -- yes --> E["snapshot →<br/>evaluate() →<br/>drain transmitters"]
    E --> F["remove the<br/>transaction"]
```

Keying by `transactionID` means **several half-complete input sets can be assembled
concurrently** — a neuron waiting on three signals can hold multiple partial bundles in flight,
each completing independently. A `MAP` subscription keys the receptor slot by producing
transmitter name instead of receptor name, letting one receptor gather many producers.

## 5.5 Properties & guarantees

| Property | Behavior |
|----------|----------|
| **Ordering** | FIFO *within* a single activator's queue (fair lock + fair semaphore). **No** global ordering across activators, and **no** cross-cell ordering. |
| **Parallelism** | Activators within a cell run concurrently (one thread each); independent cells are fully independent. |
| **Duplicate safety** | The single `ReceiveThread` checks a time-windowed `stimuliHistory` map before routing, so the same stimulus arriving by two mesh paths is delivered once. |
| **Synchronization** | Fine-grained fair locks — separate mutexes for `recvQueue`, `xmitQueue`, `peerMap`, `subscriptionMap`, `forwardedSubscriptions`, `stimuliHistory`. Flags/tunables use `SynchronizedValue<T>` (`SafeBoolean`, `SafeLong`) with `synchronized` accessors. |
| **Priority** | `ActivatorThread` runs at `NORM_PRIORITY + 2` so evaluation keeps pace with I/O threads. |

## 5.6 Pause semantics

`Cell.pause()` **suspends processing of stimuli** — it is not a buffer.

While paused, the `ActivatorThread` keeps draining its queue: it accepts each stimulus and
simply skips `evaluateStimulus()`. Stimuli that arrive during the pause are therefore consumed
and discarded, not held for `resume()`. Deferring them would risk replaying stimuli into
already-completed transactions and other temporal errors, so the framework drops them by
design.

Two useful consequences: the activator's queue stays bounded for the duration of the pause,
and the thread still parks in `acquire()` between stimuli rather than polling.

`resume()` clears the flag and evaluation continues with whatever arrives next. Use pause to
quiesce a cell, not to hold work for later.

**Pause is an activator-level state, not a transport-level one.** `pause()` sets an
`activatorsPaused` flag and nothing else; the nucleus keeps running, so synapses stay
connected, subscriptions keep refreshing and peers see no disconnect. `getState()` *derives*
the answer — it reads the nucleus state and reports `PAUSED` only when the nucleus is
`ONLINE` or `DEGRADED` and the flag is set. Two consequences fall out of that ordering:

- `pause()` and `resume()` are no-ops on a cell that is `OFFLINE`, since there is nothing to
  suspend; and
- an `OFFLINE` or `DEGRADED` nucleus state always wins in `getState()`'s report, so a paused
  cell that then loses its peers reports the transport problem rather than hiding it behind
  `PAUSED`.

**Both methods are overridable** (`getState()` is not). A subclass that must re-announce
itself to the mesh on the way back overrides `resume()`, calls `super.resume()` and then
transmits — which is exactly how a `LoadBalancedCell` rejoins its controller's worker pool
(see [§6](06-case-study-load-balancing.md)).

## 5.7 Statistics & the observability surface

Counters are kept at four places, each measuring what only it can see:

| Level | Class | Counts | Source |
|-------|-------|--------|--------|
| Synapse | `Syn_Statistics` | received, transmitted | incremented as each message crosses the wire |
| Binder | `Bnd_Statistics` | + duplicates, dropped | rx/tx rolled up from its peers' synapses; dup/drop incremented **by the nucleus**, because only the dedup check knows a message is redundant |
| Nucleus | `Nuc_Statistics` | all four | rolled up from every binder |
| Activator | `Actv_Statistics` | evaluations | incremented per `evaluate()` |

A synapse reports zero duplicates and zero drops by construction — it has no dedup check, so
those columns are zero-filled rather than absent.

### The time base

`StatisticsThread` wakes every **60 s** and performs two steps, in this order:

1. `accumulateStats()` — each level adds the level below it into its own live counter.
2. `promoteStats()` — each level pushes that live counter onto the head of its interval
   rings and resets it to zero.

The order is load-bearing: the nucleus samples a binder immediately after the binder has
pulled from its synapses, so accumulation must happen before promotion or every level would
lag a full cycle behind the one beneath it. Equally, **each level must pull exactly once per
tick** — a snapshot is non-destructive (`Stat_Accumulator.get()` does not clear `current`), so
pulling twice silently doubles that level's figures while leaving the levels above and below
it correct.

### Windows, not totals

`Stat_Accumulator` holds rings of **1, 5 and 10** entries. Because promotion is minutely,
those are the 1-, 5- and 10-minute windows the records expose. Two consequences worth
knowing:

- **There is no lifetime total.** `counts()` sums a ring, so every figure is a *trailing
  window*. A count that stops rising has gone quiet; a count that returns to zero means
  nothing happened in that window, not that nothing ever did.
- **Averages divide by filled slots, not by window length.** A cell three minutes old
  reports a true three-minute average in its 5- and 10-minute columns rather than one
  diluted by seven empty slots.

### The records

`Cell.retrieveStatistics()` is public and returns a serializable tree that mirrors the levels
above:

```
CellStatistics
├── evaluationCounts / evaluationAverages        (cell-wide activator totals)
├── CellActivatorStatistics[]                    one per activator
└── CellNucleusStatistics
    ├── counts / averages                        StimuliStatistics{Counts,Averages}
    └── CellBinderStatistics[]                   one per binder, named by synapse
        ├── counts / averages
        └── CellBinderPeerStatistics[]           one per peer, with local/remote names
```

Every node is `Serializable`, which is what lets `CellStatisticsStim` carry a whole snapshot
across the mesh as an ordinary stimulus — so a cell's own telemetry travels the same way its
data does, and an observer subscribes to it like anything else.

## 5.8 Sharp edges

- **No backpressure.** All queues are unbounded `LinkedList`s. A slow activator grows its own
  queue without throttling upstream — watch this under sustained overload.

  Two clarifications, because this edge is easy to mistake for one the framework already
  handles. First, **the load-balancing credit mechanism is not backpressure.** Work stimuli are
  broadcast to every worker and fill their receptors on arrival; the credit gates *evaluation*,
  not *admission* (see [§6.4](06-case-study-load-balancing.md), phase 2 — every worker "sits
  holding the work"). The producer is never slowed by a credit shortage. Second, **redundancy
  does not help here either.** Duplicate filtering at either scope addresses *independent*
  failure; saturation is a *common-mode* failure, so two pools fed the same requests fall behind
  identically and simultaneously while consuming 2× the resources.

  Mitigate by design instead: bound the arrival rate at the injector, size `BUFFERED` receptors
  against the worst-case burst, or prefer `NON_BUFFERED` where only the latest value matters.
- **Abandoned transaction bundles are bounded, but by activity rather than by clock.** An
  activator's receptor bundle for a transaction that never completes is reclaimed by the
  transaction reaper (`transactionMaxLifespanMs`, default 60 s — see
  [§2.5](02-domain-model.md#reclaiming-abandoned-transactions)). There is no reaper thread: the
  sweep is triggered by the arrival of a *new* transaction, so a cell that falls idle holding
  abandoned bundles keeps them until traffic resumes. Memory does not grow while idle, but it is
  not released either. The limit applies to *every* bundle, healthy ones included, so set it
  above the longest transaction the cell can legitimately take.
- **Shutdown.** `stop()` sets `SafeBoolean` terminate flags and `interrupt()`s each thread to
  break it out of `acquire()`/`sleep()`, then drains permits and clears queues. Threads are
  **daemon by default** (the JVM can exit) unless the env var
  `NEUPATHS_FORCE_GRACEFUL_TERMINATION` is set, which makes them non-daemon for clean joins.

Continue to the [Case Study — Load Balancing →](06-case-study-load-balancing.md)
