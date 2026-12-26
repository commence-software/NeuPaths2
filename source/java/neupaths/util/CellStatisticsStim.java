// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.util;

import java.util.UUID;
import neupaths.api.Stimulus;
import neupaths.api.CellStatistics;

/**
 * Stimulus type used for reporting {@link neupaths.api.Cell} statistics.
 *
 * @see neupaths.api.CellStatistics
 *
 * @author Aaron Caraveo
 */
public final class CellStatisticsStim extends Stimulus
{
  public CellStatisticsStim (String         cellName,
                             UUID           cellInstanceID,
                             CellStatistics statistics)
  {
    super(TYPE_NAME, TYPE_ID);

    this.cellName = cellName;
    this.cellInstanceID = cellInstanceID;
    this.statistics = statistics;
  }

  protected CellStatisticsStim (String         typeName,
                                String         cellName,
                                UUID           cellInstanceID,
                                CellStatistics statistics)
  {
    super(typeName, TYPE_ID);

    this.cellName = cellName;
    this.cellInstanceID = cellInstanceID;
    this.statistics = statistics;
  }

  public String toString()
  {
    return TYPE_NAME;
  }

  /** The name of the cell */
  public String cellName;
  
  /** The instance ID for the cell */
  public UUID cellInstanceID;

  /** The current statistics for the cell */
  public CellStatistics statistics;
  
  /** The stimulus type's runtime name */
  public static final String TYPE_NAME = "CellStatusUpdateStim";
  
  /** The stimulus type's runtime type ID */
  public static final UUID TYPE_ID = UUID.fromString("25b49c9b-778d-4eb3-a61a-4f840bac6c77");
}
