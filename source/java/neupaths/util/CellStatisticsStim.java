// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.util;

import java.util.UUID;
import neupaths.api.Stimulus;
import neupaths.api.CellStatistics;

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

  public String cellName;
  public UUID cellInstanceID;
  public CellStatistics statistics;
  
  // Add stimulus members here
  public static final String TYPE_NAME = "CellStatusUpdateStim";
  public static final UUID TYPE_ID = UUID.fromString("25b49c9b-778d-4eb3-a61a-4f840bac6c77");
}
