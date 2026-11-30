#!/bin/bash
# The demo runbook, automated.  See README.md for the full script.
cd "$(dirname "$0")"

CP="../../source/java/neupaths.jar:."

gen_zone_b () {
  mkdir -p cfg/gen /tmp/reflex/zoneB
  rm -f /tmp/reflex/zoneB/burst
  echo "OPEN" > /tmp/reflex/zoneB/valve.pos
  for F in ZA_Router ZA_Events ZA_Pressure ZA_Flow ZA_Acoustic ZA_Reflex ZA_Valve \
           ZA_Bridge1 ZA_Bridge2 Cl_ZoneA; do
    local G
    G=$(echo "$F" | sed -e 's/ZA_/ZB_/' -e 's/ZoneA/ZoneB/')
    sed -e 's/ZA_/ZB_/g' -e 's/Zone_A/Zone_B/g' -e 's/ZoneA/ZoneB/g' \
        -e 's|30010|30020|g' \
        -e 's|30011|30021|g' \
        -e 's|<cell_definition>|<cell_definition>gen/Z|g' \
        "cfg/${F}.xml" > "cfg/gen/${G}.xml"
  done
}

start_zb () {  # <ClusterBase>  (e.g. ZB_Pressure -> cfg/gen/Cl_ZB_Pressure.xml)
  local NAME=$1
  if [ -f "pids/${NAME}.pid" ] && kill -0 "$(cat pids/${NAME}.pid)" 2>/dev/null; then
    echo "${NAME} already running"; return
  fi
  nohup java -Dreflex.zone=B -cp "$CP" neupaths.util.CellClusterExec "cfg/gen/Cl_${NAME}.xml" \
      > "out/${NAME}.out" 2>&1 &
  echo $! > "pids/${NAME}.pid"
  echo "started ${NAME} (pid $!)"
}

start_daemon () {  # <DaemonName> <Synapse> [extra java opts...]
  local DAEMON=$1; shift
  local SYNAPSE=$1; shift
  nohup java "$@" -cp "$CP" neupaths.util.CellClusterDaemon ${SYNAPSE} \
    ${DAEMON} "$PWD/cfg" > "out/daemon_${DAEMON}.out" 2>&1 &
  echo $! > "pids/daemon_${DAEMON}.pid"
  echo "started daemon ${DAEMON} (pid $!)"
}

deploy_cluster () { # <DaemonName> <ClusterCfg> <Synapse> [extra java opts...]
  local DAEMON=$1
  local CLUSTER=$2
  local SYNAPSE=$3
  shift; shift; shift
  java "$@" -cp "$CP" neupaths.util.IssueCommandToDaemon $SYNAPSE deploy cluster $DAEMON $CLUSTER
  echo "deployed cluster $CLUSTER to daemon $DAEMON"
}

control_zoneA_cell () {
  local ACTION=$1
  local CELL=$2

  java -cp "$CP" neupaths.util.IssueCommandToDaemon Network#Stream#Peer#@#40002 $ACTION cell ReflexArc_ZA Cl_ZoneA $CELL
}

case "$1" in
  burst)        touch /tmp/reflex/zoneA/burst; echo "ZONE A: pipe burst injected" ;;
  clear-burst)  rm -f /tmp/reflex/zoneA/burst; echo "ZONE A: burst cleared (valve stays as commanded)" ;;
  open-valve)   echo "OPEN" > /tmp/reflex/zoneA/valve.pos; echo "ZONE A: valve forced OPEN (sim-level)" ;;

  kill)         control_zoneA_cell stop "$2" ;;
  start)        control_zoneA_cell start "$2" ;;

  kill-bridge1) control_zoneA_cell stop ZA_Bridge1 ;;
  kill-flow)    control_zoneA_cell stop ZA_Flow ;;

  partition)    control_zoneA_cell stop ZA_Bridge1
                control_zoneA_cell stop_ZA_Bridge2
                echo "PARTITION: Zone A is cut off from Ops (the brain is dark)" ;;
  heal)         control_zoneA_cell start ZA_Bridge1
                control_zoneA_cell start ZA_Bridge2
                echo "HEALED: bridges restarting; subscriptions rewire in ~1.5s" ;;

  hotplug)      deploy_cluster ReflexArc_ZA Cl_ZoneA_Acoustic.xml Network#Stream#Peer#@#40002
                echo "HOT-PLUG: acoustic sensor joining; LeakLocalizer lights up" ;;

  zoneb)        gen_zone_b
                start_daemon ReflexArc_ZB Network#Stream#Listener#@#40003 -Dreflex.zone=B
                sleep 5
                deploy_cluster ReflexArc_ZB Cl_ZoneB.xml Network#Stream#Peer#@#40003
                echo "ZONE B is launching - watch it appear at Ops with zero Ops changes" ;;

  status)       for P in pids/*.pid; do
                  [ -f "$P" ] || continue
                  N=$(basename "$P" .pid)
                  if kill -0 "$(cat "$P")" 2>/dev/null; then echo "RUNNING  $N"; else echo "DEAD     $N"; fi
                done
                echo "valve.pos: $(cat /tmp/reflex/zoneA/valve.pos 2>/dev/null || echo '?')" \
                     " burst: $( [ -f /tmp/reflex/zoneA/burst ] && echo ACTIVE || echo none )" ;;

  stop-all)     for P in pids/*.pid; do [ -f "$P" ] || continue; kill "$(cat "$P")" 2>/dev/null; rm -f "$P"; done
                echo "all processes stopped" ;;

  help|*)       cat << 'EOF'
usage: ./chaos.sh <command>
  burst | clear-burst | open-valve     drive the simulated plant
  kill-bridge1                         runbook 2: kill one redundant path
  kill-flow / start ZA_Flow            runbook 3-4: watchdog + fail-safe stall
  partition / heal                     runbook 5-6: the reflex arc
  hotplug                              runbook 7: acoustic sensor -> LeakLocalizer
  zoneb                                runbook 8: clone a whole zone
  kill <Proc> | start <Proc>           generic (name = cfg/Cl_<Proc>.xml)
  status | stop-all
EOF
                ;;
esac
