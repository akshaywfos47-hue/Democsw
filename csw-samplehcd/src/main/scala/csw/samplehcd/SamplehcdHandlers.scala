package csw.samplehcd
import java.time.Duration
import org.apache.pekko.actor.typed.scaladsl.ActorContext
import csw.command.client.messages.TopLevelActorMessage
import csw.framework.models.CswContext
import csw.framework.scaladsl.ComponentHandlers
import csw.location.api.models.TrackingEvent
import csw.params.commands.CommandResponse.*
import csw.params.commands.{ControlCommand, Observe, Setup}
import csw.time.core.models.UTCTime
import csw.params.core.models.Id
import csw.params.core.generics.KeyType
import csw.params.events.{EventName, SystemEvent}
import csw.prefix.models.Prefix
import csw.time.scheduler
import org.apache.pekko.Done

import scala.concurrent.ExecutionContextExecutor
import scala.concurrent.duration.*

class SamplehcdHandlers(ctx: ActorContext[TopLevelActorMessage], cswCtx: CswContext) extends ComponentHandlers(ctx, cswCtx) {

  import cswCtx._
  implicit val ec: ExecutionContextExecutor = ctx.executionContext
  private val log                           = loggerFactory.getLogger

  // publishing event
  private val prefix         = Prefix("CSW.sampleHcd") // must match your component prefix
  private val counterKey     = KeyType.IntKey.make("counter")
  private val eventName      = EventName("HcdCounter")
  private val eventPublisher = cswCtx.eventService.defaultPublisher
  private var countervalue   = 0

  private def publishSingleEvent(): Unit = {
    countervalue += 2
    import scala.concurrent.ExecutionContext.Implicits.global

    val event = SystemEvent(prefix, eventName).add(counterKey.set(countervalue))
    log.info(s"Publishing single event in oldhcd handler: $event")

    eventPublisher.publish(event).recover { case ex: Throwable =>
      log.error("Failed to publish event", ex = ex)
      Done // ✅ Return type matches Future[Done]
    }
  }

  override def initialize(): Unit = {
    log.info("Initializing sampleHcd  by akshay ...")
    // publishSingleEvent()
  }

  override def onLocationTrackingEvent(trackingEvent: TrackingEvent): Unit = {}

  override def validateCommand(runId: Id, controlCommand: ControlCommand): ValidateCommandResponse = Accepted(runId)

  override def onSubmit(runId: Id, controlCommand: ControlCommand): SubmitResponse = {
    log.info(s"HCD received command : $controlCommand")

    controlCommand match {
      case setup: Setup =>
        log.info(
          s"Executing setup  by akshay +=========================================================================================================================================================== ${setup.commandName}"
        )

      case observe: Observe =>
        log.info(
          s"Executing observe command  ==========================================================================================================="
        )

      case _ =>
        log.warn(
          "Unknown command received ==========================================================================================================================="
        )
    }

    Completed(runId)
  }

  override def onOneway(runId: Id, controlCommand: ControlCommand): Unit = {}

  override def onShutdown(): Unit                                       = {}
  override def onGoOffline(): Unit                                      = {}
  override def onGoOnline(): Unit                                       = {}
  override def onDiagnosticMode(startTime: UTCTime, hint: String): Unit = {}
  override def onOperationsMode(): Unit                                 = {}
}
