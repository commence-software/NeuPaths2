// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.api;

import java.util.ArrayList;
import java.util.HashMap;

class Stat_Accumulator
{
  Stat_Accumulator (Short[] intervals)
  {
    this.intervals = intervals;

    current = 0L;
    
    history = new HashMap<>();
    for (Short i : intervals)
    {
      history.put(i, new ArrayList<>(i));
    }
  }

  synchronized
  long get ()
  {
    return current;
  }
  
  synchronized
  void increment ()
  {
    current++;
  }
  
  synchronized
  void accumulate (long v)
  {
    current += v;
  }

  synchronized
  void promote ()
  {
    for (Short i : intervals)
    {
      if (history.get(i).size() == i)
      {
        history.get(i).remove(i-1);
      }

      history.get(i).add(0, current);
    }
    
    current = 0L;
  }

  synchronized
  Long[] counts ()
  {
    Long[] values = new Long[intervals.length];

    for (int i = 0; i < intervals.length; i++)
    {
      Short interval = intervals[i];
      
      long total = 0L;
    
      for (short j = 0; j < interval; j++)
      {
        try
        {
          total += history.get(interval).get(j);
        }
        catch (IndexOutOfBoundsException e)
        {
          break;
        }
      }

      values[i] = total;
    }

    return values;
  }

  synchronized
  Double[] averages ()
  {
    Double[] values = new Double[intervals.length];

    for (int i = 0; i < intervals.length; i++)
    {
      Short interval = intervals[i];
      short samples = 0;
      
      long total = 0L;
    
      for (short j = 0; j < interval; j++)
      {
        try
        {
          total += history.get(interval).get(j);
          samples++;
        }
        catch (IndexOutOfBoundsException e)
        {
          break;
        }
      }

      values[i] = ((double)total) / ((double)samples);
    }

    return values;
  }
  
  private Short[] intervals;
  private long current;
  private HashMap<Short, ArrayList<Long>> history;
}
