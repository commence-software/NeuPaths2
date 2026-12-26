// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.UUID;
import java.util.HashMap;

import neupaths.api.*;

/**
 * A NeuPaths cell cluster daemon.
 * <p>
 * This utility operates as a daemon for deploying and controlling NeuPaths
 * cell clusters.  It will not terminate unless an error is encountered or
 * the user manually terminates.  Multiple instances of the daemon can
 * exist on the same host as long as the synapses do not conflict.
 * </p>
 * <p>
 * The <i>daemonSynapseName</i> can be a Listener or a Peer.  When
 * using a Listener synapse, tools for deploying and controlling cells (e.g.
 * {@link IssueCommandToDaemon}) will connect directly to the daemon
 * (one-to-one.)  When using a Peer synapse, the tools can establish an
 * advertised Listener to which all daemons connect (many-to-one.)  The
 * synapse domain must be {@code Daemon:Ctrl} and will be overridden with the
 * correct domain if specified otherwise.
 * </p>
 * <p>
 * When the <i>statusSynapseName</i> is specified, cell state changes and
 * statistics will be reported in the {@code Daemon:Stat} domain.  This synapse
 * can also be a Listener or a Peer.  The synapse domain must be {@code Daemon:Stat}
 * and will be overridden with the correct domain if specified otherwise.
 * </p>
 * <p>
 * The <i>configTopDir</i> argument specifies the root directory of the
 * configuration directory structure.  This pathname can specify a
 * network accessible location so that all daemons use the same configuration
 * set.
 * </p>
 * <p>
 * The classpath specified at invocation should include all user classes
 * needed for cell cluster deployment (custom stimulus types and activators.)
 * </p>
 * <ul>
 * <pre>{@code usage: java -classpath neupaths.jar:<other_jars_etc> neupaths.util.CellClusterDaemon [-k|--key <cryptoKeyFile>] [-s|--status <statusSynapseName>] <daemonSynapseName> <daemonName> <configTopDir>}</pre>
 * <p>
 * <i>cryptoKeyFile</i>: Optional file pathname of a crypto key file created
 * by the {@link GenerateCryptoKey} utility.
 * </p>
 * <p>
 * <i>statusSynapseName</i>: Status synapse specification.  Supports Listener and Peer synapses.
 * </p>
 * <p>
 * <i>daemonSynapseName</i>: Daemon synapse specification.  Supports Listener and Peer synapses.
 * </p>
 * <p>
 * <i>daemonName</i>: Name of this cell cluster daemon.  This name should be
 * unique among all running cell cluster daemons.
 * </p>
 * <p>
 * <i>configTopDir</i>: Pathname of the top-level directory for the Cluster
 * and Cell definition files.
 * </p>
 * </ul>
 *
 * @see CellStateChangeStim
 * @see CellStatisticsStim
 *
 * @author Aaron Caraveo
 */
public class CellClusterDaemon
{
  private CellClusterDaemon ()
  {
    // Construction not necessary
  }

  private static void printUsage ()
  {
    System.out.println("usage: java -classpath neupaths.jar:<other_jars_etc> neupaths.util.CellClusterDaemon [-k|--key <cryptoKeyFile>] [-s|--status <statusSynapseName>] <daemonSynapseName> <daemonName> <configTopDir>\n");
    System.out.println("    cryptoKeyFile      Optional file pathname of a crypto key file");
    System.out.println("                       created by the GenerateCryptoKey utility.");
    System.out.println("    statusSynapseName  Status synapse specification.  Supports");
    System.out.println("                       Listener and Peer synapses.");
    System.out.println("    daemonSynapseName  Daemon synapse specification.  Supports");
    System.out.println("                       Listener and Peer synapses.");
    System.out.println("    daemonName         Name of this cell cluster daemon.");
    System.out.println("                       This name should be unique among");
    System.out.println("                       all running cell cluster daemons.");
    System.out.println("    configTopDir       Pathname of the top-level directory");
    System.out.println("                       for the Cluster and Cell definition");
    System.out.println("                       files.");
  }

