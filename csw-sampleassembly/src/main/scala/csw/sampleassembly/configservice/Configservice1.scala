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
import org.apache.pekko.stream.Materializer

import java.nio.file.Paths
import scala.concurrent.{ExecutionContextExecutor, Future}
import scala.concurrent.ExecutionContext.Implicits.global
import org.apache.poi.xssf.usermodel.XSSFWorkbook

import scala.jdk.CollectionConverters.*
import java.io.FileInputStream
import java.nio.file.Path
import org.apache.pekko.stream.Materializer // Ensure this is imported

// class file
class Configservice1(
    actorSystem: ActorSystem[_],
    locationService: LocationService,
    ec: ExecutionContextExecutor,
    log: csw.logging.api.scaladsl.Logger
) {

  // this creates a file and stores a token in that file
  // authentication token stored in - " ~/.csw/config-cli/auth/ "
  val authStore = {
    new FileAuthStore(
      Paths.get(System.getProperty("user.home"), ".csw", "config-cli", "auth")
    )
  }

  // adapter is used to get authenticatin toke
  val adapter: InstalledAppAuthAdapter =
    InstalledAppAuthAdapterFactory.make(locationService, authStore)

  // login using adapter no need to enter password
  // adapter.login()  // this will gives error .
  // not recomended to use this method here


  // getting token
  val tokenFactory: TokenFactory = new TokenFactory {
    override def getToken: String = {
      val token = adapter.getAccessToken()
      log.info(s"Access token ======= = $token")
      token.map(_.value).getOrElse("")
    }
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

  private val lookupTablePath: Path =
    Paths.get("/democsw/sampleassembly/RGRIP_Lookup_Table_Angles.xlsx")

  def readLookupTable(): Unit = {

    // Provide both the ActorSystem and the Materializer for Pekko Streams
    given ActorSystem[?] = actorSystem
    given Materializer   = Materializer(actorSystem)

    async {
      val maybeConfigData = await(clientApi.getActive(lookupTablePath))

      maybeConfigData match {
        case Some(configData) =>
          val tempFile = Paths.get("/tmp/RGRIP_Lookup_Table_Angles.xlsx")

          // This will now compile successfully with the Materializer in scope
          await(configData.toPath(tempFile))

          log.info(s"Lookup table downloaded to: $tempFile")

          val workbook = new XSSFWorkbook(new FileInputStream(tempFile.toFile))
          val sheet    = workbook.getSheetAt(0)

          log.info("===== Lookup Table =====")

          for (row <- sheet.iterator().asScala) {
            val rowData = row
              .iterator()
              .asScala
              .map(_.toString)
              .mkString(" | ")
            log.info(rowData)
          }

          workbook.close()

        case None =>
          log.info("Lookup table not found in Configuration Service.")
      }

    }.onComplete {
      case Success(_) =>
        log.info("Lookup &&&&&&&&&&&&&&&  table read successfully.")
      case Failure(ex) =>
        log.error(s"Failed to read lookup table: ${ex.getMessage}")
    }
  }

  // example async usage
  def checkFileExists(): Unit = {
    log.info("checking bgrx.conf file exist or not ")
    adminApi.getActive(lookupTablePath)

    async {
      val exists: Boolean =
        await(clientApi.exists(lookupTablePath))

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

  def createRgripConfig(): Unit = {

    adapter.getAccessToken() match {
      case Some(token) =>
        log.info(s"token token ------------Token length  = ${token.value.length}")

      case None =>
        log.error("No token found")
    }

    log.info("rgrip configuration creating started ===============")

    val localFile =
      Paths.get("csw-sampleassembly/src/main/resources/RGRIP_Settings.conf")

    val configData =
      ConfigData.fromPath(localFile)

    async {

      val configId =
        await(
          adminApi.create(
            Paths.get("/democsw/sampleassembly/RGRIP_Settings.conf"),
            configData,
            annex = false,
            "Initial RGRIP settings"
          )
        )

      log.info(s"Rgrip Configuration created with id: ${configId.id}")

    }.onComplete {

      case Success(_) =>
        log.info("RGRIP_Settings.conf uploaded successfully.")

      case Failure(ex) =>
        log.error(s"Failed to upload configuration: ${ex.getMessage}")
    }
  }

}
