// this assembly recives single event from samplehcdhandler2

package csw.sampleassembly
import scala.util.control.NonFatal
import scala.util.{Failure, Success}
import csw.alarm.api.scaladsl.AlarmService
import csw.alarm.client.AlarmServiceFactory
import csw.alarm.models.AlarmSeverity
import csw.alarm.models.AlarmSeverity.Okay
import csw.alarm.models.Key.AlarmKey
import csw.command.client.messages.TopLevelActorMessage
import csw.event.api.scaladsl.EventSubscription
import csw.framework.models.CswContext
import csw.framework.scaladsl.ComponentHandlers
import csw.location.api.models.{LocationRemoved, LocationUpdated, TrackingEvent}
import csw.params.commands.{CommandResponse, ControlCommand}
import csw.params.core.generics.KeyType
import csw.params.core.models.Id
import csw.params.events.{Event, EventKey, EventName, ObserveEvent, SystemEvent}
import csw.prefix.models.Prefix
import csw.time.core.models.UTCTime
import org.apache.pekko.Done
import org.apache.pekko.actor.typed.ActorSystem
import org.apache.pekko.actor.typed.scaladsl.ActorContext

import scala.concurrent.{ExecutionContextExecutor, Future}
import csw.sampleassembly.AlaramServiceFile

