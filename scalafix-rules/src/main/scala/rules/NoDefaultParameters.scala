package rules

import scala.meta._
import scalafix.v1._

class NoDefaultParameters extends SyntacticRule("NoDefaultParameters") {
  override def fix(implicit doc: SyntacticDocument): Patch =
    doc.tree.collect {
      case parameter: Term.Param if parameter.default.nonEmpty =>
        DesignSignal.error(parameter, "Default parameter: look for silent caller policy or one API doing several jobs.")
    }.asPatch
}
