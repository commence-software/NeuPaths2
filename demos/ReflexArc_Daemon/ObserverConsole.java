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
    ExtractorCell stateExtr =
      new ExtractorCell("StateChangeExtractor",
                        new String[] {
                          "Network#Stream#Peer#Daemon:Stat#40002#192.168.4.29",
                          "Network#Stream#Peer#Daemon:Stat#40002#192.168.5.39"
                        },
                        new ExtractorSubscriptionSpec("CellStateInjector",
                                                      "StateChange",
                                                      "Daemon:Stat"),
                        null);
    stateExtr.start();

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
