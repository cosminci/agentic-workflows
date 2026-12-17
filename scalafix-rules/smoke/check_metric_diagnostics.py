import re
import sys
from collections import Counter
from pathlib import Path


EXPECTED = Counter([
    ("ParameterCount.scala", 11, "ParameterCount", "6"),
    ("ParameterCount.scala", 14, "ParameterCount", "6"),
    ("ParameterCount.scala", 15, "ParameterCount", "6"),
    ("ParameterCount.scala", 16, "ParameterCount", "6"),
    ("ParameterCount.scala", 19, "ParameterCount", "6"),
    ("ParameterCount.scala", 21, "ParameterCount", "6"),
    ("ParameterCount.scala", 22, "ParameterCount", "6"),
    ("ParameterCount.scala", 24, "ParameterCount", "6"),
    ("ParameterCount.scala", 30, "ParameterCount", "6"),
    ("ParameterCount.scala", 33, "ParameterCount", "6"),
    ("ParameterCount.scala", 37, "ParameterCount", "6"),
    ("ParameterCount.scala", 45, "ParameterCount", "6"),
    ("ParameterCountEdgeCases.scala", 21, "ParameterCount", "6"),
    ("ParameterCountEdgeCases.scala", 23, "ParameterCount", "6"),
    ("ControlNesting.scala", 14, "ControlNesting", "4"),
    ("ControlNesting.scala", 30, "ControlNesting", "4"),
    ("ControlNesting.scala", 75, "ControlNesting", "4"),
    ("ControlNestingEdgeCases.scala", 13, "ControlNesting", "4"),
    ("CognitiveComplexity.scala", 11, "ControlNesting", "4"),
    ("CognitiveComplexity.scala", 27, "ControlNesting", "4"),
    ("CognitiveComplexity.scala", 20, "CognitiveComplexity", "16"),
    ("CognitiveComplexity.scala", 45, "CognitiveComplexity", "16"),
    ("CognitiveComplexity.scala", 56, "CognitiveComplexity", "16"),
    ("CognitiveComplexity.scala", 68, "CognitiveComplexity", "16"),
    ("ControlNestingEdgeCases.scala", 9, "CognitiveComplexity", "16"),
    ("CognitiveComplexityEdgeCases.scala", 24, "CognitiveComplexity", "16"),
    ("CognitiveComplexityEdgeCases.scala", 35, "CognitiveComplexity", "16"),
    ("MUnitMetricCases.scala", 18, "CognitiveComplexity", "16"),
    ("MUnitMetricCases.scala", 49, "ControlNesting", "4"),
    ("MUnitMetricCases.scala", 52, "CognitiveComplexity", "16"),
    ("ComplexityPartner.scala", 4, "CognitiveComplexity", "16"),
])
DIAGNOSTIC = re.compile(r"[/\\]([^/\\]+\.scala):(\d+):\d+: error: \[(\w+)\] [^0-9]*(\d+)")


def main():
    log = Path(sys.argv[1]).read_text()
    actual = Counter((file, int(line), rule, score) for file, line, rule, score in DIAGNOSTIC.findall(log))

    if "ScalafixFailed: LinterError" not in log:
        sys.exit("Expected Scalafix to fail on lint errors.")
    if actual != EXPECTED:
        sys.exit(f"Missing: {EXPECTED - actual}\nUnexpected: {actual - EXPECTED}")
    print(f"Verified {actual.total()} metric diagnostics.")


if __name__ == "__main__":
    main()
