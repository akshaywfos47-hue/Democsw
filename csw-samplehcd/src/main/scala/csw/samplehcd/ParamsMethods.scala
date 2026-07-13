package csw.samplehcd
import csw.params.core.generics.KeyType
class ParamsMethods {
  def printvalues(): Unit = {

    println(
      s"@@@@ angle is : ${Infofile.angleParam.head} " +
        s" and mode is : ${Infofile.modeParam.head}"
    )
    Infofile.angleParam = Infofile.angleKey.set(35)
    println(s"@@@@@ second time angle is : ${Infofile.angleParam.head}")

  }

}
