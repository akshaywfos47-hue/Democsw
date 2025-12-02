package csw.samplehcd

import csw.command.client.messages.TopLevelActorMessage
import org.apache.pekko.actor.typed.ActorSystem
import csw.event.api.exceptions.PublishFailure
import csw.framework.models.CswContext
import csw.framework.scaladsl.ComponentHandlers
import csw.location.api.models.TrackingEvent
import csw.params.commands.CommandResponse.{Accepted, Completed}
import csw.params.commands.{CommandResponse, ControlCommand}
import csw.params.core.generics.KeyType
import csw.params.core.models.Id
import csw.params.events.{EventName, SystemEvent}
import csw.prefix.models.Prefix
import csw.time.core.models.UTCTime
import org.apache.pekko.Done
import org.apache.pekko.actor.Cancellable
import org.apache.pekko.actor.typed.scaladsl.ActorContext
import org.apache.pekko.stream.scaladsl.{Keep, Source}

import scala.concurrent.{ExecutionContextExecutor, Future}
import scala.concurrent.duration.DurationInt
import csw.alarm.api.scaladsl.{AlarmService}
import csw.alarm.client.AlarmServiceFactory
import csw.alarm.models.AlarmSeverity
import csw.alarm.models.Key.AlarmKey

class SamplehcdHandlers1(ctx: ActorContext[TopLevelActorMessage], cswCtx: CswContext) extends ComponentHandlers(ctx, cswCtx) {

  import cswCtx._
  implicit val ec: ExecutionContextExecutor = ctx.executionContext
  private val log                           = loggerFactory.getLogger

  // --- EVENT PUBLISHING SETUP ---
  private val prefix         = Prefix("CSW.sampleHcd1")       // Unique ID for this HCD
  private val counterKey     = KeyType.IntKey.make("counter") // Key for event data
  private val eventName      = EventName("HcdCounterEvent2")  // Event name
  private val eventPublisher = cswCtx.eventService.defaultPublisher

  // event publishing using event stream
  // Counter and event keys
  // private val prefix = Prefix("CSW.sampleHcd")
  private val streamcounterKey = KeyType.IntKey.make("counter1")
  private val streameventName  = EventName("HcdCounterEventstream")
  // private val eventPublisher = cswCtx.eventService.defaultPublisher

  private var counterValue                     = 100
  private var cancellable: Option[Cancellable] = None // Handle to stop publishing later if needed

  private def eventGenerator(): Option[SystemEvent] = {
    counterValue += 1

    counterValue match {
      case x if x <= 110 =>
        val event = SystemEvent(prefix, eventName).add(counterKey.set(counterValue))
        log.info(s"Generated event: $event")
        Some(event) // publish this event

      case x if x > 110 =>
        // stop periodic publishing
        cancellable.foreach(_.cancel())
        log.info("Stopped periodic event publishing.")
        None // ❌ return None because we don’t want to publish any more events
    }
  }

  def publishEventStream(n: Int = 10): Future[Done] = {

    // Helper function to create events
    def makeEvent(i: Int, prefix: Prefix, name: EventName) =
      SystemEvent(prefix, name).add(streamcounterKey.set(i))

    // Error handler for failed events
    def onError(failure: PublishFailure): Unit =
      log.error(s"Publish failed for event: [${failure.event}]", ex = failure.cause)

    // Create a stream of events from 1 to n
    val eventStream: Source[SystemEvent, Future[Done]] = Source(1 to n)
      .map(i => makeEvent(i, prefix, streameventName))
      .watchTermination()(Keep.right) // Keeps a Future[Done] that completes when stream finishes

    // Publish the stream asynchronously
    eventPublisher.publish(eventStream, failure => onError(failure))
  }

  // alaram service

  // Alarm service client (auto-discovers alarm service via location service)

  // HCD actor system is used implicitly
  implicit val system: ActorSystem[_]    = ctx.system
  private val alarmService: AlarmService = new AlarmServiceFactory().makeClientApi(cswCtx.locationService)

  // Define the alarm key (must match alarms.conf)

  private val motorOverheatAlarm = AlarmKey(Prefix("csw.samplehcd1"), "motorOverheat")

  override def initialize(): Unit = {
    log.info(s"SampleHcdHandlers1 initializing... starting event generator and prefix is : $componentInfo.prefix")
    publishEventStream()
    // Publish every 5 second
    val interval = 2.second

    // Start publishing periodically
    cancellable = Some(
      eventPublisher.publish(
        eventGenerator(),
        interval,
        failure => log.error(s"Failed to publish event: ${failure.event}", ex = failure.cause)
      )
    )
  }

  override def onLocationTrackingEvent(trackingEvent: TrackingEvent): Unit = {}

  override def validateCommand(runId: Id, controlCommand: ControlCommand): CommandResponse.ValidateCommandResponse = Accepted(
    runId
  )

  override def onSubmit(runId: Id, controlCommand: ControlCommand): CommandResponse.SubmitResponse = {
    controlCommand.commandName.name match {

      case "motorOn" =>
        val axis = controlCommand.paramSet.find(_.keyName == "axis").map(_.head).getOrElse('X')
        log.info(s"Motor turned ON for axis ============+++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++: $axis")
        Completed(runId)

      case "setSpeed" =>
        val speed = controlCommand.paramSet
          .find(_.keyName == "speed")
          .map(_.values.head.asInstanceOf[Int])
          .getOrElse(100)

        log.info(s"Motor speed set to ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++: $speed")
        if (speed > 500) {
          log.warn(
            s" ////////////////////////////////////////////////////////////////////Speed $speed too high! Raising WARNING alarm."
          )
          alarmService.setSeverity(motorOverheatAlarm, AlarmSeverity.Warning)
        }
        else {
          log.warn("////////////////////////////////////////////////////////////////////////speed is norman ")
          alarmService.setSeverity(motorOverheatAlarm, AlarmSeverity.Okay)
        }
        Completed(runId)

      case "setMode" =>
        val mode = controlCommand.paramSet.find(_.keyName == "mode").map(_.head).getOrElse("AUTO")
        log.info(s"Motor mode set to  ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++: $mode")
        Completed(runId)

      case other =>
        log.warn(s"Received unknown command++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++: $other")
        CommandResponse.Invalid(runId, csw.params.commands.CommandIssue.UnsupportedCommandIssue(s"Unknown command: $other"))
    }
  }

  override def onOneway(runId: Id, controlCommand: ControlCommand): Unit = {}

  override def onDiagnosticMode(startTime: UTCTime, hint: String): Unit = {}

  override def onOperationsMode(): Unit = {}

  override def onShutdown(): Unit = {}

  override def onGoOffline(): Unit = {}

  override def onGoOnline(): Unit = {}
}
