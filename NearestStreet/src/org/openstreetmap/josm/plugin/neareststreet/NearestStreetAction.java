// License: MIT. For details, see LICENSE file.
package org.openstreetmap.josm.plugin.neareststreet;

import static org.openstreetmap.josm.tools.I18n.tr;

import java.awt.Color;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.swing.JLabel;
import javax.swing.JPanel;

import org.openstreetmap.josm.actions.JosmAction;
import org.openstreetmap.josm.command.ChangePropertyCommand;
import org.openstreetmap.josm.data.UndoRedoHandler;
import org.openstreetmap.josm.data.coor.LatLon;
import org.openstreetmap.josm.data.osm.DataSet;
import org.openstreetmap.josm.data.osm.Node;
import org.openstreetmap.josm.data.osm.OsmPrimitive;
import org.openstreetmap.josm.data.osm.Way;
import org.openstreetmap.josm.gui.Notification;
import org.openstreetmap.josm.tools.Shortcut;

/**
 * For every selected closed way tagged building=*, finds the nearest named
 * road of a drivable highway type and writes its name into the building's
 * addr:street tag.
 *
 * Repeated invocations with the same selection walk through the streets in
 * order of increasing distance (1st press: nearest, 2nd press: second
 * nearest, ...). The per-building counter is reset as soon as the building
 * leaves the selection.
 */
final class NearestStreetAction extends JosmAction {

    static final String NAME = tr("Nearest street to building");

    private static final double MAX_DISTANCE_METERS = 300.0;
    static final String TOOLBAR_ID = "neareststreet";
    private static final Set<String> HIGHWAY_TYPES = Set.of(
            "motorway", "motorway_link",
            "trunk", "trunk_link",
            "primary", "primary_link",
            "secondary", "secondary_link",
            "tertiary", "tertiary_link",
            "unclassified",
            "residential",
            "living_street",
            "service",
            "road");

    private final transient Map<OsmPrimitive, Integer> pressCounts = new HashMap<>();

    /** A named road candidate with its distance to the building centroid. */
    private static final class Street {
        final String name;
        final double distanceMeters;

        Street(String name, double distanceMeters) {
            this.name = name;
            this.distanceMeters = distanceMeters;
        }
    }

    NearestStreetAction() {
        super(NAME, TOOLBAR_ID,
                tr("Sets the addr:street tag of each selected building to the name of the nearest named road"),
                Shortcut.registerShortcut("tools:neareststreet", tr("Tools: {0}", NAME),
                        KeyEvent.VK_T, Shortcut.SHIFT),
                true, TOOLBAR_ID, true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        DataSet ds = getLayerManager().getEditDataSet();
        if (ds == null) {
            return;
        }
        Set<OsmPrimitive> selection = new HashSet<>(ds.getSelected());
        pressCounts.keySet().retainAll(selection);

        List<Way> buildings = new ArrayList<>();
        for (OsmPrimitive p : selection) {
            if (p instanceof Way && isBuilding((Way) p)) {
                buildings.add((Way) p);
            }
        }
        if (buildings.isEmpty()) {
            new Notification(tr("Select at least one closed way tagged building=* first.")).show();
            return;
        }

        JPanel panel = new JPanel();
        panel.setLayout(new javax.swing.BoxLayout(panel, javax.swing.BoxLayout.Y_AXIS));
        for (Way building : buildings) {
            processBuilding(ds, building, panel);
        }
        new Notification().setContent(panel).show();
    }

    /**
     * Handles one building: ranks the streets, applies the rank-th one and
     * adds the result line to {@code panel}.
     */
    private void processBuilding(DataSet ds, Way building, JPanel panel) {
        LatLon centroid = centroid(building);
        if (centroid == null) {
            panel.add(warningLabel(tr("Building with no coordinates skipped.")));
            return;
        }
        List<Street> streets = findStreets(ds, centroid);
        int rank = pressCounts.getOrDefault(building, 0) + 1;
        if (rank > streets.size()) {
            panel.add(warningLabel(tr("Only {0} named road(s) within {1} m of this building; nothing changed.",
                    streets.size(), (long) MAX_DISTANCE_METERS)));
            return;
        }
        Street street = streets.get(rank - 1);
        UndoRedoHandler.getInstance().add(new ChangePropertyCommand(
                Collections.singletonList(building), "addr:street", street.name));
        pressCounts.put(building, rank);
        JLabel label = new JLabel(tr("addr:street={0} ({1} nearest street, {2} m)",
                street.name, ordinal(rank), format(street.distanceMeters)));
        label.setForeground(new Color(0, 96, 0));
        panel.add(label);
    }

    private static Component warningLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(new Color(150, 60, 0));
        return label;
    }

