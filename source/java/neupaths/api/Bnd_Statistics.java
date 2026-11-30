// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.api;

class Bnd_Statistics
{
  Bnd_Statistics ()
  {
    rx  = new Stat_Accumulator(new Short[] {1, 5, 10});
    tx  = new Stat_Accumulator(new Short[] {1, 5, 10});
    dup = new Stat_Accumulator(new Short[] {1, 5, 10});
    drp = new Stat_Accumulator(new Short[] {1, 5, 10});
  }

  Bnd_StatSnapshot snapshot ()
  {
    return new Bnd_StatSnapshot(rx.get(),
                                tx.get(),
                                dup.get(),
                                drp.get());
  }

  void accumulate (Syn_StatSnapshot snap)
  {
    rx.accumulate(snap.rx());
    tx.accumulate(snap.tx());
  }
  
  void duplicate ()
  {
    dup.increment();
  }

  void drop ()
  {
    drp.increment();
  }
  
  void promote ()
  {
    rx.promote();
    tx.promote();
    dup.promote();
    drp.promote();
  }
  
  StimuliStatisticsCounts counts ()
  {
    return new StimuliStatisticsCounts(rx.counts(),
                                       tx.counts(),
                                       dup.counts(),
                                       drp.counts());
  }
  
  StimuliStatisticsAverages averages ()
  {
    return new StimuliStatisticsAverages(rx.averages(),
                                         tx.averages(),
                                         dup.averages(),
                                         drp.averages());
  }
  
  private Stat_Accumulator rx;
  private Stat_Accumulator tx;
  private Stat_Accumulator dup;
  private Stat_Accumulator drp;
}
