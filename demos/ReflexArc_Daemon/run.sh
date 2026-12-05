#!/bin/bash
# Start the Reflex Arc demo: Zone A + Ops
# The acoustic sensor and the operator console are NOT started here:
#   - acoustic is hot-plugged later:   ./chaos.sh hotplug
#   - console is interactive:          java -cp $CP ConsoleMain
cd "$(dirname "$0")"

CP="../../source/java/neupaths.jar:."
export CP

mkdir -p out pids /tmp/reflex/zoneA
rm -f *.out out/*.out pids/*.pid
rm -f /tmp/reflex/zoneA/burst
echo "OPEN" > /tmp/reflex/zoneA/valve.pos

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

# Start the cluster daemons
#start_daemon ReflexArc_Ops Network#Stream#Listener#@#40001
#sleep 5
#start_daemon ReflexArc_Zones Network#Stream#Listener#@#40002 -Dreflex.zone=A
#sleep 5

# Deploy the clusters
deploy_cluster ReflexArc_Ops Cl_Ops.xml Network#Stream#Peer#@#40001#192.168.5.39
deploy_cluster ReflexArc_ZoneA Cl_ZoneA.xml Network#Stream#Peer#@#40001#192.168.4.22

echo ""
echo "Reflex Arc demo is starting.  Give subscriptions ~5s to propagate."
echo "  watch zone events:  tail -f out/ZA_events.out"
echo "  watch ops events:   tail -f out/Ops_events.out"
echo "  drive the demo:     ./chaos.sh help"
echo "  operator console:   java -cp \"$CP\" ConsoleMain"
