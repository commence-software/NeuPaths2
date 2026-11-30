import java.io.File;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import neupaths.api.*;
import neupaths.stim.*;

public class ObserverConsole
{
  private static printCommands ()
  {
    System.out.println("Observer console.  Commands:");
    System.out.println("  <zone> open   - open valve for zone");
    System.out.println("  <zone> close  - close valve for zone");
    System.out.println("  <zone> burst  - burst pipe in zone");
    System.out.println("  <zone> repair - repair burst in zone");
    System.out.println("  quit          - terminate console");
  }
  
  public static void main (String[] args)
  {
    CellCluster cluster = new CellCluster("cfg/Cl_Observer.xml",
                                          System.getProperty("user.dir") +
                                          File.separator + "cfg");
    cluster.start();

    InjectorCell inj = cluster.getCell("ObserverIssueCmd");
    ExtractorCell extr = cluster.getCell("ObserverFeed");

    Thread feed = new Thread(() ->
    {
      while (true)
      {
        Stimulus s = extr.extract();
        System.out.println("[Observer] " + s);
      }
    });
    feed.setDaemon(true);
    feed.start();

    printCommands();
    
    try
    {
      BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
      String line;

      while ((line = in.readLine()) != null)
      {
        line = line.trim().toLowerCase();

        String[] elems = line.split("\s+", 0);

        if (elems.length == 2)
        {
          if (elems[1].equals("open") ||
              elems[1].equals("close") ||
              elems[1].equals("burst") ||
              elems[1].equals("repair"))
          {
            inj.inject(new StringStimulus(line));
          }
        }
        else if (line.equals("quit"))
        {
          System.exit(0);
        }
        else if (!line.isEmpty())
        {
          printCommands();
        }
      }

      // stdin closed (e.g. backgrounded) - keep extracting
      while (true)
      {
        Thread.sleep(10_000L);
      }
    }
    catch (Exception e)
    {
      System.out.println("ERROR: " + e);
    }
  }
}
