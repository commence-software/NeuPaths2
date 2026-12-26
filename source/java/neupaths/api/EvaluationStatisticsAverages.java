// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.api;

import java.io.Serializable;

/**
 * Provides the average number of evaluations performed in the last 1 minute,
 * 5 minutes and 10 minutes intervals.
 *
 * To access the averages:
 * <ul>
 * <li>1 minute: <i>evaluationAverages</i>.{@code evaluations()[Bnd.ONE_MIN_INTERVAL]}</li>
 * <li>5 minutes: <i>evaluationAverages</i>.{@code evaluations()[Bnd.FIVE_MIN_INTERVAL]}</li>
 * <li>10 minutes: <i>evaluationAverages</i>.{@code evaluations()[Bnd.TEN_MIN_INTERVAL]}</li>
 * </ul>
 *
 * @author Aaron Caraveo
 */
public record EvaluationStatisticsAverages
  (Double[] evaluations) implements Serializable
{}
