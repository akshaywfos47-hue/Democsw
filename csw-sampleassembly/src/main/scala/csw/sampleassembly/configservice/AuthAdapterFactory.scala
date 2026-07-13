package csw.sampleassembly.configservice

//import csw.aas.installed.api.{InstalledAppAuthAdapter, FileAuthStore}
import csw.location.client.scaladsl.HttpLocationServiceFactory
import org.apache.pekko.actor.typed.ActorSystem

import java.nio.file.Paths

object AuthAdapterFactory {

//  def make(system: ActorSystem[?]): InstalledAppAuthAdapter = {
//
//    val locationService =
//      HttpLocationServiceFactory.makeLocalClient(system)
//
//    val authStore =
//      new FileAuthStore(Paths.get("/tmp/admin-auth"))
//
//    // CSW 6.0 way
//    InstalledAppAuthAdapter.make(
//      locationService,
//      authStore
//    )
//  }
}
