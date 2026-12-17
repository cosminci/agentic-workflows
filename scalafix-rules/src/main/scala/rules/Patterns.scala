package rules

import scala.meta._

private object Patterns {
  def isRefutable(pattern: Pat): Boolean = pattern match {
    case _: Pat.Var | _: Pat.Wildcard => false
    case tuple: Pat.Tuple => tuple.args.exists(isRefutable)
    case Pat.Bind(_, nested) => isRefutable(nested)
    case _ => true
  }
}
