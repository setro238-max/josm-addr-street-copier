# NearestStreet (JOSM plugin)

For every selected building (closed way with `building=*`) the plugin finds
the nearest **named** drivable road and writes its name into the building's
`addr:street` tag.

## Usage

1. Select one or more buildings in JOSM.
2. Press **Shift+T** (or use *Tools → Nearest street to building*, or the
   toolbar button).

* The 1st press writes the nearest street, the 2nd press (with the same
  selection) the second nearest, the 3rd the third, and so on.
* The counter is kept per building and resets as soon as the building
  leaves the selection.
* Each press shows a notification with the street name, its rank and the
  distance in metres.
* Tag changes are applied as JOSM commands, so **Undo/Redo (Ctrl+Z / Ctrl+Y)
  works as usual**.

## Selection algorithm

1. The centroid (average of the building's unique nodes) is computed.
2. For every candidate road the **two nodes nearest to the centroid** are
   taken and the point evaluated is the **midpoint of the straight line
   between them**.
3. Roads are ranked by the great-circle distance from the centroid to that
   midpoint; the nearest one wins.

A road is a candidate when:

* its `highway` value is one of `motorway`, `motorway_link`, `trunk`,
  `trunk_link`, `primary`, `primary_link`, `secondary`, `secondary_link`,
  `tertiary`, `tertiary_link`, `unclassified`, `residential`,
  `living_street`, `service`, `road` (footways, paths, cycleways, steps,
  `track`, `pedestrian` etc. are ignored);
* it has a `name` tag;
* the distance is at most **300 m**.

## Building from source

Requirements: JDK 11 or newer, Apache Ant.

```bash
ant dist
```

By default `build.xml` compiles against `lib/josm-snapshot.jar`. If your JOSM
jar lives somewhere else, pass it on the command line:

```bash
ant -Djosm.jar=/path/to/josm-snapshot.jar dist
```

The result is `dist/NearestStreet.jar`.

## Installing into JOSM

1. Start JOSM and open *Edit → Preferences → Plugins*.
2. Click **Install from local file** … (in newer JOSM versions the button is
   at the bottom of the Plugins panel) and pick `dist/NearestStreet.jar`.
3. Restart JOSM. The action appears in the *Tools* menu, on the toolbar and
   is bound to Shift+T.

Alternatively, copy the jar into your plugins directory
(`~/.local/share/JOSM/plugins` on Linux, `%APPDATA%\JOSM\plugins` on Windows,
`~/Library/JOSM/plugins` on macOS) and enable *NearestStreet* in the plugin
preferences.

## Project layout

* `src/org/openstreetmap/josm/plugin/neareststreet/NearestStreetPlugin.java`
  – plugin entry point; registers the action in the Tools menu and toolbar.
* `src/org/openstreetmap/josm/plugin/neareststreet/NearestStreetAction.java`
  – the Shift+T action and the nearest-street algorithm.
* `build.xml` – Ant build file (manifest includes `Plugin-Class`,
  `Plugin-Name`, `Plugin-Version`, `Plugin-Description`,
  `Plugin-Main-Version`).
* `lib/josm-snapshot.jar` – JOSM reference jar used at compile time only.
