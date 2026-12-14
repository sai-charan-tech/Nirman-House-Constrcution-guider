import unittest
import example


class TestExample(unittest.TestCase):
    def test_reference(self):
        self.assertEqual(example.evaluate(45, 30, False).score, 88)
        self.assertEqual(example.evaluate(45, 30, True).score, 53)

    def test_boundaries(self):
        self.assertEqual(example.evaluate(30, 15, False).score, 78)
        self.assertEqual(example.evaluate(60, 30, False).score, 100)

    def test_breakdown(self):
        self.assertEqual(example.evaluate(0, 0, True), example.Report(30,25,35))

    def test_invalid_distance(self):
        for distance in [-1, float("nan"), float("inf")]:
            with self.assertRaises(ValueError):
                example.evaluate(distance, 20, True)


if __name__ == "__main__":
    unittest.main()
