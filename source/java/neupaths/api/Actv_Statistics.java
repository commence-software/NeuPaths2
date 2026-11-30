// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.api;

class Actv_Statistics
{
  Actv_Statistics ()
  {
    evals = new Stat_Accumulator(new Short[] {1, 5, 10});
  }

  Actv_StatSnapshot snapshot ()
  {
    return new Actv_StatSnapshot (evals.get());
  }

  void accumulate (Actv_StatSnapshot snap)
  {
    evals.accumulate(snap.evals());
  }
  
  void evaluate ()
  {
    evals.increment();
  }

  void promote ()
  {
    evals.promote();
  }

  EvaluationStatisticsCounts counts ()
  {
    return new EvaluationStatisticsCounts(evals.counts());
  }

  EvaluationStatisticsAverages averages ()
  {
    return new EvaluationStatisticsAverages(evals.averages());
  }
  
  private Stat_Accumulator evals;
}
