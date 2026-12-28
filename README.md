# Bight

Learn knots by tying them in the air. A mixed reality app for PICO Space Pro, built with the PICO Spatial SDK in Kotlin.

A flat knot diagram hides the one thing that matters: which strand goes over and which goes under. Bight hangs a real-looking rope at eye level. You step through a knot, or pinch the tail and lead it through yourself.

## How it works

- `tools/knots.mjs` holds each knot as a rough path. `node tools/export.mjs` spreads the strands apart, pulls the knot tight in a small rope simulation and writes `knots.json`.
- The export stops if a path is not the knot it claims to be, if two strands touch before tightening, or if the rope passes through itself in any frame. The knot type comes from the Alexander polynomial, checked again on every frame.
- `rope/Tube.kt` turns a path into three-strand rope and rewrites one mesh in place, with no allocation per frame.
- `knots/Lead.kt` decides how the tail follows your hand. It has no Android code, so it is tested on the JVM: `./gradlew testDebugUnitTest`.

Bight teaches the shape of a knot. It does not teach climbing or rescue.
