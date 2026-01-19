package csw.sampleassembly

import scala.util.{Failure, Success}
import com.typesafe.config.ConfigFactory
import csw.alarm.api.scaladsl.{AlarmService, AlarmSubscription}
import csw.alarm.client.AlarmServiceFactory
import csw.alarm.models.AlarmSeverity.{Critical, Okay, Warning}
import csw.alarm.models.{AlarmHealth, AlarmSeverity, FullAlarmSeverity}
import csw.alarm.models.Key.{AlarmKey, ComponentKey, SubsystemKey}
import csw.location.api.scaladsl.LocationService
import csw.prefix.models.Prefix
import csw.prefix.models.Subsystem.CSW
import org.apache.pekko.Done
import org.apache.pekko.actor.typed.{ActorSystem, Behavior}
import org.apache.pekko.actor.typed.scaladsl.Behaviors

import scala.concurrent.{ExecutionContextExecutor, Future}

class AlaramServiceFile(locationService: LocationService) {

  implicit val ec: ExecutionContextExecutor = scala.concurrent.ExecutionContext.global

  // 1. Create ActorSystem (required)
  implicit val system: ActorSystem[Nothing] =
    ActorSystem(Behaviors.empty, "AlarmSystem")

  // 2. Create admin API
  private val adminAPI = new AlarmServiceFactory().makeAdminApi(locationService)
  // prefix and names(overheat) are should be match to alarm config file
  private val motorAlarmKey  = AlarmKey(Prefix("CSW.sampleAssembly2"), "overHeat")
  private val motorAlarmKey1 = AlarmKey(Prefix("CSW.sampleAssembly2"), "overcount")

  // 3. Load alarms.conf ,loading of alaram is required only once after defining new alaram or if wi run reset
  // operation,when we run init it stores in alarm store permanently
  def loadAlarms() = {
    val config = ConfigFactory.parseResources("alarms.conf")
    adminAPI.initAlarms(config) // returns Future[Done]
  }
//setting severity of 2nd alaram
  def setSeverity() = {
    val resultF: Future[Done] = adminAPI.setSeverity(motorAlarmKey, Okay)
    resultF.onComplete {
      case Success(_) =>
        println(s"-- setting second alaram to Severity for alarm in counterEventkey ${motorAlarmKey.name} set to warning ")
      case Failure(ex) =>
        println(
          s"------------------------Error setting severity for alarm  in counterevent key ${motorAlarmKey.name}: "
        )
    }
  }

  def setSeverity1() = {
    val resultF: Future[Done] = adminAPI.setSeverity(motorAlarmKey, Warning)
    resultF.onComplete {
      case Success(_) =>
        println(s"-- setting second alaram to Severity for alarm in counterEventkey ${motorAlarmKey.name} set to warning ")
      case Failure(ex) =>
        println(
          s"------------------------Error setting severity for alarm  in counterevent key ${motorAlarmKey.name}: "
        )
    }
  }

  // setting severity method ,we used it in processevent3
  def updateSeverity(alarmKey: AlarmKey, severity: AlarmSeverity): Unit = {

    val resultF: Future[Done] = adminAPI.setSeverity(alarmKey, severity)

    resultF.onComplete {
      case Success(_) =>
        println(s"Severity for alarm ${alarmKey.name} set to $severity")

      case Failure(ex) =>
        println(s"Error setting severity for alarm ${alarmKey.name}: ${ex.getMessage}")
    }
  }

  // call loadAlarms() then get metadata after successful load
  def readMetadata(): Unit = {
    // calling setseverity method
    setSeverity()
    loadAlarms().onComplete {
      case Success(_) =>
        println("alarms loaded successfully")

        // now fetch metadata
        adminAPI.getMetadata(motorAlarmKey).onComplete {
          case Success(metadata) =>
            println(s"Name = ${metadata.name}")
            println(s"Description = ${metadata.description}")
            println(s"Type = ${metadata.alarmType}")
          case Failure(ex) =>
            println(s"getMetadata failed: ${ex.getMessage}")
        }

      case Failure(ex) =>
        println(s"initAlarms failed: ${ex.getMessage}")
    }
  }

  def readStatus(): Unit = {
    val alaramstatus = adminAPI.getStatus(motorAlarmKey)

    alaramstatus.onComplete {
      case Success(status) =>
        println(s"Latched severity = ${status.latchedSeverity}")
        println(s"Acknowledged    = ${status.acknowledgementStatus}")
        println(s"Shelved         = ${status.shelveStatus}")
        println(s"Time            = ${status.alarmTime}")

      case Failure(ex) =>
        println(s"Error getting status: ${ex.getMessage}")
    }
  }

  def readCurrentSeverity(): Unit = {
    val severityF = adminAPI.getCurrentSeverity(motorAlarmKey)

    severityF.onComplete {
      case Success(severity) =>
        println(s"current Severity name  = ${severity.name}")
        println(s"current Severity level = ${severity.level}")

      case Failure(exception) =>
        println(s"Error getting severity: ${exception.getMessage}")
    }
  }
//aggreatedseverity

  val componentKey = ComponentKey(Prefix(CSW, "sampleAssembly2"))
  def aggregatedSeverity(): Unit = {
    val aggregatedSeverityF: Future[FullAlarmSeverity] =
      adminAPI.getAggregatedSeverity(componentKey)

    aggregatedSeverityF.onComplete {
      case Success(severity) =>
        println(
          s"aggregate severity: ${severity.name}: level is  ${severity.level}  and severity entry name  ${severity.entryName}"
        )

      case Failure(exception) =>
        println(s"Error getting aggregate severity: ${exception.getMessage}")
    }
  }
//aggregatedHealth
  def getAlaramHealth() = {
    val subsystemKey                 = SubsystemKey(CSW)
    val healthF: Future[AlarmHealth] = adminAPI.getAggregatedHealth(subsystemKey)

    healthF.onComplete {
      case Success(health)    => println(s"${subsystemKey.subsystem.name} Aggregated health = ${health.entryName}")
      case Failure(exception) => println(s"Error getting health: ${exception.getMessage}")
    }
  }

//declaring subscribeAggregatedSeverityCallback ,it called when aggreated health changed and it executes the function defined in
  def subscribeAggregatedSeverityCallback() = {
    adminAPI.subscribeAggregatedSeverityCallback(
      ComponentKey(Prefix(CSW, "sampleAssembly2")),
      severity => println(s"Updated severity when aggreated severity changed severity is = $severity")
    )
  }
// subscribeAggregatedSeverityActorRef this alaram api when severity of the substem/alaram/component changes then this behavior will
//execute using the actorref passed in the api
  def severityBehavior(): Behavior[FullAlarmSeverity] =
    Behaviors.receive { (ctx, severity) =>
      ctx.log.info(s"Aggregated severity changed to: ${severity.name}")
      Behaviors.same
    }
// alaram api
  def subscribeAggregatedSeverityActorRefence() = {

    val severityActorRef: ActorSystem[FullAlarmSeverity] = ActorSystem(severityBehavior(), "fullSeverityActor")

    adminAPI.subscribeAggregatedSeverityActorRef(ComponentKey(Prefix(CSW, "sampleAssembly2")), severityActorRef)
  }

  def subscribeAggregatedHealthCallbackfunction() = {
    val alarmSubscription3: AlarmSubscription = adminAPI.subscribeAggregatedHealthCallback(
      ComponentKey(Prefix(CSW, "sampleAssembly2")),
      aggregatedHealth => {
        println("subscribeAggregatedHealthCallbackfunction executing ")
      }
    )
  }

}
