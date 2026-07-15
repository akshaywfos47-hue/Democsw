package csw.sampleassembly.configservice

import csw.command.client.messages.TopLevelActorMessage
import csw.framework.models.CswContext
import csw.framework.scaladsl.ComponentHandlers
import csw.location.api.models.TrackingEvent
import csw.location.client.scaladsl.HttpLocationServiceFactory
import csw.params.commands.CommandResponse.{Accepted, Completed}
import csw.params.commands.{CommandResponse, ControlCommand}
import csw.params.core.models.Id
import csw.time.core.models.UTCTime
import org.apache.pekko.actor.typed.scaladsl.ActorContext

import scala.concurrent.ExecutionContextExecutor

class ConfigAssembly(ctx: ActorContext[TopLevelActorMessage], cswCtx: CswContext) extends ComponentHandlers(ctx, cswCtx) {

  import cswCtx._
  implicit val ec: ExecutionContextExecutor = ctx.executionContext
  private val log                           = loggerFactory.getLogger
  val locationService                       = HttpLocationServiceFactory.makeLocalClient(ctx.system)
  val configService =
    new Configservice1(ctx.system, locationService, ctx.executionContext, log)

  override def initialize(): Unit = {
    log.info("--------------config service handler file ")

    scala.concurrent.Future {
//      configService.checkFileExists()
//      configService.printMetaDataWithStatus()
//      configService.listAllFiles()
//      configService.readLookupTable()
      configService.createRgripConfig()
    }

  }

  override def onLocationTrackingEvent(trackingEvent: TrackingEvent): Unit = {}

  override def validateCommand(runId: Id, controlCommand: ControlCommand): CommandResponse.ValidateCommandResponse = Accepted(
    runId
  )

  override def onSubmit(runId: Id, controlCommand: ControlCommand): CommandResponse.SubmitResponse = Completed(runId)

  override def onOneway(runId: Id, controlCommand: ControlCommand): Unit = {}

  override def onDiagnosticMode(startTime: UTCTime, hint: String): Unit = {}

  override def onOperationsMode(): Unit = {}

  override def onShutdown(): Unit = {}

  override def onGoOffline(): Unit = {}

  override def onGoOnline(): Unit = {}
}
