"""Illustrative scoring for a fictional plot. No survey data or approval logic."""
from dataclasses import dataclass
from math import isfinite


@dataclass(frozen=True)
class Report:
    water: int
    drainage: int
    boundary: int

    @property
    def score(self):
        return max(0, 100 - self.water - self.drainage - self.boundary)


def evaluate(water_m: float, drain_m: float, restricted: bool) -> Report:
    if not all(isfinite(x) and x >= 0 for x in (water_m, drain_m)):
        raise ValueError("Use nonnegative, finite distances")
    return Report(30 if water_m < 30 else 12 if water_m < 60 else 0,
                  25 if drain_m < 15 else 10 if drain_m < 30 else 0,
                  35 if restricted else 0)


if __name__ == "__main__":
    for row in [(45, 30, False), (45, 30, True), (65, 35, False)]:
        report = evaluate(*row)
        print(f"{report.score:3} / 100   {report}")
