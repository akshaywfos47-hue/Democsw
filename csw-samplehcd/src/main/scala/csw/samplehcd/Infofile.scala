package csw.samplehcd

import csw.params.core.generics.KeyType

object Infofile {

  val angleKey   = KeyType.IntKey.make("angle")
  var angleParam = angleKey.set(45)

  val modeKey   = KeyType.StringKey.make("mode")
  val modeParam = modeKey.set("bgid3")

}
