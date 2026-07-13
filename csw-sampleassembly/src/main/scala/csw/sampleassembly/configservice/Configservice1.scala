package csw.sampleassembly.configservice

import scala.util.{Failure, Success}
import csw.config.models.{ConfigId, ConfigMetadata}
import csw.config.api.{ConfigData, TokenFactory}
import csw.config.api.scaladsl.{ConfigClientService, ConfigService}
import csw.config.client.scaladsl.ConfigClientFactory
import csw.location.api.scaladsl.LocationService
import org.apache.pekko.actor.typed.ActorSystem
import cps.compat.FutureAsync.*
import csw.aas.installed.InstalledAppAuthAdapterFactory
import csw.aas.installed.scaladsl.FileAuthStore
import csw.aas.installed.api.InstalledAppAuthAdapter

import java.nio.file.Paths
import scala.concurrent.{ExecutionContextExecutor, Future}
import scala.concurrent.ExecutionContext.Implicits.global

// class file
class Configservice1(
    actorSystem: ActorSystem[_],
    locationService: LocationService,
    ec: ExecutionContextExecutor,
    log: csw.logging.api.scaladsl.Logger
) {

  // this creates a file and stores a token in that file
  val authStore = new FileAuthStore(Paths.get("/tmp/admin-auth"))

  // adapter is used to get authenticatin toke
  val adapter: InstalledAppAuthAdapter =
    InstalledAppAuthAdapterFactory.make(locationService, authStore)

  // login using adapter no need to enter password
  // adapter.login()

  // getting token
  val tokenFactory: TokenFactory = new TokenFactory {
    override def getToken: String =
      adapter.getAccessToken().map(_.value).getOrElse("")
  }

//  // token factory
//  val factory: TokenFactory = new TokenFactory {
//    override def getToken: String =
//      "your-jwt-token"
//  }

  // login using adapter
  // adapter.login()

  // client api
  val clientApi: ConfigClientService =
    ConfigClientFactory.clientApi(actorSystem, locationService)

  // admin api
  val adminApi: ConfigService =
    ConfigClientFactory.adminApi(actorSystem, locationService, tokenFactory)

  // example async usage
  def checkFileExists(): Unit = {
    log.info("checking bgrx.conf file exist or not ")
    val filePath = Paths.get("/wfos/bgrx/assembly/bgrx.conf")

    
    async {
      val exists: Boolean =
        await(clientApi.exists(filePath))

      log.info(s"  ======= File exists = $exists")
    }.onComplete {

      case scala.util.Success(_) =>
        log.info("  ++++Checked config file existence")

      case scala.util.Failure(ex) =>
        log.info("****** Failed to check file: " + ex.getMessage)
    }
  }

  // fetching meta data
  def printMetaData(): Future[Unit] = async {

    val metaData: ConfigMetadata =
      await(adminApi.getMetadata)

    log.info(s" ak47 Repository Path = ${metaData.repoPath}")
    log.info(s"ak47 Annex Path      = ${metaData.annexPath}")
    // println(s"Min Annex Size  = ${metaData.minAnnexSize}")
    log.info(s"Max File Size   = ${metaData.maxConfigFileSize}")
  }

  import scala.util.{Success, Failure}

  def printMetaDataWithStatus(): Unit = {
    printMetaData().onComplete {
      case Success(_) =>
        log.info("Metadata fetched successfully")

      case Failure(ex) =>
        log.info(s"Failed to fetch metadata: ${ex.getMessage}")
    }
  }

  // fetching file list from config repo
  def listAllFiles(): Unit = {
    adminApi.list().onComplete {
      case Success(files) =>
        log.info("++++ File list fetched successfully")
        log.info("---- Files in Config Service ----")
        files.foreach { info =>
          log.info(s"Path of files =  ${info.path}")
        }

      case Failure(ex) =>
        log.info(s"****** Failed to list files: ${ex.getMessage}")
    }
  }

  def creatingConfFile(): Unit = {
    val configString =
      """
      {
        name: lgsTromboneHCD
        type: Hcd
        connectionType: [pekko]
        running:yes
      }
      """

    val config1: ConfigData = ConfigData.fromString(configString)
    async {
      val id1: ConfigId =
        await(adminApi.create(Paths.get("/hcd/trombone/overnight.conf"), config1, annex = false, "review done"))
    }.onComplete {
      case Success(_) =>
        log.info("config file createdwith id1 using string ")
      case Failure(ex) =>
        log.info(s"failed to create confif file using string exception is ${ex}")

    }
  }

  import java.nio.file.Paths

  def readBgrxConfig(): Unit = {
    val filePath = Paths.get("/wfos/bgrx/assembly/bgrx.conf")

    clientApi.getActive(filePath).onComplete {
      case Success(Some(configData)) =>
        configData.toStringF(actorSystem).foreach { configString =>
          log.info(s"Configuration : \n$configString")
        }

      case Success(None) =>
        log.info("Configuration file not found.")

      case Failure(ex) =>
        log.error(s"Failed to read configuration: ${ex.getMessage}")
    }
  }

}
