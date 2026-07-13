//it sends single event to sampleassemblyhandlers2

package csw.samplehcd

import csw.command.client.messages.TopLevelActorMessage
import csw.command.client.models.framework.ComponentInfo
import csw.event.api.exceptions.PublishFailure
import csw.framework.models.CswContext
import csw.framework.scaladsl.ComponentHandlers
import csw.location.api.models.TrackingEvent
import csw.params.commands.CommandResponse.{Accepted, Completed}
import csw.params.commands.{CommandResponse, ControlCommand}
import csw.params.core.generics.KeyType
import csw.params.core.models.Id
import csw.params.events.{Event, EventName, SystemEvent}
import csw.prefix.models.Prefix
import csw.time.core.models.UTCTime
import org.apache.pekko.actor.Cancellable
import org.apache.pekko.Done
import org.apache.pekko.actor.typed.scaladsl.ActorContext
import org.apache.pekko.stream.scaladsl.{Keep, Source}

import scala.concurrent.duration.DurationInt
import scala.concurrent.{ExecutionContextExecutor, Future}

class SamplehcdHandlers2(ctx: ActorContext[TopLevelActorMessage], cswCtx: CswContext) extends ComponentHandlers(ctx, cswCtx) {

  import cswCtx._

  implicit val ec: ExecutionContextExecutor = ctx.executionContext
  private val log                           = loggerFactory.getLogger

  override def initialize(): Unit = {
    log.info(" initializing hcdhandlers2 ..............hcdhandler 2")
    val paramsMethods = new ParamsMethods()
    paramsMethods.printvalues()
    singleEvent(componentInfo)
    publishEventStream() // publishing event stream
    startEventGenerator() // i commented this because it is from eventgenerator ,when it starts we not able to stop so i commented it later will i try to resolve

  }
//CREATING EVENT SERVICE WITH REQUIREMENTS FOR SINGLE EVENT
  private val prefix         = Prefix("CSW.sampleHcd2") // must match your component prefix
  private val counterKey     = KeyType.IntKey.make("counterHCD2")
  private val eventName      = EventName("Hcd2Counter")
  private val eventPublisher = cswCtx.eventService.defaultPublisher
  private var countervalue   = 0

  // publishing event

  def singleEvent(componentInfo: ComponentInfo): Future[Done] =
    // #single-event
    {
      countervalue += 2
      val event = SystemEvent(componentInfo.prefix, EventName("Hcd2Counter")).add(counterKey.set(countervalue))
      // or we can declare event like belo also event and event1 re creating events
      val event1 = SystemEvent(prefix, eventName).add(counterKey.set(countervalue))
      log.info(s"Publishing single event in oldhcd handler: $event")

      // eventPublisher.publish(event)
      // or we can publish event like below also
      eventPublisher.publish(event).recover { case ex: Throwable =>
        log.error("Failed to publish event", ex = ex)
        Done //  Return type matches Future[Done]
      }
    }
    // CREATING EVENT SERVICE WITH REQUIREMENTS FOR GENERATOR  EVENT
  private val tempprefix    = Prefix("CSW.sampleHcd2") // must match your component prefix
  private val tempeventKey  = KeyType.IntKey.make("temperature")
  private val tempeventName = EventName("temperaturValue")
  //  private val eventPublisher = cswCtx.eventService.defaultPublisher
  private var tempvalue                        = 0
  private var cancellable: Option[Cancellable] = None // this is belongs to event generator

  private def eventGenerator(): Option[SystemEvent] = {
    tempvalue += 1

    tempvalue match {
      case x if x <= 10 =>
        val event = SystemEvent(tempprefix, tempeventName).add(tempeventKey.set(tempvalue))
        log.info(s"Generated event: $event")
        Some(event) // publish this event

      case x if x > 10 =>
        // stop periodic publishing
        cancellable.foreach(_.cancel())
        log.info("Stopped periodic event publishing.")
        None //  return None because we don’t want to publish any more events
    }
  }

// call eventpublisher.publish inside cancallable, cancable is used to stop the event publishing it is from peeko
//otherwise it will not stop
  def startEventGenerator(): Unit = {
    val interval = 500.millis
    cancellable = Some(
      eventPublisher.publish(
        eventGenerator(),
        interval
      )
    )

  }

  // stream event
  private val streamprefix    = Prefix("CSW.sampleHcd2") // must match your component prefix
  private val streameventKey  = KeyType.IntKey.make("streamEvent")
  private val streameventname = EventName("streamName")

  // Create a stream: numbers 1 to 10
  def publishEventStream(n: Int = 10): Future[Done] = {

    // Helper function to create events
    def makeEvent(i: Int, prefix: Prefix, name: EventName) =
      SystemEvent(prefix, name).add(streameventKey.set(i))

    // Error handler for failed events
    def onError(failure: PublishFailure): Unit =
      log.error(s"Publish failed for event: [${failure.event}]", ex = failure.cause)

    // Create a stream of events from 1 to n
    val eventStream: Source[SystemEvent, Future[Done]] = Source(1 to n)
      .throttle(1, 2.second)
      .map(i => makeEvent(i, streamprefix, streameventname))
      .watchTermination()(Keep.right) // Keeps a Future[Done] that completes when stream finishes

    // Publish the stream asynchronously
    eventPublisher.publish(eventStream, failure => onError(failure))
  }

  override def onLocationTrackingEvent(trackingEvent: TrackingEvent): Unit = {}

  override def validateCommand(runId: Id, controlCommand: ControlCommand): CommandResponse.ValidateCommandResponse = {
    Accepted(runId)
  }

  override def onSubmit(runId: Id, controlCommand: ControlCommand): CommandResponse.SubmitResponse = {
    Completed(runId)
  }

  override def onOneway(runId: Id, controlCommand: ControlCommand): Unit = {}

  override def onDiagnosticMode(startTime: UTCTime, hint: String): Unit = {}

  override def onOperationsMode(): Unit = {}

  override def onShutdown(): Unit = {}

  override def onGoOffline(): Unit = {}

  override def onGoOnline(): Unit = {}
}
