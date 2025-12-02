// in this file  we are doing sending command to samplehcdhandlers ,subscribe to samplehcdhandles event

package csw.sampleassembly

import csw.command.api.scaladsl.CommandService
import csw.command.client.CommandServiceFactory
import org.apache.pekko.actor.typed.scaladsl.ActorContext
import csw.command.client.messages.TopLevelActorMessage
import csw.event.api.scaladsl.EventSubscription
import csw.framework.models.CswContext
import csw.framework.scaladsl.ComponentHandlers
import csw.location.api.models.ComponentType.HCD
import csw.location.api.models.Connection.PekkoConnection
import csw.location.api.models.{ComponentId, ComponentType, LocationRemoved, LocationUpdated, PekkoLocation, TrackingEvent}
import csw.params.commands.CommandResponse.*
import csw.params.commands.{CommandName, ControlCommand, Setup}
import csw.params.core.generics.KeyType
import csw.time.core.models.UTCTime
import csw.params.core.models.Id
import csw.params.events.{Event, EventKey, EventName, ObserveEvent, SystemEvent}
import csw.prefix.models.Prefix
import org.apache.pekko.actor.typed.{ActorSystem, SpawnProtocol}
import org.apache.pekko.util.{ByteString, Timeout}

import scala.concurrent.duration.DurationInt
import scala.concurrent.{Await, ExecutionContextExecutor, Future}

/**
 * Domain specific logic should be written in below handlers.
 * This handlers gets invoked when component receives messages/commands from other component/entity.
 * For example, if one component sends Submit(Setup(args)) command to Samplehcd,
 * This will be first validated in the supervisor and then forwarded to Component TLA which first invokes validateCommand hook
 * and if validation is successful, then onSubmit hook gets invoked.
 * You can find more information on this here : https://tmtsoftware.github.io/csw/commons/framework.html
 */
class SampleassemblyHandlers(ctx: ActorContext[TopLevelActorMessage], cswCtx: CswContext) extends ComponentHandlers(ctx, cswCtx) {

  import cswCtx._
  implicit val ec: ExecutionContextExecutor = ctx.executionContext
  private val log                           = loggerFactory.getLogger
  private val prefix: Prefix                = cswCtx.componentInfo.prefix

  implicit val timeout: Timeout = Timeout(10.seconds)

  // subscribe
  private val counterEventKey = EventKey(Prefix("CSW.sampleHcd1"), EventName("HcdCounterEvent2"))
  private val hcdCounterKey   = KeyType.IntKey.make("counter")
  private var maybeEventSubscription: Option[EventSubscription] = None

  private def processEvent(event: Event): Unit = {
    log.info(s"Assembly: $prefix received event: ${event.eventKey}")
    event match {
      case e: SystemEvent =>
        e.eventKey match {
          case `counterEventKey` =>
            val counter = e(hcdCounterKey).head
            log.info(s" akshay printing Counter in default assembly handler  = $counter")
          case _ => log.warn("Unexpected event received.")
        }
      case _: ObserveEvent => log.warn("Unexpected ObserveEvent received.") // not expected
    }
  }

  private def subscribeToHcd(): EventSubscription = {
    log.info(s"Assembly: $prefix starting subscription of default assembly to hcd  by akshay.")
    eventService.defaultSubscriber.subscribeCallback(Set(counterEventKey), processEvent)
  }

  // 1. Define connection and resolve location
  private val connection              = PekkoConnection(ComponentId(Prefix("CSW.sampleHcd"), ComponentType.HCD))
  private val location: PekkoLocation = Await.result(locationService.resolve(connection, 5.seconds), 5.seconds).get

  // 2. Create CommandService
  private val hcdCommandService = CommandServiceFactory.make(location)(ctx.system)

  // 3. Command sending function
  private def sendMotorCommand(): Unit = {
    val axisKey = KeyType.CharKey.make("axis")
    val setup   = Setup(Prefix("CSW.sampleAssembly"), CommandName("motorOn")).add(axisKey.set('X'))

    val response = Await.result(hcdCommandService.submitAndWait(setup), 10.seconds)
    response match {
      case csw.params.commands.CommandResponse.Completed(runId, result) =>
        log.info(s"Command completed successfully: runId=$runId, result=$result")
      case other =>
        log.error(s"Command response: $other")
    }
  }

  override def initialize(): Unit = {
    log.info("Initializing sampleAssembly by akshay...")
    println("hello in side initilize in sampleassemblyhandlers")

  }

  override def onLocationTrackingEvent(trackingEvent: TrackingEvent): Unit = {
    log.info(s"onLocationEvent recived : $trackingEvent")
    trackingEvent match {
      case LocationUpdated(location) =>
//        val pekkoLocation     = location.asInstanceOf[PekkoLocation]
//        val hcdcommandService = CommandServiceFactory.make(pekkoLocation)(ctx.system)
        // log.info(s"connected to HCD at : ${pekkoLocation.connection.name}")
        sendMotorCommand()
      // maybeEventSubscription = Some(subscribeToHcd())
      case LocationRemoved(connection) =>
        log.warn(s"HCD at $connection is no longer available")

    }
  }

  override def validateCommand(runId: Id, controlCommand: ControlCommand): ValidateCommandResponse = Accepted(runId)

  override def onSubmit(runId: Id, controlCommand: ControlCommand): SubmitResponse = Completed(runId)

  override def onOneway(runId: Id, controlCommand: ControlCommand): Unit = {}

  override def onShutdown(): Unit = {}

  override def onGoOffline(): Unit = {}

  override def onGoOnline(): Unit = {
    println("hello im inside ongoonline")
  }

  override def onDiagnosticMode(startTime: UTCTime, hint: String): Unit = {}

  override def onOperationsMode(): Unit = {}

}
