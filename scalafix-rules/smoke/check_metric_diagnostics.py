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
        ("CognitiveComplexity.scala", 11, "4"),
        ("CognitiveComplexity.scala", 27, "4"),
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
    "CognitiveComplexity": Counter([
        ("CognitiveComplexity.scala", 20, "16"),
        ("CognitiveComplexity.scala", 45, "16"),
        ("CognitiveComplexity.scala", 56, "16"),
        ("CognitiveComplexity.scala", 68, "16"),
        ("CognitiveComplexityEdgeCases.scala", 24, "16"),
        ("CognitiveComplexityEdgeCases.scala", 35, "16"),
        ("CognitiveComplexityEdgeCases.scala", 72, "16"),
        ("CognitiveComplexityEdgeCases.scala", 109, "16"),
        ("CognitiveComplexityEdgeCases.scala", 120, "16"),
        ("CognitiveComplexityEdgeCases.scala", 131, "16"),
        ("CognitiveComplexityEdgeCases.scala", 160, "16"),
        ("CognitiveComplexityEdgeCases.scala", 183, "16"),
        ("CognitiveComplexityEdgeCases.scala", 197, "16"),
        ("CognitiveComplexityEdgeCases.scala", 211, "16"),
        ("CognitiveComplexityEdgeCases.scala", 223, "16"),
        ("ComplexityLocalReceiver.scala", 5, "16"),
        ("ComplexityPartner.scala", 4, "16"),
        ("ControlNestingEdgeCases.scala", 9, "16"),
        ("MUnitMetricCases.scala", 18, "16"),
        ("MUnitMetricCases.scala", 52, "16"),
        ("MUnitMetricCases.scala", 73, "17"),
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
