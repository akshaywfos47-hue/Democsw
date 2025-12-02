package csw.sampleassembly

import csw.command.client.messages.TopLevelActorMessage
import csw.framework.models.CswContext
import csw.framework.scaladsl.ComponentHandlers
import csw.location.api.models.TrackingEvent
import csw.params.commands.{CommandResponse, ControlCommand}
import csw.params.core.models.Id
import csw.time.core.models.UTCTime
import org.apache.pekko.actor.typed.scaladsl.ActorContext

import scala.concurrent.ExecutionContextExecutor

class SampleassemblyHandlers2(ctx: ActorContext[TopLevelActorMessage], cswCtx: CswContext)
    extends ComponentHandlers(ctx, cswCtx) {

  import cswCtx._

  implicit val ec: ExecutionContextExecutor = ctx.executionContext
  private val log                           = loggerFactory.getLogger

  override def initialize(): Unit = {
    log.info(" initializing hcdhandlers2 ..............hcdhandler 2")
  }

  override def onLocationTrackingEvent(trackingEvent: TrackingEvent): Unit = ???

  override def validateCommand(runId: Id, controlCommand: ControlCommand): CommandResponse.ValidateCommandResponse = ???

  override def onSubmit(runId: Id, controlCommand: ControlCommand): CommandResponse.SubmitResponse = ???

  override def onOneway(runId: Id, controlCommand: ControlCommand): Unit = ???

  override def onDiagnosticMode(startTime: UTCTime, hint: String): Unit = ???

  override def onOperationsMode(): Unit = ???

  override def onShutdown(): Unit = ???

  override def onGoOffline(): Unit = ???

  override def onGoOnline(): Unit = ???
}
