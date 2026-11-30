// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.api;

class Syn_Statistics
{
  Syn_Statistics ()
  {
    rx  = new Stat_Accumulator(new Short[] {1, 5, 10});
    tx  = new Stat_Accumulator(new Short[] {1, 5, 10});
  }

  Syn_StatSnapshot snapshot ()
  {
    return new Syn_StatSnapshot (rx.get(), tx.get());
  }
  
  void receive ()
  {
    rx.increment();
  }

  void transmit ()
  {
    tx.increment();
  }
  
  void promote ()
  {
    rx.promote();
    tx.promote();
  }
  
  StimuliStatisticsCounts counts ()
  {
    return new StimuliStatisticsCounts(rx.counts(),
                                       tx.counts(),
                                       new Long[] {0L, 0L, 0L},
                                       new Long[] {0L, 0L, 0L});
  }
  
  StimuliStatisticsAverages averages ()
  {
    return new StimuliStatisticsAverages(rx.averages(),
                                         tx.averages(),
                                         new Double[] {0.0, 0.0, 0.0},
                                         new Double[] {0.0, 0.0, 0.0});
  }
  
  private Stat_Accumulator rx;
  private Stat_Accumulator tx;
}