    private static boolean isBuilding(Way way) {
        return way.isClosed()
                && way.hasKey("building")
                && !"no".equals(way.get("building"));
    }

    /**
     * Returns the drivable, named roads within {@link #MAX_DISTANCE_METERS}
     * of {@code centroid}, sorted by distance.
     */
    private static List<Street> findStreets(DataSet ds, LatLon centroid) {
        List<Street> streets = new ArrayList<>();
        for (Way way : ds.getWays()) {
            String highway = way.get("highway");
            if (highway == null || !HIGHWAY_TYPES.contains(highway)) {
                continue;
            }
            String name = way.get("name");
            if (name == null || name.trim().isEmpty()) {
                continue;
            }
            LatLon point = midpointOfTwoNearestNodes(way, centroid);
            if (point == null) {
                continue;
            }
            double distance = centroid.greatCircleDistance(point);
            if (distance <= MAX_DISTANCE_METERS) {
                streets.add(new Street(name, distance));
            }
        }
        streets.sort(Comparator.comparingDouble(s -> s.distanceMeters));
        return streets;
    }

    /**
     * Midpoint of the straight line between the two nodes of {@code way}
     * that are closest to {@code centroid}.
     */
    private static LatLon midpointOfTwoNearestNodes(Way way, LatLon centroid) {
        Node first = null;
        Node second = null;
        double firstDist = Double.MAX_VALUE;
        double secondDist = Double.MAX_VALUE;
        for (Node node : way.getNodes()) {
            LatLon coor = node.getCoor();
            if (coor == null) {
                continue;
            }
            double dist = centroid.greatCircleDistance(coor);
            if (dist < firstDist) {
                second = first;
                secondDist = firstDist;
                first = node;
                firstDist = dist;
            } else if (dist < secondDist) {
                second = node;
                secondDist = dist;
            }
        }
        if (first == null || second == null) {
            return null;
        }
        LatLon a = first.getCoor();
        LatLon b = second.getCoor();
        return new LatLon((a.lat() + b.lat()) / 2.0, (a.lon() + b.lon()) / 2.0);
    }

    /** Geometric center (average of the unique nodes) of a closed way. */
    private static LatLon centroid(Way way) {
        double lat = 0.0;
        double lon = 0.0;
        int count = 0;
        for (Node node : new LinkedHashSet<>(way.getNodes())) {
            LatLon coor = node.getCoor();
            if (coor == null) {
                continue;
            }
            lat += coor.lat();
            lon += coor.lon();
            count++;
        }
        return count == 0 ? null : new LatLon(lat / count, lon / count);
    }

    private static String ordinal(int rank) {
        switch (rank) {
            case 1: return tr("1st");
            case 2: return tr("2nd");
            case 3: return tr("3rd");
            default: return rank + tr("th");
        }
    }

    private static String format(double meters) {
        return String.format(Locale.getDefault(), "%.1f", meters);
    }

    @Override
    protected void updateEnabledState() {
        DataSet ds = getLayerManager().getEditDataSet();
        setEnabled(ds != null && !ds.getAllSelected().isEmpty());
    }
}
