package csw.sampleassembly

import csw.alarm.client.AlarmServiceFactory
import csw.alarm.models.AlarmSeverity.Okay
import csw.alarm.models.Key.AlarmKey
import scala.util.{Success, Failure}
import csw.command.api.scaladsl.CommandService
import csw.command.client.CommandServiceFactory
import csw.command.client.messages.TopLevelActorMessage
import csw.event.api.scaladsl.EventSubscription
import csw.framework.models.CswContext
import csw.framework.scaladsl.ComponentHandlers
import csw.location.api.models.ComponentType.HCD
import csw.location.api.models.Connection.PekkoConnection
import csw.location.api.models.TrackingEvent
import csw.params.commands.{CommandIssue, CommandName, CommandResponse, ControlCommand, Setup}
import csw.params.core.models.Id
import csw.params.commands.CommandResponse.*
import csw.time.core.models.UTCTime
import org.apache.pekko.actor.typed.scaladsl.ActorContext
import csw.location.api.models.{LocationRemoved, LocationUpdated, PekkoLocation, TrackingEvent}
import csw.params.core.generics.KeyType
import csw.params.events.*
import csw.prefix.models.Prefix
import csw.prefix.models.Subsystem.WFOS
import org.apache.pekko.Done
import org.apache.pekko.actor.typed.ActorSystem
import org.apache.pekko.util.Timeout

import scala.concurrent.duration.DurationInt
import scala.concurrent.{Await, ExecutionContextExecutor, Future}

