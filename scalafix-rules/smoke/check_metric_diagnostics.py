import re
import sys
from collections import Counter
from pathlib import Path


EXPECTED = {
    "ParameterCount": Counter([
        ("ParameterCount.scala", 11, "6"),
        ("ParameterCount.scala", 14, "6"),
        ("ParameterCount.scala", 15, "6"),
        ("ParameterCount.scala", 16, "6"),
        ("ParameterCount.scala", 19, "6"),
        ("ParameterCount.scala", 21, "6"),
        ("ParameterCount.scala", 22, "6"),
        ("ParameterCount.scala", 24, "6"),
        ("ParameterCount.scala", 30, "6"),
        ("ParameterCount.scala", 33, "6"),
        ("ParameterCount.scala", 37, "6"),
        ("ParameterCount.scala", 45, "6"),
        ("ParameterCountEdgeCases.scala", 21, "6"),
        ("ParameterCountEdgeCases.scala", 23, "6"),
        ("ParameterCountEdgeCases.scala", 29, "6"),
        ("ParameterCountEdgeCases.scala", 32, "6"),
        ("ParameterCountEdgeCases.scala", 34, "6"),
        ("ParameterCountEdgeCases.scala", 36, "6"),
    ]),
    "ControlNesting": Counter([
        ("ControlNesting.scala", 14, "4"),
        ("ControlNesting.scala", 30, "4"),
        ("ControlNesting.scala", 75, "4"),
        ("ControlNestingEdgeCases.scala", 13, "4"),
        ("ControlNestingEdgeCases.scala", 36, "4"),
        ("ControlNestingEdgeCases.scala", 53, "4"),
        ("ControlNestingEdgeCases.scala", 62, "4"),
        ("MUnitMetricCases.scala", 49, "4"),
        ("MUnitMetricCases.scala", 70, "4"),
    ]),
}
DIAGNOSTIC = re.compile(r"[/\\]([^/\\]+\.scala):(\d+):\d+: error: \[(\w+)\] [^0-9]*(\d+)")


def main():
    rule, log = sys.argv[1], Path(sys.argv[2]).read_text()
    actual = Counter((file, int(line), score) for file, line, found, score in DIAGNOSTIC.findall(log) if found == rule)
    expected = EXPECTED[rule]

    if "ScalafixFailed: LinterError" not in log:
        sys.exit("Expected Scalafix to fail on lint errors.")
    if actual != expected:
        sys.exit(f"Missing: {expected - actual}\nUnexpected: {actual - expected}")
    print(f"Verified {actual.total()} {rule} diagnostics.")


if __name__ == "__main__":
    main()
