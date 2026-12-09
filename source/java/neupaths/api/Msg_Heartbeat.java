// Required Notice: Copyright (c) 2024 Commence Software LLC
// Required Notice: This software is licensed under PolyForm Shield License 1.0.0 (https://polyformproject.org/licenses/shield/1.0.0)
// SPDX-License-Identifier: LicenseRef-PolyForm-Shield-1.0.0
package neupaths.api;

import java.io.Serializable;
import java.util.UUID;

/**
 * A NeuPaths heartbeat message.
 *
 * @author Aaron Caraveo
 */
final class Msg_Heartbeat extends Msg_NeuPaths
{
  Msg_Heartbeat ()
  {
    // Adds nothing to base message
  }

  static final long serialVersionUID = 3309388639491957462L;
}
