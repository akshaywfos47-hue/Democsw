package csw.sampleassembly
import csw.sampleassembly.AlaramServiceFile

class Alaramservicehelper(alarmServiceFile: AlaramServiceFile) {
  // here im using alaramservice file methods ok to use that file i need to pass locationservice as a argument
  // in this file locationservice instance is not there then if i want to use alaramservicefile i should pass locationservice
  // instance so i passed alaramservicefile itself in assemblyhandler2 isthe recomended way

  def matchingalaram(num: Int) = {
    num match {
      case 1 =>
        alarmServiceFile.setSeverity()
        alarmServiceFile.readCurrentSeverity()
        alarmServiceFile.readStatus()
      // alarmServiceFile.getAlaramHealth()
      // alarmServiceFile.aggregatedSeverity()

      case 2 =>
        alarmServiceFile.readCurrentSeverity()
      case 3 =>
        alarmServiceFile.readMetadata()
        alarmServiceFile.setSeverity1()
      case 4 =>
        alarmServiceFile.aggregatedSeverity()
        alarmServiceFile.readCurrentSeverity()
      case 5 =>
        alarmServiceFile.subscribeAggregatedSeverityCallback()
      case 6 =>
        alarmServiceFile.getAlaramHealth()
        alarmServiceFile.subscribeAggregatedSeverityActorRefence()
        alarmServiceFile.readCurrentSeverity()
      case 7 =>
        println("subscribeAggregatedSeverityActorRefence aks")
        alarmServiceFile.subscribeAggregatedSeverityActorRefence()
        alarmServiceFile.getAlaramHealth()
        alarmServiceFile.readCurrentSeverity()
      case 8 =>
        alarmServiceFile.subscribeAggregatedHealthCallbackfunction()
        alarmServiceFile.readCurrentSeverity()
//      case _ =>
//        println("nothing is matching reached end of case ")
    }
  }

}
