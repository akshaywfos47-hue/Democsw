package csw.sampledeploy

import csw.framework.deploy.containercmd.ContainerCmd
import csw.prefix.models.Subsystem

object SampleContainerCmdApp {

  def main(args: Array[String]): Unit = {
    ContainerCmd.start("sample_container_cmd_app", Subsystem.withNameInsensitive("CSW"), args)
  }
}
