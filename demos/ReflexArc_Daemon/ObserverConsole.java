import java.io.File;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import neupaths.api.*;
import neupaths.stim.*;
import neupaths.util.*;

public class ObserverConsole
{
  public static void main (String[] args)
  {
    CellCluster cluster =
      new CellCluster("cfg/Cl_Observer.xml",
                      System.getProperty("user.dir") + File.separator + "cfg");
    cluster.start();

    ExtractorCell stateExtr = cluster.getCell("StateObserver");
    ExtractorCell opsExtr = cluster.getCell("DataObserver_Ops");
    ExtractorCell zaExtr = cluster.getCell("DataObserver_ZA");
    ExtractorCell sensorExtr = cluster.getCell("SensorObserver_ZA");
    
    Thread monitorState = new Thread(() ->
    {
      while (true)
      {
        CellStateChangeStim s = stateExtr.extract();
        System.out.println("[State Change] Cell " + s.cellName + " state changed from " + s.prevState + " to " + s.newState);
      }
    });
    monitorState.setDaemon(true);
    monitorState.start();

    Thread monitorOps = new Thread(() ->
    {
      while (true)
      {
        Stimulus s = opsExtr.extract();
        System.out.println("[OPS] " + s);
      }
    });
    monitorOps.setDaemon(true);
    monitorOps.start();

    Thread monitorZA = new Thread(() ->
    {
      while (true)
      {
        Stimulus s = zaExtr.extract();
        System.out.println("[ZoneA] " + s);
      }
    });
    monitorZA.setDaemon(true);
    monitorZA.start();

    Thread monitorSensors = new Thread(() ->
    {
      while (true)
      {
        Stimulus s = sensorExtr.extract();
        System.out.println("[ZoneA] " + s.getProducerCellName() + " " + s);
      }
    });
    monitorSensors.setDaemon(true);
    monitorSensors.start();

    while (true)
    {
      try
      {
        Thread.sleep(10_000L);
      }
      catch (InterruptedException ie)
      {
        // ignore
      }
    }
  }
}
