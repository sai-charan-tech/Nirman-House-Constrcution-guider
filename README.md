# NIRMAN

[![NIRMAN workflow](docs/flow.svg)](docs/walkthrough.mp4)

[Watch the 18-second walkthrough](docs/walkthrough.mp4) · [Run locally](#run-locally) · [Guided tour](docs/WALKTHROUGH.md) · [Setup and architecture](docs/SETUP.md)

## How does a site score change as a plot moves?

NIRMAN connects a map selection to a report that explains each geographic check. The interactive scene uses a fictional lake and plot. The calculator lets you isolate the water, drainage and boundary deductions.

## Run locally

From the repository root, run this command with Python 3.10 or later.

```sh
python -m http.server 8080 --bind 127.0.0.1
```

Open [the interactive demo](http://127.0.0.1:8080/demo/). Start at 45 m from water and 30 m from drainage. The score is 88. Select the restricted polygon and it falls to 53.

The standalone example and its tests also work without third-party packages.

```sh
python example.py
python -m unittest -v test_example
```

## Screen tour

<p align="center">
  <img alt="Map illustration" width="23%" src="demo/assets/projects/nirman/01-map.svg" />
  <img alt="Plot illustration" width="23%" src="demo/assets/projects/nirman/02-plot.svg" />
  <img alt="Result illustration" width="23%" src="demo/assets/projects/nirman/04-result.svg" />
</p>

The gallery uses reconstructed interfaces and sample states. Open **Tour screens** in the demo for the full sequence and use the arrow keys to move between screens.

## Code and architecture

| Path | What to look for |
| --- | --- |
| [demo/index.html](demo/index.html) | Interactive case study, local scenario controls and visual walkthrough |
| [android/app/src/main](android/app/src/main) | Native screens, app resources and network client |
| [backend/app.py](backend/app.py) | Flask handlers and application logic |
| [example.py](example.py) | Standalone example of one decision in the project |
| [test_example.py](test_example.py) | Boundary and behavior tests |
| [Architecture diagrams](demo/assets/projects/nirman) | Original design views, including earlier prototype features |

The scene and the calculator illustrate scoring only. A score cannot establish land safety, ownership, legality or construction approval.

[Integration guide](docs/SETUP.md) · [Security and data](SECURITY.md) · [Portfolio](https://github.com/sai-charan-tech/portfolio) · [J. Sai Charan Teja](https://github.com/sai-charan-tech)