  /**
   * The main routine.  See overview for usage information.
   * 
   * @param args The command line arguments
   */
  public static void main (String[] args)
  {
    byte[] cryptoKey = null;
    String statusSynapse = "N/A";
    String statusInternalSynapse = "N/A";
    String statusInternalPeerSynapse = "N/A";
    boolean runtimeLoggingSpecified = false;
    boolean traceLoggingSpecified = false;
    
    PropertySet arguments =
      CommandLine.parse(args, new String[] {"k", "key",
                                            "s", "status",
                                            "r", "runtime",
                                            "t", "trace"});
    
    if (arguments == null)
    {
      System.out.println("ERROR: Invalid command-line flag");
      printUsage();
      System.exit(1);      
    }
    
    if (arguments.contains("k") || arguments.contains("key"))
    {
      String keyFileName = null;
      
      if (arguments.contains("k"))
        keyFileName = arguments.get("k");
      else
        keyFileName = arguments.get("key");
      
      try
      {
        File keyFile = new File(keyFileName);

        cryptoKey = new byte[(int)keyFile.length()];

        FileInputStream keyFileStream = new FileInputStream(keyFile);
        keyFileStream.read(cryptoKey);
      }
      catch (FileNotFoundException fnfe)
      {
        System.out.println("ERROR: Could not find " + keyFileName + ": " + fnfe.getMessage());
        System.exit(1);
      }
      catch (IOException ioe)
      {
        System.out.println("ERROR: Could not open/read " + keyFileName + ": " + ioe.getMessage());
        System.exit(1);
      }
    }

    if (arguments.contains("s") || arguments.contains("status"))
    {
      if (arguments.contains("s"))
        statusSynapse = arguments.get("s");
      else
        statusSynapse = arguments.get("status");

      SynapseSpec statusSynapseSpec = new SynapseSpec(statusSynapse);
      if (!statusSynapseSpec.getDomain().equals(Dmn.STATUS_DOMAIN))
      {
        System.out.println("Overriding status domain ...");
        statusSynapseSpec.updateDomain(Dmn.STATUS_DOMAIN);
        statusSynapse = statusSynapseSpec.toString();
      }
    }
      
    if (arguments.contains("r") || arguments.contains("runtime"))
    {
      runtimeLoggingSpecified = true;
    }

    if (arguments.contains("t") || arguments.contains("trace"))
    {
      traceLoggingSpecified = true;
    }

    int optCnt = arguments.get("optCnt");

    if (optCnt < 3)
    {
      System.out.println("ERROR: Missing required arguments");
      printUsage();
      System.exit(1);      
    }
    
    try
    {
      String daemonSynapse = arguments.get("opt1");
      String daemonName    = arguments.get("opt2");
      String configTopDir  = arguments.get("opt3");

      // Override the domain if necessary
      SynapseSpec daemonSynapseSpec = new SynapseSpec(daemonSynapse);
      if (!daemonSynapseSpec.getDomain().equals(Dmn.CONTROL_DOMAIN))
      {
        System.out.println("Overriding domain ...");
        daemonSynapseSpec.updateDomain(Dmn.CONTROL_DOMAIN);
        daemonSynapse = daemonSynapseSpec.toString();
      }

      // Create a random UUID to be used in daemon cell and temporary file names
      UUID uuid = UUID.randomUUID();

      // Create temp file name for event synapse
      String eventSynapseFileName = System.getProperty("java.io.tmpdir") +
                                    File.separator +
                                    daemonName + "_events_" + uuid + ".syn";

      // Delete the file in case it exists
      File eventTmpFile = new File(eventSynapseFileName);
      eventTmpFile.delete();

      // Create event synapse name
      String eventSynapse = "Local#Stream#Listener#" +
                            Dmn.CONTROL_DOMAIN + "#" +
                            eventSynapseFileName;

      SynapseSpec eventPeerSynapse = new SynapseSpec(eventSynapse);
      eventPeerSynapse.toggleMode();

      if (!statusSynapse.equals("N/A"))
      {
        // Create temp file name for status synapse
        String statusSynapseFileName = System.getProperty("java.io.tmpdir") +
                                       File.separator +
                                       daemonName + "_status_" + uuid + ".syn";

        // Delete the file in case it exists
        File statusTmpFile = new File(statusSynapseFileName);
        statusTmpFile.delete();

        // Create event synapse name
        statusInternalSynapse = "Local#Stream#Listener#" +
                                Dmn.STATUS_DOMAIN + "#" +
                                statusSynapseFileName;

        SynapseSpec statusInternalSynapseSpec =
          new SynapseSpec(statusInternalSynapse);
        statusInternalSynapseSpec.toggleMode();
        statusInternalPeerSynapse = statusInternalSynapseSpec.toString();
      }

      ArrayList<String> daemonSynapseList = new ArrayList<>();
      daemonSynapseList.add(daemonSynapse);
      daemonSynapseList.add(eventSynapse);
      if (!statusSynapse.equals("N/A"))
      {
        daemonSynapseList.add(statusSynapse);
        daemonSynapseList.add(statusInternalSynapse);
      }

      // Create the daemon cell
      LogicCell daemonCell =
          new LogicCell(daemonName + "_" + uuid,
                        daemonSynapseList.toArray(String[]::new),
                        new Activator[] {
                          new DaemonCmdActv()
                        },
                        cryptoKey);

      daemonCell.setProperty("daemonName", daemonName);
      daemonCell.setProperty("daemonID", uuid.toString());
      daemonCell.setProperty("configTopDir", configTopDir);
      daemonCell.setProperty("statusSynapse", statusInternalPeerSynapse);

      // Make sure global subscriptions don't leak out of daemon
      daemonCell.disableGlobalSubscriptionPropagation();

      if (runtimeLoggingSpecified)
        daemonCell.enableRuntimeLogging();
      
      if (traceLoggingSpecified)
        daemonCell.enableTraceLogging();

      // Create the event cell
      EventCell eventCell = new EventCell("DaemonEvents",
                                          eventPeerSynapse.toString(),
                                          daemonName + "_events.out",
                                          cryptoKey);

      // Start the cells
      daemonCell.start();
      eventCell.start();

      System.out.println("Daemon ready.");
      System.out.println("  Name:            " + daemonName);
      System.out.println("  Daemon Synapse:  " + daemonSynapse);
      System.out.println("  Status Synapse:  " + statusSynapse);
      System.out.println("  Config Dir:      " + configTopDir);

      while (true)
      {
        try
        {
          Thread.sleep(10_000);
        }
        catch (InterruptedException ie)
        {
          // Ignore
        }
      }

    }
    catch (NeuPathsException bre)
    {
      System.out.println("ERROR: Failed to start daemon: " + bre);
      System.exit(1);
    }

    System.exit(0);
  }
}
