// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.api;

import java.io.Serializable;
import java.util.UUID;

/**
 * Provides accumulated statistics for a binder and individual statistics for
 * each binder peer.
 * <p>
 * The {@link #counts()} are the cumulative stimuli counts across all peers, and
 * the {@link #averages()} are the cumulative stimuli averages across all peers.
 * </p>
 *
 * @see StimuliStatisticsCounts
 * @see StimuliStatisticsAverages
 *
 * @author Aaron Caraveo
 */
public record CellBinderStatistics
  (UUID cellInstanceID,
   UUID binderInstanceID,
   String synapseName,
   StimuliStatisticsCounts counts,
   StimuliStatisticsAverages averages,
   CellBinderPeerStatistics[] peerStatistics) implements Serializable
{}
