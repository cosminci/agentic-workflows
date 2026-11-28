package javax.fixture

import javax.swing.JCheckBox
import rolloutfixture.RemoteToggle

object BooleanOwnership:
  val projectMethod = RemoteToggle.configure("feature", true)
  val projectFactory = RemoteToggle("feature", false)
  val projectConstructor = new RemoteToggle("feature", true)
  val libraryConstructor = new JCheckBox("feature", false)