class SampleassemblyHandlers2(ctx: ActorContext[TopLevelActorMessage], cswCtx: CswContext)
    extends ComponentHandlers(ctx, cswCtx) {

  import cswCtx._

  implicit val ec: ExecutionContextExecutor = ctx.executionContext
  private val log                           = loggerFactory.getLogger

  // creating instance of alaramservicefile
  private val alarmServiceFile = new AlaramServiceFile(cswCtx.locationService)

  // pass AlarmServiceFile to helper
  private val helper = new Alaramservicehelper(alarmServiceFile)

  override def initialize(): Unit = {
    log.info(" initializing assemblyhandlers2 ..............assemblyhandler 2")
    alarmServiceFile.subscribeAggregatedSeverityCallback()
  }

  // alaram service

  // Alarm service client (auto-discovers alarm service via location service)

  // HCD actor system is used implicitly
  implicit val system: ActorSystem[_] = ctx.system
  private val clientAPI: AlarmService = new AlarmServiceFactory().makeClientApi(cswCtx.locationService)

  // Define the alarm key (must match alarms.conf)

  private val motorOverheatAlarm = AlarmKey(Prefix("CSW.sampleAssembly2"), "overHeat")

  // subscribe
  // i declared a event publishing in samplehcdHandlers2 in there also idefined countervent here we need to
  // do below  here eventkey matches the prefix and event name from the hcd it should match the prefix and event name defined in hcd
  private val counterEventKey                                   = EventKey(Prefix("CSW.sampleHcd2"), EventName("Hcd2Counter"))
  private val hcdCounterKey                                     = KeyType.IntKey.make("counterHCD2")
  private var maybeEventSubscription: Option[EventSubscription] = None

  private def processEvent(event: Event): Unit = {
    log.info(s"Assembly: $Prefix received event: ${event.eventKey}")
    event match {
      case e: SystemEvent =>
        e.eventKey match {
          case `counterEventKey` =>
            val resultF: Future[Done] = clientAPI.setSeverity(motorOverheatAlarm, Okay)
            // above used alaram service in that clientAPI is created above and motorOverheatAlaram is also created above
            // verify those
            resultF.onComplete {
              case Success(_) =>
                alarmServiceFile.readMetadata()
                println(s"---------------------Severity for alarm in counterEventkey ${motorOverheatAlarm.name} set to ")
              case Failure(ex) =>
                println(
                  s"------------------------Error setting severity for alarm  in counterevent key ${motorOverheatAlarm.name}: "
                )
            }
            val counter = e(hcdCounterKey).head
            log.info(s" printing single event counter value  = $counter")
          case _ => log.warn("Unexpected event received.")
        }
      case _: ObserveEvent => log.warn("Unexpected ObserveEvent received.") // not expected
    }
  }

  private def subscribeToHcd(): EventSubscription = {
    log.info(s"Assembly: $Prefix starting subscription to single event of hcdhandler2 from assembly handler2.")
    eventService.defaultSubscriber.subscribeCallback(Set(counterEventKey), processEvent)
  }

  // subscribing for generator event
  private val tempEventKey = EventKey(Prefix("CSW.sampleHcd2"), EventName("temperatureValue"))
  private val tempKey      = KeyType.IntKey.make("temperature")
  // private var maybeEventSubscription: Option[EventSubscription] = None

  private def processEvent2(event: Event): Unit = {
    log.info(s"Assembly: $Prefix received event: ${event.eventKey}")
    event match {
      case e: SystemEvent =>
        e.eventKey match {
          case `tempEventKey` =>
            val tempcounter = e(tempKey).head
            log.info(s" printing generator event in assemblyhandler2  = $tempcounter")
          case _ => log.warn("Unexpected event received.")
        }
      case _: ObserveEvent => log.warn("Unexpected ObserveEvent received.") // not expected
    }
  }

  private def subscribeToGeneratorEvent(): EventSubscription = {
    log.info(s"Assembly: $Prefix starting subscription to generator event of hcdhandler2 from assemblyhandler2.")
    eventService.defaultSubscriber.subscribeCallback(Set(tempEventKey), processEvent2)
  }

  // subscribing for stream event
  private val streamEventKey = EventKey(Prefix("CSW.sampleHcd2"), EventName("streamName"))
  private val streamTypeKey  = KeyType.IntKey.make("streamEvent")

  private def subscribeToStreamEvent(): EventSubscription = {
    log.info(s"Assembly: $Prefix starting subscription to stream event of hcdhandler2 by assemblyhandller2.")
    eventService.defaultSubscriber.subscribeCallback(Set(streamEventKey), processEvent3)
  }

  private def processEvent3(event: Event): Unit = {
    log.info(s"Assembly: $Prefix received event: ${event.eventKey}")
    event match {
      case e: SystemEvent =>
        e.eventKey match {
          case `streamEventKey` =>
            val streamCounter = e(streamTypeKey).head
            try {
              helper.matchingalaram(streamCounter) // calling alaramservice helper function
            }
            catch {
              case NonFatal(ex) =>
                log.error(s"Error while handling stream alarm: ${ex.getMessage}")
            }
            log.info(s" printing stream event counter   = $streamCounter")
          case _ => log.warn("Unexpected event received.")
        }
      case _: ObserveEvent => log.warn("Unexpected ObserveEvent received.") // not expected
    }
  }

  override def onLocationTrackingEvent(trackingEvent: TrackingEvent): Unit = {
    log.info(s"onLocationEvent recived : $trackingEvent")
    trackingEvent match {
      case LocationUpdated(location) =>
        maybeEventSubscription = Some(subscribeToHcd())
        // subscribing to stream event
        // maybeEventSubscription = Some(subscribeToGeneratorEvent())
        maybeEventSubscription = Some(subscribeToStreamEvent())

      case LocationRemoved(connection) =>
        log.warn(s"HCD at $connection is no longer available")

    }
  }

  override def validateCommand(runId: Id, controlCommand: ControlCommand): CommandResponse.ValidateCommandResponse = ???

  override def onSubmit(runId: Id, controlCommand: ControlCommand): CommandResponse.SubmitResponse = ???

  override def onOneway(runId: Id, controlCommand: ControlCommand): Unit = ???

  override def onDiagnosticMode(startTime: UTCTime, hint: String): Unit = ???

  override def onOperationsMode(): Unit = ???

  override def onShutdown(): Unit = ???

  override def onGoOffline(): Unit = ???

  override def onGoOnline(): Unit = ???
}
