// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.util;

import java.util.UUID;
import neupaths.api.Stimulus;
import neupaths.api.CellState;

/**
 * Stimulus type used for reporting {@link neupaths.api.Cell} state changes.
 *
 * @author Aaron Caraveo
 */
public final class CellStateChangeStim extends Stimulus
{
  public CellStateChangeStim (String    cellName,
                              UUID      cellInstanceID,
                              CellState prevState,
                              CellState newState)
  {
    super(TYPE_NAME, TYPE_ID);

    this.cellName = cellName;
    this.cellInstanceID = cellInstanceID;
    this.prevState = prevState;
    this.newState = newState;
  }

  protected CellStateChangeStim (String    typeName,
                                 String    cellName,
                                 UUID      cellInstanceID,
                                 CellState prevState,
                                 CellState newState)
  {
    super(typeName, TYPE_ID);

    this.cellName = cellName;
    this.cellInstanceID = cellInstanceID;
    this.prevState = prevState;
    this.newState = newState;
  }

  public String toString()
  {
    return TYPE_NAME;
  }

  /** The name of the cell */
  public String cellName;

  /** The instance ID for the cell */
  public UUID cellInstanceID;

  /** The previous state of the cell */
  public CellState prevState;

  /** The current state of the cell */
  public CellState newState;

  /** The stimulus type's runtime name */
  public static final String TYPE_NAME = "CellStateChangeStim";

  /** The stimulus type's runtime type ID */
  public static final UUID TYPE_ID = UUID.fromString("e6fc2d3e-7153-4516-9478-9e9401029258");
}
