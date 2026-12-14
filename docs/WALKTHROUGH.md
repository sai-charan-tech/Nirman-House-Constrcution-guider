# NIRMAN walkthrough

## Move the same fictional plot

1. Watch the [recorded walkthrough](walkthrough.mp4), then open the [local 3D scene](http://127.0.0.1:8080/demo/#scene).
2. Start at 60 m from the lake. The scene uses a fictional 100 m buffer and shows 70.
3. Move to 150 m for 88 and then 230 m for 100. Change the floor count and observe that only the building geometry changes.
4. At 230 m, enable the restricted polygon. The score falls to 65.
5. Scroll to the separate calculator. It uses deliberately smaller buffers for compact sliders. At 45 m from water and 30 m from drainage the score is 88. The polygon reduces it to 53.

## Follow the implementation

The [short calculator](../example.py) mirrors the second example. The [spatial server](../backend/app.py) accepts a coordinate pair, queries available layers, and prepares reasons and source information. Inspect [the native app](../android/app/src/main/java/com/nirman/app) for map selection, analysis and result views.

The scores illustrate the software only. An absent layer means missing evidence. A high score has no regulatory or engineering authority.

[Back to the project](../README.md)
