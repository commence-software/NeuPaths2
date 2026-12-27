# 8 · Static Analysis & Visualization

A NeuPaths system is declared across many files — one cell definition per cell, one cluster
definition per deployable unit, one system definition tying them together — and the shape
that emerges from those declarations is not visible in any of them. Which cells feed which
receptors, which synapse carries which domain, whether any single cell is the only thing
holding the mesh together: all of it is implied, none of it is stated.

Two tools make it explicit. `AnalyzeCellSystem` reads the configuration and emits the
topology as a document; `neupaths-viewer.html` renders that document and runs a set of
checks over it. Neither connects to a running system — this is static analysis of what the
configuration *says*, available before anything is deployed.

```mermaid
flowchart LR
    A["cfg/System.xml<br/>+ cluster &amp; cell defs"] --> B["AnalyzeCellSystem"]
    C["user classes<br/>on the classpath"] -.-> B
    B --> D["neupaths-topology/1<br/>(JSON)"]
    D --> E["neupaths-viewer.html"]
    E --> F["Dataflow view<br/>System view<br/>Findings"]
```

## 8.1 `AnalyzeCellSystem`

```
java -classpath neupaths.jar:<other_jars_etc> neupaths.api.AnalyzeCellSystem \
     [-d|--dir <configTopDir>] <systemDefinitionFile>
```

The document is written to standard output, so a run is usually redirected:

```
java -cp ../../source/java/neupaths.jar:. neupaths.api.AnalyzeCellSystem \
     cfg/System.xml > ReflexArc.json
```

`configTopDir` is the root the configuration resolves against. Paths inside the files are
joined onto it literally — there is no search — so a cluster definition generated into a
subdirectory must be named with that subdirectory in the reference.

Analysis runs `Cfg_CellSystemParser.validate()` first, so a malformed configuration fails
here rather than at deployment, then walks the validated model in three passes:

| Pass | Builds | From |
|------|--------|------|
| 1 | the cell list | every cell definition reachable from the system definition |
| 2 | the dataflow | each cell's subscriptions, resolved against the producers that match them |
| 3 | the synapses | each listener, paired with every peer naming the same endpoint |

Pass 2 is why **user classes must be on the classpath**. An activator declared in XML as a
class name plus `<default/>` carries its receptors, transmitters and subscriptions in its
own constructor, so the analyzer instantiates it and asks. An activator whose wiring lives
in Java is therefore visible — but only through that mechanism.

### What it cannot see

Being configuration-driven sets a hard boundary, and it is better understood than
discovered:

- **Programmatic construction.** Cells and subscriptions built in Java without passing
  through a cell definition are invisible, except via the `<default/>` activator path above.
- **Counterparts in another cellular system.** Pass 3 pairs a listener with peers *inside
  the analyzed system*. A synapse whose other end belongs to a different system — a
  `CellClusterDaemon` control plane, a console application — pairs with nothing and is
  dropped, so the cell holding it appears on no synapse at all. This is usually a signal
  that the cell does not belong in the system definition rather than a gap in the tool:
  co-deploying a cell is not the same as it participating.
- **Anything runtime.** Queue depths, credit balances, which bridge actually carried a
  reading, whether a peer ever joined. The document describes declared structure only.

## 8.2 The `neupaths-topology/1` format

One document, three arrays, no nesting beyond the peer list. `Cells` is authoritative: a
cell that participates in nothing still appears, which is what lets the viewer tell "absent"
from "unreferenced".

```json
{
  "Format": "neupaths-topology/1",
  "Generated": "Sat Dec 27 10:21:33 EST 2026",
  "Source": "cfg/System.xml",

  "Cells": [
      { "Name": "ZA_Reflex", "Type": "Logic" }
  ],

  "Dataflow": [
      { "From": "ZA_Pressure", "Transmitter": "Pressure",
        "To": "ZA_Reflex", "Receptor": "Pressure",
        "Domain": "Zone_A", "Activator": "BurstDetector" }
  ],

  "Synapses": [
      { "Name": "Network#Stream#Ops#30001#192.168.10.9",
        "Scope": "Network", "Type": "Stream",
        "Domain": "Ops", "Address": "30001#192.168.10.9",
        "Listener": "OpsRouter",
        "Peers": [ "ZA_Bridge1" ] }
  ]
}
```

