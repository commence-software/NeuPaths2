// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.api;

import java.io.Serializable;
import java.util.UUID;

/**
 * Provides statistics for a binder's peer for the last 1 minute, 5 minutes
 * and 10 minutes intervals.
 *
 * @see StimuliStatisticsCounts
 * @see StimuliStatisticsAverages
 *
 * @author Aaron Caraveo
 */
public record CellBinderPeerStatistics
  (UUID binderInstanceID,
   UUID fromSynapseInstanceID,
   UUID toSynapseInstanceID,
   String fromLocalName,
   String fromRemoteName,
   String toLocalName,
   String toRemoteName,
   StimuliStatisticsCounts counts,
   StimuliStatisticsAverages averages) implements Serializable
{}
