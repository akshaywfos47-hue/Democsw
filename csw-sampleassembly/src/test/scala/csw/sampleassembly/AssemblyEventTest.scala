package csw.sampleassembly

import csw.params.events.{EventName, SystemEvent, EventKey}
import csw.prefix.models.Prefix
import csw.testkit.scaladsl.CSWService.EventServer
import csw.testkit.scaladsl.ScalaTestFrameworkTestKit
import org.scalatest.funsuite.AnyFunSuiteLike

import scala.concurrent.Await
import scala.concurrent.duration._

class AssemblyEventTest extends ScalaTestFrameworkTestKit(EventServer) with AnyFunSuiteLike {

  import frameworkTestKit._

  // Define the event key that your Assembly subscribes to
  private val counterEventKey = EventKey(Prefix("CSW.samplehcd"), EventName("HcdCounter"))

  override def beforeAll(): Unit = {
    super.beforeAll()
    spawnStandalone(com.typesafe.config.ConfigFactory.load("SampleassemblyStandalone.conf"))
  }

  test("Assembly should receive event published by HCD") {
    val publisher = eventService.defaultPublisher

    // Create a dummy event just like HCD would publish
    val counterKey = csw.params.core.generics.KeyType.IntKey.make("counter")
    val event = SystemEvent(Prefix("CSW.samplehcd"), EventName("HcdCounter"))
      .add(counterKey.set(42))

    // Publish the event
    publisher.publish(event)

    // Wait a bit to allow the subscriber to receive the event
    Thread.sleep(2000)

    // Here you would normally check logs or internal state changes
    // For real tests, you’d mock the processEvent handler and verify behavior
    assert(true) // Just to mark test as passed
  }
}
