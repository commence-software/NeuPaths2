// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.api;

import java.io.Serializable;

/**
 * Provides the average number of stimuli received, transmitted, duplicated and dropped
 * in the last 1 minute, 5 minutes and 10 minutes intervals.
 *
 * To access the averages:
 * <ul>
 * <li>1 minute: <i>stimuliAverages</i>.{@code received()[Bnd.ONE_MIN_INTERVAL]}</li>
 * <li>5 minutes: <i>stimuliAverages</i>.{@code received()[Bnd.FIVE_MIN_INTERVAL]}</li>
 * <li>10 minutes: <i>stimuliAverages</i>.{@code received()[Bnd.TEN_MIN_INTERVAL]}</li>
 * <li>1 minute: <i>stimuliAverages</i>.{@code transmitted()[Bnd.ONE_MIN_INTERVAL]}</li>
 * <li>5 minutes: <i>stimuliAverages</i>.{@code transmitted()[Bnd.FIVE_MIN_INTERVAL]}</li>
 * <li>10 minutes: <i>stimuliAverages</i>.{@code transmitted()[Bnd.TEN_MIN_INTERVAL]}</li>
 * <li>1 minute: <i>stimuliAverages</i>.{@code duplicates()[Bnd.ONE_MIN_INTERVAL]}</li>
 * <li>5 minutes: <i>stimuliAverages</i>.{@code duplicates()[Bnd.FIVE_MIN_INTERVAL]}</li>
 * <li>10 minutes: <i>stimuliAverages</i>.{@code duplicates()[Bnd.TEN_MIN_INTERVAL]}</li>
 * <li>1 minute: <i>stimuliAverages</i>.{@code dropped()[Bnd.ONE_MIN_INTERVAL]}</li>
 * <li>5 minutes: <i>stimuliAverages</i>.{@code dropped()[Bnd.FIVE_MIN_INTERVAL]}</li>
 * <li>10 minutes: <i>stimuliAverages</i>.{@code dropped()[Bnd.TEN_MIN_INTERVAL]}</li>
 * </ul>
 *
 * @author Aaron Caraveo
 */
public record StimuliStatisticsAverages
  (Double[] received,
   Double[] transmitted,
   Double[] duplicates,
   Double[] dropped) implements Serializable
{}