| Field | Notes |
|-------|-------|
| `Dataflow[].Activator` | The activator whose receptor this edge feeds, or JSON `null` for cell types that host none (bridge, extractor, load controller). |
| `Dataflow[].Domain` | `__INTERNAL__` marks a loopback — `From` equals `To` and the stimulus never leaves the cell ([§2.5](02-domain-model.md#25-receptors-transmitters--the-subscription-model)). |
| `Synapses[].Name` | The *modeless* synapse name: the declared string with `Listener`/`Peer` removed, so both ends of one endpoint share an identity. |
| `Synapses[].Address` | The options after the domain, `#`-joined — `port` or `port#host` for Network scope, a socket path for Local. |

Two edges may share a `(From, To)` pair when two activators in the receiving cell subscribe
to the same wire; they are distinguished by `Activator`. The load-balancing control plane's
internal wiring (`LB.TRANSACTION`, `LB.TRANS_REQ`) is deliberately omitted — it is
framework-injected and internal to the pipeline, and including it would bury the user's own
model in plumbing. Wiring that *crosses* cells is included even when framework-injected,
which is why the `PulsedActivator` loopback and the load-balancing signal, request and
registration wires do appear.

## 8.3 `neupaths-viewer.html`

A single self-contained file under `source/html/` — no build step, no dependencies, opens
from the filesystem. A topology document is loaded by drag-and-drop or the file picker;
nothing is baked in.

### Dataflow view

Cells and the stimulus edges between them. The layout condenses the graph to its
strongly-connected components, layers the condensation left to right, and draws any
multi-cell component as a ring — a cyclic control system has no meaningful top or bottom, so
a plain layered layout would invent one. Loopbacks arc over their own cell rather than
degenerating to a zero-length path, and parallel edges fan apart so two activators on one
wire stay separately visible.

A **producer strip** above the canvas carries one chip per `(cell, transmitter)` pair — the
unit a stimulus is published from. Hovering traces that producer's fan-out; clicking pins it.
Each chip counts the *cells reached* rather than edges carried, so chips are comparable with
each other, with `↻` marking a producer that also feeds itself and a warn-coloured edge
marking one whose consumers sit in more than one domain. Framework pulse loopbacks are folded
away by default.

### System view

The same cells, connected by synapses instead of stimuli, in one of two depictions:

- **Mesh** — cell-to-cell, every peer dialling its listener. Chosen automatically when some
  cell is both a listener and a peer, since that is what gives the graph depth rather than a
  set of stars.
- **Buses** — each synapse as a bus with its peers on one side and its listener on the other.
  Chosen when no cell chains, where a mesh would carry the same information using more ink.

Picking either locks the choice. Mesh edge labels name the domain, extended with only the
parts that distinguish one synapse from another *within* that domain — so a domain with one
synapse reads as a bare name, two ports gain `:port`, and two endpoint addresses gain `@host`
shortened to the octets that actually differ. The full synapse name is on hover.

### Findings

A panel of checks run over the document on every load, divided into what warrants attention
and what is merely worth knowing. Individual findings can be dismissed, and dismissals persist.

| Severity | Examples |
|----------|----------|
| **Warn** | a name referenced by an edge or synapse but absent from `Cells`; a cell on no synapse; a cell with no dataflow that is not a router, event cell or injector; a missing `Type`; a mesh split into islands; a cell that is a single point of failure |
| **Info** | ingress and egress boundaries; intra-cell loopbacks; pulse-driven activators; one wire feeding several activators; feedback cycles; multi-homed cells; a fully connected mesh; no cell being a cut point |

The structural findings are the ones worth the tooling. Cut cells come from an
articulation-point pass (Hopcroft–Tarjan) over the connectivity graph, and the *absence* of a
cell from that list is the interesting result. Run it over the reflex arc
([§7](07-case-study-reflex-arc.md)) and `OpsRouter` and `ZA_Router` come back as cut points —
each is the only way into its own backbone — while `ZA_Bridge1` and `ZA_Bridge2` do **not**,
because each covers for the other. That is §7's dual-bridge redundancy claim demonstrated
from the declared topology rather than asserted, and it would survive neither bridge being
declared nor one of them being quietly dropped.

The same pass is what makes a missing synapse obvious: when pass 3 drops endpoints that
should have paired, the mesh fragments into islands and the cells that should have been
joined by them turn up stranded.

Back to the [documentation index](README.md).
