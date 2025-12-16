package csw.sampleassembly
import csw.sampleassembly.AlaramServiceFile

class Alaramservicehelper(alarmServiceFile: AlaramServiceFile) {
  // here im using alaramservice file methods ok to use that file i need to pass locationservice as a argument
  // in this file locationservice instance is not there then if i want to use alaramservicefile i should pass locationservice
  // instance so i passed alaramservicefile itself in assemblyhandler2 isthe recomended way

  def matchingalaram(num: Int) = {
    num match {
      case 1 =>
        alarmServiceFile.readStatus()
      case 2 =>
        alarmServiceFile.readCurrentSeverity()
      case 3 =>
        alarmServiceFile.readMetadata()
      case 4 =>
        alarmServiceFile.aggregatedSeverity()
      case _ =>
        println("nothing is matching reached end of case ")
    }
  }

}
