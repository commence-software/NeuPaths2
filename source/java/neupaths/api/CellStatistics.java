// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.api;

import java.io.Serializable;
import java.util.UUID;

public record CellStatistics
  (UUID cellInstanceID,
   CellNucleusStatistics nucleusStatistics,
   EvaluationStatisticsCounts evaluationCounts,
   EvaluationStatisticsAverages evaluationAverages,
   CellActivatorStatistics[] activatorStatistics) implements Serializable
{}