class SampleassemblyHandlers1(ctx: ActorContext[TopLevelActorMessage], cswCtx: CswContext)
    extends ComponentHandlers(ctx, cswCtx) {

  private val prefix: Prefix = cswCtx.componentInfo.prefix
  import cswCtx._

  implicit val ec: ExecutionContextExecutor = ctx.executionContext
  implicit val timeout: Timeout             = Timeout(10.seconds)

//THIS below LINE IS REQUIRED FOR alarm service
  implicit val system: ActorSystem[?] = ctx.system
  // creating cliant alaram using host and port
  private val clientAPI1 = new AlarmServiceFactory().makeClientApi("localhost", 5225)
  // create alarm client using location service
  private val clientAPI2 = new AlarmServiceFactory().makeClientApi(locationService)
  val alarmKey           = AlarmKey(prefix, "temphigh")

  private val log = loggerFactory.getLogger
  // subscribe
  private val counterEventKey                                   = EventKey(Prefix("CSW.sampleHcd"), EventName("HcdCounter"))
  private val hcdCounterKey                                     = KeyType.IntKey.make("counter")
  private var maybeEventSubscription: Option[EventSubscription] = None

  // subscribe to stream event
  private val streamcounterEventKey = EventKey(Prefix("CSW.sampleHcd1"), EventName("HcdCounterEventstream"))
  private val streamhcdCounterKey   = KeyType.IntKey.make("counter1")

  private def processEvent(event: Event): Unit = {
    log.info(s"Assembly 1 now : $prefix received event: ${event.eventKey}")
    event match {
      case e: SystemEvent =>
        e.eventKey match {
          case `counterEventKey` =>
            val counter = e(hcdCounterKey).head
            counter match {
              case 101 =>
                val resultF: Future[Done] = clientAPI1.setSeverity(alarmKey, Okay)
                resultF.onComplete {
                  case Success(_) =>
                    println(s"---------------------Severity for alarm in counterEventkey ${alarmKey.name} set to ")
                  case Failure(ex) =>
                    println(s"------------------------Error setting severity for alarm  in counterevent key ${alarmKey.name}: ")
                }
            }
            log.info(s" akshay printing Counter = $counter")
          case `streamcounterEventKey` =>
            val counter11 = e(streamhcdCounterKey).head
            counter11 match {
              case 101 =>
                val resultF: Future[Done] = clientAPI1.setSeverity(alarmKey, Okay)
                resultF.onComplete {
                  case Success(_)  => println(s"---------------------Severity for alarm ${alarmKey.name} set to ")
                  case Failure(ex) => println(s"------------------------Error setting severity for alarm ${alarmKey.name}: ")
                }
            }
            log.info(s" akshay g using alaram service  printing stream of  Counter = $counter11")
          case _ => log.warn("Unexpected event received.")
        }
      case _: ObserveEvent => log.warn("Unexpected ObserveEvent received.") // not expected
    }
  }

  // for streamevent  subscribe
  private def streamsubscribeToHcd(): EventSubscription = {
    log.info(s"Assembly: $prefix starting strean event subscription by akshay.")
    eventService.defaultSubscriber.subscribeCallback(Set(streamcounterEventKey), processEvent)
  }

  private def subscribeToHcd(): EventSubscription = {
    log.info(s"Assembly: $prefix starting subscription by akshay.")
    eventService.defaultSubscriber.subscribeCallback(Set(counterEventKey), processEvent)
  }

  private var hcdcommandService: Option[CommandService] = None
  override def initialize(): Unit = {
    log.info("new assemblycomponent1 initilizing  by ak47.....")
    maybeEventSubscription = Some(streamsubscribeToHcd())

  }

  import csw.location.api.models.Connection.PekkoConnection
  import csw.location.api.models.{ComponentId, ComponentType}

  private val hcdHandler1Connection                      = PekkoConnection(ComponentId(Prefix("CSW.sampleHcd1"), HCD))
  private var hcdHandler1Service: Option[CommandService] = None

  private def sendCommandSequence(): Unit = {
    hcdHandler1Service.foreach { service => // <-- use hcdHandler1Service
      val prefix = Prefix("CSW.sampleAssembly")

      val setup1 = Setup(prefix, CommandName("motorOn")).add(KeyType.CharKey.make("axis").set('X'))
      val setup2 = Setup(prefix, CommandName("setSpeed")).add(KeyType.IntKey.make("speed").set(1000))
      val setup3 = Setup(prefix, CommandName("setMode")).add(KeyType.StringKey.make("mode").set("AUTO"))

      Seq(setup1, setup2, setup3).foreach { cmd =>
        val response = Await.result(service.submitAndWait(cmd), 10.seconds)
        response match {
          case CommandResponse.Completed(runId, result) =>
            log.info(
              s" response  ***************************************************************************Command ${cmd.commandName} completed successfully: runId=$runId, result=$result"
            )
          case other =>
            log.error(s"Command ${cmd.commandName} response: $other")
        }
      }
    }
  }

  override def onLocationTrackingEvent(trackingEvent: TrackingEvent): Unit = {
    log.info(s"onLocationEvent received : $trackingEvent")

    trackingEvent match {
      case LocationUpdated(location) if location.connection == hcdHandler1Connection =>
        val pekkoLocation = location.asInstanceOf[PekkoLocation]
        hcdHandler1Service = Some(CommandServiceFactory.make(pekkoLocation)(ctx.system))
        log.info(s"Connected to HCD at : ${pekkoLocation.connection.name}")

        // Send sequence of commands
        sendCommandSequence()

        // Subscribe to events if not already
        if (maybeEventSubscription.isEmpty)
          maybeEventSubscription = Some(subscribeToHcd())

      case LocationUpdated(location) =>
        // Other HCD became available
        log.info(s"Other HCD updated: ${location.connection.name}")

      case LocationRemoved(connection) if connection == hcdHandler1Connection =>
        log.warn(s"HCD at $connection is no longer available")
        hcdHandler1Service = None

      case LocationRemoved(connection) =>
        log.warn(s"Other HCD disconnected: $connection")

      case _ =>
        // Ignore other types of tracking events
        log.debug(s"Ignoring unknown tracking event: $trackingEvent")
    }
  }

  override def validateCommand(runId: Id, controlCommand: ControlCommand): ValidateCommandResponse = Accepted(runId)

  override def onSubmit(runId: Id, controlCommand: ControlCommand): SubmitResponse = {
    hcdHandler1Service match {
      case Some(service) =>
        log.info(s"forwarding $controlCommand to hcdHandler1")
        service.submit(controlCommand)
        Started(runId)
      case None =>
        log.error("no hcdHandler1 available to forward command")
        Invalid(runId, CommandIssue.IdNotAvailableIssue("No HCD available to forward command"))

    }

  }

  override def onOneway(runId: Id, controlCommand: ControlCommand): Unit = {}

  override def onShutdown(): Unit = {}

  override def onGoOffline(): Unit = {}

  override def onGoOnline(): Unit = {
    println("hello im inside ongoonline")
  }

  override def onDiagnosticMode(startTime: UTCTime, hint: String): Unit = {}

  override def onOperationsMode(): Unit = {}
}
