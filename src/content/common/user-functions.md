# User functions

Introduced with [V4](v4) [lakes](lakes) (`CWG 0.0.69.0`, [`99ed381d`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/99ed381dc5817d49aa897eaec47c36acc876f886)), `UserFunction` is a piecewise-linear function from a vertical coordinate (usually block Y) to a value (usually a probability).

## In plain terms

A user function is a simple way to describe how a value changes with height. It is a list of points: at height `y`, use value `v`. Between listed heights the game blends smoothly from one value to the next; with one point the value is constant.

Lakes use these functions for probabilities at different heights, and V7+ replacers use one for the random bedrock gradient. The JSON format and examples are below; evaluation details are under Technical details.

## JSON format

A user function is a JSON array of points:

```json
[
  { "y": -1, "v": 0.0610 },
  { "y": 63, "v": 0.0071 },
  { "y": 128, "v": 0.0031 }
]
```

| Field | Type | Description |
| --- | --- | --- |
| `y` | float (V4-V8) / double (V9) | Input coordinate, normally block Y. Points should be sorted by ascending `y`. |
| `v` | float (V4-V8) / double (V9) | Output value at `y` (for probability functions, a value in `[0, 1]`). |

## Uses

- **Lake `surfaceProbability` and `mainProbability`** — see [lakes](lakes). Fresh V4+ default lakes use new vanilla-calibrated absolute-Y functions, while entries created by `V4Fix` from old presets use compatibility functions derived from the old rarities/expected heights; these are intentionally different (see [defaults vs values converted from V3](lakes#defaults-vs-values-converted-from-v3)).
- **Replacer `randomYGradient.probabilityFunction`** — see [replacers](replacers). The replacer uses the value at block Y: `>= 1` always places the block, `<= 0` never places it, and otherwise compares a deterministic per-coordinate hash roll against the probability.

## Technical details

### Evaluation semantics

`UserFunction.getValue(y)`:

- returns `0` when the array is empty;
- returns the only point's `v` when there is exactly one point;
- otherwise linearly interpolates between the two points bracketing `y` (the implementation walks the sorted array and uses `lerp(unlerp(y, e1.y, e2.y), e1.v, e2.v)`). There is no clamping of the result; behavior outside the sampled range follows the first/last segment.

The GUI editor keeps points sorted and requires at least one suitable point for meaningful probabilities. In the modern V4+ schema every function field and every point's `y` and `v` fields must be present; a missing function field is invalid. An explicitly empty array `[]` evaluates to probability 0 (so a lake with an empty probability function never generates). Values above `1` act like `1` for random comparisons; negative values act like `0`.
