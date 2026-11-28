package rolloutfixture

final case class RemoteToggle(name: String, enabled: Boolean)

object RemoteToggle:
  def configure(name: String, enabled: Boolean): RemoteToggle = RemoteToggle(name, enabled)
