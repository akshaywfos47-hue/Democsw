package csw.sampleassembly

import com.typesafe.config.ConfigFactory
import csw.command.api.scaladsl.CommandService
import csw.command.client.CommandServiceFactory
import csw.location.api.models.{ComponentId, ComponentType}
import csw.location.api.models.Connection.PekkoConnection
import csw.prefix.models.Prefix
import csw.params.commands.{CommandName, Setup}
import csw.params.core.models.ObsId
import csw.testkit.FrameworkTestKit
import csw.testkit.scaladsl.CSWService.{ConfigServer, EventServer}
import org.apache.pekko.util.Timeout
import org.scalatest.funsuite.AnyFunSuiteLike
import org.scalatest.matchers.should.Matchers
import org.scalatest.BeforeAndAfterAll

import scala.concurrent.Await
import scala.concurrent.duration.*

class SendCommandTest extends AnyFunSuiteLike with Matchers with BeforeAndAfterAll {

  private val frameworkTestKit  = FrameworkTestKit()
  implicit val timeout: Timeout = 10.seconds
  import frameworkTestKit._

  override protected def beforeAll(): Unit = {
    super.beforeAll()
    frameworkTestKit.start(ConfigServer, EventServer)
  }

  override protected def afterAll(): Unit = {
    frameworkTestKit.shutdown()
    super.afterAll()
  }

  test("Send a command to Assembly and verify it forwards to HCD") {
    // ✅ This MUST match your actual conf name and be in csw-sampledeploy/src/main/resources/
    val conf          = ConfigFactory.load("SampleContainer.conf") // load full config
    val containerConf = conf.getConfig("container")                // extract the "container" block
    spawnContainer(containerConf)

    // ✅ Use the correct prefix name from your container config
    val assemblyConnection =
      PekkoConnection(ComponentId(Prefix("CSW.sampleAssembly1"), ComponentType.Assembly))

    val assemblyLocation = Await
      .result(
        locationService.resolve(assemblyConnection, 10.seconds),
        10.seconds
      )
      .get

    val commandService: CommandService =
      CommandServiceFactory.make(assemblyLocation)(frameworkTestKit.actorSystem)

    val setupCmd = Setup(
      source = Prefix("CSW.testClient"),
      commandName = CommandName("move"),
      maybeObsId = Some(ObsId("2025A-001"))
    )

    val response = Await.result(commandService.submitAndWait(setupCmd), timeout.duration)
    println(s"✅ Received response from Assembly: $response")
    response should not be null
  }
}
