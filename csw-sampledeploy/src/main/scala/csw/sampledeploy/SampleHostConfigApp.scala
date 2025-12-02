package csw.sampledeploy

import csw.framework.deploy.hostconfig.HostConfig
import csw.prefix.models.Subsystem

object SampleHostConfigApp {

  def main(args: Array[String]): Unit = {
    HostConfig.start("sample_host_config_app", Subsystem.withNameInsensitive("CSW"), args)
  }
}
